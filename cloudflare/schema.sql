-- ikapp — Cloudflare D1 (SQLite) Üretim Şeması (Faz 1)
-- E-posta / şifre yok; yalnızca 2 cihazı 6 haneli kodla güvenli şekilde bağlar.

PRAGMA foreign_keys = ON;

CREATE TABLE IF NOT EXISTS couples (
    id TEXT PRIMARY KEY,
    pair_code TEXT NOT NULL UNIQUE CHECK (length(pair_code) = 6),
    expires_at INTEGER NOT NULL,
    paired_at INTEGER,
    anniversary_at INTEGER,
    created_at INTEGER NOT NULL
);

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
    updated_at INTEGER NOT NULL,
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

-- ============================================================================
-- Faz 3 — Oyunlaştırma ve Ortak Alanlar (Streak/Evcil, Bucket/Çark, Kapsül, Test)
-- ============================================================================

CREATE TABLE IF NOT EXISTS couple_companions (
    couple_id TEXT PRIMARY KEY,
    companion_type TEXT NOT NULL DEFAULT 'PLANT' CHECK (companion_type IN ('PLANT', 'CAT')),
    name TEXT NOT NULL DEFAULT 'Minik Filiz',
    streak_days INTEGER NOT NULL DEFAULT 1,
    best_streak INTEGER NOT NULL DEFAULT 1,
    care_points INTEGER NOT NULL DEFAULT 10,
    health INTEGER NOT NULL DEFAULT 100,
    last_streak_date TEXT,
    last_care_a_date TEXT,
    last_care_b_date TEXT,
    last_interaction_at INTEGER NOT NULL,
    updated_at INTEGER NOT NULL,
    FOREIGN KEY (couple_id) REFERENCES couples(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS bucket_items (
    id TEXT PRIMARY KEY,
    couple_id TEXT NOT NULL,
    title TEXT NOT NULL,
    category TEXT NOT NULL DEFAULT 'MEETING' CHECK (category IN ('MEETING', 'WATCH', 'FOOD', 'DREAM')),
    is_completed INTEGER NOT NULL DEFAULT 0 CHECK (is_completed IN (0, 1)),
    created_by TEXT NOT NULL,
    created_by_name TEXT NOT NULL,
    completed_by_name TEXT,
    created_at INTEGER NOT NULL,
    completed_at INTEGER,
    FOREIGN KEY (couple_id) REFERENCES couples(id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_bucket_items_couple ON bucket_items(couple_id, is_completed, created_at DESC);

CREATE TABLE IF NOT EXISTS time_capsules (
    id TEXT PRIMARY KEY,
    couple_id TEXT NOT NULL,
    device_token TEXT NOT NULL,
    sender_name TEXT NOT NULL,
    title TEXT NOT NULL,
    body TEXT NOT NULL,
    mood_emoji TEXT NOT NULL DEFAULT '💌',
    unlock_at INTEGER NOT NULL,
    created_at INTEGER NOT NULL,
    FOREIGN KEY (couple_id) REFERENCES couples(id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_time_capsules_couple ON time_capsules(couple_id, unlock_at ASC);

CREATE TABLE IF NOT EXISTS quiz_submissions (
    couple_id TEXT NOT NULL,
    pack_id TEXT NOT NULL,
    device_token TEXT NOT NULL,
    answers_json TEXT NOT NULL,
    submitted_at INTEGER NOT NULL,
    PRIMARY KEY (couple_id, pack_id, device_token),
    FOREIGN KEY (couple_id) REFERENCES couples(id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_quiz_submissions_couple ON quiz_submissions(couple_id, pack_id);
