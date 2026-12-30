// ikapp — Cloudflare Workers + D1 Üretim API'si (Faz 1)
// Kimlik doğrulama: E-posta/şifre yok, kriptografik Bearer device_token + 6 haneli oda kodu.
// Güvenlik:
//  - UNIQUE(couple_id, role) ile oda veritabanı seviyesinde en fazla 2 kişi alır.
//  - Günün sorusu cevabı (partnerAnswer) yalnızca her iki taraf da cevaplayınca döndürülür.
//  - IP başına kod deneme hız sınırı (brute-force koruması).

const PAIR_CODE_TTL_MS = 15 * 60 * 1000;
const REJOIN_REQUEST_TTL_MS = 5 * 60 * 1000;
const REJOIN_PICKUP_GRACE_MS = 60 * 1000;
const INACTIVE_RETENTION_DAYS = 60;
const INACTIVE_RETENTION_MS = INACTIVE_RETENTION_DAYS * 24 * 60 * 60 * 1000;
const ACTIVITY_TOUCH_INTERVAL_MS = 6 * 60 * 60 * 1000;
const REJOIN_HISTORY_TTL_MS = 7 * 24 * 60 * 60 * 1000;
const RATE_LIMIT_WINDOW_MS = 10 * 60 * 1000;
const RATE_LIMIT_MAX_ATTEMPTS = 20;
const MAX_MEDIA_BASE64_LEN = 350_000;
const MAX_AVATAR_BASE64_LEN = 120_000;
const NUDGE_COOLDOWN_MS = 3_000;
const TOUCH_HOLD_LEASE_MS = 4_500;
const TOUCH_NOTIFY_WINDOW_MS = 15_000;
const TOUCH_MATCH_DISTANCE = 0.22;
const ALLOWED_EVENT_TYPES = new Set(["MEETING", "ANNIVERSARY", "BIRTHDAY", "CUSTOM"]);
const ALLOWED_MOODS = new Set([
  "HAPPY", "MISSING_YOU", "IN_LOVE", "EXCITED", "CALM", "TIRED",
  "HUG_NEEDED", "PLAYFUL", "GRATEFUL", "STUDYING", "SAD", "SLEEPY"
]);
const ALLOWED_CALENDAR_CATEGORIES = new Set(["MEETING", "DATE_PLAN", "EXAM", "WORK", "HOLIDAY", "SPECIAL", "REMINDER"]);
const ALLOWED_CALENDAR_AVAILABILITIES = new Set(["FREE", "BUSY", "TENTATIVE"]);
const ALLOWED_CALENDAR_RECURRENCES = new Set(["NONE", "WEEKLY", "MONTHLY", "YEARLY"]);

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

function sanitizeAvatarBase64(raw) {
  if (raw === null || raw === undefined) return { ok: true, value: null };
  const trimmed = String(raw).trim();
  if (trimmed === "") return { ok: true, value: null };
  const cleaned = trimmed.replace(/^data:image\/[a-zA-Z0-9.+-]+;base64,/, "");
  if (cleaned === "") return { ok: true, value: null };
  if (cleaned.length > MAX_AVATAR_BASE64_LEN) {
    return { ok: false, error: "Profil fotoğrafı çok büyük." };
  }
  return { ok: true, value: cleaned };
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
    avatarBase64: row.avatar_base64 || null,
    updatedAt: row.updated_at,
    isActive: row.revoked_at === null || row.revoked_at === undefined
  };
}

function mapPendingRejoinRequest(row) {
  if (!row) return null;
  return {
    id: row.id,
    pairCode: row.pair_code,
    displayName: row.display_name,
    cityName: row.city_name,
    mood: row.mood,
    createdAt: row.created_at,
    expiresAt: row.expires_at
  };
}

function mapCountdown(row) {
  return {
    id: row.id,
    title: row.title,
    type: row.event_type,
    targetAt: row.target_at,
    endAt: row.end_at === null || row.end_at === undefined ? null : Number(row.end_at),
    isPrimary: row.is_primary === 1,
    note: row.note || ""
  };
}

function scopeToOwnerRole(scope, myRole) {
  const s = String(scope || "BOTH").toUpperCase();
  if (s === "ME") return myRole === "b" ? "b" : "a";
  if (s === "PARTNER") return myRole === "b" ? "a" : "b";
  return "BOTH";
}

function sanitizeTimeMin(val) {
  if (val === null || val === undefined || val === "") return null;
  const num = Number(val);
  if (!Number.isFinite(num)) return null;
  return Math.max(0, Math.min(1439, Math.round(num)));
}

function sanitizeOptionalEpoch(val) {
  if (val === null || val === undefined || val === "") return null;
  const num = Number(val);
  if (!Number.isFinite(num) || num <= 0) return null;
  return Math.round(num);
}

function sanitizeTimeList(arr) {
  if (!Array.isArray(arr)) return [];
  const cleaned = [];
  for (const item of arr) {
    const num = Number(item);
    if (Number.isFinite(num) && num > 0) {
      cleaned.push(Math.round(num));
    }
  }
  cleaned.sort((a, b) => a - b);
  return cleaned.slice(-24);
}

function parseTimeListJson(raw) {
  if (typeof raw !== "string" || !raw.trim()) return [];
  try {
    return sanitizeTimeList(JSON.parse(raw));
  } catch (_e) {
    return [];
  }
}

