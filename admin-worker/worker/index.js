// admin.pharmadex.workers.dev — the app's own admin, reading the app's own data.
//
// Nothing here keeps a second copy of anything: versions come from the app_versions table the app
// reads, the packs come from the same .version.txt files the app downloads, prices from the same
// prices.json, and the catalogue counts from the same shards. A change made here is a change to
// that one source, which is the whole point of the panel (owner, 24 Dec 2026).

// The app asks for <key>.version.txt at the CDN root (DeviceDb.Part.versionUrl), so the admin asks
// for exactly the same files - not a guessed ".v1." name, which answered 404 (24 Dec 2026).
const VERSION_FILES = [
  ['medicines', 'medicines.version.txt', 'Medicine data'],
  ['leaflets', 'leaflets.version.txt', 'Leaflet text'],
  ['interactions', 'interactions.version.txt', 'Interactions'],
  ['doses', 'doses.version.txt', 'Dose rules'],
  ['prices', 'prices.version.txt', 'Prices'],
];

import { inspectApk } from './apk.js';

const json = (body, status = 200, extra = {}) =>
  new Response(JSON.stringify(body), {
    status,
    headers: { 'content-type': 'application/json; charset=utf-8', 'cache-control': 'no-store', ...extra },
  });

async function sb(path, env, init = {}) {
  const r = await fetch(env.USERS_SB + path, {
    ...init,
    headers: {
      apikey: env.USERS_KEY,
      Authorization: 'Bearer ' + (init.token || env.USERS_KEY),
      'content-type': 'application/json',
      // Every admin RPC runs admin_need(), which resolves the caller through admin_account_id():
      // a Supabase session or a panel token in x-panel-token, and nothing else. The panel has its own
      // password, not a Supabase session, so without this header every admin RPC answers FORBIDDEN
      // (the function's own comment names that bug, 24 Dec 2026). The token is a Worker secret; its
      // sha256 is the row in admin_panel_sessions, so revoking is deleting that row.
      ...(env.PANEL_TOKEN ? { 'x-panel-token': env.PANEL_TOKEN } : {}),
      ...(init.headers || {}),
    },
  });
  return r;
}

// ---- who is signed in ------------------------------------------------------------------------
//
// The panel's own sign-in, off Supabase (owner, 30 Dec 2026). One admin password, held as a PBKDF2
// hash in the bucket - not in the source, not in a chat - and a signed, HttpOnly cookie that says
// who is signed in. Nothing here asks Supabase who the user is, so the panel opens even while the
// app's project is answering 401.

const AUTH_KEY = 'admin/auth.json';
const COOKIE = 'pd_session';
const SESSION_MS = 7 * 24 * 60 * 60 * 1000;

