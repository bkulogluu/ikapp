-- ============================================================================
-- ikapp — Supabase (PostgreSQL) Veritabanı Şeması & Güvenlik Politikaları
-- Faz 1 (MVP) + Faz 2-4 için genişletilebilir temel yapı
-- ============================================================================

create extension if not exists "pgcrypto";

-- 1. Kullanıcı Profilleri
create table if not exists public.profiles (
    id uuid primary key references auth.users(id) on delete cascade,
    display_name text not null check (char_length(display_name) between 1 and 50),
    avatar_url text,
    city_name text not null default 'İstanbul',
    timezone text not null default 'Europe/Istanbul',
    last_lat double precision not null default 41.0082,
    last_lng double precision not null default 28.9784,
    last_location_at timestamptz not null default now(),
    fcm_token text,
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now()
);

-- 2. Çiftler (Her kullanıcı aynı anda tek aktif çifte üye olabilir)
create table if not exists public.couples (
    id uuid primary key default gen_random_uuid(),
    user_a_id uuid not null references public.profiles(id) on delete cascade,
    user_b_id uuid not null references public.profiles(id) on delete cascade,
    anniversary_date date,
    paired_at timestamptz not null default now(),
    constraint different_users check (user_a_id <> user_b_id),
    constraint unique_user_a unique (user_a_id),
    constraint unique_user_b unique (user_b_id)
);

-- 3. 6 Haneli Tek Kullanımlık Eşleşme Kodları
create table if not exists public.pairing_codes (
    code text primary key check (code ~ '^[0-9]{6}$'),
    creator_id uuid not null references public.profiles(id) on delete cascade,
    expires_at timestamptz not null default (now() + interval '15 minutes'),
    is_used boolean not null default false,
    used_by uuid references public.profiles(id),
    created_at timestamptz not null default now()
);

-- 4. Akıllı Geri Sayım ve Özel Günler
create table if not exists public.countdown_events (
    id uuid primary key default gen_random_uuid(),
    couple_id uuid not null references public.couples(id) on delete cascade,
    title text not null check (char_length(title) between 1 and 80),
    event_type text not null check (event_type in ('meeting', 'anniversary', 'birthday', 'custom')),
    target_at timestamptz not null,
    is_primary boolean not null default false,
    note text,
    created_by uuid not null references public.profiles(id),
    created_at timestamptz not null default now()
);

create index if not exists idx_countdown_events_couple on public.countdown_events(couple_id, target_at);

-- 5. Günün Soruları Havuzu
create table if not exists public.daily_questions (
    id uuid primary key default gen_random_uuid(),
    question_date date not null unique,
    text_tr text not null,
    category text not null default 'Derin Bağ'
);

-- 6. Günün Sorusu Cevapları (Sunucu taraflı kilit!)
create table if not exists public.daily_answers (
    id uuid primary key default gen_random_uuid(),
    couple_id uuid not null references public.couples(id) on delete cascade,
    question_id uuid not null references public.daily_questions(id) on delete cascade,
    user_id uuid not null references public.profiles(id) on delete cascade,
    answer_text text not null check (char_length(answer_text) between 1 and 1000),
    answered_at timestamptz not null default now(),
    constraint unique_answer_per_user unique (couple_id, question_id, user_id)
);

-- 7. Anlık Çift Durumu (Pil, ruh hali - Widget için)
create table if not exists public.couple_status (
    user_id uuid primary key references public.profiles(id) on delete cascade,
    couple_id uuid not null references public.couples(id) on delete cascade,
    battery_level integer check (battery_level between 0 and 100),
    mood_code text not null default 'happy',
    updated_at timestamptz not null default now()
);

-- ============================================================================
-- Yardımcı Fonksiyonlar
-- ============================================================================

create or replace function public.is_couple_member(p_couple_id uuid)
returns boolean
language sql
stable
security definer
set search_path = public
as $$
    select exists (
        select 1 from public.couples c
        where c.id = p_couple_id
          and auth.uid() in (c.user_a_id, c.user_b_id)
    );
