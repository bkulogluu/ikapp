// ikapp — Cloudflare Workers + D1 Üretim API'si (Faz 1)
// Kimlik doğrulama: E-posta/şifre yok, kriptografik Bearer device_token + 6 haneli oda kodu.
// Güvenlik:
//  - UNIQUE(couple_id, role) ile oda veritabanı seviyesinde en fazla 2 kişi alır.
//  - Günün sorusu cevabı (partnerAnswer) yalnızca her iki taraf da cevaplayınca döndürülür.
//  - IP başına kod deneme hız sınırı (brute-force koruması).

const PAIR_CODE_TTL_MS = 15 * 60 * 1000;
const RATE_LIMIT_WINDOW_MS = 10 * 60 * 1000;
const RATE_LIMIT_MAX_ATTEMPTS = 20;
const MAX_MEDIA_BASE64_LEN = 350_000;
const NUDGE_COOLDOWN_MS = 3_000;
const ALLOWED_EVENT_TYPES = new Set(["MEETING", "ANNIVERSARY", "BIRTHDAY", "CUSTOM"]);
const ALLOWED_MOODS = new Set(["HAPPY", "MISSING_YOU", "IN_LOVE", "TIRED", "EXCITED", "CALM"]);
const ALLOWED_COMPANION_TYPES = new Set(["PLANT", "CAT"]);
const ALLOWED_BUCKET_CATEGORIES = new Set(["MEETING", "WATCH", "FOOD", "DREAM"]);
const DAY_MS = 86_400_000;
const COMPANION_GRACE_MS = 36 * 3_600_000;

function json(data, status = 200) {
  return new Response(JSON.stringify(data), {
    status,
    headers: {
      "Content-Type": "application/json; charset=utf-8",
      "Access-Control-Allow-Origin": "*",
      "Access-Control-Allow-Headers": "Content-Type, Authorization",
      "Access-Control-Allow-Methods": "GET, POST, PUT, DELETE, OPTIONS"
    }
  });
}

function makeCode() {
  const arr = new Uint32Array(1);
  crypto.getRandomValues(arr);
  return String(arr[0] % 1_000_000).padStart(6, "0");
}

function makeToken() {
  return crypto.randomUUID().replace(/-/g, "") + crypto.randomUUID().replace(/-/g, "");
}

function getBearer(request) {
  const header = request.headers.get("Authorization") || "";
  return header.startsWith("Bearer ") ? header.slice(7).trim() : null;
}

function cleanDateKey(raw) {
  if (typeof raw === "string" && /^\d{4}-\d{2}-\d{2}$/.test(raw)) return raw;
  return new Date().toISOString().slice(0, 10);
}

function sanitizeNumber(value, fallback, min, max) {
  const num = Number(value);
  if (!Number.isFinite(num)) return fallback;
  return Math.max(min, Math.min(max, num));
}

function sanitizeMood(raw) {
  const val = String(raw || "HAPPY").toUpperCase();
  return ALLOWED_MOODS.has(val) ? val : "HAPPY";
}

function mapMember(row) {
  if (!row) return null;
  return {
    id: row.role,
    displayName: row.display_name,
    cityName: row.city_name,
    lat: row.lat,
    lng: row.lng,
    timezone: row.timezone,
    mood: row.mood,
    battery: row.battery,
    updatedAt: row.updated_at
  };
}

function mapCountdown(row) {
  return {
    id: row.id,
    title: row.title,
    type: row.event_type,
    targetAt: row.target_at,
    isPrimary: row.is_primary === 1,
    note: row.note || ""
  };
}

async function generateUniquePairCode(env) {
  for (let i = 0; i < 15; i++) {
    const code = makeCode();
    const existing = await env.DB.prepare("SELECT id FROM couples WHERE pair_code = ?")
      .bind(code)
      .first();
    if (!existing) return code;
  }
  throw new Error("Benzersiz kod üretilemedi");
}

async function getMember(env, request) {
  const token = getBearer(request);
  if (!token) return null;
  return await env.DB.prepare("SELECT * FROM members WHERE device_token = ?")
    .bind(token)
    .first();
}

async function checkRateLimit(env, request, now) {
  const ip = request.headers.get("CF-Connecting-IP") || "unknown";
  const row = await env.DB.prepare("SELECT count, window_start FROM join_attempts WHERE ip = ?")
    .bind(ip)
    .first();

  if (!row || now - row.window_start > RATE_LIMIT_WINDOW_MS) {
    await env.DB.prepare(
      "INSERT INTO join_attempts (ip, count, window_start) VALUES (?, 1, ?) ON CONFLICT(ip) DO UPDATE SET count = 1, window_start = excluded.window_start"
    ).bind(ip, now).run();
    return true;
  }

  if (row.count >= RATE_LIMIT_MAX_ATTEMPTS) return false;

  await env.DB.prepare("UPDATE join_attempts SET count = count + 1 WHERE ip = ?")
    .bind(ip)
    .run();
  return true;
}

async function buildDailyQuestionState(env, coupleId, myToken, dateKey) {
  const rows = await env.DB.prepare(
    "SELECT device_token, answer_text FROM daily_answers WHERE couple_id = ? AND date_key = ?"
  ).bind(coupleId, dateKey).all();

  const list = rows.results || [];
  const myRow = list.find((r) => r.device_token === myToken);
  const partnerRow = list.find((r) => r.device_token !== myToken);
  const isUnlocked = Boolean(myRow && partnerRow);

  return {
    dateKey,
    myAnswer: myRow ? myRow.answer_text : null,
    partnerHasAnswered: Boolean(partnerRow),
    isUnlocked,
    // KİLİT KURALI: Her iki taraf da cevaplamadan eş cevabı ASLA JSON'a girmez.
    partnerAnswer: isUnlocked ? partnerRow.answer_text : null
  };
}

async function buildQuestionHistory(env, coupleId, myToken, excludeDateKey) {
  const rows = await env.DB.prepare(
    "SELECT date_key, device_token, answer_text FROM daily_answers WHERE couple_id = ? AND date_key <> ? ORDER BY date_key DESC LIMIT 60"
  ).bind(coupleId, excludeDateKey).all();

  const byDate = new Map();
  for (const row of rows.results || []) {
    if (!byDate.has(row.date_key)) byDate.set(row.date_key, {});
    const bucket = byDate.get(row.date_key);
    if (row.device_token === myToken) {
      bucket.myAnswer = row.answer_text;
    } else {
      bucket.partnerAnswer = row.answer_text;
    }
  }

  const history = [];
  for (const [dateKey, bucket] of byDate.entries()) {
    // Geçmişte bile yalnızca iki tarafın da cevapladığı günler döndürülür.
    if (bucket.myAnswer && bucket.partnerAnswer) {
      history.push({
        dateKey,
        myAnswer: bucket.myAnswer,
        partnerAnswer: bucket.partnerAnswer
      });
    }
  }
  return history;
}

function mapVoiceNoteMeta(row, myToken, now, favVoiceSet = new Set()) {
  const isMine = row.device_token === myToken;
  return {
    id: row.id,
    senderName: row.sender_name,
    isMine,
    title: row.title || "Sesli Not",
    durationSec: row.duration_sec,
    unlockAt: row.unlock_at,
    createdAt: row.created_at,
    isUnlocked: isMine || now >= row.unlock_at,
    isFavorite: favVoiceSet.has(row.id)
  };
}

