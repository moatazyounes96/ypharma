// pharmadex-biocides: live antiseptic (biocide) prices from Lotus Pharmacy.
// GET /biocides?name=<catalog name>&size=<pack size text, optional>
// Returns one live offer per source, each carrying the time it was read.
// Lotus answers plain requests: its search page lists product slugs, and every product page carries
// schema.org Product JSON (name, price, currency, availability, image), so nothing is scraped by guesswork.
// Seif is not here: it answers plain requests with Cloudflare's challenge, so Seif rows stay dated snapshots
// in the pharmacy_prices table and the app shows their checked date next to the price.
const UA = 'pharmadex-price-sync/1.0';
const LOTUS = 'https://www.lotusonline.com';
const cors = { 'access-control-allow-origin': '*', 'content-type': 'application/json; charset=utf-8', 'cache-control': 'no-store' };
const J = (o, s = 200) => new Response(JSON.stringify(o), { status: s, headers: cors });
const TTL = 24 * 3600;

/* ---------- matching ---------- */
const FORMW = /\b(sol|solution|soln|shampoo|scrub|cleanser|wash|douche|spray|powder|ointment|cream|gel|liquid|soap|swab|pad|wipes?|aerosol)\b/;
function toks(t) { return (t || '').replace(/\(.*?\)/g, '').replace(/&/g, ' and ').toLowerCase().replace(/[^a-z0-9% ]/g, ' ').split(/\s+/).filter(Boolean); }
function core(t) { const o = []; for (const w of toks(t)) { if (/^\d/.test(w) || FORMW.test(w)) break; o.push(w); } return o; }
function pct(t) { return [...(t || '').matchAll(/(\d+(?:\.\d+)?)\s*%/g)].map((m) => m[1]); }
function sizeOf(t) { const m = (t || '').toLowerCase().replace(/,/g, '.').match(/(\d+(?:\.\d+)?)\s*(ml|g|gm|mg|oz)\b/); if (!m) return null; const u = m[2] === 'gm' ? 'g' : m[2]; return Number(m[1]) + u; }
function formOf(t) { const x = (t || '').toLowerCase(); if (/shampoo/.test(x)) return 'shampoo'; if (/scrub/.test(x)) return 'scrub'; if (/cleanser|skin cleanser/.test(x)) return 'cleanser'; if (/mouth|gargle/.test(x)) return 'mouthwash'; if (/douche|vaginal/.test(x)) return 'douche'; if (/spray|aerosol/.test(x)) return 'spray'; if (/powder/.test(x)) return 'powder'; if (/ointment/.test(x)) return 'ointment'; if (/gel/.test(x)) return 'gel'; if (/soap/.test(x)) return 'soap'; if (/solution|sol\b|liquid/.test(x)) return 'solution'; return null; }
function same(cat, title, size) {
  const c = core(cat);
  if (!c.length) return false;
  const tb = new Set(toks(title));
  if (!c.every((w) => tb.has(w))) return false;
  const fa = formOf(cat), fb = formOf(title);
  if (fa && fb && fa !== fb) return false;
  if (size) { const bs = sizeOf(title); if (bs && bs !== size) return false; }
  return true;
}

/* ---------- Lotus ---------- */
let lastLotus = 0;
async function lotusGet(path) {
  const now = Date.now();
  if (now - lastLotus < 1000) await new Promise((r) => setTimeout(r, 1000 - (now - lastLotus)));   // one request a second at most
  lastLotus = Date.now();
  const r = await fetch(LOTUS + path, { headers: { 'user-agent': UA, accept: 'text/html' } });
  if (!r.ok) throw new Error('lotus ' + r.status);
  return r.text();
}
function productJson(html) {
  for (const m of html.matchAll(/<script[^>]+type="application\/ld\+json"[^>]*>([\s\S]*?)<\/script>/g)) {
    let d; try { d = JSON.parse(m[1]); } catch (e) { continue; }
    const list = Array.isArray(d) ? d : (d['@graph'] || [d]);
    for (const x of list) {
      const ty = [].concat(x['@type'] || []);
      if (ty.includes('Product')) return x;
    }
  }
  return null;
}
async function lotus(q, cat, size) {
  const html = await lotusGet('/ar/search?q=' + encodeURIComponent(q));
  // The product name on a Lotus page is Arabic, so the match runs on the slug, which is the English name.
  // Candidates are filtered by name tokens before any product page is fetched, so a search costs one request plus a few.
  const c = core(cat);
  const all = [...new Set([...html.matchAll(/\/ar\/products\/([a-z0-9][a-z0-9-]{3,})/g)].map((m) => m[1]))];
  const fa = formOf(cat);
  const slugs = all.filter((slug) => {
    const w = new Set(slug.split('-'));
    if (!c.every((t) => w.has(t))) return false;
    const st = slug.replace(/-/g, ' ');
    const fb = formOf(st);
    if (fa && fb && fa !== fb) return false;      // a scrub is not a solution: form must agree before any page is fetched
    const bs = sizeOf(st);
    if (size && bs && bs !== size) return false;  // a 120 ml pack is not the 60 ml one
    return true;
  }).slice(0, 6);
  const out = [];
  for (const slug of slugs) {
    const p = productJson(await lotusGet('/ar/products/' + slug));
    if (!p) continue;
    const title = slug.replace(/-/g, ' ');
    if (!same(cat, title, size)) continue;
    const offers = [].concat(p.offers || []);
    const o = offers[0] || {};
    const price = Number(o.price ?? o.lowPrice ?? NaN);
    out.push({
      title: String(p.name || title), pcts: pct(String(p.name || '')),
      url: LOTUS + '/ar/products/' + slug,
      price: Number.isFinite(price) && price > 0 ? price : null,
      currency: o.priceCurrency || 'EGP',
      available: /InStock|LimitedAvailability/i.test(String(o.availability || '')),
      image: Array.isArray(p.image) ? p.image[0] : p.image || null,
    });
  }
  const strip = (h) => { const { pcts, ...rest } = h; return rest; };
  const cp = pct(cat);
  if (cp.length) {
    // The catalog states the strength, so only that strength may answer it.
    return { hits: out.filter((h) => !h.pcts.length || cp.every((v) => h.pcts.includes(v))).map(strip), ambiguous: false };
  }
  // The catalog omits the strength. One variant of the brand and form may answer it; two may not,
  // because the row could be either and a wrong price is worse than no price.
  const seen = new Set(out.flatMap((h) => h.pcts));
  if (seen.size > 1) return { hits: [], ambiguous: true };
  return { hits: out.map(strip), ambiguous: false };
}