$$;

-- ============================================================================
-- Row Level Security (RLS) — Sıkı Çift İzolasyonu
-- ============================================================================

alter table public.profiles enable row level security;
alter table public.couples enable row level security;
alter table public.pairing_codes enable row level security;
alter table public.countdown_events enable row level security;
alter table public.daily_questions enable row level security;
alter table public.daily_answers enable row level security;
alter table public.couple_status enable row level security;

-- Profiles: Kendi profilini veya eşinin profilini görebilir; sadece kendininkini günceller
create policy "profiles_select_self_or_partner" on public.profiles
    for select using (
        id = auth.uid() or exists (
            select 1 from public.couples c
            where (c.user_a_id = auth.uid() and c.user_b_id = profiles.id)
               or (c.user_b_id = auth.uid() and c.user_a_id = profiles.id)
        )
    );
create policy "profiles_update_self" on public.profiles
    for update using (id = auth.uid()) with check (id = auth.uid());
create policy "profiles_insert_self" on public.profiles
    for insert with check (id = auth.uid());

-- Couples: Sadece üyesi olduğu çifti görebilir
create policy "couples_select_member" on public.couples
    for select using (auth.uid() in (user_a_id, user_b_id));

-- Pairing codes: Kullanıcı yalnızca kendi ürettiği kodu görebilir (eşleşme RPC ile yapılır)
create policy "pairing_codes_select_own" on public.pairing_codes
    for select using (creator_id = auth.uid());

-- Countdown events: Çift izolasyonu
create policy "countdown_select_member" on public.countdown_events
    for select using (public.is_couple_member(couple_id));
create policy "countdown_insert_member" on public.countdown_events
    for insert with check (public.is_couple_member(couple_id) and created_by = auth.uid());
create policy "countdown_update_member" on public.countdown_events
    for update using (public.is_couple_member(couple_id));
create policy "countdown_delete_member" on public.countdown_events
    for delete using (public.is_couple_member(couple_id));

-- Daily questions: Oturum açmış herkes soruları okuyabilir
create policy "daily_questions_read_auth" on public.daily_questions
    for select using (auth.role() = 'authenticated');

-- Daily answers: Doğrudan SELECT yalnızca KENDİ cevabı için açık!
-- Eşin cevabı YALNIZCA get_daily_question_state RPC üzerinden ikisi de cevaplayınca döner.
create policy "daily_answers_select_own_only" on public.daily_answers
    for select using (user_id = auth.uid() and public.is_couple_member(couple_id));
create policy "daily_answers_insert_own" on public.daily_answers
    for insert with check (user_id = auth.uid() and public.is_couple_member(couple_id));

-- Couple status: Çift üyeleri okuyabilir, sadece kendininkini günceller
create policy "status_select_member" on public.couple_status
    for select using (public.is_couple_member(couple_id));
create policy "status_upsert_self" on public.couple_status
    for all using (user_id = auth.uid() and public.is_couple_member(couple_id))
    with check (user_id = auth.uid() and public.is_couple_member(couple_id));

-- ============================================================================
-- Atomik Eşleşme Kodu RPC Fonksiyonları
-- ============================================================================

create or replace function public.create_pairing_code()
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
declare
    v_uid uuid := auth.uid();
    v_code text;
    v_expires timestamptz := now() + interval '15 minutes';
    v_attempt int := 0;
begin
    if v_uid is null then
        raise exception 'Oturum gerekli';
    end if;

    if exists (select 1 from public.couples where user_a_id = v_uid or user_b_id = v_uid) then
        raise exception 'Zaten eşleşmiş bir hesabınız var';
    end if;

    -- Eski kullanılmamış kodları iptal et
    delete from public.pairing_codes where creator_id = v_uid and not is_used;

    loop
        v_attempt := v_attempt + 1;
        v_code := lpad((floor(random() * 1000000)::int)::text, 6, '0');
        exit when not exists (select 1 from public.pairing_codes where code = v_code) or v_attempt > 20;
    end loop;

    insert into public.pairing_codes(code, creator_id, expires_at, is_used)
    values (v_code, v_uid, v_expires, false);

    return jsonb_build_object('code', v_code, 'expires_at', v_expires);