async function buildDailyCareState(env, coupleId, myToken, dateKey) {
  const rows = await env.DB.prepare(
    "SELECT device_token, breakfast_at, lunch_at, dinner_at, snack_at, snack_times_json, water_times_json FROM daily_care_logs WHERE couple_id = ? AND date_key = ?"
  ).bind(coupleId, dateKey).all();

  const empty = () => ({
    breakfastAt: null,
    lunchAt: null,
    dinnerAt: null,
    snackTimes: [],
    waterTimes: []
  });
  let my = empty();
  let partner = empty();

  for (const r of rows.results || []) {
    const parsedSnacks = parseTimeListJson(r.snack_times_json);
    const legacySnack = sanitizeOptionalEpoch(r.snack_at);
    const snackTimes = parsedSnacks.length > 0 ? parsedSnacks : (legacySnack ? [legacySnack] : []);
    const mapped = {
      breakfastAt: sanitizeOptionalEpoch(r.breakfast_at),
      lunchAt: sanitizeOptionalEpoch(r.lunch_at),
      dinnerAt: sanitizeOptionalEpoch(r.dinner_at),
      snackTimes,
      waterTimes: parseTimeListJson(r.water_times_json)
    };
    if (r.device_token === myToken) my = mapped;
    else partner = mapped;
  }

  return { dateKey, my, partner };
}

function mapCalendarEvent(row, me) {
  let ownerScope = "BOTH";
  if (row.owner_role === "a" || row.owner_role === "b") {
    ownerScope = row.owner_role === me.role ? "ME" : "PARTNER";
  }
  return {
    id: row.id,
    title: row.title,
    description: row.description || "",
    location: row.location || "",
    startDateKey: row.start_date,
    endDateKey: row.end_date,
    startTimeMinutes: row.start_time_min === null || row.start_time_min === undefined ? null : Number(row.start_time_min),
    endTimeMinutes: row.end_time_min === null || row.end_time_min === undefined ? null : Number(row.end_time_min),
    isAllDay: row.is_all_day === 1,
    category: row.category || "DATE_PLAN",
    ownerScope,
    availability: row.availability || "FREE",
    recurrence: row.recurrence || "NONE",
    isCompleted: row.is_completed === 1,
    createdByName: row.created_by_name || "",
    isCreatedByMe: row.device_token === me.device_token,
    createdAtMillis: row.created_at,
    updatedAtMillis: row.updated_at
  };
}