const kvKey = (name, size) => 'bio:v1:' + name.toLowerCase().replace(/\s+/g, ' ').trim() + '|' + (size || '');

export default {
  async fetch(req, env, ctx) {
    if (req.method === 'OPTIONS') return new Response(null, { headers: { ...cors, 'access-control-allow-headers': '*' } });
    const u = new URL(req.url);
    if (u.pathname !== '/biocides') return J({ error: 'bad_request' }, 400);
    const name = (u.searchParams.get('name') || '').trim().slice(0, 200);
    if (name.length < 4) return J({ error: 'bad_request' }, 400);
    const size = sizeOf(u.searchParams.get('size') || '') || sizeOf(name);
    const kv = env && env.COS_CACHE;
    const key = kvKey(name, size);
    if (kv && u.searchParams.get('refresh') !== '1') {
      try {
        const hit = await kv.get(key, 'json');
        const settled = hit && (hit.sources || []).every((o) => o.status !== 'unchecked' && o.status !== 'error');
        const age = hit && hit.checked_at ? Date.now() - Date.parse(hit.checked_at) : Infinity;
        if (hit && age < (settled ? TTL * 1000 : 600e3)) return J({ ...hit, cached: true });
      } catch (e) { /* a cache miss must never block the answer */ }
    }
    const c = core(name);
    const queries = [c.join(' ')];
    if (c.length > 2) queries.push(c.slice(0, 2).join(' '));
    let hits = null, err = null, amb = false;
    for (const q of queries) {
      try {
        const raw = await lotus(q, name, size);
        if (raw.ambiguous) { amb = true; hits = []; break; }
        if (raw.hits.length) { hits = raw.hits; break; }
        if (hits === null) hits = [];
      } catch (e) { err = e; break; }
    }
    const src = { id: 'lotus', name_en: 'Lotus Pharmacy', name_ar: 'صيدلية لوتس' };
    let out;
    if (err) out = [{ ...src, status: 'error', price: null, title: null, url: null, pack: null, image: null, available: null }];
    else if (amb) out = [{ ...src, status: 'ambiguous', price: null, title: null, url: null, pack: null, image: null, available: null }];
    else {
      const inStock = hits.filter((h) => h.available).sort((a, b) => a.price - b.price);
      const best = inStock[0] || hits.slice().sort((a, b) => (a.price || 1e9) - (b.price || 1e9))[0] || null;
      out = [{ ...src,
        status: inStock.length ? 'ok' : (hits.length ? 'out_of_stock' : 'not_found'),
        price: best ? best.price : null, title: best ? best.title : null, url: best ? best.url : null,
        pack: best ? sizeOf(best.title) : null, image: best ? best.image : null,
        available: best ? best.available : null, currency: best ? best.currency : 'EGP' }];
    }
    const val = { state: out.some((o) => o.status === 'ok') ? 'ok' : 'none', checked_at: new Date().toISOString(), size: size || null, sources: out };
    if (kv) {
      const settled = out.every((o) => o.status !== 'unchecked' && o.status !== 'error');
      const put = kv.put(key, JSON.stringify(val), { expirationTtl: settled ? TTL : 600 }).catch(() => {});
      if (ctx && ctx.waitUntil) ctx.waitUntil(put); else await put;
    }
    return J({ ...val, cached: false });
  },
};
