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

export default {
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
