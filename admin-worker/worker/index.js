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
      ...(init.headers || {}),
    },
  });
  return r;
}

/** The signed-in account, or null. Verifies the token with Supabase, never trusting the client. */
async function whoami(request, env) {
  const auth = request.headers.get('authorization') || '';
  const token = auth.startsWith('Bearer ') ? auth.slice(7) : '';
  if (!token) return null;
  const r = await sb('/auth/v1/user', env, { token });
  if (!r.ok) return null;
  const u = await r.json();
  if (!u || !u.email) return null;
  return { email: u.email, id: u.id, admin: String(u.email).toLowerCase() === String(env.ADMIN_EMAIL).toLowerCase() };
}

async function versions(env, limit = 12) {
  const r = await sb(`/rest/v1/app_versions?select=*&order=version_code.desc&limit=${limit}`, env);
  if (!r.ok) throw new Error('versions ' + r.status);
  return await r.json();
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

export default {
  async fetch(request, env) {
    const url = new URL(request.url);
    const path = url.pathname.replace(/\/$/, '');

    try {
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