async function buildCustomQuestions(env, coupleId, myToken) {
  const qRows = await env.DB.prepare(
    "SELECT id, device_token, creator_name, question_text, category, created_at FROM custom_questions WHERE couple_id = ? ORDER BY created_at DESC LIMIT 25"
  ).bind(coupleId).all();

  const aRows = await env.DB.prepare(
    "SELECT question_id, device_token, answer_text FROM custom_question_answers WHERE couple_id = ?"
  ).bind(coupleId).all();

  const byQuestion = new Map();
  for (const a of aRows.results || []) {
    if (!byQuestion.has(a.question_id)) byQuestion.set(a.question_id, {});
    const bucket = byQuestion.get(a.question_id);
    if (a.device_token === myToken) bucket.myAnswer = a.answer_text;
    else bucket.partnerAnswer = a.answer_text;
  }

  return (qRows.results || []).map((q) => {
    const bucket = byQuestion.get(q.id) || {};
    const myAnswer = bucket.myAnswer || null;
    const partnerHasAnswered = Boolean(bucket.partnerAnswer);
    const isUnlocked = Boolean(myAnswer && partnerHasAnswered);
    return {
      id: q.id,
      creatorName: q.creator_name,
      isCreatedByMe: q.device_token === myToken,
      questionText: q.question_text,
      category: q.category || "Özel",
      createdAt: q.created_at,
      myAnswer,
      partnerHasAnswered,
      isUnlocked,
      partnerAnswer: isUnlocked ? bucket.partnerAnswer : null
    };
  });
}

async function buildCoupleState(env, me, dateKey) {
  const now = Date.now();
  const startOfTodayUtc = Date.UTC(
    new Date(now).getUTCFullYear(),
    new Date(now).getUTCMonth(),
    new Date(now).getUTCDate()
  );

  const couple = await env.DB.prepare("SELECT * FROM couples WHERE id = ?")
    .bind(me.couple_id)
    .first();

  const partner = await env.DB.prepare(
    "SELECT role, display_name, city_name, lat, lng, timezone, mood, battery, updated_at FROM members WHERE couple_id = ? AND device_token <> ? LIMIT 1"
  ).bind(me.couple_id, me.device_token).first();

  const countdownsRes = await env.DB.prepare(
    "SELECT id, title, event_type, target_at, is_primary, note FROM countdowns WHERE couple_id = ? ORDER BY target_at ASC"
  ).bind(me.couple_id).all();

  const todayQuestion = await buildDailyQuestionState(env, me.couple_id, me.device_token, dateKey);
  const questionHistory = await buildQuestionHistory(env, me.couple_id, me.device_token, dateKey);

  // Faz 2 — Hafif metadata (base64 blob'ları /state içinde dönmez!)
  const doodleRow = await env.DB.prepare(
    "SELECT id, device_token, sender_name, note, created_at FROM doodles WHERE couple_id = ? ORDER BY created_at DESC LIMIT 1"
  ).bind(me.couple_id).first();

  const nudgeRow = await env.DB.prepare(
    "SELECT id, device_token, sender_name, message, emoji, created_at FROM nudges WHERE couple_id = ? ORDER BY created_at DESC LIMIT 1"
  ).bind(me.couple_id).first();

  const nudgeCountRow = await env.DB.prepare(
    "SELECT COUNT(*) AS cnt FROM nudges WHERE couple_id = ? AND created_at >= ?"
  ).bind(me.couple_id, startOfTodayUtc).first();

  const photoMetaRow = await env.DB.prepare(
    "SELECT COALESCE(MAX(created_at), 0) AS latest_at FROM daily_photos WHERE couple_id = ?"
  ).bind(me.couple_id).first();

  const todayPhotoRows = await env.DB.prepare(
    "SELECT device_token FROM daily_photos WHERE couple_id = ? AND date_key = ?"
  ).bind(me.couple_id, dateKey).all();
  const todayPhotoTokens = (todayPhotoRows.results || []).map((r) => r.device_token);

  const voiceNoteRows = await env.DB.prepare(
    "SELECT id, device_token, sender_name, title, duration_sec, unlock_at, created_at FROM voice_notes WHERE couple_id = ? ORDER BY created_at DESC LIMIT 20"
  ).bind(me.couple_id).all();

  const favRows = await env.DB.prepare(
    "SELECT item_type, item_id FROM favorites WHERE couple_id = ?"
  ).bind(me.couple_id).all();
  const favPhotoIds = [];
  const favVoiceSet = new Set();
  for (const r of favRows.results || []) {
    if (r.item_type === "PHOTO") favPhotoIds.push(r.item_id);
    else if (r.item_type === "VOICE") favVoiceSet.add(r.item_id);
  }

  const customQuestions = await buildCustomQuestions(env, me.couple_id, me.device_token);
  const companion = await ensureAndMapCompanion(env, me.couple_id, me.role, dateKey, now);
  const bucketItems = await buildBucketItems(env, me.couple_id);
  const timeCapsules = await buildTimeCapsules(env, me.couple_id, me.device_token, now);
  const quizResults = await buildQuizResults(env, me.couple_id, me.device_token);

  return {
    couple: {
      id: couple.id,
      pairCode: couple.pair_code,
      expiresAt: couple.expires_at,
      pairedAt: couple.paired_at,
      anniversaryAt: couple.anniversary_at,
      isPaired: Boolean(partner)
    },
    me: mapMember(me),
    partner: mapMember(partner),
    countdowns: (countdownsRes.results || []).map(mapCountdown),
    todayQuestion,
    questionHistory,
    latestDoodleMeta: doodleRow
      ? {
          id: doodleRow.id,
          senderName: doodleRow.sender_name,
          isMine: doodleRow.device_token === me.device_token,
          note: doodleRow.note || "",
          createdAt: doodleRow.created_at
        }
      : null,
    latestNudge: nudgeRow
      ? {
          id: nudgeRow.id,
          senderName: nudgeRow.sender_name,
          isMine: nudgeRow.device_token === me.device_token,
          message: nudgeRow.message,
          emoji: nudgeRow.emoji || "💓",
          createdAt: nudgeRow.created_at
        }
      : null,
    todayNudgeCount: nudgeCountRow?.cnt || 0,
    photosLatestAt: photoMetaRow?.latest_at || 0,
    todayPhotoSenders: {
      myPhotoPosted: todayPhotoTokens.includes(me.device_token),
      partnerPhotoPosted: todayPhotoTokens.some((t) => t !== me.device_token)
    },
    favoritePhotoIds: favPhotoIds,
    voiceNotes: (voiceNoteRows.results || []).map((r) => mapVoiceNoteMeta(r, me.device_token, now, favVoiceSet)),
    customQuestions,
    companion,
    bucketItems,
    timeCapsules,
    quizResults
  };
}

function computeDecayedHealth(health, lastInteractionAt, now) {
  const safe = Math.max(15, Math.min(100, Number(health) || 100));
  if (!lastInteractionAt || lastInteractionAt <= 0) return safe;
  const elapsed = now - lastInteractionAt;
  if (elapsed <= COMPANION_GRACE_MS) return safe;
  const overdueDays = Math.floor((elapsed - COMPANION_GRACE_MS) / DAY_MS) + 1;
  return Math.max(15, Math.min(100, safe - overdueDays * 15));
}

function stageForCarePoints(points) {
  const p = Number(points) || 0;
  if (p < 50) return 1;
  if (p < 140) return 2;
  if (p < 280) return 3;
  return 4;
}

function isConsecutiveDateKey(prevKey, currKey) {
  if (!prevKey || !currKey || prevKey === currKey) return false;
  const prevMs = Date.parse(`${prevKey}T00:00:00Z`);
  const currMs = Date.parse(`${currKey}T00:00:00Z`);
  if (!Number.isFinite(prevMs) || !Number.isFinite(currMs)) return false;
  return currMs - prevMs === DAY_MS;
}

