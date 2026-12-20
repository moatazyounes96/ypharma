// pharmadex-cosmetics: live cosmetics prices from Chefaa, Bloom Pharmacy, Feel22 Egypt and Drug Eye (Egypt rows only).
// GET /cosmetics?name=<catalog name>&size=<pack size text>&seq=<catalog row_no, optional>
// Returns one offer per source plus the average of same-pack-size in-stock offers, with the count.
// Sources are config entries: add or remove one here, no app update needed.
const UA = 'pharmadex-price-sync/1.0';
const DE_BASE = 'http://www.drugeye.pharorg.com/drugeyeapp/discount/stores.aspx';
const cors = { 'access-control-allow-origin': '*', 'content-type': 'application/json; charset=utf-8', 'cache-control': 'no-store' };
const J = (o, s = 200) => new Response(JSON.stringify(o), { status: s, headers: cors });

/* ---------- sources ---------- */
const SHOPIFY = (base) => async (q) => {
  const url = base + '/search/suggest.json?q=' + encodeURIComponent(q) + '&resources[type]=product&resources[limit]=10&resources[options][unavailable_products]=last';
  let r = await fetch(url, { headers: { 'user-agent': UA, accept: 'application/json' } });
  if (r.status === 429 || r.status >= 500) { await new Promise((x) => setTimeout(x, 500)); r = await fetch(url, { headers: { 'user-agent': UA, accept: 'application/json' } }); }
  if (!r.ok) throw new Error('http ' + r.status);
  const d = await r.json();
  const list = (d.resources && d.resources.results && d.resources.results.products) || [];
  return list.map((p) => ({ title: p.title, price: Number(p.price), url: p.url ? base + p.url.split('?')[0] : null, available: p.available !== false }));
};
let MKEY = null;
async function meiliKey(force) {
  if (MKEY && !force) return MKEY;
  const h = await (await fetch('https://chefaa.com/eg-ar/nowProduct/voltaren-50-mg-tab', { headers: { 'user-agent': UA } })).text();
  const m = h.match(/const searchKey = "([^"]+)"/); if (!m) throw new Error('no key'); MKEY = m[1]; return MKEY;
}
async function chefaa(q) {
  for (let t = 0; t < 2; t++) {
    const k = await meiliKey(t === 1);
    const r = await fetch('https://meilisearch.chefaa.com/indexes/products_eg/search', { method: 'POST', headers: { authorization: 'Bearer ' + k, 'content-type': 'application/json', 'user-agent': UA }, body: JSON.stringify({ q, limit: 20 }) });
    if (r.status === 401 || r.status === 403) { MKEY = null; continue; }
    if (!r.ok) throw new Error('http ' + r.status);
    const d = await r.json();
    return d.hits.filter((h) => h.status === 'active').map((h) => ({ title: h.title_en || h.title_ar || '', price: Number(h.price), url: h.full_url && String(h.full_url).startsWith('https://chefaa.com') ? h.full_url : null, available: true, image: h.image && String(h.image).startsWith('http') ? h.image : null }));
  }
  throw new Error('auth');
}
function hidden(s) { const o = {}; for (const m of s.matchAll(/<input type="hidden" name="([^"]+)"[^>]*?value="([^"]*)"/g)) o[m[1]] = m[2].replace(/&amp;/g, '&').replace(/&quot;/g, '"').replace(/&lt;/g, '<').replace(/&gt;/g, '>'); return o; }
function cookieOf(r, jar) { const sc = r.headers.getSetCookie ? r.headers.getSetCookie() : []; for (const c of sc) { const kv = c.split(';')[0]; const i = kv.indexOf('='); jar[kv.slice(0, i)] = kv.slice(i + 1); } }
const ck = (jar) => Object.entries(jar).map(([k, v]) => k + '=' + v).join('; ');
async function deFetch(url, jar, form, hop = 0) {
  const r = await fetch(url, { method: form ? 'POST' : 'GET', redirect: 'manual', headers: { 'user-agent': UA, cookie: ck(jar), ...(form ? { 'content-type': 'application/x-www-form-urlencoded' } : {}) }, body: form ? new URLSearchParams(form).toString() : undefined });
  cookieOf(r, jar);
  if ([301, 302, 303].includes(r.status) && hop < 2) { const loc = new URL(r.headers.get('location'), url).toString(); if (!loc.startsWith('http://www.drugeye.pharorg.com/')) throw new Error('de redirect'); return deFetch(loc, jar, null, hop + 1); }
  if (r.status !== 200) throw new Error('de ' + r.status);
  return { url, html: await r.text() };
}
// Egypt only: Drug Eye also lists other countries (e.g. rows whose governorate is "Saudia", priced in another currency).
const EG_GOV = new Set(['القاهرة', 'الجيزة', 'الاسكندرية', 'الإسكندرية', 'القليوبية', 'الدقهلية', 'الشرقية', 'الغربية', 'المنوفية', 'البحيرة', 'كفر الشيخ', 'دمياط', 'بورسعيد', 'الاسماعيلية', 'الإسماعيلية', 'السويس', 'شمال سيناء', 'جنوب سيناء', 'الفيوم', 'بني سويف', 'المنيا', 'اسيوط', 'أسيوط', 'سوهاج', 'قنا', 'الاقصر', 'الأقصر', 'اسوان', 'أسوان', 'البحر الاحمر', 'البحر الأحمر', 'الوادي الجديد', 'مطروح', 'مصر', 'منوف', 'منيه النصر']);
const egOnly = (rows) => (rows || []).filter((r) => EG_GOV.has(String(r.gov || '').trim()));
let lastDe = 0;
async function drugeye(query) {
  const now = Date.now();
  if (now - lastDe < 25000) throw new Error('throttled');   // one Drug Eye search per 25s from this worker instance
  lastDe = now;
  const jar = {};
  const a = await deFetch(DE_BASE, jar);
  const g = { ...hidden(a.html), BtnPc: 'استمرار مؤقت بدون كلمة مرور' };
  const b = await deFetch(DE_BASE, jar, g);
  const s = { ...hidden(b.html), ttt: query, BtnSearchEgypt: 'بحث في كل مصر', __EVENTTARGET: '', __EVENTARGUMENT: '' };
  const c = await deFetch(b.url, jar, s);
  const rows = [];
  for (const m of c.html.matchAll(/<tr class=''>([\s\S]*?)<\/tr>/g)) {
    const cells = [...m[1].matchAll(/<td class='lox\s*'\s*>([^<]*)<\/td>/g)].map((x) => x[1].replace(/&amp;/g, '&').trim());
    if (cells.length === 6) rows.push({ name: cells[0], gov: cells[1], store: cells[2], price: Number(cells[3]), discount: cells[4], date: cells[5] });
  }
  const eg = egOnly(rows).filter((r) => r.price > 0);
  return { rows: eg, excluded: rows.length - egOnly(rows).length };
}
const stripHtml = (h) => String(h || '').replace(/<[^>]+>/g, ' ').replace(/&nbsp;/g, ' ').replace(/&amp;/g, '&').replace(/&#39;/g, "'").replace(/&quot;/g, '"').replace(/\s+/g, ' ').trim();
/** Shopify product page data: real description and image for the matched product. Best effort, never blocks an offer. */
async function shopifyDetail(url) {
  if (!url) return null;
  try {
    const r = await fetch(url.replace(/\/$/, '') + '.js', { headers: { 'user-agent': UA, accept: 'application/json' } });
    if (!r.ok) return null;
    const d = await r.json();
    const desc = stripHtml(d.description).slice(0, 700) || null;
    const raw = (d.images && d.images[0] && d.images[0].src) || d.featured_image || null;
    const img = raw ? (String(raw).startsWith('//') ? 'https:' + raw : String(raw)) : null;
    return { desc, image: img };
  } catch (e) { return null; }
}
const SOURCES = [
  { id: 'chefaa', name_en: 'Chefaa', name_ar: 'شفا', search: chefaa },
  { id: 'bloom', name_en: 'Bloom Pharmacy', name_ar: 'بلوم فارماسي', search: SHOPIFY('https://www.bloompharmacy.com'), detail: true },
  { id: 'feel22', name_en: 'Feel22', name_ar: 'فيل 22', search: SHOPIFY('https://eg.feel22.com'), detail: true },
  { id: 'drugeye', name_en: 'Drug Eye', name_ar: 'دروج آي', search: async (q) => { const r = await drugeye(q); return r.rows.map((x) => ({ title: x.name, price: x.price, url: null, available: true, gov: x.gov, store: x.store })); }, list: true },
];

/* ---------- matching ---------- */
const STOP = new Set(['the', 'and', 'for', 'with', 'of', 'by', 'new', 'pack', 'size', 'pcs', 'pc', 'piece', 'pieces', 'as', 'attached', 'fragrance', 'fragrances', 'flavors', 'flavours', 'flavor', 'flavour', 'colors', 'colours', 'color', 'colour']);
const FORMS = ['shampoo', 'conditioner', 'wash', 'cleanser', 'cleansing', 'cream', 'lotion', 'milk', 'butter', 'balm', 'serum', 'fluid', 'ampoule', 'gel', 'mask', 'oil', 'spray', 'mist', 'scrub', 'powder', 'stick', 'pencil', 'mascara', 'lipstick', 'lip', 'foundation', 'concealer', 'toner', 'foam', 'soap', 'wipes', 'patches', 'patch', 'drops', 'sunscreen', 'primer', 'water'];
const toks = (t) => String(t || '').toLowerCase().replace(/[_+&]/g, ' ').replace(/[^a-z0-9 ]/g, ' ').split(/\s+/).filter(Boolean);
function sizeOf(t) {
  const m = [...String(t || '').toLowerCase().replace(/,/g, '.').matchAll(/(\d+(?:\.\d+)?)\s*(ml|l|g|gm|gr|gram|grams|kg|pcs|pc|pieces|piece|wipes|sachets|patches|capsules|tablets)\b/g)].pop();
  if (!m) return null;
  let n = parseFloat(m[1]); let u = m[2];
  if (u === 'l') { n *= 1000; u = 'ml'; } else if (u === 'kg') { n *= 1000; u = 'g'; }
  else if (['gm', 'gr', 'gram', 'grams'].includes(u)) u = 'g';
  else if (['pc', 'pieces', 'piece'].includes(u)) u = 'pcs';
  return n + u;
}
const isNum = (w) => /^\d+(\.\d+)?$/.test(w);
const sig = (t) => toks(t).filter((w) => !STOP.has(w) && !isNum(w));
const formOf = (t) => { let f = null; for (const w of toks(t)) if (FORMS.includes(w)) f = w; return f; };
// Catalog names are long Drug Eye descriptions ("... Fragrances: (Oud, Amber)"); the product is the brand plus the words up to
// the pack form ("... Effaclar H Wash 200ml"). Keep those, so a different form ("Micellar Water") cannot match.
function core(name) {
  const head = String(name || '').split(/[:(]/)[0];
  const t = sig(head);
  const cut = t.findIndex((w) => w === 'for' || w === 'with');
  const base = cut > 2 ? t.slice(0, cut) : t;
  const fi = base.findIndex((w) => FORMS.includes(w));
  const c = fi >= 2 && fi < 6 ? base.slice(0, fi + 1) : base.slice(0, 4);
  return c.length >= 2 ? c : sig(String(name || '')).slice(0, 3);
}
const SAME = { cleansing: 'wash', cleanser: 'wash', lotion: 'cream', milk: 'cream', butter: 'cream', balm: 'cream' };
function match(name, size, title) {
  const c = core(name);
  if (c.length < 2) return false;
  const tb = new Set(toks(title));
  if (!c.every((w) => tb.has(w))) return false;
  const fa = formOf(name), fb = formOf(title);
  if (fa && fb && (SAME[fa] || fa) !== (SAME[fb] || fb)) return false;
  if (size) { const bs = sizeOf(title); if (bs && bs !== size) return false; }
  return true;
}
async function one(src, name, size) {
  const c = core(name);
  const qs = [c.join(' ')];
  if (c.length > 3) qs.push(c.slice(0, 3).join(' '));
  let hits = null, err = null;
  for (const q of qs) {
    try {
      const raw = (await src.search(q)).filter((h) => h.price > 0 && match(name, size, h.title));
      if (raw.length) { hits = raw; break; }
      if (hits === null) hits = [];
    } catch (e) { err = e; break; }
  }
  const base = { id: src.id, name_en: src.name_en, name_ar: src.name_ar };
  if (err) {
    const st = /throttled/.test(String(err && err.message)) ? 'unchecked' : 'error';
    return { ...base, status: st, price: null, title: null, url: null, pack: null, offers: 0, image: null, desc: null };
  }
  const inStock = hits.filter((h) => h.available).sort((a, b) => a.price - b.price);
  const best = inStock[0] || hits.sort((a, b) => a.price - b.price)[0] || null;
  let image = best && best.image ? best.image : null, desc = null;
  if (best && src.detail) { const d = await shopifyDetail(best.url); if (d) { image = image || d.image; desc = d.desc; } }
  return {
    ...base,
    status: inStock.length ? 'ok' : (hits.length ? 'out_of_stock' : 'not_found'),
    price: best ? best.price : null, title: best ? best.title : null, url: best ? best.url : null,
    pack: best ? sizeOf(best.title) : null,
    offers: src.list ? hits.length : (best ? 1 : 0),
    image, desc,
  };
}
const TTL = 24 * 3600;
const kvKey = (name, size) => 'cos:v1:' + name.toLowerCase().replace(/\s+/g, ' ').trim() + '|' + (size || '');

export default {
  async fetch(req, env, ctx) {
    if (req.method === 'OPTIONS') return new Response(null, { headers: { ...cors, 'access-control-allow-headers': '*' } });
    const u = new URL(req.url);
    if (u.pathname !== '/cosmetics') return J({ error: 'bad_request' }, 400);
    const name = (u.searchParams.get('name') || '').trim().slice(0, 200);
    if (name.length < 4) return J({ error: 'bad_request' }, 400);
    const size = sizeOf(u.searchParams.get('size') || '') || sizeOf(name);
    const kv = env && env.COS_CACHE;
    const key = kvKey(name, size);
    if (kv && u.searchParams.get('refresh') !== '1') {
      try {
        const hit = await kv.get(key, 'json');
        // Only a fully settled answer is good for 24h. One that caught a source throttled or down is good for 10
        // minutes, so a user never sees a frozen half answer for a day.
        const settledHit = (hit && hit.sources || []).every((o) => o.status !== 'unchecked' && o.status !== 'error');
        const age = hit && hit.checked_at ? Date.now() - Date.parse(hit.checked_at) : Infinity;
        if (hit && age < (settledHit ? TTL * 1000 : 600e3)) return J({ ...hit, cached: true });
      } catch (e) { /* a cache miss must never block the answer */ }
    }
    const out = await Promise.all(SOURCES.map((s) => one(s, name, size)));
    const ok = out.filter((o) => o.status === 'ok' && o.price != null);
    // An average only means something for one and the same pack size, so it is given only when the catalog name carries a size
    // and every counted offer is that size. Otherwise each shop's own size is shown and no average is claimed.
    const same = size ? ok.filter((o) => !o.pack || o.pack === size) : [];
    const avg = size && same.length ? { count: same.length, price: Math.round((same.reduce((a, o) => a + o.price, 0) / same.length) * 100) / 100, size } : null;
    const withImg = out.find((o) => o.image);
    const withDesc = out.find((o) => o.desc);
    const val = { state: ok.length ? 'ok' : 'none', checked_at: new Date().toISOString(), size: size || null, avg,
      image: withImg ? withImg.image : null, desc: withDesc ? withDesc.desc : null, sources: out };
    if (kv) {
      const settled = out.every((o) => o.status !== 'unchecked' && o.status !== 'error');
      const put = kv.put(key, JSON.stringify(val), { expirationTtl: settled ? TTL : 600 }).catch(() => {});
      if (ctx && ctx.waitUntil) ctx.waitUntil(put); else await put;
    }
    return J({ ...val, cached: false });
  },
};
