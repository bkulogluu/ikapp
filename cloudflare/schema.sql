-- ikapp — Cloudflare D1 (SQLite) Üretim Şeması (Faz 1)
-- E-posta / şifre yok; yalnızca 2 cihazı 6 haneli kodla güvenli şekilde bağlar.

PRAGMA foreign_keys = ON;

CREATE TABLE IF NOT EXISTS couples (
    id TEXT PRIMARY KEY,
    pair_code TEXT NOT NULL UNIQUE CHECK (length(pair_code) = 6),
    expires_at INTEGER NOT NULL,
    paired_at INTEGER,
    anniversary_at INTEGER,
    unpaired_at INTEGER,
    last_activity_at INTEGER,
    created_at INTEGER NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_couples_cleanup ON couples(unpaired_at, last_activity_at);

CREATE TABLE IF NOT EXISTS members (
    device_token TEXT PRIMARY KEY,
    couple_id TEXT NOT NULL,
    role TEXT NOT NULL CHECK (role IN ('a', 'b')),
    display_name TEXT NOT NULL,
    city_name TEXT NOT NULL DEFAULT 'İstanbul',
    lat REAL NOT NULL DEFAULT 41.0082,
    lng REAL NOT NULL DEFAULT 28.9784,
    timezone TEXT NOT NULL DEFAULT 'Europe/Istanbul',
    mood TEXT NOT NULL DEFAULT 'HAPPY',
    battery INTEGER NOT NULL DEFAULT 100,
    avatar_base64 TEXT,
    updated_at INTEGER NOT NULL,
    revoked_at INTEGER,
    UNIQUE (couple_id, role),
    FOREIGN KEY (couple_id) REFERENCES couples(id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_members_couple ON members(couple_id);

CREATE TABLE IF NOT EXISTS countdowns (
    id TEXT PRIMARY KEY,
    couple_id TEXT NOT NULL,
    title TEXT NOT NULL,
    event_type TEXT NOT NULL CHECK (event_type IN ('MEETING', 'ANNIVERSARY', 'BIRTHDAY', 'CUSTOM')),
    target_at INTEGER NOT NULL,
    end_at INTEGER,
    is_primary INTEGER NOT NULL DEFAULT 0 CHECK (is_primary IN (0, 1)),
    note TEXT NOT NULL DEFAULT '',
    created_by TEXT NOT NULL,
    created_at INTEGER NOT NULL,
    FOREIGN KEY (couple_id) REFERENCES couples(id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_countdowns_couple_target ON countdowns(couple_id, target_at);

CREATE TABLE IF NOT EXISTS daily_answers (
    couple_id TEXT NOT NULL,
    date_key TEXT NOT NULL,
    device_token TEXT NOT NULL,
    answer_text TEXT NOT NULL,
    answered_at INTEGER NOT NULL,
    PRIMARY KEY (couple_id, date_key, device_token),
    FOREIGN KEY (couple_id) REFERENCES couples(id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_daily_answers_couple_date ON daily_answers(couple_id, date_key);

-- Basit brute-force / hız sınırı koruması (IP başına kod denemeleri)
CREATE TABLE IF NOT EXISTS join_attempts (
    ip TEXT PRIMARY KEY,
    count INTEGER NOT NULL DEFAULT 0,
    window_start INTEGER NOT NULL
);

-- ============================================================================
-- Faz 2 — Pasif Bağ ve Tutundurma (Canlı Çizim, Seni Özledim, Fotoğraf, Sesli Not)
-- ============================================================================

CREATE TABLE IF NOT EXISTS doodles (
    id TEXT PRIMARY KEY,
    couple_id TEXT NOT NULL,
    device_token TEXT NOT NULL,
    sender_name TEXT NOT NULL,
    image_base64 TEXT NOT NULL,
    note TEXT NOT NULL DEFAULT '',
    created_at INTEGER NOT NULL,
    FOREIGN KEY (couple_id) REFERENCES couples(id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_doodles_couple_created ON doodles(couple_id, created_at DESC);

CREATE TABLE IF NOT EXISTS nudges (
    id TEXT PRIMARY KEY,
    couple_id TEXT NOT NULL,
    device_token TEXT NOT NULL,
    sender_name TEXT NOT NULL,
    message TEXT NOT NULL,
    emoji TEXT NOT NULL DEFAULT '💓',
    created_at INTEGER NOT NULL,
    FOREIGN KEY (couple_id) REFERENCES couples(id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_nudges_couple_created ON nudges(couple_id, created_at DESC);

CREATE TABLE IF NOT EXISTS daily_photos (
    id TEXT PRIMARY KEY,
    couple_id TEXT NOT NULL,
    date_key TEXT NOT NULL,
    device_token TEXT NOT NULL,
    sender_name TEXT NOT NULL,
    image_base64 TEXT NOT NULL,
    caption TEXT NOT NULL DEFAULT '',
    created_at INTEGER NOT NULL,
    UNIQUE (couple_id, date_key, device_token),
    FOREIGN KEY (couple_id) REFERENCES couples(id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_daily_photos_couple_date ON daily_photos(couple_id, date_key DESC, created_at DESC);

CREATE TABLE IF NOT EXISTS voice_notes (
    id TEXT PRIMARY KEY,
    couple_id TEXT NOT NULL,
    device_token TEXT NOT NULL,
    sender_name TEXT NOT NULL,
    title TEXT NOT NULL DEFAULT 'Sesli Not',
    audio_base64 TEXT NOT NULL,
    duration_sec INTEGER NOT NULL DEFAULT 1,
    unlock_at INTEGER NOT NULL,
    created_at INTEGER NOT NULL,
    FOREIGN KEY (couple_id) REFERENCES couples(id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_voice_notes_couple_created ON voice_notes(couple_id, created_at DESC);

-- Favori fotoğraf ve sesli notlar (çift ortak favorileri — prune korumasında)
CREATE TABLE IF NOT EXISTS favorites (
    couple_id TEXT NOT NULL,
    item_type TEXT NOT NULL CHECK (item_type IN ('PHOTO', 'VOICE')),
    item_id TEXT NOT NULL,
    favorited_by TEXT NOT NULL,
    created_at INTEGER NOT NULL,
    PRIMARY KEY (couple_id, item_type, item_id),
    FOREIGN KEY (couple_id) REFERENCES couples(id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_favorites_couple ON favorites(couple_id, item_type);

-- Çiftin kendi eklediği özel sorular (ikisi de cevaplamadan kilitli!)
CREATE TABLE IF NOT EXISTS custom_questions (
    id TEXT PRIMARY KEY,
    couple_id TEXT NOT NULL,
    device_token TEXT NOT NULL,
    creator_name TEXT NOT NULL,
    question_text TEXT NOT NULL,
    category TEXT NOT NULL DEFAULT 'Özel',
    created_at INTEGER NOT NULL,
    FOREIGN KEY (couple_id) REFERENCES couples(id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_custom_questions_couple ON custom_questions(couple_id, created_at DESC);

CREATE TABLE IF NOT EXISTS custom_question_answers (
    question_id TEXT NOT NULL,
    couple_id TEXT NOT NULL,
    device_token TEXT NOT NULL,
    answer_text TEXT NOT NULL,
    answered_at INTEGER NOT NULL,
    PRIMARY KEY (question_id, device_token),
    FOREIGN KEY (question_id) REFERENCES custom_questions(id) ON DELETE CASCADE,
    FOREIGN KEY (couple_id) REFERENCES couples(id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_custom_answers_couple ON custom_question_answers(couple_id, question_id);

-- Eş zamanlı basılı tutma (Birlikte Dokun) anlık durum & imleç koordinat tablosu
CREATE TABLE IF NOT EXISTS touch_presence (
    couple_id TEXT NOT NULL,
    device_token TEXT NOT NULL,
    display_name TEXT NOT NULL,
    is_holding INTEGER NOT NULL DEFAULT 0 CHECK (is_holding IN (0, 1)),
    hold_started_at INTEGER NOT NULL DEFAULT 0,
    pos_x REAL NOT NULL DEFAULT 0.5,
    pos_y REAL NOT NULL DEFAULT 0.5,
    updated_at INTEGER NOT NULL,
    PRIMARY KEY (couple_id, device_token),
    FOREIGN KEY (couple_id) REFERENCES couples(id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_touch_presence_couple ON touch_presence(couple_id, updated_at DESC);

-- Favori çizimler (çift ortak favorileri — otomatik temizlemeden korunur)
CREATE TABLE IF NOT EXISTS favorite_doodles (
    couple_id TEXT NOT NULL,
    doodle_id TEXT NOT NULL,
    favorited_by TEXT NOT NULL,
    created_at INTEGER NOT NULL,
    PRIMARY KEY (couple_id, doodle_id),
    FOREIGN KEY (couple_id) REFERENCES couples(id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_favorite_doodles_couple ON favorite_doodles(couple_id, created_at DESC);

-- Ortak çift takvimi (sınav, iş, izin, tatil, buluşma ve tekrarlayan planlar)
CREATE TABLE IF NOT EXISTS calendar_events (
    id TEXT PRIMARY KEY,
    couple_id TEXT NOT NULL,
    device_token TEXT NOT NULL,
    created_by_name TEXT NOT NULL,
    title TEXT NOT NULL,
    description TEXT NOT NULL DEFAULT '',
    location TEXT NOT NULL DEFAULT '',
    start_date TEXT NOT NULL,
    end_date TEXT NOT NULL,
    start_time_min INTEGER,
    end_time_min INTEGER,
    is_all_day INTEGER NOT NULL DEFAULT 1 CHECK (is_all_day IN (0, 1)),
    category TEXT NOT NULL CHECK (category IN ('MEETING', 'DATE_PLAN', 'EXAM', 'WORK', 'HOLIDAY', 'SPECIAL', 'REMINDER')),
    owner_role TEXT NOT NULL CHECK (owner_role IN ('BOTH', 'a', 'b')),
    availability TEXT NOT NULL CHECK (availability IN ('FREE', 'BUSY', 'TENTATIVE')),
    recurrence TEXT NOT NULL DEFAULT 'NONE' CHECK (recurrence IN ('NONE', 'WEEKLY', 'MONTHLY', 'YEARLY')),
    is_completed INTEGER NOT NULL DEFAULT 0 CHECK (is_completed IN (0, 1)),
    created_at INTEGER NOT NULL,
    updated_at INTEGER NOT NULL,
    FOREIGN KEY (couple_id) REFERENCES couples(id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_calendar_events_couple_date ON calendar_events(couple_id, start_date, end_date);

-- Mevcut oturuma 6 haneli kod + eş onayı ile yeniden katılma istekleri
CREATE TABLE IF NOT EXISTS rejoin_requests (
    id TEXT PRIMARY KEY,
    couple_id TEXT NOT NULL,
    pair_code TEXT NOT NULL,
    requester_token TEXT NOT NULL,
    display_name TEXT NOT NULL,
    city_name TEXT NOT NULL DEFAULT 'İstanbul',
    lat REAL NOT NULL DEFAULT 41.0082,
    lng REAL NOT NULL DEFAULT 28.9784,
    timezone TEXT NOT NULL DEFAULT 'Europe/Istanbul',
    mood TEXT NOT NULL DEFAULT 'HAPPY',
    battery INTEGER NOT NULL DEFAULT 100,
    status TEXT NOT NULL CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED', 'CANCELLED')),
    assigned_device_token TEXT,
    created_at INTEGER NOT NULL,
    expires_at INTEGER NOT NULL,
    resolved_at INTEGER,
    FOREIGN KEY (couple_id) REFERENCES couples(id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_rejoin_requests_couple_status
    ON rejoin_requests(couple_id, status, created_at DESC);

-- Günlük yemek (öğün) ve su takibi (çift başına günlük en fazla 2 satır)
CREATE TABLE IF NOT EXISTS daily_care_logs (
    couple_id TEXT NOT NULL,
    date_key TEXT NOT NULL,
    device_token TEXT NOT NULL,
    breakfast_at INTEGER,
    lunch_at INTEGER,
    dinner_at INTEGER,
    snack_at INTEGER,
    snack_times_json TEXT NOT NULL DEFAULT '[]',
    water_times_json TEXT NOT NULL DEFAULT '[]',
    updated_at INTEGER NOT NULL,
    PRIMARY KEY (couple_id, date_key, device_token),
    FOREIGN KEY (couple_id) REFERENCES couples(id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_daily_care_couple_date
    ON daily_care_logs(couple_id, date_key DESC);