function parseCalendarPayload(body, me) {
  const title = String(body.title || "").trim().slice(0, 80);
  if (!title) return { error: "Etkinlik başlığı boş olamaz." };
  const description = String(body.description || "").trim().slice(0, 500);
  const location = String(body.location || "").trim().slice(0, 120);
  const startDate = cleanDateKey(body.startDateKey || body.startDate);
  let endDate = cleanDateKey(body.endDateKey || body.endDate || startDate);
  if (endDate < startDate) endDate = startDate;
  const isAllDay = body.isAllDay === false ? 0 : 1;
  let startTimeMin = isAllDay ? null : sanitizeTimeMin(body.startTimeMinutes);
  let endTimeMin = isAllDay ? null : sanitizeTimeMin(body.endTimeMinutes);
  if (!isAllDay && startTimeMin !== null && endTimeMin !== null && endDate === startDate && endTimeMin <= startTimeMin) {
    endTimeMin = Math.min(1439, startTimeMin + 60);
  }
  const rawCat = String(body.category || "DATE_PLAN").toUpperCase();
  const category = ALLOWED_CALENDAR_CATEGORIES.has(rawCat) ? rawCat : "DATE_PLAN";
  const ownerRole = scopeToOwnerRole(body.ownerScope, me.role);
  const rawAvail = String(body.availability || "FREE").toUpperCase();
  const availability = ALLOWED_CALENDAR_AVAILABILITIES.has(rawAvail) ? rawAvail : "FREE";
  const rawRec = String(body.recurrence || "NONE").toUpperCase();
  const recurrence = ALLOWED_CALENDAR_RECURRENCES.has(rawRec) ? rawRec : "NONE";
  return {
    title,
    description,
    location,
    startDate,
    endDate,
    startTimeMin,
    endTimeMin,
    isAllDay,
    category,
    ownerRole,
    availability,
    recurrence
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
  return await env.DB.prepare("SELECT * FROM members WHERE device_token = ? AND revoked_at IS NULL")
    .bind(token)
    .first();
}

async function touchCoupleActivity(env, coupleId, now) {
  await env.DB.prepare(
    "UPDATE couples SET last_activity_at = ? WHERE id = ? AND COALESCE(last_activity_at, 0) <= ?"
  ).bind(now, coupleId, now - ACTIVITY_TOUCH_INTERVAL_MS).run();
}

// Eşleştirme bitirilmiş (unpaired_at dolu veya 2'den az aktif üyeli) ya da hiç eşleşmeden
// terk edilmiş ve 60 gündür gerçek kullanım görmemiş odaları cascade ile siler.
async function purgeInactiveEndedCouples(env, now = Date.now()) {
  const cutoff = now - INACTIVE_RETENTION_MS;
  const rows = await env.DB.prepare(
    `SELECT c.id
     FROM couples c
     WHERE COALESCE(c.last_activity_at, c.paired_at, c.created_at) <= ?
       AND (
         (
           (
             c.unpaired_at IS NOT NULL
             OR (SELECT COUNT(*) FROM members m WHERE m.couple_id = c.id AND m.revoked_at IS NULL) < 2
           )
           AND COALESCE(
             c.unpaired_at,
             (SELECT MAX(m.revoked_at) FROM members m WHERE m.couple_id = c.id),
             c.last_activity_at,
             c.paired_at,
             c.created_at
           ) <= ?
         )
         OR (
           c.paired_at IS NULL
           AND c.expires_at < ?
           AND c.created_at <= ?
         )
       )
     LIMIT 200`
  ).bind(cutoff, cutoff, now, cutoff).all();

  const ids = (rows.results || []).map((r) => r.id);
  if (ids.length > 0) {
    await env.DB.batch(
      ids.map((id) => env.DB.prepare("DELETE FROM couples WHERE id = ?").bind(id))
    );
  }

  await env.DB.batch([
    env.DB.prepare("DELETE FROM join_attempts WHERE window_start <= ?")
      .bind(now - RATE_LIMIT_WINDOW_MS),
    env.DB.prepare(
      "DELETE FROM rejoin_requests WHERE (status = 'PENDING' AND expires_at <= ?) OR (status <> 'PENDING' AND COALESCE(resolved_at, expires_at) <= ?)"
    ).bind(now, now - REJOIN_HISTORY_TTL_MS)
  ]);

  return { deletedCouples: ids.length, cutoff };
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

async function buildCoupleState(env, me, dateKey, { isBackground = false } = {}) {
  const now = Date.now();
  const startOfTodayUtc = Date.UTC(
    new Date(now).getUTCFullYear(),
    new Date(now).getUTCMonth(),
    new Date(now).getUTCDate()
  );

  const couple = await env.DB.prepare("SELECT * FROM couples WHERE id = ?")
    .bind(me.couple_id)
    .first();

  let effectiveLastActivity = couple.last_activity_at || couple.paired_at || couple.created_at;
  if (!isBackground && now - (couple.last_activity_at || 0) >= ACTIVITY_TOUCH_INTERVAL_MS) {
    await touchCoupleActivity(env, me.couple_id, now);
    effectiveLastActivity = now;
  }

  const partner = await env.DB.prepare(
    "SELECT role, display_name, city_name, lat, lng, timezone, mood, battery, updated_at, revoked_at FROM members WHERE couple_id = ? AND device_token <> ? LIMIT 1"
  ).bind(me.couple_id, me.device_token).first();

  const pendingRejoinRow = await env.DB.prepare(
    "SELECT id, pair_code, display_name, city_name, mood, created_at, expires_at FROM rejoin_requests WHERE couple_id = ? AND status = 'PENDING' AND expires_at > ? ORDER BY created_at DESC LIMIT 1"
  ).bind(me.couple_id, now).first();

  const countdownsRes = await env.DB.prepare(
    "SELECT id, title, event_type, target_at, end_at, is_primary, note FROM countdowns WHERE couple_id = ? ORDER BY target_at ASC"
  ).bind(me.couple_id).all();

  const calendarRes = await env.DB.prepare(
    "SELECT id, device_token, created_by_name, title, description, location, start_date, end_date, start_time_min, end_time_min, is_all_day, category, owner_role, availability, recurrence, is_completed, created_at, updated_at FROM calendar_events WHERE couple_id = ? ORDER BY start_date ASC, COALESCE(start_time_min, -1) ASC, created_at DESC LIMIT 300"
  ).bind(me.couple_id).all();

  const todayQuestion = await buildDailyQuestionState(env, me.couple_id, me.device_token, dateKey);
  const questionHistory = await buildQuestionHistory(env, me.couple_id, me.device_token, dateKey);
  const todayCare = await buildDailyCareState(env, me.couple_id, me.device_token, dateKey);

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

  const favDoodleRows = await env.DB.prepare(
    "SELECT doodle_id FROM favorite_doodles WHERE couple_id = ?"
  ).bind(me.couple_id).all();
  const favDoodleIds = (favDoodleRows.results || []).map((r) => r.doodle_id);
  const favDoodleSet = new Set(favDoodleIds);

  const customQuestions = await buildCustomQuestions(env, me.couple_id, me.device_token);
  const partnerTouchRow = await env.DB.prepare(
    "SELECT display_name, is_holding, hold_started_at, updated_at FROM touch_presence WHERE couple_id = ? AND device_token <> ? LIMIT 1"
  ).bind(me.couple_id, me.device_token).first();
  const partnerTouchHolding = Boolean(
    partnerTouchRow &&
    partnerTouchRow.is_holding === 1 &&
    now - partnerTouchRow.updated_at <= TOUCH_HOLD_LEASE_MS
  );

  return {
    couple: {
      id: couple.id,
      pairCode: couple.pair_code,
      expiresAt: couple.expires_at,
      pairedAt: couple.paired_at,
      anniversaryAt: couple.anniversary_at,
      unpairedAt: couple.unpaired_at || null,
      lastActivityAt: effectiveLastActivity,
      isPaired: Boolean(couple.paired_at || partner),
      partnerConnected: Boolean(partner && (partner.revoked_at === null || partner.revoked_at === undefined))
    },
    me: mapMember(me),
    partner: mapMember(partner),
    pendingRejoinRequest: pendingRejoinRow ? mapPendingRejoinRequest(pendingRejoinRow) : null,
    countdowns: (countdownsRes.results || []).map(mapCountdown),
    calendarEvents: (calendarRes.results || []).map((r) => mapCalendarEvent(r, me)),
    todayQuestion,
    questionHistory,
    todayCare,
    latestDoodleMeta: doodleRow
      ? {
          id: doodleRow.id,
          senderName: doodleRow.sender_name,
          isMine: doodleRow.device_token === me.device_token,
          note: doodleRow.note || "",
          createdAt: doodleRow.created_at,
          isFavorite: favDoodleSet.has(doodleRow.id)
        }
      : null,
    doodlesLatestAt: doodleRow?.created_at || 0,
    favoriteDoodleIds: favDoodleIds,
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
    partnerTouchHolding,
    partnerTouchStartedAt: partnerTouchHolding ? partnerTouchRow.hold_started_at : 0
  };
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
            "INSERT INTO couples (id, pair_code, expires_at, created_at, last_activity_at) VALUES (?, ?, ?, ?, ?)"
          ).bind(coupleId, pairCode, expiresAt, now, now),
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

        // Mevcut eşleşmiş oda varsa (ilk 15 dk expires_at geçmiş olsa bile!) eş onayı ile yeniden katılma isteği oluştur.
        if (couple.paired_at) {
          const activeRow = await env.DB.prepare(
            "SELECT COUNT(*) AS cnt FROM members WHERE couple_id = ? AND revoked_at IS NULL"
          ).bind(couple.id).first();
          if ((activeRow?.cnt || 0) === 0) {
            await env.DB.prepare("DELETE FROM couples WHERE id = ?").bind(couple.id).run();
            return json({ error: "Bu oturumda aktif kimse kalmadığı için kod artık geçersiz." }, 404);
          }

          const requestId = crypto.randomUUID();
          const requesterToken = makeToken();
          const expiresAt = now + REJOIN_REQUEST_TTL_MS;

          await env.DB.batch([
            env.DB.prepare(
              "UPDATE rejoin_requests SET status = 'CANCELLED', resolved_at = ? WHERE couple_id = ? AND status = 'PENDING'"
            ).bind(now, couple.id),
            env.DB.prepare(
              "INSERT INTO rejoin_requests (id, couple_id, pair_code, requester_token, display_name, city_name, lat, lng, timezone, mood, battery, status, created_at, expires_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 'PENDING', ?, ?)"
            ).bind(
              requestId,
              couple.id,
              couple.pair_code,
              requesterToken,
              name,
              String(body.cityName || "İstanbul").slice(0, 50),
              sanitizeNumber(body.lat, 41.0082, -90, 90),
              sanitizeNumber(body.lng, 28.9784, -180, 180),
              String(body.timezone || "Europe/Istanbul").slice(0, 50),
              sanitizeMood(body.mood),
              Math.round(sanitizeNumber(body.battery, 100, 0, 100)),
              now,
              expiresAt
            )
          ]);

          return json({
            status: "PENDING_APPROVAL",
            requestId,
            requesterToken,
            pairCode: couple.pair_code,
            expiresAt
          }, 202);
        }

        if (couple.expires_at < now) return json({ error: "Bu kodun süresi dolmuş." }, 410);

        const existingMembers = await env.DB.prepare(
          "SELECT role FROM members WHERE couple_id = ? AND revoked_at IS NULL"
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
            env.DB.prepare("UPDATE couples SET paired_at = ?, anniversary_at = COALESCE(anniversary_at, ?), unpaired_at = NULL, last_activity_at = ? WHERE id = ?")
              .bind(now, now, now, couple.id)
          ]);
        } catch (_conflictErr) {
          return json({ error: "Bu kod az önce başka biri tarafından kullanıldı." }, 409);
        }

        const dateKey = cleanDateKey(body.dateKey);
        const me = await env.DB.prepare("SELECT * FROM members WHERE device_token = ?").bind(token).first();
        const state = await buildCoupleState(env, me, dateKey);
        return json({ status: "JOINED", deviceToken: token, ...state });
      }

      // 2b) Yeniden katılma isteği durumunu sorgula (requesterToken ile doğrulanır, brute-force hız sınırı uygulanmaz)
      if (path === "/pair/rejoin/status" && request.method === "POST") {
        const body = await request.json().catch(() => ({}));
        const requestId = String(body.requestId || "").trim();
        const requesterToken = String(body.requesterToken || "").trim();
        if (!requestId || !requesterToken) {
          return json({ error: "Geçersiz yeniden katılma isteği." }, 400);
        }

        const row = await env.DB.prepare(
          "SELECT * FROM rejoin_requests WHERE id = ? AND requester_token = ?"
        ).bind(requestId, requesterToken).first();
        if (!row) return json({ error: "Yeniden katılma isteği bulunamadı." }, 404);

        if (row.status === "PENDING") {
          if (now > row.expires_at) {
            await env.DB.prepare(
              "UPDATE rejoin_requests SET status = 'CANCELLED', resolved_at = ? WHERE id = ?"
            ).bind(now, row.id).run();
            return json({ status: "EXPIRED" });
          }
          return json({
            status: "PENDING",
            requestId: row.id,
            pairCode: row.pair_code,
            expiresAt: row.expires_at
          });
        }

        if (row.status === "REJECTED") return json({ status: "REJECTED" });
        if (row.status === "CANCELLED") return json({ status: "CANCELLED" });

        if (row.status === "APPROVED") {
          if (!row.assigned_device_token || (row.resolved_at && now - row.resolved_at > REJOIN_PICKUP_GRACE_MS)) {
            await env.DB.prepare(
              "UPDATE rejoin_requests SET assigned_device_token = NULL WHERE id = ?"
            ).bind(row.id).run();
            return json({ status: "EXPIRED" });
          }

          const rejoinedMe = await env.DB.prepare(
            "SELECT * FROM members WHERE device_token = ? AND revoked_at IS NULL"
          ).bind(row.assigned_device_token).first();
          if (!rejoinedMe) return json({ status: "EXPIRED" });

          const state = await buildCoupleState(env, rejoinedMe, cleanDateKey(body.dateKey));
          return json({ status: "APPROVED", deviceToken: rejoinedMe.device_token, ...state });
        }

        return json({ status: "EXPIRED" });
      }

      // 2c) Bekleyen yeniden katılma isteğini iptal et
      if (path === "/pair/rejoin/cancel" && request.method === "POST") {
        const body = await request.json().catch(() => ({}));
        const requestId = String(body.requestId || "").trim();
        const requesterToken = String(body.requesterToken || "").trim();
        if (!requestId || !requesterToken) {
          return json({ error: "Geçersiz iptal isteği." }, 400);
        }
        await env.DB.prepare(
          "UPDATE rejoin_requests SET status = 'CANCELLED', resolved_at = ? WHERE id = ? AND requester_token = ? AND status = 'PENDING'"
        ).bind(now, requestId, requesterToken).run();
        return json({ ok: true });
      }

      // ---- Yetkili (Bearer device_token) uç noktalar ----
      const me = await getMember(env, request);
      if (!me) return json({ error: "Oturum geçersiz. Kodla yeniden bağlan." }, 401);

      // Arka plan nabız/widget istekleri ve ayrılma işlemi hariç gerçek kullanıcı yazma işlemlerinde aktiviteyi güncelle
      if (
        request.method !== "GET" &&
        path !== "/pair/unpair" &&
        !path.startsWith("/pair/rejoin/")
      ) {
        await touchCoupleActivity(env, me.couple_id, now);
      }

      // 3) Ortak durum (eş + sayaçlar + günün sorusu + geçmiş)
      if (path === "/state" && request.method === "GET") {
        const dateKey = cleanDateKey(url.searchParams.get("date"));
        const isBackground = url.searchParams.get("bg") === "1";
        return json(await buildCoupleState(env, me, dateKey, { isBackground }));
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

      // 5) Oturumdan ayrıl (diğer üye içerideyse odayı ve verileri koru, ikisi de ayrıldıysa sil)
      if (path === "/pair/unpair" && request.method === "POST") {
        await env.DB.batch([
          env.DB.prepare("UPDATE members SET revoked_at = ? WHERE device_token = ?")
            .bind(now, me.device_token),
          env.DB.prepare("DELETE FROM touch_presence WHERE couple_id = ? AND device_token = ?")
            .bind(me.couple_id, me.device_token)
        ]);
        const remaining = await env.DB.prepare(
          "SELECT COUNT(*) AS cnt FROM members WHERE couple_id = ? AND revoked_at IS NULL"
        ).bind(me.couple_id).first();
        const remainingCount = remaining?.cnt || 0;
        if (remainingCount === 0) {
          await env.DB.prepare("DELETE FROM couples WHERE id = ?").bind(me.couple_id).run();
        } else {
          await env.DB.prepare(
            "UPDATE couples SET unpaired_at = COALESCE(unpaired_at, ?), last_activity_at = COALESCE(last_activity_at, ?) WHERE id = ?"
          ).bind(now, now, me.couple_id).run();
        }
        return json({ ok: true, roomPreserved: remainingCount > 0 });
      }

      // 5b) Yeniden katılma isteğini onayla (eski token'ın içerik sahipliğini yeni token'a devret!)
      const rejoinApproveMatch = path.match(/^\/pair\/rejoin\/([^/]+)\/approve$/);
      if (rejoinApproveMatch && request.method === "POST") {
        const requestId = rejoinApproveMatch[1];
        const req = await env.DB.prepare(
          "SELECT * FROM rejoin_requests WHERE id = ? AND couple_id = ?"
        ).bind(requestId, me.couple_id).first();
        if (!req) return json({ error: "Giriş isteği bulunamadı." }, 404);
        if (req.status !== "PENDING") return json({ error: "Bu giriş isteği artık geçerli değil." }, 409);
        if (now > req.expires_at) {
          await env.DB.prepare(
            "UPDATE rejoin_requests SET status = 'CANCELLED', resolved_at = ? WHERE id = ?"
          ).bind(now, req.id).run();
          return json({ error: "Bu giriş isteğinin süresi doldu." }, 410);
        }

        const targetRole = me.role === "a" ? "b" : "a";
        const oldMember = await env.DB.prepare(
          "SELECT device_token, avatar_base64 FROM members WHERE couple_id = ? AND role = ?"
        ).bind(me.couple_id, targetRole).first();
        const newToken = makeToken();

        const statements = [
          env.DB.prepare("DELETE FROM members WHERE couple_id = ? AND role = ?")
            .bind(me.couple_id, targetRole),
          env.DB.prepare(
            "INSERT INTO members (device_token, couple_id, role, display_name, city_name, lat, lng, timezone, mood, battery, avatar_base64, updated_at, revoked_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, NULL)"
          ).bind(
            newToken,
            me.couple_id,
            targetRole,
            req.display_name,
            req.city_name,
            req.lat,
            req.lng,
            req.timezone,
            req.mood,
            req.battery,
            oldMember?.avatar_base64 || null,
            now
          )
        ];

        if (oldMember?.device_token) {
          const oldToken = oldMember.device_token;
          statements.push(
            env.DB.prepare("UPDATE daily_answers SET device_token = ? WHERE couple_id = ? AND device_token = ?")
              .bind(newToken, me.couple_id, oldToken),
            env.DB.prepare("UPDATE doodles SET device_token = ? WHERE couple_id = ? AND device_token = ?")
              .bind(newToken, me.couple_id, oldToken),
            env.DB.prepare("UPDATE nudges SET device_token = ? WHERE couple_id = ? AND device_token = ?")
              .bind(newToken, me.couple_id, oldToken),
            env.DB.prepare("UPDATE daily_photos SET device_token = ? WHERE couple_id = ? AND device_token = ?")
              .bind(newToken, me.couple_id, oldToken),
            env.DB.prepare("UPDATE voice_notes SET device_token = ? WHERE couple_id = ? AND device_token = ?")
              .bind(newToken, me.couple_id, oldToken),
            env.DB.prepare("UPDATE custom_questions SET device_token = ? WHERE couple_id = ? AND device_token = ?")
              .bind(newToken, me.couple_id, oldToken),
            env.DB.prepare("UPDATE custom_question_answers SET device_token = ? WHERE couple_id = ? AND device_token = ?")
              .bind(newToken, me.couple_id, oldToken),
            env.DB.prepare("UPDATE calendar_events SET device_token = ? WHERE couple_id = ? AND device_token = ?")
              .bind(newToken, me.couple_id, oldToken),
            env.DB.prepare("UPDATE daily_care_logs SET device_token = ? WHERE couple_id = ? AND device_token = ?")
              .bind(newToken, me.couple_id, oldToken),
            env.DB.prepare("UPDATE countdowns SET created_by = ? WHERE couple_id = ? AND created_by = ?")
              .bind(newToken, me.couple_id, oldToken),
            env.DB.prepare("UPDATE favorites SET favorited_by = ? WHERE couple_id = ? AND favorited_by = ?")
              .bind(newToken, me.couple_id, oldToken),
            env.DB.prepare("UPDATE favorite_doodles SET favorited_by = ? WHERE couple_id = ? AND favorited_by = ?")
              .bind(newToken, me.couple_id, oldToken),
            env.DB.prepare("DELETE FROM touch_presence WHERE couple_id = ? AND device_token = ?")
              .bind(me.couple_id, oldToken)
          );
        }

        statements.push(
          env.DB.prepare(
            "UPDATE rejoin_requests SET status = 'APPROVED', assigned_device_token = ?, resolved_at = ? WHERE id = ?"
          ).bind(newToken, now, req.id),
          env.DB.prepare(
            "UPDATE couples SET unpaired_at = NULL, last_activity_at = ? WHERE id = ?"
          ).bind(now, me.couple_id)
        );

        await env.DB.batch(statements);
        return json({ ok: true });
      }

      // 5c) Yeniden katılma isteğini reddet
      const rejoinRejectMatch = path.match(/^\/pair\/rejoin\/([^/]+)\/reject$/);
      if (rejoinRejectMatch && request.method === "POST") {
        const requestId = rejoinRejectMatch[1];
        await env.DB.prepare(
          "UPDATE rejoin_requests SET status = 'REJECTED', resolved_at = ? WHERE id = ? AND couple_id = ? AND status = 'PENDING'"
        ).bind(now, requestId, me.couple_id).run();
        return json({ ok: true });
      }

      // 6) Profil / şehir / ruh hali / isteğe bağlı profil fotoğrafı güncelle
      if (path === "/profile" && request.method === "POST") {
        const body = await request.json();
        const name = String(body.displayName || me.display_name).trim().slice(0, 40) || me.display_name;
        const hasAvatarField = Object.prototype.hasOwnProperty.call(body, "avatarBase64");
        let nextAvatar = me.avatar_base64 || null;
        if (hasAvatarField) {
          const parsedAvatar = sanitizeAvatarBase64(body.avatarBase64);
          if (!parsedAvatar.ok) return json({ error: parsedAvatar.error }, 400);
          nextAvatar = parsedAvatar.value;
        }
        await env.DB.prepare(
          "UPDATE members SET display_name = ?, city_name = ?, lat = ?, lng = ?, timezone = ?, mood = ?, battery = ?, avatar_base64 = ?, updated_at = ? WHERE device_token = ?"
        ).bind(
          name,
          String(body.cityName || me.city_name).slice(0, 50),
          sanitizeNumber(body.lat, me.lat, -90, 90),
          sanitizeNumber(body.lng, me.lng, -180, 180),
          String(body.timezone || me.timezone).slice(0, 50),
          sanitizeMood(body.mood || me.mood),
          Math.round(sanitizeNumber(body.battery, me.battery, 0, 100)),
          nextAvatar,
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
        const rawEndAt = body.endAt === null || body.endAt === undefined ? null : Number(body.endAt);
        const endAt = rawEndAt !== null && Number.isFinite(rawEndAt) && rawEndAt > targetAt ? Math.round(rawEndAt) : null;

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
            "INSERT INTO countdowns (id, couple_id, title, event_type, target_at, end_at, is_primary, note, created_by, created_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)"
          ).bind(
            id,
            me.couple_id,
            title,
            type,
            Math.round(targetAt),
            endAt,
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
        const favRow = await env.DB.prepare(
          "SELECT doodle_id FROM favorite_doodles WHERE couple_id = ? AND doodle_id = ?"
        ).bind(me.couple_id, row.id).first();
        return json({
          doodle: {
            id: row.id,
            senderName: row.sender_name,
            isMine: row.device_token === me.device_token,
            imageBase64: row.image_base64,
            note: row.note || "",
            createdAt: row.created_at,
            isFavorite: Boolean(favRow)
          }
        });
      }

      // 12b) Çiftin son çizimlerini + tüm favori çizimlerini getir
      if (path === "/doodles" && request.method === "GET") {
        const rows = await env.DB.prepare(
          "SELECT id, device_token, sender_name, image_base64, note, created_at FROM doodles WHERE couple_id = ? ORDER BY created_at DESC LIMIT 24"
        ).bind(me.couple_id).all();
        const favRes = await env.DB.prepare(
          "SELECT doodle_id FROM favorite_doodles WHERE couple_id = ?"
        ).bind(me.couple_id).all();
        const favSet = new Set((favRes.results || []).map((r) => r.doodle_id));
        return json({
          doodles: (rows.results || []).map((row) => ({
            id: row.id,
            senderName: row.sender_name,
            isMine: row.device_token === me.device_token,
            imageBase64: row.image_base64,
            note: row.note || "",
            createdAt: row.created_at,
            isFavorite: favSet.has(row.id)
          }))
        });
      }

      // 13) Yeni çizim & not gönder (son 8 çizim + tüm favori çizimler korunur)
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
            "DELETE FROM doodles WHERE couple_id = ? AND id NOT IN (SELECT id FROM doodles WHERE couple_id = ? ORDER BY created_at DESC LIMIT 8) AND id NOT IN (SELECT doodle_id FROM favorite_doodles WHERE couple_id = ?)"
          ).bind(me.couple_id, me.couple_id, me.couple_id)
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

      // 20) Fotoğraf / Sesli Not / Çizim favori aç/kapat
      if (path === "/favorites/toggle" && request.method === "POST") {
        const body = await request.json();
        const itemType = String(body.itemType || "").toUpperCase();
        const itemId = String(body.itemId || "").trim();
        if ((itemType !== "PHOTO" && itemType !== "VOICE" && itemType !== "DOODLE") || !itemId) {
          return json({ error: "Geçersiz favori isteği." }, 400);
        }

        if (itemType === "DOODLE") {
          const exists = await env.DB.prepare(
            "SELECT id FROM doodles WHERE id = ? AND couple_id = ?"
          ).bind(itemId, me.couple_id).first();
          if (!exists) return json({ error: "Çizim bulunamadı." }, 404);

          const existingFav = await env.DB.prepare(
            "SELECT doodle_id FROM favorite_doodles WHERE couple_id = ? AND doodle_id = ?"
          ).bind(me.couple_id, itemId).first();

          if (existingFav) {
            await env.DB.prepare(
              "DELETE FROM favorite_doodles WHERE couple_id = ? AND doodle_id = ?"
            ).bind(me.couple_id, itemId).run();
            return json({ itemType, itemId, isFavorite: false });
          }

          await env.DB.prepare(
            "INSERT INTO favorite_doodles (couple_id, doodle_id, favorited_by, created_at) VALUES (?, ?, ?, ?)"
          ).bind(me.couple_id, itemId, me.device_token, now).run();
          return json({ itemType, itemId, isFavorite: true });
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
        const [nudgeRow, doodleRow, photoRow, voiceRow, customQRow, touchRow, calendarRow, rejoinRow] = await env.DB.batch([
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
          ).bind(me.couple_id),
          env.DB.prepare(
            "SELECT display_name, is_holding, hold_started_at, updated_at FROM touch_presence WHERE couple_id = ? AND device_token <> ? LIMIT 1"
          ).bind(me.couple_id, me.device_token),
          env.DB.prepare(
            "SELECT id, device_token, created_by_name, title, start_date, category, created_at FROM calendar_events WHERE couple_id = ? ORDER BY created_at DESC LIMIT 1"
          ).bind(me.couple_id),
          env.DB.prepare(
            "SELECT id, pair_code, display_name, city_name, mood, created_at, expires_at FROM rejoin_requests WHERE couple_id = ? AND status = 'PENDING' AND expires_at > ? ORDER BY created_at DESC LIMIT 1"
          ).bind(me.couple_id, now)
        ]);
        const n = nudgeRow.results?.[0] || null;
        const d = doodleRow.results?.[0] || null;
        const p = photoRow.results?.[0] || null;
        const v = voiceRow.results?.[0] || null;
        const q = customQRow.results?.[0] || null;
        const t = touchRow.results?.[0] || null;
        const c = calendarRow.results?.[0] || null;
        const r = rejoinRow.results?.[0] || null;
        const touchActive = Boolean(t && t.is_holding === 1 && now - t.updated_at <= TOUCH_NOTIFY_WINDOW_MS);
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
            : null,
          activeTouch: touchActive
            ? { senderName: t.display_name, holdStartedAt: t.hold_started_at, updatedAt: t.updated_at, isMine: false }
            : null,
          latestCalendarEvent: c
            ? { id: c.id, isMine: c.device_token === me.device_token, senderName: c.created_by_name, title: c.title, startDateKey: c.start_date, category: c.category || "DATE_PLAN", createdAt: c.created_at }
            : null,
          pendingRejoinRequest: r ? mapPendingRejoinRequest(r) : null
        });
      }

      // 25) Eş zamanlı basılı tutma (Birlikte Dokun) — imleç koordinatı & yakınlık eşleşmesi
      if (path === "/touch" && (request.method === "POST" || request.method === "GET")) {
        if (request.method === "POST") {
          const body = await request.json().catch(() => ({}));
          const isHolding = body.isHolding === true ? 1 : 0;
          const posX = sanitizeNumber(body.x, 0.5, 0, 1);
          const posY = sanitizeNumber(body.y, 0.5, 0, 1);
          const existing = await env.DB.prepare(
            "SELECT is_holding, hold_started_at, updated_at FROM touch_presence WHERE couple_id = ? AND device_token = ?"
          ).bind(me.couple_id, me.device_token).first();

          let holdStartedAt = 0;
          if (isHolding === 1) {
            const wasActive = existing && existing.is_holding === 1 && now - existing.updated_at <= TOUCH_HOLD_LEASE_MS && existing.hold_started_at > 0;
            holdStartedAt = wasActive ? existing.hold_started_at : now;
          }

          await env.DB.prepare(
            "INSERT INTO touch_presence (couple_id, device_token, display_name, is_holding, hold_started_at, pos_x, pos_y, updated_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?) ON CONFLICT(couple_id, device_token) DO UPDATE SET display_name = excluded.display_name, is_holding = excluded.is_holding, hold_started_at = excluded.hold_started_at, pos_x = excluded.pos_x, pos_y = excluded.pos_y, updated_at = excluded.updated_at"
          ).bind(me.couple_id, me.device_token, me.display_name, isHolding, holdStartedAt, posX, posY, now).run();
        }

        const rows = await env.DB.prepare(
          "SELECT device_token, display_name, is_holding, hold_started_at, pos_x, pos_y, updated_at FROM touch_presence WHERE couple_id = ?"
        ).bind(me.couple_id).all();
        let myHolding = false;
        let myHasPosition = false;
        let myX = 0.5;
        let myY = 0.5;
        let partnerHolding = false;
        let partnerHasPosition = false;
        let partnerX = 0.5;
        let partnerY = 0.5;
        let partnerName = null;
        let partnerHoldStartedAt = 0;
        for (const r of rows.results || []) {
          const active = r.is_holding === 1 && now - r.updated_at <= TOUCH_HOLD_LEASE_MS;
          const rx = sanitizeNumber(r.pos_x, 0.5, 0, 1);
          const ry = sanitizeNumber(r.pos_y, 0.5, 0, 1);
          if (r.device_token === me.device_token) {
            myHasPosition = true;
            myHolding = active;
            myX = rx;
            myY = ry;
          } else {
            partnerHasPosition = true;
            partnerHolding = active;
            partnerX = rx;
            partnerY = ry;
            partnerName = r.display_name || null;
            partnerHoldStartedAt = active ? r.hold_started_at : 0;
          }
        }
        const bothHolding = myHolding && partnerHolding;
        const distance = Math.hypot(myX - partnerX, myY - partnerY);
        const isMatched = bothHolding && distance <= TOUCH_MATCH_DISTANCE;
        return json({
          myHolding,
          myHasPosition,
          myX,
          myY,
          partnerHolding,
          partnerHasPosition,
          partnerX,
          partnerY,
          bothHolding,
          isMatched,
          partnerName,
          partnerHoldStartedAt,
          serverTime: now
        });
      }

      // 26) Ortak Takvim CRUD uç noktaları
      if (path === "/calendar" && request.method === "POST") {
        const body = await request.json().catch(() => ({}));
        const parsed = parseCalendarPayload(body, me);
        if (parsed.error) return json({ error: parsed.error }, 400);

        const id = crypto.randomUUID();
        await env.DB.prepare(
          "INSERT INTO calendar_events (id, couple_id, device_token, created_by_name, title, description, location, start_date, end_date, start_time_min, end_time_min, is_all_day, category, owner_role, availability, recurrence, is_completed, created_at, updated_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 0, ?, ?)"
        ).bind(
          id, me.couple_id, me.device_token, me.display_name,
          parsed.title, parsed.description, parsed.location,
          parsed.startDate, parsed.endDate, parsed.startTimeMin, parsed.endTimeMin,
          parsed.isAllDay, parsed.category, parsed.ownerRole, parsed.availability, parsed.recurrence,
          now, now
        ).run();

        const created = await env.DB.prepare(
          "SELECT * FROM calendar_events WHERE id = ? AND couple_id = ?"
        ).bind(id, me.couple_id).first();
        return json({ event: mapCalendarEvent(created, me) }, 201);
      }

      const calToggleMatch = path.match(/^\/calendar\/([^/]+)\/toggle$/);
      if (calToggleMatch && request.method === "POST") {
        const eventId = calToggleMatch[1];
        const row = await env.DB.prepare(
          "SELECT id, is_completed FROM calendar_events WHERE id = ? AND couple_id = ?"
        ).bind(eventId, me.couple_id).first();
        if (!row) return json({ error: "Etkinlik bulunamadı." }, 404);
        const nextVal = row.is_completed === 1 ? 0 : 1;
        await env.DB.prepare(
          "UPDATE calendar_events SET is_completed = ?, updated_at = ? WHERE id = ? AND couple_id = ?"
        ).bind(nextVal, now, eventId, me.couple_id).run();
        return json({ id: eventId, isCompleted: nextVal === 1 });
      }

      const calItemMatch = path.match(/^\/calendar\/([^/]+)$/);
      if (calItemMatch && request.method === "PUT") {
        const eventId = calItemMatch[1];
        const existing = await env.DB.prepare(
          "SELECT id FROM calendar_events WHERE id = ? AND couple_id = ?"
        ).bind(eventId, me.couple_id).first();
        if (!existing) return json({ error: "Etkinlik bulunamadı." }, 404);

        const body = await request.json().catch(() => ({}));
        const parsed = parseCalendarPayload(body, me);
        if (parsed.error) return json({ error: parsed.error }, 400);

        await env.DB.prepare(
          "UPDATE calendar_events SET title = ?, description = ?, location = ?, start_date = ?, end_date = ?, start_time_min = ?, end_time_min = ?, is_all_day = ?, category = ?, owner_role = ?, availability = ?, recurrence = ?, updated_at = ? WHERE id = ? AND couple_id = ?"
        ).bind(
          parsed.title, parsed.description, parsed.location,
          parsed.startDate, parsed.endDate, parsed.startTimeMin, parsed.endTimeMin,
          parsed.isAllDay, parsed.category, parsed.ownerRole, parsed.availability, parsed.recurrence,
          now, eventId, me.couple_id
        ).run();

        const updated = await env.DB.prepare(
          "SELECT * FROM calendar_events WHERE id = ? AND couple_id = ?"
        ).bind(eventId, me.couple_id).first();
        return json({ event: mapCalendarEvent(updated, me) });
      }

      if (calItemMatch && request.method === "DELETE") {
        const eventId = calItemMatch[1];
        await env.DB.prepare(
          "DELETE FROM calendar_events WHERE id = ? AND couple_id = ?"
        ).bind(eventId, me.couple_id).run();
        return json({ ok: true });
      }

      // 27) Günlük yemek (öğün) ve su takibi kaydet (çift başına en güncel 30 günlük satır tutulur)
      if (path === "/care" && request.method === "POST") {
        const body = await request.json().catch(() => ({}));
        const dateKey = cleanDateKey(body.dateKey);
        const breakfastAt = sanitizeOptionalEpoch(body.breakfastAt);
        const lunchAt = sanitizeOptionalEpoch(body.lunchAt);
        const dinnerAt = sanitizeOptionalEpoch(body.dinnerAt);
        const legacySnackAt = sanitizeOptionalEpoch(body.snackAt);
        const snackTimes = Array.isArray(body.snackTimes)
          ? sanitizeTimeList(body.snackTimes)
          : (legacySnackAt ? [legacySnackAt] : []);
        const snackAt = snackTimes.length > 0 ? snackTimes[snackTimes.length - 1] : null;
        const waterTimes = sanitizeTimeList(body.waterTimes);

        await env.DB.batch([
          env.DB.prepare(
            "INSERT INTO daily_care_logs (couple_id, date_key, device_token, breakfast_at, lunch_at, dinner_at, snack_at, snack_times_json, water_times_json, updated_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?) ON CONFLICT(couple_id, date_key, device_token) DO UPDATE SET breakfast_at = excluded.breakfast_at, lunch_at = excluded.lunch_at, dinner_at = excluded.dinner_at, snack_at = excluded.snack_at, snack_times_json = excluded.snack_times_json, water_times_json = excluded.water_times_json, updated_at = excluded.updated_at"
          ).bind(
            me.couple_id,
            dateKey,
            me.device_token,
            breakfastAt,
            lunchAt,
            dinnerAt,
            snackAt,
            JSON.stringify(snackTimes),
            JSON.stringify(waterTimes),
            now
          ),
          env.DB.prepare(
            "DELETE FROM daily_care_logs WHERE couple_id = ? AND rowid NOT IN (SELECT rowid FROM daily_care_logs WHERE couple_id = ? ORDER BY date_key DESC, updated_at DESC LIMIT 30)"
          ).bind(me.couple_id, me.couple_id)
        ]);

        const todayCare = await buildDailyCareState(env, me.couple_id, me.device_token, dateKey);
        return json({ ok: true, todayCare });
      }

      return json({ error: "Uç nokta bulunamadı." }, 404);
    } catch (err) {
      return json({ error: "Sunucu hatası", detail: String(err?.message || err) }, 500);
    }
  },

  async scheduled(_controller, env, ctx) {
    ctx.waitUntil(purgeInactiveEndedCouples(env, Date.now()));
  }
};
