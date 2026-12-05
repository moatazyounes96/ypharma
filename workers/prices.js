const SB = 'https://xxqtzwfiegbyzxysgnna.supabase.co';
const SB_KEY = 'sb_publishable_lPHg0wNmfPOBuxXki6TOoA_xQacW1Gi';
const DE_BASE = 'http://www.drugeye.pharorg.com/drugeyeapp/discount/stores.aspx';
const UA = 'ypharma-price-sync/1.0';
const FRESH_MS = 24 * 3600e3, MANUAL_MS = 3600e3;
const FORMW = /^(caps?|capsules?|tabs?|tablets?|fc|film|coated|syrup|cream|gel|emulgel|lotion|wash|vials?|gummies|softgels?|sgc|hgc|soft|gelatin|gran|oral|drops|topical|extended|release|tonic|gm|ml|mg|veg|whitening|massage|balanced|hair|liquid|original|ampoules?|inj|supp|spray|sachets?)$/;
const cors = { 'access-control-allow-origin': '*', 'content-type': 'application/json; charset=utf-8', 'cache-control': 'no-store' };
const J = (o, s = 200) => new Response(JSON.stringify(o), { status: s, headers: cors });

function toks(t) { return (t || '').replace(/\(.*?\)/g, '').replace(/&/g, ' and ').toLowerCase().replace(/[^a-z0-9 ]/g, ' ').split(/\s+/).filter(Boolean); }
function brandToks(t) { const o = []; for (const w of toks(t)) { if (/^\d+(mg|gm|ml|g)?$/.test(w) || FORMW.test(w)) break; o.push(w); } return o; }
const brandKey = (t) => brandToks(t).join('');
function strengths(t) { const s = new Set(); const re = /(\d+(?:\.\d+)?)\s*(mg|g|ml|mcg|iu|%)/g; let m; const x = (t || '').toLowerCase().replace(/gm/g, 'g'); while ((m = re.exec(x))) s.add(m[1] + m[2]); return s; }
function formGroup(t) { t = (t || '').toLowerCase(); if (/\bcaps?\b|capsule/.test(t)) return 'cap'; if (/tab/.test(t)) return 'tab'; if (/syrup|solution|suspension|liquid|drops/.test(t)) return 'liq'; if (/cream|gel|ointment|lotion/.test(t)) return 'top'; if (/vial|amp|inj/.test(t)) return 'inj'; if (/sachet|gran/.test(t)) return 'sach'; return null; }
const subset = (a, b) => [...a].every((x) => b.has(x));
function agree(prod, name) {
  if (brandKey(name) !== prod.key) return false;
  const fa = formGroup(name), fb = prod.form; if (fa && fb && fa !== fb) return false;
  const a = strengths(name), b = prod.str; if (a.size && b.size && !(subset(a, b) || subset(b, a))) return false;
  return true;
}
async function sb(path, opt = {}) { const r = await fetch(SB + path, { ...opt, headers: { apikey: SB_KEY, 'content-type': 'application/json', ...(opt.headers || {}) } }); if (!r.ok) throw new Error('sb ' + r.status); const t = await r.text(); return t ? JSON.parse(t) : null; }
const rpc = (n, a) => sb('/rest/v1/rpc/' + n, { method: 'POST', body: JSON.stringify(a) });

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
async function drugeye(query) {
  const jar = {};
  const a = await deFetch(DE_BASE, jar);
  const g = { ...hidden(a.html), BtnPc: 'استمرار مؤقت بدون كلمة مرور' };
  const b = await deFetch(DE_BASE, jar, g);
  const nextUrl = b.url;
  const s = { ...hidden(b.html), ttt: query, BtnSearchEgypt: 'بحث في كل مصر', __EVENTTARGET: '', __EVENTARGUMENT: '' };
  const c = await deFetch(nextUrl, jar, s);
  const rows = [];
  for (const m of c.html.matchAll(/<tr class=''>([\s\S]*?)<\/tr>/g)) {
    const cells = [...m[1].matchAll(/<td class='lox\s*'\s*>([^<]*)<\/td>/g)].map((x) => x[1].replace(/&amp;/g, '&').trim());
    if (cells.length === 6) rows.push({ name: cells[0], gov: cells[1], store: cells[2], price: Number(cells[3]), discount: cells[4], date: cells[5] });
  }
  return egOnly(rows);
}
// Egypt only: Drug Eye also lists other countries (e.g. rows whose governorate is "Saudia", priced in another currency).
// Only rows whose governorate is a known Egyptian governorate are kept; anything else is dropped here, at the source.
const EG_GOV = new Set(['القاهرة', 'الجيزة', 'الاسكندرية', 'الإسكندرية', 'القليوبية', 'الدقهلية', 'الشرقية', 'الغربية', 'المنوفية', 'البحيرة', 'كفر الشيخ', 'دمياط', 'بورسعيد', 'الاسماعيلية', 'الإسماعيلية', 'السويس', 'شمال سيناء', 'جنوب سيناء', 'الفيوم', 'بني سويف', 'المنيا', 'اسيوط', 'أسيوط', 'سوهاج', 'قنا', 'الاقصر', 'الأقصر', 'اسوان', 'أسوان', 'البحر الاحمر', 'البحر الأحمر', 'البحر', 'الوادي الجديد', 'الوادي', 'مطروح', 'مصر', 'منوف', 'منيه النصر']);
const egOnly = (rows) => (rows || []).filter((r) => EG_GOV.has(String(r.gov || '').trim()));
let MKEY = null;
async function meiliKey(force) {
  if (MKEY && !force) return MKEY;
  const h = await (await fetch('https://chefaa.com/eg-ar/nowProduct/voltaren-50-mg-tab', { headers: { 'user-agent': UA } })).text();
  const m = h.match(/const searchKey = "([^"]+)"/); if (!m) throw new Error('no chefaa key'); MKEY = m[1]; return MKEY;
}
async function chefaa(query) {
  for (let t = 0; t < 2; t++) {
    const k = await meiliKey(t === 1);
    const r = await fetch('https://meilisearch.chefaa.com/indexes/products_eg/search', { method: 'POST', headers: { authorization: 'Bearer ' + k, 'content-type': 'application/json', 'user-agent': UA }, body: JSON.stringify({ q: query, limit: 30 }) });
    if (r.status === 401 || r.status === 403) { MKEY = null; continue; }
    if (!r.ok) throw new Error('chefaa ' + r.status);
    const d = await r.json();
    return d.hits.filter((h) => h.status === 'active').map((h) => ({ title: h.title_ar, title_en: h.title_en, price: Number(h.price), url: h.full_url }));
  }
  throw new Error('chefaa auth');
}

