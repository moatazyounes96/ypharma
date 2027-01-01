// The admin panel's own client. No framework, no build step: one page that reads /api/summary and
// renders whichever section is chosen. Every number on screen came from that one response, which
// came from the app's own tables and pack files.

// Nothing in this file talks to Supabase. Every read and write goes through this Worker, which is
// also where the panel's own sign-in lives (owner, 30 Dec 2026).

const state = { me: null, data: null, view: 'overview', releases: null, relForm: null, relFile: null };

const $ = (id) => document.getElementById(id);
const fmt = (n) => (n == null ? '—' : Number(n).toLocaleString('en-US'));
const esc = (s) => String(s == null ? '' : s).replace(/[&<>"']/g, (c) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));

async function api(path, opts = {}) {
  const r = await fetch(path, {
    credentials: 'same-origin',
    ...opts,
    headers: { 'content-type': 'application/json', ...(opts.headers || {}) },
  });
  if (!r.ok) throw new Error((await r.json().catch(() => ({}))).error || 'http ' + r.status);
  return r.json();
}

function showLogin(msg) {
  $('login').hidden = false;
  $('app').hidden = true;
  const setup = $('setup-box');
  if (setup) setup.hidden = !state.needsSetup;
  const h2 = document.querySelector('#login-form h2');
  if (h2) h2.textContent = state.needsSetup ? 'تهيئة اللوحة' : 'تسجيل الدخول';
  if (msg) { $('login-error').textContent = msg; $('login-error').hidden = false; }
}

async function signIn(password, setupToken) {
  const r = await fetch('/api/login', {
    method: 'POST',
    credentials: 'same-origin',
    headers: { 'content-type': 'application/json' },
    body: JSON.stringify({ password, setup_token: setupToken || '' }),
  });
  const d = await r.json().catch(() => ({}));
  if (!r.ok) {
    const why = {
      wrong_password: 'كلمة المرور غلط',
      password_too_short: 'كلمة المرور ٨ حروف على الأقل',
      setup_token_required: 'كود التهيئة مطلوب أول مرة',
    }[d.error] || d.error || 'http ' + r.status;
    throw new Error(why);
  }
}

async function boot() {
  let me = null;
  try {
    me = await api('/api/me');
  } catch (e) {
    me = null;
  }
  if (!me) {
    let setup = { needsSetup: false };
    try { setup = await api('/api/setup-state'); } catch (e) {}
    state.needsSetup = !!setup.needsSetup;
    showLogin();
    return;
  }
  state.me = me;
  try {
    await load();
  } catch (e) {
    showLogin('تعذر تحميل اللوحة: ' + String(e.message || e));
  }
}

const VIEWS = ['overview', 'versions', 'packs', 'prices', 'directory', 'categories'];

async function load() {
  state.data = await api('/api/summary');
  state.releases = await api('/api/releases').catch(() => null);
  // A screen can be linked to directly: #versions opens الإصدارات (useful for sharing a page, 24 Dec 2026).
  const want = (location.hash || '').replace('#', '');
  if (VIEWS.includes(want)) state.view = want;
  $('login').hidden = true;
  $('app').hidden = false;
  $('who').textContent = state.data.me.email;
  const a = state.data.active;
  $('sync-pill').textContent = 'متزامن مع التطبيق · ' + (a ? a.version_name : '—');
  render();
}

function nav(view) {
  state.view = view;
  if (location.hash.replace('#', '') !== view) history.replaceState(null, '', '#' + view);
  document.body.classList.remove('drawer-open');
  document.querySelectorAll('.nav').forEach((b) => {
    if (b.dataset.view === view) b.dataset.active = '1';
    else b.removeAttribute('data-active');
  });
  render();
}

function render() {
  const d = state.data;
  if (!d) return;
  const main = $('main');
  if (!d.catalog && state.view !== 'versions') {
    // The copy served from the CDN has no /api/summary, so the catalogue views have nothing to read.
    // Say that, rather than drawing an empty frame that looks like zeros.
    if (SECTIONS[state.view]) { renderSection(state.view); return; }
    main.innerHTML = '<div class="section-head"><h2>' + esc((SECTIONS[state.view] || {}).title || 'القسم') + '</h2></div>' +
      '<div class="empty-state"><b>مفيش بيانات</b><div class="muted small">القسم ده بيقرأ من /api/summary على admin.pharmadex.workers.dev. النسخة المعروضة هنا من الـCDN مفيهاش الـAPI، فمفيش رقم يتعرض.</div></div>';
    return;
  }
  if (state.view === 'overview') main.innerHTML = viewOverview(d);
  else if (state.view === 'versions') main.innerHTML = viewVersions(d);
  else if (state.view === 'packs') main.innerHTML = viewPacks(d);
  else if (state.view === 'prices') main.innerHTML = viewPrices(d);
  else if (state.view === 'directory') main.innerHTML = viewDirectory(d);
  else if (SECTIONS[state.view]) { renderSection(state.view); return; }
  else main.innerHTML = viewCategories(d);
  labelTables(main);
  wire();
}

/* --------------------------------------------------------------------------------------------
 * The sections that came over from the old panel (owner, 24 Dec 2026). Each one reads the app's own
 * tables through the admin RPCs the old panel used, with the signed-in session's token. A section
 * that cannot read says why and shows no numbers at all: an empty screen is better than an invented
 * one, and every writing action stays disabled until a checked endpoint exists.
 * ------------------------------------------------------------------------------------------ */
const SECTIONS = {
  users: { title: 'المستخدمون', rpc: 'admin_users', args: [{ p_limit: 50, p_offset: 0 }, { p_limit: 50 }, {}],
    sub: 'الحساب ودوره وحالة توثيقه وآخر دخول، من نفس جدول المستخدمين اللي التطبيق بيقرأ منه.',
    cols: [['full_name', 'الاسم'], ['email', 'البريد'], ['role', 'الدور'], ['verified', 'التوثيق'], ['last_seen', 'آخر دخول'], ['created_at', 'التسجيل']] },
  verification: { title: 'التوثيق', rpc: 'admin_verifications', args: [{ p_limit: 50, p_offset: 0 }, {}],
    sub: 'طلبات التوثيق المنتظرة والمستندات المرفوعة معها.',
    cols: [['full_name', 'المستخدم'], ['email', 'البريد'], ['status', 'الحالة'], ['created_at', 'تاريخ الطلب'], ['note', 'ملاحظة']] },
  community: { title: 'Talk والمجتمع', rpc: 'admin_community_list', args: [{ p_limit: 50, p_offset: 0 }, {}],
    sub: 'منشورات Talk اللي عليها بلاغات أو تحتاج قرار إشراف.',
    cols: [['author_name', 'الكاتب'], ['body', 'المنشور'], ['reports', 'البلاغات'], ['state', 'الحالة'], ['created_at', 'التاريخ']] },
  ratings: { title: 'التقييمات', rpc: 'admin_ratings', args: [{ p_limit: 50, p_offset: 0 }, {}],
    sub: 'تقييمات المنتجات وتعليقاتها كما كتبها المستخدمون.',
    cols: [['drug_name', 'المنتج'], ['user_name', 'المستخدم'], ['stars', 'النجوم'], ['comment', 'التعليق'], ['created_at', 'التاريخ']] },
  moderators: { title: 'المشرفون', rpc: 'admin_grants', args: [{}, { p_limit: 50 }],
    sub: 'صلاحيات الإشراف الممنوحة ومن منحها ومتى.',
    cols: [['email', 'المشرف'], ['scope', 'الصلاحية'], ['granted_by', 'مُنحت بواسطة'], ['created_at', 'التاريخ']] },
  notifications: { title: 'الإشعارات', rpc: 'admin_notif_plans', args: [{}, { p_limit: 50 }],
    sub: 'الإشعارات المجدولة والمرسلة، وحالتها.',
    cols: [['title', 'العنوان'], ['audience', 'الجمهور'], ['state', 'الحالة'], ['scheduled_at', 'الموعد'], ['sent_at', 'أُرسل']] },
  errors: { title: 'بلاغات الأخطاء', rpc: 'admin_error_reports', args: [{ p_limit: 50 }, {}],
    sub: 'الأخطاء اللي وصلت من التطبيق، بالشاشة والرسالة.',
    cols: [['created_at', 'الوقت'], ['screen', 'الشاشة'], ['message', 'الرسالة'], ['app_version', 'الإصدار'], ['device', 'الجهاز']] },
  audit: { title: 'سجل التغييرات', rpc: 'admin_audit_list', args: [{ p_limit: 50 }, {}],
    sub: 'كل تغيير اتعمل من المنصة: مين، إيه، وإمتى.',
    cols: [['created_at', 'الوقت'], ['actor', 'مَن'], ['action', 'الإجراء'], ['target', 'الهدف'], ['detail', 'التفاصيل']] },
  codes: { title: 'أكواد الدعوة', rpc: 'admin_codes_list', args: [{}, { p_limit: 50 }],
    sub: 'أكواد الدعوة وحالة استخدامها.',
    cols: [['code', 'الكود'], ['uses', 'الاستخدام'], ['max_uses', 'الحد'], ['active', 'مفعّل'], ['created_at', 'التاريخ']] },
  slides: { title: 'سلايدات الرئيسية', table: 'home_slides', order: 'id',
    sub: 'سلايدات الصفحة الرئيسية في التطبيق، من نفس الجدول اللي التطبيق بيقرأ منه.',
    cols: [['id', '#'], ['title_ar', 'العنوان (عربي)'], ['title_en', 'العنوان (إنجليزي)'], ['active', 'ظاهر'], ['sort', 'الترتيب']] },
  pulse: { title: 'نبض السوق', table: 'product_price_summary', order: 'product_id',
    note: 'بيانات الأسعار والتوافر موجودة في باكدج الأدوية (SQLite) مش في Supabase، فالقسم ده بيقرأ من الـAPI على admin.pharmadex.workers.dev.',
    sub: 'ملخص الأسعار والتوافر من باكدج الأدوية: كام منتج ليه سعر، وكام ليه توافر معروف.',
    cols: [['product_id', 'المنتج'], ['price', 'السعر'], ['availability_status', 'التوافر'], ['availability_pct', 'النسبة']] },
};

const sectionCache = {};

/** The app's own REST endpoint, called with the signed-in session's token. */
async function loadSection(view) {
  if (!SECTIONS[view]) return null;
  if (sectionCache[view]) return sectionCache[view];
  const out = await api('/api/section/' + view);
  if (!out.ok) throw new Error(out.error || 'unavailable');
  sectionCache[view] = out;
  return out;
}

function cellText(v) {
  if (v === null || v === undefined || v === '') return '—';
  if (typeof v === 'boolean') return v ? 'نعم' : 'لا';
  if (typeof v === 'object') return JSON.stringify(v).slice(0, 80);
  const s = String(v);
  if (/^\d{4}-\d{2}-\d{2}T/.test(s)) return s.slice(0, 16).replace('T', ' ');
  return s;
}

function renderSection(view) {
  const def = SECTIONS[view];
  const main = $('main');
  const cached = sectionCache[view];
  main.innerHTML = '<div class="section-head"><h2>' + esc(def.title) + '</h2>' +
    (cached && cached.rows ? '<span class="pill pill-muted">' + fmt(cached.rows.length) + ' صف</span>' : '') +
    '<span class="pill pill-muted">' + (view === 'codes' ? 'قراءة وإنشاء' : 'قراءة فقط') + '</span></div>' +
    '<p class="muted small">' + esc(def.sub) + '</p>' +
    '<div id="section-body" class="muted small" style="margin-top:14px">جارٍ التحميل…</div>';
  const body = $('section-body');
  if (cached) { paintSection(view, cached); return; }
  loadSection(view)
    .then((out) => paintSection(view, out))
    .catch((e) => {
      body.innerHTML = (view === 'codes' ? codesEditor() : '') +
        '<div class="empty-state"><b>القسم مش قادر يقرأ دلوقتي</b><div class="muted small">' +
        esc(String(e && e.message ? e.message : e)) + '</div>' +
        '<div class="muted small">' + esc(def.note || 'القسم ده بيقرا من جداول التطبيق. لو المشروع بيرد بخطأ، مفيش رقم معروض — مش صفر.') +
        '</div></div>';
      if (view === 'codes') codesForm();
    });
}

/** The invite-code editor: the panel had only the list, and the owner asked for codes to be made on
 *  the platform (31 Dec 2026). It posts to the worker, which calls admin_codes_create - the same admin
 *  RPC the list reads - so nothing here writes to the database directly. */
/** The editor markup, from one place. Every branch that can end up on screen (rows, no rows, a failed
 *  read) uses this, so the form can never be emitted twice - it was, because renderSection and
 *  paintSection each wrote their own copy (1 Jan 2027). */
function codesEditor() {
  return '<div class="section-head" style="margin-top:18px"><h2>كود جديد</h2></div>' +
    '<p class="muted small">الكود بيتعمل من هنا وبيتطبق على الحساب لما صاحبه يستخدمه في التطبيق.</p>' +
    '<div id="codes-create"></div>';
}

function codesForm() {
  const box = document.getElementById('codes-create');
  if (!box) return;
  box.innerHTML =
    '<div class="rel-field"><label>النوع</label><select id="cc-kind" class="inp">' +
      '<option value="public">عام (يتكرر استخدامه)</option><option value="private">خاص (استخدام واحد)</option></select></div>' +
    '<div class="rel-field"><label>الباقة</label><select id="cc-tier" class="inp">' +
      '<option value="plus">بلس (50)</option><option value="pro">احترافي (100)</option><option value="unlimited">صيدلية (200)</option></select></div>' +
    '<div class="rel-field"><label>الكود (سيبه فاضي ويتولّد)</label><input id="cc-code" class="inp" placeholder="تلقائي"></div>' +
    '<div class="rel-field"><label>عدد الاستخدامات</label><input id="cc-uses" class="inp num" value="1"></div>' +
    '<div class="rel-field"><label>مدة الباقة (أيام)</label><input id="cc-days" class="inp num" value="30"></div>' +
    '<div class="rel-field"><label>عدد الأكواد</label><input id="cc-count" class="inp num" value="1"></div>' +
    '<div class="rel-field"><label>الكود ينتهي في (اختياري)</label><input id="cc-exp" class="inp" placeholder="2027-02-01T00:00:00+02:00"></div>' +
    '<button id="cc-go" class="btn primary">أنشئ الكود</button>' +
    '<div id="cc-out" class="muted small" style="margin-top:8px"></div>';
  const btn = document.getElementById('cc-go');
  if (btn) btn.onclick = codesCreate;
}

function codesGen(n) {
  const a = 'ABCDEFGHJKLMNPQRSTUVWXYZ23456789';
  let out = '';
  const r = new Uint8Array(n);
  crypto.getRandomValues(r);
  for (let i = 0; i < n; i++) out += a[r[i] % a.length];
  return out;
}

async function codesCreate() {
  const out = document.getElementById('cc-out');
  const btn = document.getElementById('cc-go');
  const kind = (document.getElementById('cc-kind') || {}).value || 'public';
  const tier = (document.getElementById('cc-tier') || {}).value || 'pro';
  const typed = ((document.getElementById('cc-code') || {}).value || '').trim();
  const code = typed || codesGen(8);
  const body = {
    kind,
    tier,
    code,
    max_uses: Number((document.getElementById('cc-uses') || {}).value || 1),
    plan_days: Number((document.getElementById('cc-days') || {}).value || 30),
    count: Number((document.getElementById('cc-count') || {}).value || 1),
    expires_at: ((document.getElementById('cc-exp') || {}).value || '').trim() || null,
  };
  if (btn) btn.disabled = true;
  if (out) out.textContent = 'بيتعمل…';
  try {
    const r = await fetch('/api/codes/create', {
      method: 'POST',
      credentials: 'same-origin',
      headers: { 'content-type': 'application/json' },
      body: JSON.stringify(body),
    });
    const d = await r.json();
    if (!r.ok || !d.ok) throw new Error(d.error || 'http ' + r.status);
    if (out) out.innerHTML = '<b>اتعمل:</b> ' + esc(code) + ' — ' + esc(tier) + ' لمدة ' + esc(String(body.plan_days)) + ' يوم';
    sectionCache.codes = null;
    renderSection('codes');
  } catch (e) {
    if (out) out.textContent = 'مرفوض: ' + String(e.message || e);
  } finally {
    if (btn) btn.disabled = false;
  }
}

function paintSection(view, out) {
  const def = SECTIONS[view];
  const body = $('section-body');
  if (!body) return;
  const rows = out && out.rows;
  if (!rows) { body.textContent = 'مفيش بيانات'; return; }
  if (!rows.length) {
    body.innerHTML = (view === 'codes' ? codesEditor() : '') +
      '<div class="empty-state"><b>مفيش بيانات</b><div class="muted small">الجدول موجود وفاضي — مفيش صف واحد لحد الآن.</div></div>';
    if (view === 'codes') codesForm();
    return;
  }
  // Only the columns this table actually carries: a column the pack does not have would print a row
  // of dashes that reads like missing data rather than a missing column.
  const cols = (def.cols || Object.keys(rows[0]).slice(0, 6).map((k) => [k, k]))
    .filter((c) => Object.prototype.hasOwnProperty.call(rows[0], c[0]));
  // An id column is a key, not information: on a phone it would eat the whole width and push the
  // column that matters off screen, so it is marked and hidden there.
  const cls = (key) => (/^id$|_id$/.test(key) ? ' class="col-id"' : '');
  const head = cols.map((c) => '<th' + cls(c[0]) + '>' + esc(c[1]) + '</th>').join('');
  const trs = rows.slice(0, 200).map((r) =>
    '<tr>' + cols.map((c) => '<td' + cls(c[0]) + '>' + esc(cellText(r[c[0]])) + '</td>').join('') + '</tr>').join('');
  const editor = (view === 'codes') ? codesEditor() : '';
  body.innerHTML = editor + '<div class="table-wrap"><table><thead><tr>' + head + '</tr></thead><tbody>' + trs + '</tbody></table></div>';
  if (view === 'codes') codesForm();
  labelTables(body);
  applyFilter();
}


/** The header row of every table is a plain <tr> of <th>. On a phone the table becomes cards, so the
 *  header row has to leave the flow (it rendered as an empty card, 24 Dec 2026) and each cell needs its
 *  own label, which the card layout shows above the value via td::before[data-label]. */
function labelTables(root) {
  root.querySelectorAll('table').forEach((t) => {
    const first = t.rows[0];
    if (!first || !first.cells.length) return;
    const ths = [...first.cells].filter((c) => c.tagName === 'TH');
    if (!ths.length) return;
    const labels = [...first.cells].map((c) => c.textContent.trim());
    if (!t.tHead) {
      const head = document.createElement('thead');
      head.appendChild(first.cloneNode(true));
      t.insertBefore(head, t.firstChild);
      first.remove();
    }
    [...t.tBodies[0].rows].forEach((r) => {
      [...r.cells].forEach((c, i) => { if (labels[i]) c.setAttribute('data-label', labels[i]); });
    });
  });
}

function kpi(label, value, sub, color) {
  return `<div class="card kpi"><div class="kpi-label">${label}</div>
    <div class="kpi-value num">${value}</div>
    <div class="kpi-sub" style="color:${color}">${sub}</div></div>`;
}

function viewOverview(d) {
  const a = d.active || {};
  const packsOk = d.packs.filter((p) => p.version).length;
  return `
  <div class="head">
    <div><h2 class="page">نظرة عامة</h2>
      <div class="page-sub">آخر قراءة من نفس جداول التطبيق وملفات الباكدجات</div></div>
    <div class="muted small">${d.me.admin ? 'حساب إدارة' : 'قراءة فقط'}</div>
  </div>
  <div class="grid">
    ${kpi('الإصدار النشط', esc(a.version_name || '—'), 'version_code ' + fmt(a.version_code) + ' · منشور', '#8fe08d')}
    ${kpi('الباكدجات', fmt(d.packs.length) + ' باكات', packsOk + ' منها ليها نسخة منشورة', '#7fc6ff')}
    ${kpi('الأسعار', fmt(d.prices.count), 'v' + esc(d.prices.version || '—'), '#6fe3d8')}
    ${kpi('الكتالوج', fmt(d.catalog.products), 'منتج في 16 شارد', '#c6ccd6')}
  </div>
  <div class="hero">
    <div class="hero-row">
      <div>
        <div style="font-size:13px;font-weight:800">الإصدار ${esc(a.version_name || '—')} ${a.is_active ? 'نشط' : ''}</div>
        <div class="muted small" style="margin-top:6px">${esc(a.sha256 ? 'sha256 ' + a.sha256.slice(0, 12) + '…' : '')} · ${fmt(a.size_bytes)} بايت</div>
      </div>
      <div style="display:flex;gap:8px">
        <span class="tag tag-on">${a.is_active ? 'نشط' : 'غير نشط'}</span>
        <span class="tag tag-off">APK</span>
      </div>
    </div>
    <div class="bar"><i style="width:100%"></i></div>
  </div>
  <div class="two">
    <div class="card">
      <div class="card-head"><div class="card-title">الإصدارات</div><button class="link" data-go="versions">عرض الكل</button></div>
      <table><tr><th>الإصدار</th><th>الكود</th><th>الحجم</th><th>الحالة</th></tr>
      ${d.versions.slice(0, 5).map((v) => `<tr><td style="font-weight:700">${esc(v.version_name)}</td>
        <td class="muted num">${fmt(v.version_code)}</td><td class="muted num">${(v.size_bytes / 1048576).toFixed(1)} MB</td>
        <td>${v.is_active ? '<span class="tag tag-on">نشط</span>' : '<span class="tag tag-off">مؤرشف</span>'}</td></tr>`).join('')}
      </table>
    </div>
    <div class="card" style="padding:16px">
      <div class="card-title">الباكدجات</div>
      <div class="muted small" style="margin-top:4px">الحالة من نفس ملفات التطبيق</div>
      <div class="list">
        ${d.packs.map((p) => `<div class="list-row"><span>${esc(p.label)}</span><span class="bar"><i style="width:${p.version ? 100 : 8}%"></i></span>
          <span class="muted num">${p.version ? 'v' + esc(p.version) : esc(p.error || '—')}</span></div>`).join('')}
      </div>
    </div>
  </div>`;
}

function viewVersions(d) {
  const rel = state.releases || { entries: [], active: null };
  const head = rel.active || rel.entries[0] || null;
  const top = rel.entries.reduce((m, v) => Math.max(m, Number(v.version_code) || 0), 0);
  const admin = d.me && d.me.admin;
  const f = state.relForm || {};

  const phone = head
    ? `<div class="rel-phone">
        <div class="rel-line"><span class="muted">version_code</span><b class="num">${fmt(head.version_code)}</b></div>
        <div class="rel-line"><span class="muted">version_name</span><b>${esc(head.version_name)}</b></div>
        <div class="rel-line"><span class="muted">apk_url</span><b class="rel-mono">${esc(String(head.apk_url || '').replace('https://cdn.pharmadex.workers.dev', ''))}</b></div>
        <div class="rel-line"><span class="muted">sha256</span><b class="rel-mono">${esc((head.sha256 || '').slice(0, 8))}…${esc((head.sha256 || '').slice(-4))}</b></div>
        <div class="rel-line"><span class="muted">size_bytes</span><b class="num">${fmt(head.size_bytes)}</b></div>
        <div class="rel-line"><span class="muted">is_active</span><b><span class="tag tag-on">نشط</span></b></div>
        <div class="rel-line"><span class="muted">المصدر</span><b class="rel-mono">cdn.pharmadex.workers.dev/versions.json</b></div>
      </div>
      <div class="muted small" style="margin-top:10px">التطبيق بيقرا الملف ده بس. لو مش متاح، بيقول «مش قادر يتأكد من التحديث» — مش «أنت على آخر إصدار».</div>`
    : '<div class="empty-state"><b>مفيش إصدار نشط</b><div class="muted small">versions.json مفيهوش صف نشط — التطبيق مش هيلاقي تحديث.</div></div>';

  const rows = rel.entries.slice(0, 12).map((v) => `<tr>
      <td style="font-weight:700">${esc(v.version_name)}</td>
      <td class="muted num">${fmt(v.version_code)}</td>
      <td class="muted num">${v.size_bytes ? (v.size_bytes / 1048576).toFixed(1) + ' MB' : '—'}</td>
      <td>${v.is_active ? '<span class="tag tag-on">نشط</span>' : '<span class="tag tag-off">مؤرشف</span>'}</td>
    </tr>`).join('');

  return `
  <div class="head"><div><h2 class="page">الإصدارات</h2>
    <div class="page-sub">النشر بيكتب versions.json ويرفع الـAPK على R2 — مفيش أي صف في Supabase في المسار ده.</div></div></div>
  <div class="rel-grid">
    <div class="card rel-card">
      <h3>نشر إصدار جديد</h3>
      ${admin ? `
      <label class="rel-drop" id="rel-drop" for="rel-file">
        <input id="rel-file" type="file" accept=".apk,application/vnd.android.package-archive" hidden>
        <b>اسحب ملف الـAPK هنا أو اختار من الجهاز</b>
        <span class="muted small">بيقرا رقم النسخة والتوقيع من الملف نفسه قبل النشر</span>
      </label>
      <div id="rel-fileinfo" class="rel-file" ${f.name ? '' : 'hidden'}>
        <span>${esc(f.name || '')}</span>
        <span class="${f.error ? 'rel-bad' : 'rel-ok'}">${esc(f.label || '')}</span>
      </div>
      <div class="rel-row">
        <div class="rel-field"><label>رقم النسخة</label><input id="rel-name" class="inp" value="${esc(f.versionName || '')}" placeholder="1.0.226"></div>
        <div class="rel-field"><label>versionCode (من الملف)</label><input id="rel-code" class="inp num" value="${f.versionCode == null ? '' : f.versionCode}" readonly></div>
      </div>
      <div class="rel-field"><label>ملاحظات الإصدار — عربي</label><textarea id="rel-ar" class="inp rel-ta">${esc(f.notesAr || '')}</textarea></div>
      <div class="rel-field"><label>Release notes — English</label><textarea id="rel-en" class="inp rel-ta ltr">${esc(f.notesEn || '')}</textarea></div>
      <div id="rel-guards"></div>
      <button id="rel-publish" class="btn rel-publish" ${f.versionCode == null ? 'disabled' : ''}>انشر ${esc(f.versionName || 'الإصدار')}</button>
      <div id="rel-result" class="rel-result" hidden></div>
      ` : '<div class="empty-state"><b>الحساب ده مش حساب إدارة</b><div class="muted small">النشر متاح لحساب الإدارة بس.</div></div>'}
    </div>
    <div>
      <div class="card rel-card">
        <h3>اللي الهاتف هيقراه بالظبط</h3>
        ${phone}
      </div>
      <div class="card rel-card" style="margin-top:16px">
        <h3>الإصدارات المنشورة</h3>
        <table class="rel-table"><tr><th>الإصدار</th><th>الكود</th><th>الحجم</th><th>الحالة</th></tr>${rows || '<tr><td colspan="4" class="muted small">مفيش إصدارات في الملف.</td></tr>'}</table>
        <div class="muted small" style="margin-top:8px">أعلى كود منشور: ${top ? fmt(top) : '—'}</div>
      </div>
    </div>
  </div>`;
}

function viewPacks(d) {
  return `
  <div class="head"><div><h2 class="page">الباكدجات</h2>
    <div class="page-sub">نفس ملفات .version.txt اللي التطبيق بينزّل منها</div></div></div>
  <div class="card" style="margin-top:18px">
    <table><tr><th>الباكدج</th><th>الملف</th><th>النسخة المنشورة</th></tr>
    ${d.packs.map((p) => `<tr><td style="font-weight:700">${esc(p.label)}</td>
      <td class="muted" style="font-size:11.5px">${esc(p.file)}</td>
      <td class="num">${p.version ? 'v' + esc(p.version) : '<span class="muted">' + esc(p.error || '—') + '</span>'}</td></tr>`).join('')}
    </table>
  </div>`;
}

function viewPrices(d) {
  return `
  <div class="head"><div><h2 class="page">الأسعار</h2>
    <div class="page-sub">نفس prices.json اللي التطبيق والمنصة بيقروا منه</div></div></div>
  <div class="grid" style="grid-template-columns:repeat(2,1fr)">
    ${kpi('بطاقات مسعّرة', fmt(d.prices.count), 'مفتاح في prices.json', '#6fe3d8')}
    ${kpi('نسخة الأسعار', esc(d.prices.version || '—'), 'من نفس ملف الباكدج', '#7fc6ff')}
  </div>
  <div class="notice">السعر المعروض في التطبيق بييجي من الملف ده مباشرة — تعديله هنا هو تعديل السعر هناك.</div>`;
}

function viewDirectory(d) {
  const total = d.catalog.products || 1;
  return `
  <div class="head"><div><h2 class="page">الدليل العلاجي</h2>
    <div class="page-sub">التوزيع من نفس شاردات الكتالوج</div></div></div>
  <div class="card" style="padding:16px;margin-top:18px">
    <div class="card-title">الأقسام</div>
    <div class="list">
      ${Object.entries(d.catalog.departments || {}).map(([k, v]) => `<div class="list-row"><span>${esc(k)}</span>
        <span class="bar"><i style="width:${Math.max(4, Math.round((v / total) * 100))}%"></i></span>
        <span class="muted num">${fmt(v)}</span></div>`).join('')}
    </div>
  </div>`;
}

function viewCategories(d) {
  return `
  <div class="head"><div><h2 class="page">التصنيفات</h2>
    <div class="page-sub">أشكال الجرعة الأكثر شيوعاً في الكتالوج</div></div></div>
  <div class="card" style="padding:16px;margin-top:18px">
    <div class="list">
      ${Object.entries(d.catalog.forms || {}).map(([k, v]) => `<div class="list-row"><span>${esc(k)}</span>
        <span class="bar"><i style="width:${Math.max(4, Math.round((v / (d.catalog.products || 1)) * 100))}%"></i></span>
        <span class="muted num">${fmt(v)}</span></div>`).join('')}
    </div>
  </div>`;
}

// The header search filters whatever the open section is showing: table rows and list cards.
// Nothing is re-fetched, so what it hides is exactly what the section rendered.
function applyFilter() {
  const box = $('q');
  if (!box) return;
  const q = box.value.trim().toLowerCase();
  const main = $('main');
  if (!main) return;
  main.querySelectorAll('tbody tr, li, .card, .row').forEach((r) => {
    const hit = q === '' || r.textContent.toLowerCase().includes(q);
    r.hidden = !hit;
  });
}

function relSetForm(patch) {
  state.relForm = { ...(state.relForm || {}), ...patch };
  render();
}

function relGuards() {
  const rel = state.releases || { entries: [], active: null };
  const head = rel.active || rel.entries[0] || null;
  const top = rel.entries.reduce((m, v) => Math.max(m, Number(v.version_code) || 0), 0);
  const f = state.relForm || {};
  const out = [];
  if (f.versionCode == null) {
    out.push(['', 'مستني ملف — الكود بيتقرا من الـAPK نفسه.']);
  } else if (head && Number(f.versionCode) <= Number(head.version_code)) {
    out.push(['warn', 'الكود ' + fmt(f.versionCode) + ' مش أكبر من آخر إصدار منشور (' + fmt(head.version_code) + '). النشر متوقف لحد ما الكود يزيد.']);
  } else if (Number(f.versionCode) <= top) {
    out.push(['warn', 'الكود ' + fmt(f.versionCode) + ' اتنشر قبل كده (أعلى كود ' + fmt(top) + ').']);
  } else {
    out.push(['ok', 'الكود ' + fmt(f.versionCode) + ' أكبر من آخر إصدار منشور (' + (head ? fmt(head.version_code) : '—') + ') — الشرط الأول متحقق.']);
  }
  out.push(['ok', 'بعد النشر هيبقى فيه صف واحد نشط؛ الصف القديم بيتقفل في نفس الكتابة — الشرط الثاني.']);
  if (!f.notesAr || !f.notesEn) out.push(['warn', 'الملاحظات بالعربي والإنجليزي مطلوبة قبل النشر.']);
  return out;
}

function relPaintGuards() {
  const box = $('rel-guards');
  const btn = $('rel-publish');
  if (!box) return;
  const g = relGuards();
  box.innerHTML = g.map(([k, t]) => '<div class="rel-guard' + (k === 'warn' ? ' warn' : '') + '"><span class="rel-dot"></span><span>' + esc(t) + '</span></div>').join('');
  const blocked = g.some(([k]) => k === 'warn');
  if (btn) btn.disabled = blocked || !state.relFile;
}

async function relPickFile(file) {
  if (!file) return;
  state.relFile = file;
  relSetForm({ name: file.name, label: 'بيقرا الملف…', versionCode: null, versionName: '', error: false });
  const body = new FormData();
  body.append('apk', file);
  try {
    const r = await fetch('/api/releases/inspect', {
      method: 'POST',
      credentials: 'same-origin',
      body,
    });
    const d = await r.json();
    if (!r.ok) throw new Error(d.detail || d.error || 'http ' + r.status);
    relSetForm({
      label: (d.size / 1048576).toFixed(1) + ' MB · موقّع' + (d.v1 && d.v2 ? ' (v1+v2)' : d.v2 ? ' (v2)' : ' (v1)') + ' · versionCode ' + d.versionCode,
      versionCode: d.versionCode,
      versionName: d.versionName || '',
      error: false,
    });
  } catch (e) {
    state.relFile = null;
    relSetForm({ label: 'مرفوض: ' + String(e.message || e), versionCode: null, error: true });
  }
}

async function relPublish() {
  const f = state.relForm || {};
  const btn = $('rel-publish');
  const out = $('rel-result');
  if (!state.relFile || !btn) return;
  btn.disabled = true;
  if (out) { out.hidden = false; out.className = 'rel-result'; out.textContent = 'بيرفع الملف…'; }
  const body = new FormData();
  body.append('apk', state.relFile);
  body.append('version_name', f.versionName || '');
  body.append('notes_ar', f.notesAr || '');
  body.append('notes_en', f.notesEn || '');
  try {
    const r = await fetch('/api/releases', {
      method: 'POST',
      credentials: 'same-origin',
      body,
    });
    const d = await r.json();
    if (!r.ok) {
      const why = {
        version_code_not_ahead: 'الكود مش أكبر من النشط (' + fmt((d.detail || {}).active) + ').',
        version_code_already_published: 'الكود اتنشر قبل كده (أعلى كود ' + fmt((d.detail || {}).highest) + ').',
        notes_required: 'الملاحظات بالعربي والإنجليزي مطلوبة.',
        apk_rejected: 'الملف مرفوض: ' + (d.detail || ''),
        no_apk: 'مفيش ملف مرفوع.',
        forbidden: 'الحساب ده مش حساب إدارة.',
      }[d.error] || (d.error || 'http ' + r.status);
      throw new Error(why);
    }
    if (out) {
      out.className = 'rel-result ok';
      out.textContent = 'اتنشر ' + d.entry.version_name + ' (كود ' + d.entry.version_code + '). ' +
        (d.served === true ? 'versions.json بيتقرا من الـCDN وفيه الصف النشط.' : d.served === false ? 'تحذير: الـCDN لسه بيرجّع نسخة مفيهاش الإصدار — راجع الكاش.' : 'اتكتب، وقراءة الـCDN مش متأكدة.');
    }
    state.relFile = null;
    state.relForm = null;
    state.releases = await api('/api/releases').catch(() => state.releases);
    state.data = await api('/api/summary').catch(() => state.data);
    setTimeout(render, 1200);
  } catch (e) {
    if (out) { out.className = 'rel-result bad'; out.textContent = 'مش اتنشر: ' + String(e.message || e); }
    if (btn) btn.disabled = false;
  }
}

function wireVersions() {
  const input = $('rel-file');
  const drop = $('rel-drop');
  if (input) input.onchange = () => relPickFile(input.files && input.files[0]);
  if (drop) {
    drop.ondragover = (e) => { e.preventDefault(); drop.classList.add('over'); };
    drop.ondragleave = () => drop.classList.remove('over');
    drop.ondrop = (e) => {
      e.preventDefault();
      drop.classList.remove('over');
      const f = e.dataTransfer && e.dataTransfer.files && e.dataTransfer.files[0];
      if (f) relPickFile(f);
    };
  }
  const ar = $('rel-ar');
  const en = $('rel-en');
  if (ar) ar.oninput = () => { state.relForm = { ...(state.relForm || {}), notesAr: ar.value }; relPaintGuards(); };
  if (en) en.oninput = () => { state.relForm = { ...(state.relForm || {}), notesEn: en.value }; relPaintGuards(); };
  const nm = $('rel-name');
  if (nm) nm.oninput = () => { state.relForm = { ...(state.relForm || {}), versionName: nm.value }; };
  const btn = $('rel-publish');
  if (btn) btn.onclick = relPublish;
  relPaintGuards();
}

function wire() {
  const box = $('q');
  if (box) {
    box.oninput = applyFilter;
    box.onkeydown = (e) => { if (e.key === 'Escape') { box.value = ''; applyFilter(); } };
  }
  applyFilter();
  document.querySelectorAll('[data-go]').forEach((b) => (b.onclick = () => nav(b.dataset.go)));
  if (state.view === 'versions') wireVersions();
}

$('login-form').addEventListener('submit', async (ev) => {
  ev.preventDefault();
  $('login-error').hidden = true;
  const btn = ev.target.querySelector('button');
  btn.disabled = true;
  try {
    await signIn($('password').value, ($('setup-token') || {}).value);
    await boot();
  } catch (e) {
    showLogin(e.message);
  } finally {
    btn.disabled = false;
  }
});

// Phone: the side nav is a drawer. It closes on a choice, on the scrim, on Escape, or on a wider window.
const burger = $('burger');
const scrim = $('scrim');
const closeDrawer = () => document.body.classList.remove('drawer-open');
if (burger) burger.onclick = () => document.body.classList.toggle('drawer-open');
if (scrim) scrim.onclick = closeDrawer;
document.addEventListener('keydown', (e) => { if (e.key === 'Escape') closeDrawer(); });
document.querySelectorAll('.nav').forEach((b) => b.addEventListener('click', closeDrawer));
document.addEventListener('keydown', (e) => { if (e.key === 'Escape') closeDrawer(); });
window.addEventListener('resize', () => { if (window.innerWidth > 760) closeDrawer(); });

$('logout').onclick = async () => {
  try { await fetch('/api/logout', { method: 'POST', credentials: 'same-origin' }); } catch (e) {}
  state.me = null;
  state.data = null;
  state.releases = null;
  showLogin();
};

document.querySelectorAll('.nav').forEach((b) => (b.onclick = () => nav(b.dataset.view)));

boot();

// ⌘K / Ctrl+K puts the cursor in the header search, the shortcut the mockup shows.
document.addEventListener('keydown', (e) => {
  if ((e.metaKey || e.ctrlKey) && String(e.key).toLowerCase() === 'k') {
    const box = $('q');
    if (box && !$('app').hidden) { e.preventDefault(); box.focus(); box.select(); }
  }
});