end;
$$;

create or replace function public.redeem_pairing_code(p_code text)
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
declare
    v_uid uuid := auth.uid();
    v_record public.pairing_codes%rowtype;
    v_couple_id uuid;
begin
    if v_uid is null then
        raise exception 'Oturum gerekli';
    end if;

    if exists (select 1 from public.couples where user_a_id = v_uid or user_b_id = v_uid) then
        raise exception 'Zaten eşleşmiş durumdasınız';
    end if;

    select * into v_record
    from public.pairing_codes
    where code = p_code
    for update;

    if not found then
        raise exception 'Geçersiz eşleşme kodu';
    end if;
    if v_record.is_used then
        raise exception 'Bu kod daha önce kullanılmış';
    end if;
    if v_record.expires_at < now() then
        raise exception 'Bu kodun süresi dolmuş';
    end if;
    if v_record.creator_id = v_uid then
        raise exception 'Kendi kodunuzla eşleşemezsiniz';
    end if;

    update public.pairing_codes
    set is_used = true, used_by = v_uid
    where code = p_code;

    insert into public.couples(user_a_id, user_b_id)
    values (v_record.creator_id, v_uid)
    returning id into v_couple_id;

    return jsonb_build_object('couple_id', v_couple_id, 'partner_id', v_record.creator_id);
end;
$$;

-- ============================================================================
-- Günün Sorusu Sunucu Taraflı Kilit RPC
-- ============================================================================

create or replace function public.get_daily_question_state(p_date date default current_date)
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
declare
    v_uid uuid := auth.uid();
    v_couple public.couples%rowtype;
    v_question public.daily_questions%rowtype;
    v_my_answer text;
    v_partner_has_answered boolean := false;
    v_partner_answer text := null;
    v_partner_id uuid;
begin
    select * into v_couple
    from public.couples
    where user_a_id = v_uid or user_b_id = v_uid
    limit 1;

    if not found then
        raise exception 'Önce eşleşmelisiniz';
    end if;

    v_partner_id := case when v_couple.user_a_id = v_uid then v_couple.user_b_id else v_couple.user_a_id end;

    select * into v_question from public.daily_questions where question_date = p_date limit 1;
    if not found then
        return jsonb_build_object('has_question', false);
    end if;

    select answer_text into v_my_answer
    from public.daily_answers
    where couple_id = v_couple.id and question_id = v_question.id and user_id = v_uid;

    select exists (
        select 1 from public.daily_answers
        where couple_id = v_couple.id and question_id = v_question.id and user_id = v_partner_id
    ) into v_partner_has_answered;

    -- KİLİT: Sadece ikisi de cevapladıysa partner cevabını döndür!
    if v_my_answer is not null and v_partner_has_answered then
        select answer_text into v_partner_answer
        from public.daily_answers
        where couple_id = v_couple.id and question_id = v_question.id and user_id = v_partner_id;
    end if;

    return jsonb_build_object(
        'has_question', true,
        'question_id', v_question.id,
        'question_date', v_question.question_date,
        'text_tr', v_question.text_tr,
        'category', v_question.category,
        'my_answer', v_my_answer,
        'partner_has_answered', v_partner_has_answered,
        'is_unlocked', (v_my_answer is not null and v_partner_has_answered),
        'partner_answer', v_partner_answer
    );
end;
$$;

-- Örnek Türkçe Başlangıç Soruları (Seed)
insert into public.daily_questions (question_date, text_tr, category) values
    (current_date, 'İlk tanıştığımız gün beni en çok neyin şaşırttı?', 'Tanışma'),
    (current_date - 1, 'Şu an sihirli bir kapı olsa birlikte hangi şehre ışınlanırdık?', 'Eğlenceli'),
    (current_date - 2, 'Bende seni en çok güldüren minik alışkanlığım nedir?', 'Günlük')
on conflict (question_date) do nothing;