// ---- Pharmacy shops read live per request (Shopify / WooCommerce / Next.js stores). Not cached: a per-tap read, each source with its own short timeout.
const SHOP_MS = 5000;
const SHOP_UA = 'Mozilla/5.0 (Linux; Android 12) AppleWebKit/537.36 Chrome/120 Mobile Safari/537.36';
const norm = (t) => String(t || '').replace(/(\d)([a-z])/gi, '$1 $2').replace(/([a-z])(\d)/gi, '$1 $2');
const packs = (t) => { const x = norm(t).toLowerCase().replace(/\d+(?:\.\d+)?\s*(mg|gm|g|ml|mcg|iu|%)/g, ' '); return new Set((x.match(/\b\d+\b/g) || []).map(Number).filter((n) => n > 0 && n < 1900)); };
const packOk = (own, cand) => { if (!own.size) return true; if (!cand.size) return false; return [...own].every((n) => cand.has(n)) && [...cand].every((n) => own.has(n)); };
const parens = (t) => (String(t || '').match(/\([^)]+\)/g) || []).length;
const sget = async (url, json) => { const r = await fetch(url, { headers: { 'user-agent': SHOP_UA, accept: json ? 'application/json' : 'text/html' }, signal: AbortSignal.timeout(SHOP_MS) }); if (!r.ok) throw new Error('http ' + r.status); return json ? r.json() : r.text(); };
const slugName = (u) => decodeURIComponent(String(u).replace(/[?#].*$/, '').replace(/\/+$/, '').split('/').pop()).replace(/-/g, ' ');
async function shopAzzam(q) {
  const d = await sget('https://azzampharmacy.com/search/suggest.json?q=' + encodeURIComponent(q) + '&resources%5Btype%5D=product&resources%5Blimit%5D=10', true);
  return (d.resources.results.products || []).map((p) => ({ name: p.title, price: Number(p.price), in_stock: !!p.available, url: 'https://azzampharmacy.com' + String(p.url).split('?')[0] }));
}
async function shopDawax(q) {
  const h = await sget('https://dawax.net/search?q=' + encodeURIComponent(q) + '&type=product');
  const hs = [...new Set([...h.matchAll(/\/products\/([a-z0-9-]+)/g)].map((m) => m[1]))].filter((x) => x.startsWith(q.split(' ')[0].toLowerCase())).slice(0, 4);
  const out = [];
  await Promise.all(hs.map(async (x) => { try { const p = await sget('https://dawax.net/products/' + x + '.js', true); out.push({ name: p.title, price: Number(p.price) / 100, in_stock: !!p.available, url: 'https://dawax.net/products/' + x }); } catch (e) {} }));
  return out;
}
const woo = (base) => async (q) => {
  const d = await sget(base + '/wp-json/wc/store/v1/products?search=' + encodeURIComponent(q) + '&per_page=10', true);
  return d.map((p) => { const mu = Number(p.prices && p.prices.currency_minor_unit); return { name: /[\u0600-\u06FF]/.test(p.name || '') ? slugName(p.permalink) : p.name, price: Number(p.prices.price) / Math.pow(10, Number.isFinite(mu) ? mu : 2), in_stock: !!p.is_in_stock, url: p.permalink, cur: p.prices.currency_code }; }).filter((r) => !r.cur || r.cur === 'EGP');
};
async function shopMagdy(q) {
  const h = await sget('https://magdyelhaddad.com/en/products?search=' + encodeURIComponent(q));
  const hs = [...new Set([...h.matchAll(/\/en\/products\/([a-z0-9-]+)/g)].map((m) => m[1]))].filter((x) => x.startsWith(q.split(' ')[0].toLowerCase())).slice(0, 3);
  const out = [];
  await Promise.all(hs.map(async (x) => { try {
    const page = await sget('https://magdyelhaddad.com/en/products/' + x);
    for (const m of page.matchAll(/<script type="application\/ld\+json">([\s\S]*?)<\/script>/g)) {
      let j; try { j = JSON.parse(m[1]); } catch (e) { continue; }
      for (const o of (Array.isArray(j) ? j : [j])) if (o && o['@type'] === 'Product' && o.offers) { const f = Array.isArray(o.offers) ? o.offers[0] : o.offers; const pr = Number(f.price); if (pr > 0 && (!f.priceCurrency || f.priceCurrency === 'EGP')) out.push({ name: o.name, price: pr, in_stock: /InStock/.test(String(f.availability)), url: 'https://magdyelhaddad.com/en/products/' + x }); }
    }
  } catch (e) {} }));
  return out;
}
const SHOPS = [
  { id: 'azzam', label: 'Azzam', fn: shopAzzam },
  { id: 'dawax', label: 'Dawax', fn: shopDawax },
  { id: 'gardenia', label: 'Gardenia', fn: woo('https://gardeniapharmacies.com') },
  { id: 'eldawa', label: 'El Dawa El Masry', fn: woo('https://eldawaelmasry.com') },
  { id: 'magdy', label: 'Dr. Magdy El-Haddad', fn: shopMagdy },
];
async function shopsFor(prod, q, ownParens, ownPacks) {
  const searched = [], shops = [];
  await Promise.all(SHOPS.map(async (s) => {
    try {
      const rows = await s.fn(q);
      searched.push(s.label);
      for (const r of rows) { const n = norm(r.name); if (r.price > 0 && agree(prod, n) && parens(r.name) <= ownParens && packOk(ownPacks, packs(r.name))) shops.push({ src: s.label, price: r.price, in_stock: r.in_stock, url: r.url }); }
    } catch (e) { /* source down or slow: left out of "searched" */ }
  }));
  const order = SHOPS.map((s) => s.label);
  searched.sort((a, b) => order.indexOf(a) - order.indexOf(b)); shops.sort((a, b) => order.indexOf(a.src) - order.indexOf(b.src) || a.price - b.price);
  return { shops, shops_searched: searched };
}

const handler = {
  async fetch(req, env) {
    if (req.method === 'OPTIONS') return new Response(null, { headers: { ...cors, 'access-control-allow-headers': '*' } });
    const u = new URL(req.url); const seq = parseInt(u.searchParams.get('seq') || '', 10);
    if (u.pathname !== '/prices' || !Number.isInteger(seq) || seq <= 0) return J({ error: 'bad_request' }, 400);
    const refresh = u.searchParams.get('refresh') === '1';
    try {
      const cache = await rpc('get_price_cache', { p_seq: seq });
      const age = cache ? Date.now() - new Date(cache.fetched_at).getTime() : Infinity;
      const allOk = cache && cache.drugeye_ok === true && cache.chefaa_ok === true; // a source that was never checked (null) must be retried soon, not cached for 24h
      if (cache && age < (refresh ? MANUAL_MS : allOk ? FRESH_MS : 600e3)) { const all = cache.drugeye || []; const eg = egOnly(all); return J({ state: 'cached', ...cache, drugeye: cache.drugeye ? eg : cache.drugeye, drugeye_excluded_non_egypt: all.length - eg.length, drugeye_state: cache.drugeye == null ? 'unchecked' : 'ok', chefaa_state: cache.chefaa == null ? 'unchecked' : 'ok' }); }
      const p = await rpc('price_product_info', { p_seq: seq });
      if (!p || !p.trade_name_en) return J({ state: 'none' });
      const prod = { key: brandKey(p.trade_name_en), form: formGroup(p.dosage_form_en), str: strengths((p.trade_name_en || '') + ' ' + (p.strength_text_en || '')) };
      const q = brandToks(p.trade_name_en).join(' ');
      if (prod.key.length < 3) return J({ state: 'none' });
      const gate = async (kind, gap) => rpc('price_gate_take', { p_secret: env.SECRET, p_kind: kind, p_gap_seconds: gap });
      // Per-source throttle with a short queue: wait for our turn (a few tries) instead of giving up when another user just fetched.
      const gateWait = async (kind, gap, tries) => { for (let i = 0; i < tries; i++) { if (await gate(kind, gap)) return true; if (i < tries - 1) await new Promise((r) => setTimeout(r, Math.min(gap, 8) * 1000)); } return false; };
      let de = cache ? cache.drugeye : null, ch = cache ? cache.chefaa : null, deOk = cache ? cache.drugeye_ok : null, chOk = cache ? cache.chefaa_ok : null, busy = false;
      if (await gateWait('drugeye', 20, 4)) {
        try { de = (await drugeye(q)).filter((r) => agree(prod, r.name) && r.price > 0).sort((a, b) => a.price - b.price).slice(0, 40); deOk = true; } catch (e) { deOk = false; }
      } else busy = true;
      if (await gateWait('chefaa', 3, 3)) {
        try { ch = (await chefaa(q)).filter((r) => agree(prod, r.title_en || '')).sort((a, b) => a.price - b.price).slice(0, 10); chOk = true; } catch (e) { chOk = false; }
      } else busy = true;
      if (busy && !cache && de === null && ch === null) return J({ state: 'busy', retry_after: 60 });
      await rpc('price_cache_put', { p_secret: env.SECRET, p_seq: seq, p_drugeye: de, p_chefaa: ch, p_de_ok: deOk, p_ch_ok: chOk });
      return J({ state: busy ? 'partial' : 'fresh', seq, fetched_at: new Date().toISOString(), drugeye: de, chefaa: ch, drugeye_ok: deOk, chefaa_ok: chOk, drugeye_state: de == null ? 'unchecked' : 'ok', chefaa_state: ch == null ? 'unchecked' : 'ok' });
    } catch (e) { return J({ state: 'error', msg: String(e && e.message) }, 502); }
  },
};

export default {
  async fetch(req, env) {
    const u = new URL(req.url); const seq = parseInt(u.searchParams.get('seq') || '', 10);
    const base = handler.fetch(req, env);
    if (req.method === 'OPTIONS' || u.pathname !== '/prices' || !Number.isInteger(seq) || seq <= 0) return base;
    const extra = (async () => {
      try {
        const p = await rpc('price_product_info', { p_seq: seq });
        if (!p || !p.trade_name_en) return {};
        const prod = { key: brandKey(norm(p.trade_name_en)), form: formGroup(p.dosage_form_en), str: strengths((p.trade_name_en || '') + ' ' + (p.strength_text_en || '')) };
        const q = brandToks(norm(p.trade_name_en)).join(' ');
        if (prod.key.length < 3) return {};
        return await shopsFor(prod, q, parens(p.trade_name_en), packs(p.trade_name_en));
      } catch (e) { return {}; }
    })();
    const [r, x] = await Promise.all([base, extra]);
    try { const j = await r.clone().json(); if (j && typeof j === 'object' && (j.state === 'cached' || j.state === 'fresh' || j.state === 'partial' || j.state === 'busy')) return J({ ...j, ...x }, r.status); } catch (e) {}
    return r;
  },
};
