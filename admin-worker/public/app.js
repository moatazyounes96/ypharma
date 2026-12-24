// The admin panel's own client. No framework, no build step: one page that reads /api/summary and
// renders whichever section is chosen. Every number on screen came from that one response, which
// came from the app's own tables and pack files.

const SB = 'https://uzzjhfreypqxzswfkqgf.supabase.co';
const KEY = 'sb_publishable_jna_Z0dITT4j3zU60DylXw_l_dYjfQU';

const state = { token: sessionStorage.getItem('pd_admin_token') || '', me: null, data: null, view: 'overview' };

const $ = (id) => document.getElementById(id);
const fmt = (n) => (n == null ? '—' : Number(n).toLocaleString('en-US'));
const esc = (s) => String(s == null ? '' : s).replace(/[&<>"']/g, (c) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));

async function api(path, opts = {}) {
  const r = await fetch(path, {
    ...opts,
    headers: { 'content-type': 'application/json', ...(state.token ? { authorization: 'Bearer ' + state.token } : {}), ...(opts.headers || {}) },
  });
  if (!r.ok) throw new Error((await r.json().catch(() => ({}))).error || 'http ' + r.status);
  return r.json();
}

function showLogin(msg) {
  $('login').hidden = false;
  $('app').hidden = true;
  if (msg) { $('login-error').textContent = msg; $('login-error').hidden = false; }
}

async function signIn(email, password) {
  const r = await fetch(`${SB}/auth/v1/token?grant_type=password`, {
    method: 'POST',
    headers: { apikey: KEY, 'content-type': 'application/json' },
    body: JSON.stringify({ email, password }),
  });
  const d = await r.json();
  if (!r.ok || !d.access_token) throw new Error(d.msg || d.error_description || 'بيانات الدخول غير صحيحة');
  state.token = d.access_token;
  sessionStorage.setItem('pd_admin_token', state.token);
}

async function boot() {
  if (!state.token) return showLogin();
  try {
    state.me = await api('/api/me');
    await load();
  } catch (e) {
    state.token = '';
    sessionStorage.removeItem('pd_admin_token');
    showLogin('انتهت الجلسة، سجّل الدخول تاني');
  }
}

const VIEWS = ['overview', 'versions', 'packs', 'prices', 'directory', 'categories'];

async function load() {
  state.data = await api('/api/summary');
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
  if (state.view === 'overview') main.innerHTML = viewOverview(d);
  else if (state.view === 'versions') main.innerHTML = viewVersions(d);
  else if (state.view === 'packs') main.innerHTML = viewPacks(d);
  else if (state.view === 'prices') main.innerHTML = viewPrices(d);
  else if (state.view === 'directory') main.innerHTML = viewDirectory(d);
  else main.innerHTML = viewCategories(d);
  labelTables(main);
  wire();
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
  return `
  <div class="head"><div><h2 class="page">الإصدارات</h2>
    <div class="page-sub">نفس صف app_versions اللي التطبيق بيقرأ منه · النشر بيخلي صف واحد نشط</div></div></div>
  <div class="card" style="margin-top:18px">
    <table><tr><th>الإصدار</th><th>الكود</th><th>الحجم</th><th>sha256</th><th>الحالة</th><th></th></tr>
    ${d.versions.map((v) => `<tr>
      <td style="font-weight:700">${esc(v.version_name)}</td>
      <td class="muted num">${fmt(v.version_code)}</td>
      <td class="muted num">${(v.size_bytes / 1048576).toFixed(1)} MB</td>
      <td class="muted" style="font-size:11px">${esc((v.sha256 || '').slice(0, 16))}…</td>
      <td>${v.is_active ? '<span class="tag tag-on">نشط</span>' : '<span class="tag tag-off">مؤرشف</span>'}</td>
      <td>${v.is_active || !d.me.admin ? '' : `<button class="btn btn-sm" data-publish="${v.version_code}">نشر</button>`}</td>
    </tr>`).join('')}
    </table>
  </div>
  <div class="notice">النشر بيوقف كل الصفوف التانية ويشغّل الصف المختار — نفس اللي بيحصل في التطبيق لما بيسأل عن تحديث.</div>`;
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

function wire() {
  const box = $('q');
  if (box) {
    box.oninput = applyFilter;
    box.onkeydown = (e) => { if (e.key === 'Escape') { box.value = ''; applyFilter(); } };
  }
  applyFilter();
  document.querySelectorAll('[data-go]').forEach((b) => (b.onclick = () => nav(b.dataset.go)));
  document.querySelectorAll('[data-publish]').forEach((b) => {
    b.onclick = async () => {
      const code = Number(b.dataset.publish);
      b.disabled = true;
      try {
        await api('/api/publish', { method: 'POST', body: JSON.stringify({ version_code: code }) });
        await load();
      } catch (e) {
        b.disabled = false;
        alert('فشل النشر: ' + e.message);
      }
    };
  });
}

$('login-form').addEventListener('submit', async (ev) => {
  ev.preventDefault();
  $('login-error').hidden = true;
  const btn = ev.target.querySelector('button');
  btn.disabled = true;
  try {
    await signIn($('email').value.trim(), $('password').value);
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
window.addEventListener('resize', () => { if (window.innerWidth > 760) closeDrawer(); });

$('logout').onclick = () => {
  state.token = '';
  sessionStorage.removeItem('pd_admin_token');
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