const enc = new TextEncoder();
const b64url = (bytes) =>
  btoa(String.fromCharCode(...new Uint8Array(bytes))).replace(/\+/g, '-').replace(/\//g, '_').replace(/=+$/, '');
const unb64url = (s) => Uint8Array.from(atob(s.replace(/-/g, '+').replace(/_/g, '/')), (c) => c.charCodeAt(0));

async function pbkdf2(password, salt, iterations = 150000) {
  const key = await crypto.subtle.importKey('raw', enc.encode(password), 'PBKDF2', false, ['deriveBits']);
  const bits = await crypto.subtle.deriveBits({ name: 'PBKDF2', salt, iterations, hash: 'SHA-256' }, key, 256);
  return new Uint8Array(bits);
}

async function readAuth(env) {
  const obj = await env.RELEASES.get(AUTH_KEY);
  return obj ? await obj.json() : null;
}

async function writeAuth(env, record) {
  await env.RELEASES.put(AUTH_KEY, JSON.stringify(record), {
    httpMetadata: { contentType: 'application/json', cacheControl: 'no-store' },
  });
}

function cookieValue(request) {
  const raw = request.headers.get('cookie') || '';
  for (const part of raw.split(';')) {
    const [k, ...rest] = part.trim().split('=');
    if (k === COOKIE) return rest.join('=');
  }
  return '';
}

async function sign(payload, env) {
  const key = await crypto.subtle.importKey('raw', enc.encode(env.SESSION_SECRET || 'unset'), { name: 'HMAC', hash: 'SHA-256' }, false, ['sign']);
  const sig = await crypto.subtle.sign('HMAC', key, enc.encode(payload));
  return b64url(sig);
}

async function makeSession(env) {
  const payload = b64url(enc.encode(JSON.stringify({ sub: 'admin', exp: Date.now() + SESSION_MS })));
  return payload + '.' + (await sign(payload, env));
}

async function sessionOk(token, env) {
  if (!token || !token.includes('.')) return false;
  const [payload, sig] = token.split('.');
  if ((await sign(payload, env)) !== sig) return false;
  try {
    const data = JSON.parse(new TextDecoder().decode(unb64url(payload)));
    return data.sub === 'admin' && Number(data.exp) > Date.now();
  } catch (e) {
    return false;
  }
}

function sessionCookie(token) {
  return COOKIE + '=' + token + '; HttpOnly; Secure; SameSite=Lax; Path=/; Max-Age=' + Math.floor(SESSION_MS / 1000);
}

/** The signed-in account, or null. Reads our own cookie; no token, no Supabase. */
async function whoami(request, env) {
  if (!(await sessionOk(cookieValue(request), env))) return null;
  return { email: env.ADMIN_EMAIL || 'admin', admin: true };
}

async function packStates(env) {
  const out = [];
  for (const [key, file, label] of VERSION_FILES) {
    let version = null;
    let error = null;
    try {
      const r = await env.CDN.fetch('https://cdn.pharmadex.workers.dev/' + file);
      if (r.ok) {
        const t = (await r.text()).trim();
        version = /^\d+$/.test(t) ? t : (JSON.parse(t).version ?? t);
      } else error = 'http ' + r.status;
    } catch (e) {
      error = String(e && e.message ? e.message : e);
    }
    out.push({ key, label, file, version, error });
  }
  return out;
}

async function priceInfo(env) {
  const r = await env.CDN.fetch('https://cdn.pharmadex.workers.dev/prices.json');
  if (!r.ok) throw new Error('prices ' + r.status);
  const d = await r.json();
  const map = d.prices || d;
  return { version: d.version ?? null, count: Object.keys(map).length };
}

// ---- the release manifest -------------------------------------------------------------------
//
// versions.json in the CDN bucket is the only thing a phone reads to decide whether there is an
// update (owner, 30 Dec 2026: updates come from our own platform, not Supabase). Publishing here
// writes that file and puts the APK beside it, so the panel and the app share one source and there
// is no row anywhere in the path.

const MANIFEST_KEY = 'versions.json';
const APK_PREFIX = 'releases/';

async function readManifest(env) {
  const obj = await env.RELEASES.get(MANIFEST_KEY);
  if (!obj) return [];
  const text = await obj.text();
  const parsed = JSON.parse(text);
  const list = Array.isArray(parsed) ? parsed : parsed.versions || [];
  return list.filter((v) => v && Number.isFinite(Number(v.version_code)));
}

function activeOf(list) {
  return list.find((v) => v.is_active) || null;
}

/** Writes the manifest with exactly one active entry - guard 2, enforced here and not only on screen. */
async function writeManifest(env, list) {
  const active = list.filter((v) => v.is_active);
  if (active.length !== 1) throw new Error('manifest_active_count_' + active.length);
  await env.RELEASES.put(MANIFEST_KEY, JSON.stringify(list), {
    httpMetadata: { contentType: 'application/json; charset=utf-8', cacheControl: 'public, max-age=60' },
  });
  return active[0];
}

// ---- sections ---------------------------------------------------------------------------------
//
// The panel's data sections, defined once on the server. The browser never holds the project key
// and never calls Supabase itself; it asks for a section and gets either rows or that section's
// own error, so a section that cannot read today says so by itself.

const SECTIONS = {
  users: { rpc: 'admin_users', args: [{ p_limit: 50, p_offset: 0 }, { p_limit: 50 }, {}] },
  verification: { rpc: 'admin_verifications', args: [{ p_limit: 50, p_offset: 0 }, {}] },
  community: { rpc: 'admin_community_list', args: [{ p_limit: 50, p_offset: 0 }, {}] },
  ratings: { rpc: 'admin_ratings', args: [{ p_limit: 50, p_offset: 0 }, {}] },
  moderators: { rpc: 'admin_grants', args: [{}, { p_limit: 50 }] },
  notifications: { rpc: 'admin_notif_plans', args: [{}, { p_limit: 50 }] },
  errors: { rpc: 'admin_error_reports', args: [{ p_limit: 50 }, {}] },
  audit: { rpc: 'admin_audit_list', args: [{ p_limit: 50 }, {}] },
  codes: { rpc: 'admin_codes_list', args: [{}, { p_limit: 50 }] },
  slides: { table: 'home_slides', order: 'id' },
  pulse: { table: 'product_price_summary', order: 'product_id' },
};

function rowsOf(body) {
  if (Array.isArray(body)) return body;
  if (body && typeof body === 'object') {
    for (const k of ['rows', 'data', 'result', 'items']) if (Array.isArray(body[k])) return body[k];
    return [body];
  }
  return [];
}

async function sbTable(env, def) {
  const r = await sb(`/rest/v1/${def.table}?select=*&limit=50&order=${def.order || 'id'}`, env);
  const body = await r.json().catch(() => null);
  if (!r.ok) throw new Error((body && (body.message || body.hint)) || 'http ' + r.status);
  return rowsOf(body);
}

async function sbRpc(env, def) {
  let last = null;
  for (const args of def.args || [{}]) {
    const r = await sb('/rest/v1/rpc/' + def.rpc, env, { method: 'POST', body: JSON.stringify(args) });
    const body = await r.json().catch(() => null);
    if (r.ok) return rowsOf(body);
    last = new Error((body && (body.message || body.hint)) || 'http ' + r.status);
    if (r.status !== 404 && r.status !== 400) break;
  }
  throw last || new Error('unavailable');
}

export default {
  async fetch(request, env) {
    const url = new URL(request.url);
    const path = url.pathname.replace(/\/$/, '');

    try {
      // The panel's own sign-in. First run has no password yet, so the screen offers to set one;
      // that window is closed by a setup token the owner holds, and closes for good once a password
      // exists.
      if (path === '/api/setup-state') {
        const auth = await readAuth(env);
        return json({ needsSetup: !auth, email: env.ADMIN_EMAIL || 'admin' });
      }

      if (path === '/api/login' && request.method === 'POST') {
        const body = await request.json().catch(() => ({}));
        const password = String(body.password || '');
        if (password.length < 8) return json({ error: 'password_too_short' }, 400);
        const auth = await readAuth(env);
        if (!auth) {
          if (String(body.setup_token || '') !== String(env.SETUP_TOKEN || '\u0000')) {
            return json({ error: 'setup_token_required' }, 403);
          }
          const salt = crypto.getRandomValues(new Uint8Array(16));
          const hash = await pbkdf2(password, salt);
          await writeAuth(env, { salt: b64url(salt), hash: b64url(hash), iterations: 150000, set_at: new Date().toISOString() });
          const token = await makeSession(env);
          return json({ ok: true, created: true, me: { email: env.ADMIN_EMAIL || 'admin', admin: true } }, 200, {
            'set-cookie': sessionCookie(token),
          });
        }
        const salt = unb64url(auth.salt);
        const hash = await pbkdf2(password, salt, Number(auth.iterations) || 150000);
        if (b64url(hash) !== auth.hash) return json({ error: 'wrong_password' }, 401);
        const token = await makeSession(env);
        return json({ ok: true, me: { email: env.ADMIN_EMAIL || 'admin', admin: true } }, 200, {
          'set-cookie': sessionCookie(token),
        });
      }

      if (path === '/api/logout' && request.method === 'POST') {
        return json({ ok: true }, 200, { 'set-cookie': COOKIE + '=; HttpOnly; Secure; SameSite=Lax; Path=/; Max-Age=0' });
      }

      if (path.startsWith('/api/section/')) {
        const me = await whoami(request, env);
        if (!me) return json({ error: 'unauthenticated' }, 401);
        const id = path.slice('/api/section/'.length);
        const def = SECTIONS[id];
        if (!def) return json({ error: 'unknown_section' }, 404);
        // One section's source being down must not take the panel with it: the answer carries the
        // section's own state, and the screen prints that instead of an empty table.
        try {
          const rows = def.table ? await sbTable(env, def) : await sbRpc(env, def);
          return json({ ok: true, section: id, rows, count: rows.length, source: def.table ? 'table:' + def.table : 'rpc:' + def.rpc });
        } catch (e) {
          return json({ ok: false, section: id, error: String(e && e.message ? e.message : e), source: def.table ? 'table:' + def.table : 'rpc:' + def.rpc });
        }
      }

      // Create an invite code from the panel. The owner's rule (31 Dec 2026) is that codes are made
      // on the platform, so this goes through the same admin RPC the list uses and never through SQL.
      // The RPC validates kind, tier, max_uses, plan_days and count itself and raises on bad input;
      // its message is passed back so the panel can say what was wrong.
      if (path === '/api/codes/create' && request.method === 'POST') {
        const me = await whoami(request, env);
        if (!me) return json({ error: 'unauthenticated' }, 401);
        const b = await request.json().catch(() => ({}));
        const args = {
          p_kind: String(b.kind || 'public'),
          p_tier: String(b.tier || ''),
          p_code: String(b.code || ''),
          p_max_uses: Number(b.max_uses || 1),
          p_plan_days: Number(b.plan_days || 30),
          p_expires_at: b.expires_at ? String(b.expires_at) : null,
          p_count: Number(b.count || 1),
          p_note: b.note ? String(b.note) : null,
        };
        try {
          const rows = await sbRpc(env, { rpc: 'admin_codes_create', args: [args] });
          return json({ ok: true, rows });
        } catch (e) {
          return json({ ok: false, error: String(e && e.message ? e.message : e) }, 400);
        }
      }

      if (path === '/api/me') {
        const me = await whoami(request, env);
        return me ? json(me) : json({ error: 'unauthenticated' }, 401);
      }

      if (path === '/api/summary') {
        const me = await whoami(request, env);
        if (!me) return json({ error: 'unauthenticated' }, 401);
        const [v, packs, prices, summaryAsset] = await Promise.all([
          readManifest(env).catch(() => []),
          packStates(env),
          priceInfo(env).catch((e) => ({ error: String(e.message || e) })),
          env.ASSETS.fetch(new Request('https://assets.local/catalog-summary.json')).then((r) => r.json()),
        ]);
        return json({
          me,
          versions: v,
          active: v.find((x) => x.is_active) || null,
          packs,
          prices,
          catalog: summaryAsset,
        });
      }

      if (path === '/api/releases' && request.method === 'GET') {
        const me = await whoami(request, env);
        if (!me) return json({ error: 'unauthenticated' }, 401);
        const list = await readManifest(env);
        return json({ entries: list, active: activeOf(list) });
      }

      // Reads an uploaded APK without publishing it, so the screen can show the file's own version
      // code and signature the moment it is dropped, instead of after the release is already out.
      if (path === '/api/releases/inspect' && request.method === 'POST') {
        const me = await whoami(request, env);
        if (!me) return json({ error: 'unauthenticated' }, 401);
        if (!me.admin) return json({ error: 'forbidden' }, 403);
        const form = await request.formData().catch(() => null);
        const file = form && form.get('apk');
        if (!file || typeof file === 'string') return json({ error: 'no_apk' }, 400);
        try {
          const apk = await inspectApk(await file.arrayBuffer());
          return json(apk);
        } catch (e) {
          return json({ error: 'apk_rejected', detail: String(e && e.message ? e.message : e) }, 400);
        }
      }

      if (path === '/api/releases' && request.method === 'POST') {
        const me = await whoami(request, env);
        if (!me) return json({ error: 'unauthenticated' }, 401);
        if (!me.admin) return json({ error: 'forbidden' }, 403);

        const form = await request.formData().catch(() => null);
        const file = form && form.get('apk');
        if (!file || typeof file === 'string') return json({ error: 'no_apk' }, 400);
        const notesAr = String((form.get('notes_ar') || '')).trim();
        const notesEn = String((form.get('notes_en') || '')).trim();
        if (!notesAr || !notesEn) return json({ error: 'notes_required' }, 400);

        // The file's own facts, read from the bytes: never the publisher's word for them.
        let apk;
        try {
          apk = await inspectApk(await file.arrayBuffer());
        } catch (e) {
          return json({ error: 'apk_rejected', detail: String(e && e.message ? e.message : e) }, 400);
        }
        const versionName = String((form.get('version_name') || apk.versionName || '')).trim();
        if (!versionName) return json({ error: 'no_version_name' }, 400);

        const list = await readManifest(env);
        const head = activeOf(list) || list[0] || null;
        const highest = list.reduce((m, v) => Math.max(m, Number(v.version_code) || 0), 0);

        // Guard 1: a release has to move forward. The typed code is ignored; the file's code decides.
        if (head && apk.versionCode <= Number(head.version_code)) {
          return json(
            { error: 'version_code_not_ahead', detail: { file: apk.versionCode, active: Number(head.version_code) } },
            409,
          );
        }
        if (apk.versionCode <= highest) {
          return json({ error: 'version_code_already_published', detail: { file: apk.versionCode, highest } }, 409);
        }

        const key = APK_PREFIX + 'pharmadex-' + versionName + '.apk';
        await env.RELEASES.put(key, file, {
          httpMetadata: { contentType: 'application/vnd.android.package-archive' },
        });

        const entry = {
          version_code: apk.versionCode,
          version_name: versionName,
          sha256: apk.sha256,
          size_bytes: apk.size,
          apk_url: 'https://cdn.pharmadex.workers.dev/' + key,
          is_active: true,
          notes_en: notesEn,
          notes_ar: notesAr,
        };
        const next = [entry, ...list.map((v) => ({ ...v, is_active: false }))];
        const active = await writeManifest(env, next);

        // Read the manifest back through the CDN the app itself uses, so a publish that did not
        // reach the edge is reported as a failure instead of as a release.
        let served = null;
        try {
          const r = await env.CDN.fetch('https://cdn.pharmadex.workers.dev/versions.json?check=' + apk.versionCode);
          if (r.ok) {
            const back = await r.json();
            const rows = Array.isArray(back) ? back : back.versions || [];
            served = rows.some((v) => Number(v.version_code) === apk.versionCode && v.is_active);
          }
        } catch (e) {
          served = null;
        }

        return json({ ok: true, active, entry, served, signature: { v1: apk.v1, v2: apk.v2 } });
      }

      // Anything else is the panel itself.
      return env.ASSETS.fetch(request);
    } catch (e) {
      return json({ error: 'server_error', detail: String(e && e.message ? e.message : e) }, 500);
    }
  },
};
