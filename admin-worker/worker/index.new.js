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
          versions(env),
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

      if (path === '/api/publish' && request.method === 'POST') {
        const me = await whoami(request, env);
        if (!me) return json({ error: 'unauthenticated' }, 401);
        if (!me.admin) return json({ error: 'forbidden' }, 403);
        const body = await request.json().catch(() => null);
        const code = Number(body && body.version_code);
        if (!Number.isInteger(code) || code <= 0) return json({ error: 'bad_version_code' }, 400);
        const row = await sb(`/rest/v1/app_versions?select=*&version_code=eq.${code}&limit=1`, env).then((r) => r.json());
        if (!row || !row.length) return json({ error: 'no_such_version' }, 404);
        // Deactivate the others first, then activate this one: one active row, always.
        const off = await sb('/rest/v1/app_versions?is_active=eq.true', env, {
          method: 'PATCH',
          body: JSON.stringify({ is_active: false }),
          headers: { Prefer: 'return=minimal' },
        });
        if (!off.ok) return json({ error: 'deactivate_failed', status: off.status }, 502);
        const on = await sb(`/rest/v1/app_versions?version_code=eq.${code}`, env, {
          method: 'PATCH',
          body: JSON.stringify({ is_active: true }),
          headers: { Prefer: 'return=representation' },
        });
        if (!on.ok) return json({ error: 'activate_failed', status: on.status }, 502);
        const rows = await on.json();
        return json({ ok: true, active: rows[0] });
      }

      // Anything else is the panel itself. Its files live in R2 and are served through the CDN
      // worker, so a design change ships without touching this script; anything the CDN does not
      // hold falls back to the assets bound to this worker.
      const assetPath = new URL(request.url).pathname.replace(/^\/+/, '') || 'index.html';
      const viaCdn = await env.CDN.fetch(new Request('https://cdn.pharmadex.workers.dev/admin/' + assetPath, request));
      if (viaCdn.ok) return viaCdn;
      return env.ASSETS.fetch(request);
    } catch (e) {
      return json({ error: 'server_error', detail: String(e && e.message ? e.message : e) }, 500);
    }
  },
};