function mapCompanionRow(row, myRole, dateKey, now) {
  const decayedHealth = computeDecayedHealth(row.health, row.last_interaction_at, now);
  const caredA = row.last_care_a_date === dateKey;
  const caredB = row.last_care_b_date === dateKey;
  const caredByMeToday = myRole === "a" ? caredA : caredB;
  const caredByPartnerToday = myRole === "a" ? caredB : caredA;
  return {
    companionType: ALLOWED_COMPANION_TYPES.has(row.companion_type) ? row.companion_type : "PLANT",
    name: row.name || "Minik Filiz",
    streakDays: row.streak_days || 1,
    bestStreak: row.best_streak || 1,
    carePoints: row.care_points || 0,
    stage: stageForCarePoints(row.care_points || 0),
    health: decayedHealth,
    caredByMeToday,
    caredByPartnerToday,
    lastInteractionAt: row.last_interaction_at || now
  };
}

async function ensureAndMapCompanion(env, coupleId, myRole, dateKey, now) {
  let row = await env.DB.prepare("SELECT * FROM couple_companions WHERE couple_id = ?")
    .bind(coupleId)
    .first();
  if (!row) {
    await env.DB.prepare(
      "INSERT OR IGNORE INTO couple_companions (couple_id, companion_type, name, streak_days, best_streak, care_points, health, last_streak_date, last_care_a_date, last_care_b_date, last_interaction_at, updated_at) VALUES (?, 'PLANT', 'Minik Filiz', 1, 1, 10, 100, NULL, NULL, NULL, ?, ?)"
    ).bind(coupleId, now, now).run();
    row = await env.DB.prepare("SELECT * FROM couple_companions WHERE couple_id = ?")
      .bind(coupleId)
      .first();
  }
  return mapCompanionRow(row, myRole, dateKey, now);
}

function mapBucketRow(row) {
  return {
    id: row.id,
    title: row.title,
    category: ALLOWED_BUCKET_CATEGORIES.has(row.category) ? row.category : "MEETING",
    isCompleted: row.is_completed === 1,
    createdByName: row.created_by_name || "",
    completedByName: row.completed_by_name || null,
    createdAt: row.created_at,
    completedAt: row.completed_at || null
  };
}

async function buildBucketItems(env, coupleId) {
  const res = await env.DB.prepare(
    "SELECT id, title, category, is_completed, created_by_name, completed_by_name, created_at, completed_at FROM bucket_items WHERE couple_id = ? ORDER BY is_completed ASC, created_at DESC LIMIT 80"
  ).bind(coupleId).all();
  return (res.results || []).map(mapBucketRow);
}

async function buildTimeCapsules(env, coupleId, myToken, now) {
  // Güvenlik: Kapsül içeriği (body) /state içinde ASLA döndürülmez!
  const res = await env.DB.prepare(
    "SELECT id, device_token, sender_name, title, mood_emoji, unlock_at, created_at FROM time_capsules WHERE couple_id = ? ORDER BY unlock_at ASC LIMIT 30"
  ).bind(coupleId).all();
  return (res.results || []).map((r) => ({
    id: r.id,
    senderName: r.sender_name,
    isMine: r.device_token === myToken,
    title: r.title,
    moodEmoji: r.mood_emoji || "💌",
    unlockAt: r.unlock_at,
    createdAt: r.created_at,
    isUnlocked: now >= r.unlock_at
  }));
}

function parseAnswersJson(raw) {
  try {
    const parsed = JSON.parse(raw);
    if (!Array.isArray(parsed)) return null;
    return parsed.map((n) => Math.max(0, Math.min(3, Number(n) || 0)));
  } catch {
    return null;
  }
}

async function buildQuizResults(env, coupleId, myToken) {
  const res = await env.DB.prepare(
    "SELECT pack_id, device_token, answers_json, submitted_at FROM quiz_submissions WHERE couple_id = ?"
  ).bind(coupleId).all();
  const byPack = new Map();
  for (const r of res.results || []) {
    if (!byPack.has(r.pack_id)) byPack.set(r.pack_id, {});
    const bucket = byPack.get(r.pack_id);
    const arr = parseAnswersJson(r.answers_json);
    if (!arr) continue;
    if (r.device_token === myToken) {
      bucket.myAnswers = arr;
      bucket.mySubmittedAt = r.submitted_at;
    } else {
      bucket.partnerAnswers = arr;
      bucket.partnerSubmittedAt = r.submitted_at;
    }
  }
  const out = [];
  for (const [packId, b] of byPack.entries()) {
    const myAnswers = b.myAnswers || null;
    const partnerHasSubmitted = Boolean(b.partnerAnswers);
    const isUnlocked = Boolean(myAnswers && partnerHasSubmitted);
    out.push({
      packId,
      myAnswers,
      partnerHasSubmitted,
      isUnlocked,
      partnerAnswers: isUnlocked ? b.partnerAnswers : null
    });
  }
  return out;
}

export default {
  async fetch(request, env) {
    if (request.method === "OPTIONS") return json({ ok: true });

    const url = new URL(request.url);
    const path = url.pathname.replace(/\/+$/, "") || "/";
    const now = Date.now();

    try {
      // 0) Sağlık kontrolü (uygulama içi bağlantı testi için)
      if (path === "/health" && request.method === "GET") {
        await env.DB.prepare("SELECT 1 AS ok").first();
        return json({ ok: true, service: "ikapp-api", time: now });
      }

      // 1) Oda & 6 haneli kod oluştur (1. kişi)
      if (path === "/pair/create" && request.method === "POST") {
        const body = await request.json();
        const name = String(body.displayName || "").trim().slice(0, 40);
        if (name.length < 2) return json({ error: "Adın en az 2 harf olmalı." }, 400);

        const coupleId = crypto.randomUUID();
        const token = makeToken();
        const pairCode = await generateUniquePairCode(env);
        const expiresAt = now + PAIR_CODE_TTL_MS;

        await env.DB.batch([
          env.DB.prepare(
            "INSERT INTO couples (id, pair_code, expires_at, created_at) VALUES (?, ?, ?, ?)"
          ).bind(coupleId, pairCode, expiresAt, now),
          env.DB.prepare(
            "INSERT INTO members (device_token, couple_id, role, display_name, city_name, lat, lng, timezone, mood, battery, updated_at) VALUES (?, ?, 'a', ?, ?, ?, ?, ?, ?, ?, ?)"
          ).bind(
            token,
            coupleId,
            name,
            String(body.cityName || "İstanbul").slice(0, 50),
            sanitizeNumber(body.lat, 41.0082, -90, 90),
            sanitizeNumber(body.lng, 28.9784, -180, 180),
            String(body.timezone || "Europe/Istanbul").slice(0, 50),
            sanitizeMood(body.mood),
            Math.round(sanitizeNumber(body.battery, 100, 0, 100)),
            now
          )
        ]);

        return json({ deviceToken: token, coupleId, pairCode, expiresAt });
      }

      // 2) 6 haneli kodla katıl (2. kişi — UNIQUE(couple_id, role) korumalı!)
      if (path === "/pair/join" && request.method === "POST") {
        const allowed = await checkRateLimit(env, request, now);
        if (!allowed) {
          return json({ error: "Çok fazla deneme yaptın. Birkaç dakika sonra tekrar dene." }, 429);
        }

        const body = await request.json();
        const name = String(body.displayName || "").trim().slice(0, 40);
        const code = String(body.pairCode || "").trim();
        if (name.length < 2) return json({ error: "Adın en az 2 harf olmalı." }, 400);
        if (!/^[0-9]{6}$/.test(code)) return json({ error: "Geçerli bir 6 haneli kod gir." }, 400);

        const couple = await env.DB.prepare("SELECT * FROM couples WHERE pair_code = ?")
          .bind(code)
          .first();
        if (!couple) return json({ error: "Bu kod bulunamadı." }, 404);
        if (couple.paired_at) return json({ error: "Bu kod zaten kullanılmış." }, 409);
        if (couple.expires_at < now) return json({ error: "Bu kodun süresi dolmuş." }, 410);

        const existingMembers = await env.DB.prepare(
          "SELECT role FROM members WHERE couple_id = ?"
        ).bind(couple.id).all();
        const roles = new Set((existingMembers.results || []).map((r) => r.role));
        if (roles.size >= 2) return json({ error: "Bu oda zaten 2 kişiyle dolu." }, 409);

        const assignedRole = roles.has("a") ? "b" : "a";
        const token = makeToken();

        try {
          await env.DB.batch([
            env.DB.prepare(
              "INSERT INTO members (device_token, couple_id, role, display_name, city_name, lat, lng, timezone, mood, battery, updated_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)"
            ).bind(
              token,
              couple.id,
              assignedRole,
              name,
              String(body.cityName || "İstanbul").slice(0, 50),
              sanitizeNumber(body.lat, 41.0082, -90, 90),
              sanitizeNumber(body.lng, 28.9784, -180, 180),
              String(body.timezone || "Europe/Istanbul").slice(0, 50),
              sanitizeMood(body.mood),
              Math.round(sanitizeNumber(body.battery, 100, 0, 100)),
              now
            ),
            env.DB.prepare("UPDATE couples SET paired_at = ?, anniversary_at = COALESCE(anniversary_at, ?) WHERE id = ?")
              .bind(now, now, couple.id)
          ]);
        } catch (_conflictErr) {
          return json({ error: "Bu kod az önce başka biri tarafından kullanıldı." }, 409);
        }

        const dateKey = cleanDateKey(body.dateKey);
        const me = await env.DB.prepare("SELECT * FROM members WHERE device_token = ?").bind(token).first();
        const state = await buildCoupleState(env, me, dateKey);
        return json({ deviceToken: token, ...state });
      }

      // ---- Yetkili (Bearer device_token) uç noktalar ----
      const me = await getMember(env, request);
      if (!me) return json({ error: "Oturum geçersiz. Kodla yeniden bağlan." }, 401);

      // 3) Ortak durum (eş + sayaçlar + günün sorusu + geçmiş)
      if (path === "/state" && request.method === "GET") {
        const dateKey = cleanDateKey(url.searchParams.get("date"));
        return json(await buildCoupleState(env, me, dateKey));
      }

      // 4) Eşleşme kodunu yenile (henüz eşleşilmediyse)
      if (path === "/pair/refresh" && request.method === "POST") {
        const couple = await env.DB.prepare("SELECT * FROM couples WHERE id = ?").bind(me.couple_id).first();
        if (couple.paired_at) return json({ error: "Zaten eşleşmiş durumdasınız." }, 409);
        const pairCode = await generateUniquePairCode(env);
        const expiresAt = now + PAIR_CODE_TTL_MS;
        await env.DB.prepare("UPDATE couples SET pair_code = ?, expires_at = ? WHERE id = ?")
          .bind(pairCode, expiresAt, me.couple_id)
          .run();
        return json({ pairCode, expiresAt });
      }

      // 5) Eşleşmeyi ayır / odayı kapat
      if (path === "/pair/unpair" && request.method === "POST") {
        await env.DB.prepare("DELETE FROM couples WHERE id = ?").bind(me.couple_id).run();
        return json({ ok: true });
      }

      // 6) Profil / şehir / ruh hali güncelle
      if (path === "/profile" && request.method === "POST") {
        const body = await request.json();
        const name = String(body.displayName || me.display_name).trim().slice(0, 40) || me.display_name;
        await env.DB.prepare(
          "UPDATE members SET display_name = ?, city_name = ?, lat = ?, lng = ?, timezone = ?, mood = ?, battery = ?, updated_at = ? WHERE device_token = ?"
        ).bind(
          name,
          String(body.cityName || me.city_name).slice(0, 50),
          sanitizeNumber(body.lat, me.lat, -90, 90),
          sanitizeNumber(body.lng, me.lng, -180, 180),
          String(body.timezone || me.timezone).slice(0, 50),
          sanitizeMood(body.mood || me.mood),
          Math.round(sanitizeNumber(body.battery, me.battery, 0, 100)),
          now,
          me.device_token
        ).run();
        return json({ ok: true });
      }

      // 7) Sayaç ekle
      if (path === "/countdowns" && request.method === "POST") {
        const body = await request.json();
        const title = String(body.title || "").trim().slice(0, 80);
        if (!title) return json({ error: "Başlık boş olamaz." }, 400);

        const rawType = String(body.type || "CUSTOM").toUpperCase();
        const type = ALLOWED_EVENT_TYPES.has(rawType) ? rawType : "CUSTOM";
        const targetAt = Number(body.targetAt);
        if (!Number.isFinite(targetAt)) return json({ error: "Geçersiz tarih." }, 400);

        const existingCount = await env.DB.prepare(
          "SELECT COUNT(*) AS cnt FROM countdowns WHERE couple_id = ?"
        ).bind(me.couple_id).first();
        const isPrimary = body.isPrimary === true || (existingCount?.cnt || 0) === 0 ? 1 : 0;

        const id = crypto.randomUUID();
        const statements = [];
        if (isPrimary === 1) {
          statements.push(
            env.DB.prepare("UPDATE countdowns SET is_primary = 0 WHERE couple_id = ?").bind(me.couple_id)
          );
        }
        statements.push(
          env.DB.prepare(
            "INSERT INTO countdowns (id, couple_id, title, event_type, target_at, is_primary, note, created_by, created_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)"
          ).bind(
            id,
            me.couple_id,
            title,
            type,
            Math.round(targetAt),
            isPrimary,
            String(body.note || "").trim().slice(0, 200),
            me.device_token,
            now
          )
        );
        await env.DB.batch(statements);
        return json({ id });
      }

      // 8) Ana sayacı değiştir
      const primaryMatch = path.match(/^\/countdowns\/([^/]+)\/primary$/);
      if (primaryMatch && request.method === "POST") {
        const eventId = primaryMatch[1];
        const exists = await env.DB.prepare(
          "SELECT id FROM countdowns WHERE id = ? AND couple_id = ?"
        ).bind(eventId, me.couple_id).first();
        if (!exists) return json({ error: "Sayaç bulunamadı." }, 404);

        await env.DB.batch([
          env.DB.prepare("UPDATE countdowns SET is_primary = 0 WHERE couple_id = ?").bind(me.couple_id),
          env.DB.prepare("UPDATE countdowns SET is_primary = 1 WHERE id = ? AND couple_id = ?").bind(eventId, me.couple_id)
        ]);
        return json({ ok: true });
      }

      // 9) Sayaç sil
      const deleteMatch = path.match(/^\/countdowns\/([^/]+)$/);
      if (deleteMatch && request.method === "DELETE") {
        const eventId = deleteMatch[1];
        await env.DB.prepare("DELETE FROM countdowns WHERE id = ? AND couple_id = ?")
          .bind(eventId, me.couple_id)
          .run();

        // Ana sayaç silindiyse bir sonrakini ana yap
        const primaryCheck = await env.DB.prepare(
          "SELECT id FROM countdowns WHERE couple_id = ? AND is_primary = 1 LIMIT 1"
        ).bind(me.couple_id).first();
        if (!primaryCheck) {
          const nextRow = await env.DB.prepare(
            "SELECT id FROM countdowns WHERE couple_id = ? ORDER BY target_at ASC LIMIT 1"
          ).bind(me.couple_id).first();
          if (nextRow) {
            await env.DB.prepare("UPDATE countdowns SET is_primary = 1 WHERE id = ?")
              .bind(nextRow.id)
              .run();
          }
        }
        return json({ ok: true });
      }

      // 10) Günün Sorusu durumu
      if (path === "/question" && request.method === "GET") {
        const dateKey = cleanDateKey(url.searchParams.get("date"));
        return json(await buildDailyQuestionState(env, me.couple_id, me.device_token, dateKey));
      }

      // 11) Günün Sorusu cevabını gönder
      if (path === "/question/answer" && request.method === "POST") {
        const body = await request.json();
        const dateKey = cleanDateKey(body.dateKey);
        const text = String(body.answerText || "").trim().slice(0, 1000);
        if (text.length < 2) return json({ error: "Cevabını biraz daha açabilir misin?" }, 400);

        await env.DB.prepare(
          "INSERT INTO daily_answers (couple_id, date_key, device_token, answer_text, answered_at) VALUES (?, ?, ?, ?, ?) ON CONFLICT(couple_id, date_key, device_token) DO UPDATE SET answer_text = excluded.answer_text, answered_at = excluded.answered_at"
        ).bind(me.couple_id, dateKey, me.device_token, text, now).run();

        return json(await buildDailyQuestionState(env, me.couple_id, me.device_token, dateKey));
      }

      // ====================================================================
      // Faz 2 Endpoints — Doodle, Seni Özledim (Nudge), Günlük Fotoğraf, Sesli Not
      // ====================================================================

      // 12) Son çizimi (Doodle) getir
      if (path === "/doodle" && request.method === "GET") {
        const row = await env.DB.prepare(
          "SELECT id, device_token, sender_name, image_base64, note, created_at FROM doodles WHERE couple_id = ? ORDER BY created_at DESC LIMIT 1"
        ).bind(me.couple_id).first();
        if (!row) return json({ doodle: null });
        return json({
          doodle: {
            id: row.id,
            senderName: row.sender_name,
            isMine: row.device_token === me.device_token,
            imageBase64: row.image_base64,
            note: row.note || "",
            createdAt: row.created_at
          }
        });
      }

      // 13) Yeni çizim & not gönder (çift başına son 5 çizim tutulur)
      if (path === "/doodle" && request.method === "POST") {
        const body = await request.json();
        const imageBase64 = String(body.imageBase64 || "").trim();
        if (!imageBase64 || imageBase64.length > MAX_MEDIA_BASE64_LEN) {
          return json({ error: "Çizim verisi geçersiz veya çok büyük." }, 400);
        }
        const note = String(body.note || "").trim().slice(0, 100);
        const id = crypto.randomUUID();

        await env.DB.batch([
          env.DB.prepare(
            "INSERT INTO doodles (id, couple_id, device_token, sender_name, image_base64, note, created_at) VALUES (?, ?, ?, ?, ?, ?, ?)"
          ).bind(id, me.couple_id, me.device_token, me.display_name, imageBase64, note, now),
          env.DB.prepare(
            "DELETE FROM doodles WHERE couple_id = ? AND id NOT IN (SELECT id FROM doodles WHERE couple_id = ? ORDER BY created_at DESC LIMIT 5)"
          ).bind(me.couple_id, me.couple_id)
        ]);

        return json({ id, createdAt: now });
      }

      // 14) "Seni Özledim" / Düşünüyorum dürtmesi gönder (15 sn cooldown)
      if (path === "/nudge" && request.method === "POST") {
        const lastRow = await env.DB.prepare(
          "SELECT created_at FROM nudges WHERE device_token = ? ORDER BY created_at DESC LIMIT 1"
        ).bind(me.device_token).first();

        if (lastRow && now - lastRow.created_at < NUDGE_COOLDOWN_MS) {
          const remainingSec = Math.max(1, Math.ceil((NUDGE_COOLDOWN_MS - (now - lastRow.created_at)) / 1000));
          return json({ error: `Biraz nefes al 💓 ${remainingSec} sn sonra tekrar gönderebilirsin.` }, 429);
        }

        const body = await request.json();
        const message = String(body.message || "Seni özledim").trim().slice(0, 80) || "Seni özledim";
        const emoji = String(body.emoji || "💓").trim().slice(0, 8) || "💓";
        const id = crypto.randomUUID();

        await env.DB.batch([
          env.DB.prepare(
            "INSERT INTO nudges (id, couple_id, device_token, sender_name, message, emoji, created_at) VALUES (?, ?, ?, ?, ?, ?, ?)"
          ).bind(id, me.couple_id, me.device_token, me.display_name, message, emoji, now),
          env.DB.prepare(
            "DELETE FROM nudges WHERE couple_id = ? AND id NOT IN (SELECT id FROM nudges WHERE couple_id = ? ORDER BY created_at DESC LIMIT 30)"
          ).bind(me.couple_id, me.couple_id)
        ]);

        return json({
          id,
          senderName: me.display_name,
          isMine: true,
          message,
          emoji,
          createdAt: now
        });
      }

      // 15) Günlük fotoğrafları getir (en güncel 14 kayıt + favoriler)
      if (path === "/photos" && request.method === "GET") {
        const rows = await env.DB.prepare(
          "SELECT id, date_key, device_token, sender_name, image_base64, caption, created_at FROM daily_photos WHERE couple_id = ? ORDER BY date_key DESC, created_at DESC LIMIT 14"
        ).bind(me.couple_id).all();
        const favRes = await env.DB.prepare(
          "SELECT item_id FROM favorites WHERE couple_id = ? AND item_type = 'PHOTO'"
        ).bind(me.couple_id).all();
        const favPhotoSet = new Set((favRes.results || []).map((r) => r.item_id));
        return json({
          photos: (rows.results || []).map((row) => ({
            id: row.id,
            dateKey: row.date_key,
            senderName: row.sender_name,
            isMine: row.device_token === me.device_token,
            imageBase64: row.image_base64,
            caption: row.caption || "",
            createdAt: row.created_at,
            isFavorite: favPhotoSet.has(row.id)
          }))
        });
      }

      // 16) Günün fotoğrafını yükle / güncelle (favoriler silinmez, en güncel 28 tutulur)
      if (path === "/photos" && request.method === "POST") {
        const body = await request.json();
        const imageBase64 = String(body.imageBase64 || "").trim();
        if (!imageBase64 || imageBase64.length > MAX_MEDIA_BASE64_LEN) {
          return json({ error: "Fotoğraf verisi geçersiz veya çok büyük." }, 400);
        }
        const dateKey = cleanDateKey(body.dateKey);
        const caption = String(body.caption || "").trim().slice(0, 120);
        const existingRow = await env.DB.prepare(
          "SELECT id FROM daily_photos WHERE couple_id = ? AND date_key = ? AND device_token = ?"
        ).bind(me.couple_id, dateKey, me.device_token).first();
        const id = existingRow ? existingRow.id : crypto.randomUUID();

        await env.DB.batch([
          env.DB.prepare(
            "INSERT INTO daily_photos (id, couple_id, date_key, device_token, sender_name, image_base64, caption, created_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?) ON CONFLICT(couple_id, date_key, device_token) DO UPDATE SET image_base64 = excluded.image_base64, caption = excluded.caption, sender_name = excluded.sender_name, created_at = excluded.created_at"
          ).bind(id, me.couple_id, dateKey, me.device_token, me.display_name, imageBase64, caption, now),
          env.DB.prepare(
            "DELETE FROM daily_photos WHERE couple_id = ? AND id NOT IN (SELECT id FROM daily_photos WHERE couple_id = ? ORDER BY date_key DESC, created_at DESC LIMIT 28) AND id NOT IN (SELECT item_id FROM favorites WHERE couple_id = ? AND item_type = 'PHOTO')"
          ).bind(me.couple_id, me.couple_id, me.couple_id)
        ]);

        return json({ id, dateKey, createdAt: now });
      }

      // 17) Zaman ayarlı sesli not yükle (favoriler silinmez, en güncel 20 tutulur)
      if (path === "/voice-notes" && request.method === "POST") {
        const body = await request.json();
        const audioBase64 = String(body.audioBase64 || "").trim();
        if (!audioBase64 || audioBase64.length > MAX_MEDIA_BASE64_LEN) {
          return json({ error: "Ses kaydı geçersiz veya çok büyük." }, 400);
        }
        const title = String(body.title || "Sesli Not").trim().slice(0, 60) || "Sesli Not";
        const durationSec = Math.round(sanitizeNumber(body.durationSec, 1, 1, 35));
        const unlockAtRaw = Number(body.unlockAt);
        const unlockAt = Number.isFinite(unlockAtRaw) ? Math.round(unlockAtRaw) : now;
        const id = crypto.randomUUID();

        await env.DB.batch([
          env.DB.prepare(
            "INSERT INTO voice_notes (id, couple_id, device_token, sender_name, title, audio_base64, duration_sec, unlock_at, created_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)"
          ).bind(id, me.couple_id, me.device_token, me.display_name, title, audioBase64, durationSec, unlockAt, now),
          env.DB.prepare(
            "DELETE FROM voice_notes WHERE couple_id = ? AND id NOT IN (SELECT id FROM voice_notes WHERE couple_id = ? ORDER BY created_at DESC LIMIT 20) AND id NOT IN (SELECT item_id FROM favorites WHERE couple_id = ? AND item_type = 'VOICE')"
          ).bind(me.couple_id, me.couple_id, me.couple_id)
        ]);

        return json({ id, unlockAt, createdAt: now });
      }

      // 18) Sesli not ses verisini getir (SUNUCU TARAFLI ZAMAN KİLİDİ!)
      const voiceAudioMatch = path.match(/^\/voice-notes\/([^/]+)\/audio$/);
      if (voiceAudioMatch && request.method === "GET") {
        const noteId = voiceAudioMatch[1];
        const row = await env.DB.prepare(
          "SELECT id, device_token, audio_base64, duration_sec, unlock_at FROM voice_notes WHERE id = ? AND couple_id = ?"
        ).bind(noteId, me.couple_id).first();
        if (!row) return json({ error: "Sesli not bulunamadı." }, 404);

        if (row.device_token !== me.device_token && now < row.unlock_at) {
          return json({ error: "Bu sesli not henüz açılış saatine ulaşmadı." }, 403);
        }

        return json({
          id: row.id,
          audioBase64: row.audio_base64,
          durationSec: row.duration_sec
        });
      }

      // 19) Kendi sesli notunu sil (+ favori kaydını temizle)
      const voiceDeleteMatch = path.match(/^\/voice-notes\/([^/]+)$/);
      if (voiceDeleteMatch && request.method === "DELETE") {
        const noteId = voiceDeleteMatch[1];
        await env.DB.batch([
          env.DB.prepare(
            "DELETE FROM voice_notes WHERE id = ? AND couple_id = ? AND device_token = ?"
          ).bind(noteId, me.couple_id, me.device_token),
          env.DB.prepare(
            "DELETE FROM favorites WHERE couple_id = ? AND item_type = 'VOICE' AND item_id = ?"
          ).bind(me.couple_id, noteId)
        ]);
        return json({ ok: true });
      }

      // 20) Fotoğraf / Sesli Not favori aç/kapat
      if (path === "/favorites/toggle" && request.method === "POST") {
        const body = await request.json();
        const itemType = String(body.itemType || "").toUpperCase();
        const itemId = String(body.itemId || "").trim();
        if ((itemType !== "PHOTO" && itemType !== "VOICE") || !itemId) {
          return json({ error: "Geçersiz favori isteği." }, 400);
        }

        const table = itemType === "PHOTO" ? "daily_photos" : "voice_notes";
        const exists = await env.DB.prepare(
          `SELECT id FROM ${table} WHERE id = ? AND couple_id = ?`
        ).bind(itemId, me.couple_id).first();
        if (!exists) return json({ error: "Kayıt bulunamadı." }, 404);

        const existingFav = await env.DB.prepare(
          "SELECT item_id FROM favorites WHERE couple_id = ? AND item_type = ? AND item_id = ?"
        ).bind(me.couple_id, itemType, itemId).first();

        if (existingFav) {
          await env.DB.prepare(
            "DELETE FROM favorites WHERE couple_id = ? AND item_type = ? AND item_id = ?"
          ).bind(me.couple_id, itemType, itemId).run();
          return json({ itemType, itemId, isFavorite: false });
        }

        await env.DB.prepare(
          "INSERT INTO favorites (couple_id, item_type, item_id, favorited_by, created_at) VALUES (?, ?, ?, ?, ?)"
        ).bind(me.couple_id, itemType, itemId, me.device_token, now).run();
        return json({ itemType, itemId, isFavorite: true });
      }

      // 21) Çiftin kendi özel sorusunu oluştur
      if (path === "/custom-questions" && request.method === "POST") {
        const body = await request.json();
        const questionText = String(body.questionText || "").trim().slice(0, 240);
        if (questionText.length < 5) {
          return json({ error: "Soru en az 5 karakter olmalı." }, 400);
        }
        const category = String(body.category || "Özel").trim().slice(0, 24) || "Özel";
        const id = crypto.randomUUID();
        await env.DB.prepare(
          "INSERT INTO custom_questions (id, couple_id, device_token, creator_name, question_text, category, created_at) VALUES (?, ?, ?, ?, ?, ?, ?)"
        ).bind(id, me.couple_id, me.device_token, me.display_name, questionText, category, now).run();

        return json({
          id,
          creatorName: me.display_name,
          isCreatedByMe: true,
          questionText,
          category,
          createdAt: now,
          myAnswer: null,
          partnerHasAnswered: false,
          isUnlocked: false,
          partnerAnswer: null
        });
      }

      // 22) Özel soruya cevap ver (ikisi de cevaplamadan kilitli!)
      const customAnswerMatch = path.match(/^\/custom-questions\/([^/]+)\/answer$/);
      if (customAnswerMatch && request.method === "POST") {
        const qId = customAnswerMatch[1];
        const qRow = await env.DB.prepare(
          "SELECT id, device_token, creator_name, question_text, category, created_at FROM custom_questions WHERE id = ? AND couple_id = ?"
        ).bind(qId, me.couple_id).first();
        if (!qRow) return json({ error: "Soru bulunamadı." }, 404);

        const body = await request.json();
        const answerText = String(body.answerText || "").trim().slice(0, 1000);
        if (answerText.length < 2) {
          return json({ error: "Cevabını biraz daha açabilir misin?" }, 400);
        }

        await env.DB.prepare(
          "INSERT INTO custom_question_answers (question_id, couple_id, device_token, answer_text, answered_at) VALUES (?, ?, ?, ?, ?) ON CONFLICT(question_id, device_token) DO UPDATE SET answer_text = excluded.answer_text, answered_at = excluded.answered_at"
        ).bind(qId, me.couple_id, me.device_token, answerText, now).run();

        const partnerAns = await env.DB.prepare(
          "SELECT answer_text FROM custom_question_answers WHERE question_id = ? AND device_token <> ? LIMIT 1"
        ).bind(qId, me.device_token).first();
        const isUnlocked = Boolean(partnerAns && partnerAns.answer_text);

        return json({
          id: qRow.id,
          creatorName: qRow.creator_name,
          isCreatedByMe: qRow.device_token === me.device_token,
          questionText: qRow.question_text,
          category: qRow.category || "Özel",
          createdAt: qRow.created_at,
          myAnswer: answerText,
          partnerHasAnswered: Boolean(partnerAns),
          isUnlocked,
          partnerAnswer: isUnlocked ? partnerAns.answer_text : null
        });
      }

      // 23) Kendi eklediğin özel soruyu sil
      const customDeleteMatch = path.match(/^\/custom-questions\/([^/]+)$/);
      if (customDeleteMatch && request.method === "DELETE") {
        const qId = customDeleteMatch[1];
        await env.DB.prepare(
          "DELETE FROM custom_questions WHERE id = ? AND couple_id = ? AND device_token = ?"
        ).bind(qId, me.couple_id, me.device_token).run();
        return json({ ok: true });
      }

      // 24) Ultra hafif anlık canlı bildirim nabzı (Arka plan servisi için)
      if (path === "/pulse" && request.method === "GET") {
        const [nudgeRow, doodleRow, photoRow, voiceRow, customQRow] = await env.DB.batch([
          env.DB.prepare(
            "SELECT id, device_token, sender_name, message, emoji, created_at FROM nudges WHERE couple_id = ? ORDER BY created_at DESC LIMIT 1"
          ).bind(me.couple_id),
          env.DB.prepare(
            "SELECT id, device_token, sender_name, note, created_at FROM doodles WHERE couple_id = ? ORDER BY created_at DESC LIMIT 1"
          ).bind(me.couple_id),
          env.DB.prepare(
            "SELECT id, device_token, sender_name, caption, created_at FROM daily_photos WHERE couple_id = ? ORDER BY created_at DESC LIMIT 1"
          ).bind(me.couple_id),
          env.DB.prepare(
            "SELECT id, device_token, sender_name, title, unlock_at, created_at FROM voice_notes WHERE couple_id = ? ORDER BY created_at DESC LIMIT 1"
          ).bind(me.couple_id),
          env.DB.prepare(
            "SELECT id, device_token, creator_name, question_text, created_at FROM custom_questions WHERE couple_id = ? ORDER BY created_at DESC LIMIT 1"
          ).bind(me.couple_id)
        ]);
        const n = nudgeRow.results?.[0] || null;
        const d = doodleRow.results?.[0] || null;
        const p = photoRow.results?.[0] || null;
        const v = voiceRow.results?.[0] || null;
        const q = customQRow.results?.[0] || null;
        return json({
          serverTime: now,
          latestNudge: n
            ? { id: n.id, isMine: n.device_token === me.device_token, senderName: n.sender_name, message: n.message, emoji: n.emoji, createdAt: n.created_at }
            : null,
          latestDoodle: d
            ? { id: d.id, isMine: d.device_token === me.device_token, senderName: d.sender_name, note: d.note || "", createdAt: d.created_at }
            : null,
          latestPhoto: p
            ? { id: p.id, isMine: p.device_token === me.device_token, senderName: p.sender_name, caption: p.caption || "", createdAt: p.created_at }
            : null,
          latestVoice: v
            ? { id: v.id, isMine: v.device_token === me.device_token, senderName: v.sender_name, title: v.title || "Sesli Not", unlockAt: v.unlock_at, createdAt: v.created_at }
            : null,
          latestCustomQuestion: q
            ? { id: q.id, isMine: q.device_token === me.device_token, creatorName: q.creator_name, questionText: q.question_text, createdAt: q.created_at }
            : null
        });
      }

      // =====================================================================
      // Faz 3 — Oyunlaştırma & Ortak Alanlar
      // =====================================================================

      // 25) Sanal Bitki / Kedi günlük bakım + Streak
      if (path === "/companion/care" && request.method === "POST") {
        const body = await request.json().catch(() => ({}));
        const dateKey = cleanDateKey(body.dateKey);
        await ensureAndMapCompanion(env, me.couple_id, me.role, dateKey, now);
        const row = await env.DB.prepare("SELECT * FROM couple_companions WHERE couple_id = ?")
          .bind(me.couple_id)
          .first();

        const caredA = row.last_care_a_date === dateKey;
        const caredB = row.last_care_b_date === dateKey;
        const caredByMeToday = me.role === "a" ? caredA : caredB;
        const caredByPartnerToday = me.role === "a" ? caredB : caredA;
        if (caredByMeToday) {
          return json({ error: "Bugün bakımını zaten yaptın! Yarın tekrar gel ♡" }, 400);
        }

        let newStreak = row.streak_days || 1;
        if (row.last_streak_date === dateKey) {
          // Aynı gün partner zaten bakım yaptı — streak korunur
        } else if (isConsecutiveDateKey(row.last_streak_date, dateKey)) {
          newStreak = (row.streak_days || 0) + 1;
        } else {
          newStreak = 1;
        }
        const bestStreak = Math.max(row.best_streak || 1, newStreak);
        const bonus = caredByPartnerToday ? 10 : 0;
        const newPoints = (row.care_points || 0) + 15 + bonus;
        const decayed = computeDecayedHealth(row.health, row.last_interaction_at, now);
        const newHealth = Math.min(100, decayed + 25);
        const newCareA = me.role === "a" ? dateKey : row.last_care_a_date;
        const newCareB = me.role === "b" ? dateKey : row.last_care_b_date;

        await env.DB.prepare(
          "UPDATE couple_companions SET streak_days = ?, best_streak = ?, care_points = ?, health = ?, last_streak_date = ?, last_care_a_date = ?, last_care_b_date = ?, last_interaction_at = ?, updated_at = ? WHERE couple_id = ?"
        ).bind(newStreak, bestStreak, newPoints, newHealth, dateKey, newCareA, newCareB, now, now, me.couple_id).run();

        const updated = await env.DB.prepare("SELECT * FROM couple_companions WHERE couple_id = ?")
          .bind(me.couple_id)
          .first();
        return json({ companion: mapCompanionRow(updated, me.role, dateKey, now) });
      }

      // 26) Sanal Bitki / Kedi tür veya isim güncelle
      if (path === "/companion/config" && request.method === "PUT") {
        const body = await request.json().catch(() => ({}));
        const dateKey = cleanDateKey(body.dateKey);
        const rawType = String(body.companionType || "PLANT").toUpperCase();
        const companionType = ALLOWED_COMPANION_TYPES.has(rawType) ? rawType : "PLANT";
        const name = String(body.name || "").trim().slice(0, 24);
        if (name.length < 2) {
          return json({ error: "İsim en az 2 karakter olmalı." }, 400);
        }
        await ensureAndMapCompanion(env, me.couple_id, me.role, dateKey, now);
        await env.DB.prepare(
          "UPDATE couple_companions SET companion_type = ?, name = ?, updated_at = ? WHERE couple_id = ?"
        ).bind(companionType, name, now, me.couple_id).run();
        const updated = await env.DB.prepare("SELECT * FROM couple_companions WHERE couple_id = ?")
          .bind(me.couple_id)
          .first();
        return json({ companion: mapCompanionRow(updated, me.role, dateKey, now) });
      }

      // 27) Ortak yapılacaklar (Bucket List) ekle
      if (path === "/bucket" && request.method === "POST") {
        const body = await request.json().catch(() => ({}));
        const title = String(body.title || "").trim().slice(0, 120);
        if (title.length < 2) {
          return json({ error: "Madde en az 2 karakter olmalı." }, 400);
        }
        const rawCat = String(body.category || "MEETING").toUpperCase();
        const category = ALLOWED_BUCKET_CATEGORIES.has(rawCat) ? rawCat : "MEETING";
        const id = crypto.randomUUID();
        await env.DB.prepare(
          "INSERT INTO bucket_items (id, couple_id, title, category, is_completed, created_by, created_by_name, completed_by_name, created_at, completed_at) VALUES (?, ?, ?, ?, 0, ?, ?, NULL, ?, NULL)"
        ).bind(id, me.couple_id, title, category, me.device_token, me.display_name, now).run();
        const row = await env.DB.prepare(
          "SELECT id, title, category, is_completed, created_by_name, completed_by_name, created_at, completed_at FROM bucket_items WHERE id = ?"
        ).bind(id).first();
        return json({ item: mapBucketRow(row) });
      }

      // 28) Bucket List tamamlandı / geri al
      const bucketToggleMatch = path.match(/^\/bucket\/([^/]+)\/toggle$/);
      if (bucketToggleMatch && request.method === "POST") {
        const itemId = bucketToggleMatch[1];
        const row = await env.DB.prepare(
          "SELECT * FROM bucket_items WHERE id = ? AND couple_id = ?"
        ).bind(itemId, me.couple_id).first();
        if (!row) return json({ error: "Kayıt bulunamadı." }, 404);
        const nextDone = row.is_completed === 1 ? 0 : 1;
        await env.DB.prepare(
          "UPDATE bucket_items SET is_completed = ?, completed_by_name = ?, completed_at = ? WHERE id = ? AND couple_id = ?"
        ).bind(nextDone, nextDone === 1 ? me.display_name : null, nextDone === 1 ? now : null, itemId, me.couple_id).run();
        const updated = await env.DB.prepare(
          "SELECT id, title, category, is_completed, created_by_name, completed_by_name, created_at, completed_at FROM bucket_items WHERE id = ?"
        ).bind(itemId).first();
        return json({ item: mapBucketRow(updated) });
      }

      // 29) Bucket List madde sil
      const bucketDeleteMatch = path.match(/^\/bucket\/([^/]+)$/);
      if (bucketDeleteMatch && request.method === "DELETE") {
        await env.DB.prepare(
          "DELETE FROM bucket_items WHERE id = ? AND couple_id = ?"
        ).bind(bucketDeleteMatch[1], me.couple_id).run();
        return json({ ok: true });
      }

      // 30) Zaman Kapsülü mektup oluştur (body asla metadata içinde dönmez!)
      if (path === "/capsules" && request.method === "POST") {
        const body = await request.json().catch(() => ({}));
        const title = String(body.title || "").trim().slice(0, 80);
        const letterBody = String(body.body || "").trim().slice(0, 2000);
        const moodEmoji = String(body.moodEmoji || "💌").trim().slice(0, 8) || "💌";
        const unlockAt = Number(body.unlockAt);
        if (title.length < 2) return json({ error: "Başlık en az 2 karakter olmalı." }, 400);
        if (letterBody.length < 5) return json({ error: "Mektup en az 5 karakter olmalı." }, 400);
        if (!Number.isFinite(unlockAt) || unlockAt <= now + 60_000) {
          return json({ error: "Açılış tarihi gelecekte olmalı." }, 400);
        }
        const id = crypto.randomUUID();
        await env.DB.prepare(
          "INSERT INTO time_capsules (id, couple_id, device_token, sender_name, title, body, mood_emoji, unlock_at, created_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)"
        ).bind(id, me.couple_id, me.device_token, me.display_name, title, letterBody, moodEmoji, Math.floor(unlockAt), now).run();
        return json({
          capsule: {
            id,
            senderName: me.display_name,
            isMine: true,
            title,
            moodEmoji,
            unlockAt: Math.floor(unlockAt),
            createdAt: now,
            isUnlocked: now >= Math.floor(unlockAt)
          }
        });
      }

      // 31) Zaman Kapsülü aç (sunucu tarafı sıkı tarih kilidi — HTTP 423)
      const capsuleMatch = path.match(/^\/capsules\/([^/]+)$/);
      if (capsuleMatch && request.method === "GET") {
        const row = await env.DB.prepare(
          "SELECT id, sender_name, title, body, mood_emoji, unlock_at, created_at FROM time_capsules WHERE id = ? AND couple_id = ?"
        ).bind(capsuleMatch[1], me.couple_id).first();
        if (!row) return json({ error: "Kapsül bulunamadı." }, 404);
        if (now < row.unlock_at) {
          return json(
            {
              error: "Bu mektup kapsülü henüz açılma tarihine ulaşmadı.",
              unlockAt: row.unlock_at
            },
            423
          );
        }
        return json({
          id: row.id,
          senderName: row.sender_name,
          title: row.title,
          body: row.body,
          moodEmoji: row.mood_emoji || "💌",
          unlockAt: row.unlock_at,
          createdAt: row.created_at
        });
      }

      // 32) Kendi oluşturduğun kapsülü sil
      if (capsuleMatch && request.method === "DELETE") {
        await env.DB.prepare(
          "DELETE FROM time_capsules WHERE id = ? AND couple_id = ? AND device_token = ?"
        ).bind(capsuleMatch[1], me.couple_id, me.device_token).run();
        return json({ ok: true });
      }

      // 33) İlişki Testi cevaplarını gönder (ikisi de çözmeden partnerAnswers gizli kalır!)
      const quizSubmitMatch = path.match(/^\/quizzes\/([^/]+)\/submit$/);
      if (quizSubmitMatch && request.method === "POST") {
        const packId = quizSubmitMatch[1];
        const body = await request.json().catch(() => ({}));
        if (!Array.isArray(body.answers) || body.answers.length !== 5) {
          return json({ error: "Lütfen tüm 5 soruyu yanıtla." }, 400);
        }
        const answers = body.answers.map((v) => Math.max(0, Math.min(3, Math.floor(Number(v) || 0))));
        await env.DB.prepare(
          "INSERT INTO quiz_submissions (couple_id, pack_id, device_token, answers_json, submitted_at) VALUES (?, ?, ?, ?, ?) ON CONFLICT(couple_id, pack_id, device_token) DO UPDATE SET answers_json = excluded.answers_json, submitted_at = excluded.submitted_at"
        ).bind(me.couple_id, packId, me.device_token, JSON.stringify(answers), now).run();

        const partnerRow = await env.DB.prepare(
          "SELECT answers_json FROM quiz_submissions WHERE couple_id = ? AND pack_id = ? AND device_token <> ? LIMIT 1"
        ).bind(me.couple_id, packId, me.device_token).first();
        const partnerArr = partnerRow ? parseAnswersJson(partnerRow.answers_json) : null;
        const isUnlocked = Boolean(partnerArr);
        return json({
          result: {
            packId,
            myAnswers: answers,
            partnerHasSubmitted: isUnlocked,
            isUnlocked,
            partnerAnswers: isUnlocked ? partnerArr : null
          }
        });
      }

      return json({ error: "Uç nokta bulunamadı." }, 404);
    } catch (err) {
      return json({ error: "Sunucu hatası", detail: String(err?.message || err) }, 500);
    }
  }
};
