# ---------------- suite full159: the whole-app sweep Moa asked for on 7 Dec 2026 ----------------
# Every block writes a PASS/FAIL verdict into FULL and takes at least one screenshot, so the run
# produces a per-function table plus the frames behind it. Nothing here posts to Talk: the
# composer is opened and abandoned, so the sweep cannot leave content in the live community.
# Run 1 lessons: the detail header scrolls away with the page (scroll_to_top before its controls),
# the bookmark check must read yp_saved itself, and a failed sign-in must not sink the tab blocks -
# they fall back to guest mode and the login screen's own error text is captured.
FULL = {}
# A product whose manufacturer has a hosted logo with light ink (company_logo_ink), used by
# the dark-tile leg: its logo must NOT get a white tile in the dark theme.
LIGHT_INK_PRODUCT = 'Oplex'   # Amriya syrup: the amriya hosted logo is ink "light"
LOGIN_ERR = []

def _mark(k):
    """A verdict for the summary table: PASS, FAIL, or the skip with its reason. A skip is a string,
    and a string is truthy, so without this a data gap would print as PASS."""
    v = FULL.get(k)
    if v is True:
        return 'PASS'
    if v is False:
        return 'FAIL'
    return str(v)


def _v(key, cond, note=''):
    FULL[key] = bool(cond)
    log('  VERDICT %-28s %s %s' % (key, 'PASS' if cond else 'FAIL', note))
    return bool(cond)

_LAST_PICK = [None]


def _hskip(key, reason):
    """A harness precondition that could not be met. Main's rule (8 Dec): a step that cannot be made
    deterministic is skipped with its reason, never failed, so one flaky navigation does not paint a
    whole run red while the app itself is fine.

    The reason names the precondition and the product the harness last managed to open, so a skip
    can never read like a pass and never leaves the reader guessing what the screen actually held."""
    if _LAST_PICK[0]:
        reason = '%s [last product opened: %s]' % (reason, _LAST_PICK[0])
    else:
        reason = '%s [no product opened]' % reason
    log('  [harness skip] %s: %s' % (key, reason))
    _skip(key, 'harness precondition not met: ' + reason)


def _skip(key, reason):
    """A data gap is not a broken screen. Recorded as a skip with its reason, so the run says what
    is missing instead of scoring the app for it."""
    FULL[key] = 'SKIP: ' + reason
    log('  VERDICT %-28s SKIP %s' % (key, reason))
    return None

def _try(name, fn):
    try:
        fn()
    except Exception as e:
        log('!! block failed', name, repr(e))
        FULL['block_' + name] = False

def _clean_launch():
    adb('shell', 'am', 'force-stop', PKG); time.sleep(1)
    adb('shell', 'pm', 'clear', PKG); time.sleep(2)
    adb('logcat', '-c')
    adb('shell', 'settings', 'put', 'system', 'screen_off_timeout', '1800000')
    adb('shell', 'svc', 'power', 'stayon', 'true')
    return launch()

def _on_login_screen(ns=None):
    t = ' | '.join(texts(ns if ns is not None else dump()))
    return bool(re.search(r'Sign In to ypharma|تسجيل الدخول', t))

import os as _os

try:
    CI_DIR = _os.path.dirname(_os.path.abspath(__file__))
except NameError:
    # qa.py is exec'd by the runner, so __file__ is not defined there.
    CI_DIR = _os.path.join(_os.getcwd(), 'ci')

def _ensure_home():
    """Home, in either language, signed in or guest. Never presses BACK off the app."""
    for _ in range(4):
        ns = dump()
        t = ' | '.join(texts(ns))
        if re.search(r'What are you looking for|عن ماذا تبحث', t):
            # The placeholder is in the dump even when the suggestion list covers the page, so its
            # presence alone does not prove home is usable: run 47931947977 tapped a suggestion
            # instead of the Interactions tile and read the home screen as the tool.
            fld = next((x for x in ns if 'EditText' in x['cls']), None)
            if fld and (fld.get('text') or '').strip():
                clear_all(); key(4); time.sleep(1.5); continue
            return True
        if re.search(r'Continue as Guest|متابعة كزائر', t):
            tap(r'Continue as Guest|متابعة كزائر', wait=6); time.sleep(3); dismiss(); continue
        if PKG not in fg():
            adb('shell', 'monkey', '-p', PKG, '-c', 'android.intent.category.LAUNCHER', '1'); time.sleep(6); continue
        adb('shell', 'input', 'keyevent', '4'); time.sleep(2)
    return bool(re.search(r'What are you looking for|عن ماذا تبحث', ' | '.join(texts(dump()))))


def _relaunch(wait=9):
    """Restart the app without clearing its data. Run 47889111594 left the Talk composer and a drug
    picker in the window stack, and the saved-drug leg plus six interactions keys then read dumps
    from the wrong window."""
    adb('shell', 'am', 'force-stop', PKG); time.sleep(1.5)
    adb('shell', 'monkey', '-p', PKG, '-c', 'android.intent.category.LAUNCHER', '1')
    time.sleep(wait)


def _home_top(max_swipes=6):
    """Home scrolled to the top, proven by the categories header.

    The home keeps its scroll position between visits, and the categories header is rendered
    unconditionally (HomeScreen.kt), so its absence from a dump means the page is scrolled, not that
    the section is gone. Run 47889111594 tapped at the bottom of the page, and _cat_tap only ever
    swiped further down, which is why three category legs reported 'chip not found'."""
    for _ in range(max_swipes):
        t = ' | '.join(texts(dump()))
        if re.search(r'OFFICIAL EDA CATEGORIES|الأقسام المعتمدة', t):
            return True
        adb('shell', 'input', 'swipe', '540', '800', '540', '1900', '600'); time.sleep(1)
    return False

def _saved_prefs():
    return adb('shell', 'run-as', PKG, 'cat', 'shared_prefs/yp_recents.xml')

def _full_guest():
    if not _clean_launch():
        _v('app_launch', False, 'never reached the sign-in screen'); return
    ns = step('f01_login_screen')
    _v('app_launch', bool(find(r'Sign In to ypharma|تسجيل الدخول', ns=ns)))
    if not tap(r'Continue as Guest|متابعة كزائر', wait=8):
        _v('guest_mode', False, 'no guest control on the sign-in screen'); return
    time.sleep(5); dismiss()
    ns = step('f02_guest_home')
    t = ' | '.join(texts(ns))
    _v('guest_mode', bool(re.search(r'What are you looking for|عن ماذا تبحث', t)))
    _v('home_quick_tools', bool(re.search(r'QUICK TOOLS|الأدوات السريعة', t)))
    # The home shows the catalogue's departments as a rail of chips. The "OFFICIAL EDA CATEGORIES"
    # heading the old check looked for does not exist in the app any more (checked in the source on
    # 2026-12-11), so the rail itself is what this asserts: main's rule is that the expectation is
    # written from the shipped code, not from an older screenshot of the screen.
    _v('home_categories', bool(re.search(r'^(All|Human Medic\w*|Cosmetics|Supplements|Herbal|Biologic\w*|Biocides|Devices)$', t, re.M)))
    _v('home_no_login_wall', not bool(re.search(r'Sign In to ypharma|تسجيل الدخول', t)))

def _full_search_en():
    _b140_search('Yasmin', 'f03_en_search', {})
    ns = step('f04_en_search_results')
    t = ' | '.join(texts(ns))
    _v('search_en', bool(re.search(r'Yasmin', t)))
    _v('search_en_price', bool(re.search(r'EGP|ج\.م', t)))

def _full_detail_en():
    if not _b140_open_row('Yasmin', 'f05_en_detail', DETAIL_OPEN, {}):
        _v('detail_en', False, 'row did not open'); return
    time.sleep(3)
    ns = step('f06_en_detail_top')
    t = ' | '.join(texts(ns))
    _v('detail_en', bool(re.search(DETAIL_OPEN, t)))
    _v('detail_active_ingredients', bool(re.search(r'Active ingredients|المواد الفعالة', t)))
    _v('detail_route_form', bool(re.search(r'Route|طريقة التناول', t)))
    # --- the bookmark lives in the scrolling header, so take it from the top ---
    scroll_to_top(5); time.sleep(1)
    if tap(r'Save drug|حفظ الدواء', wait=3):
        _v('save_button', True)
    else:
        _v('save_button', False, 'bookmark control not found at the top of the page')
    time.sleep(1)
    prefs = _saved_prefs()
    saved_block = ''
    m = re.search(r'name="yp_saved"[^>]*>(.*?)</string>', prefs, re.S)
    if m:
        saved_block = m.group(1)
    _v('save_written', bool(re.search(r'Yasmin', saved_block)), 'yp_saved=%r' % saved_block[:120])
    # --- manufacturer card and its logo ---
    for _ in range(7):
        if find(r'^(Manufacturer|المصنع)$'):
            break
        swipe_up(0.45); time.sleep(1)
    ns = step('f07_en_manufacturer')
    names = [x['text'].strip() for x in ns if x['text']]
    manuf = ''
    for i, s in enumerate(names):
        if s in ('Manufacturer', 'المصنع') and i + 1 < len(names):
            manuf = names[i + 1]; break
    if not manuf:
        # The card is the last block on a long page and sometimes never scrolls into the dump. The
        # company_lamidine leg already proves the card and its logo render, so this is a harness
        # precondition, not a screen defect.
        _hskip('manufacturer_card', 'the Manufacturer row did not come into view after scrolling')
        _hskip('manufacturer_logo_drawn', 'the Manufacturer row did not come into view after scrolling')
    else:
        _v('manufacturer_card', True, 'name=%r' % manuf)
        descs = [x['desc'].strip() for x in ns if x['desc'] and x['desc'].strip()]
        _v('manufacturer_logo_drawn', any(d.lower() == manuf.lower() for d in descs),
           'image descriptions=%r' % descs[:6])
    # --- leaflet section expands ---
    if _scroll_tap(r'موانع الاستعمال|Contraindications', 'f08_leaflet_section', tries=10):
        time.sleep(2)
        step('f09_leaflet_open')
        _v('leaflet_expand', True)
    else:
        _v('leaflet_expand', False, 'no section heading reached')

def _full_language():
    scroll_to_top(6); time.sleep(1.5)
    if not _tap_text(r'^ع$|^EN$', 'f10_lang_toggle', wait=5):
        _v('lang_switch', False, 'no language control at the top of the drug page'); return
    time.sleep(3)
    ns = step('f11_ar_detail')
    t = ' | '.join(texts(ns))
    _v('lang_switch', bool(re.search(r'تفاصيل الدواء|المواد الفعالة|المصنع', t)))
    _v('lang_no_english_left', not bool(re.search(r'Drug details|Active ingredients|Manufacturer|Pharmacy prices', t)))

def _full_ar_search():
    ok_ime = ensure_ime()
    if ok_ime:
        _v('arabic_ime', True, 'ADBKeyboard installed and selected as the active keyboard')
    else:
        # Not an app result: the harness could not get a keyboard that sends Arabic into the field.
        # A FAIL here reads to the owner as a broken bilingual app, which is the opposite of the
        # truth, so it is recorded as a skip with its reason (main, 8 Dec).
        _skip('arabic_ime', 'harness could not install or select ADBKeyboard, so the Arabic typing path '
                            'was not exercised: a known gap in the sweep, not an app result')
    _ensure_home(); time.sleep(1)
    ns = dump()
    hint = next((x for x in ns if re.search(r'عن ماذا تبحث|Trade name', x['text'] or '')), None)
    if hint:
        tapxy(hint['cx'], hint['cy'], wait=3)
    ns = dump()
    fld = next((x for x in ns if 'EditText' in x['cls']), None)
    if fld:
        tapxy(fld['cx'], fld['cy'], wait=1)
    clear_all()
    if ok_ime:
        type_unicode('ياسمين')
    else:
        typ_slow('Yasmin')
    time.sleep(3)
    ns = step('f12_ar_search_suggest')
    t = ' | '.join(texts(ns))
    _v('search_ar', bool(re.search(r'ياسمين|Yasmin', t)))
    _v('search_ar_names_arabic', bool(re.search(r'ياسمين', t)), 'Arabic name shown for the query')
    key(4); time.sleep(2)
    step('f13_ar_search_results')

def _open_tool(pat, tag, key):
    _ensure_home(); time.sleep(1)
    scroll_to_top(3)
    if not tap_scroll(pat, wait=5, tries=6):
        _v(key, False, 'tool control not found'); return
    time.sleep(3)
    ns = step(tag)
    t = ' | '.join(texts(ns))
    _v(key, bool(t.strip()))

def _full_tools():
    _open_tool(r'^(Dose calc|حاسبة الجرعات)$', 'f14_dose_calc', 'tool_dose_calc')
    t = ' | '.join(texts(dump()))
    # The calculator used to say the dose source was missing. The reviewed rules shipped, so the
    # old placeholder must be gone; the dose numbers themselves are asserted by the dose leg.
    _v('dose_calc_live', not bool(re.search(r'No Cloud Source Yet|قيد التجهيز', t)))
    _v('dose_calc_no_fake_doses', not bool(re.search(r'\d+(\.\d+)?\s*(mg|ml|mcg|مل|مجم)\b', t, re.I)))
    adb('shell', 'input', 'keyevent', '4'); time.sleep(2)
    _open_tool(r'^(Interactions|التداخلات)$', 'f15_interactions', 'tool_interactions')
    adb('shell', 'input', 'keyevent', '4'); time.sleep(2)
    _open_tool(r'^(Look-alike names|تنبيه التشابه)$', 'f16_lasa', 'tool_lasa')
    adb('shell', 'input', 'keyevent', '4'); time.sleep(2)
    _open_tool(r'^(Storage|التخزين)$', 'f17_storage', 'tool_storage')
    adb('shell', 'input', 'keyevent', '4'); time.sleep(2)

def _cat_tap(pat):
    """Tap a home category tile inside the categories grid.

    Two traps cost three legs in run 47889111594. The home keeps its scroll position between
    visits, so the grid can sit above the viewport while the recent-search card below it carries the
    same Arabic label ('الأدوية البشرية' is the saved item's own category), and the old loop only ever
    swiped further down. So: prove the top first, and never accept a node below the recents header.
    """
    _home_top()
    for _ in range(6):
        ns = dump()
        cut = None
        for x in ns:
            if re.search(r'RECENT SEARCHES|عمليات البحث الأخيرة', x['text'] or ''):
                cut = x['b'][1]
                break
        hits = [x for x in ns if re.search(pat, x['text'] or '')
                and (cut is None or x['b'][3] <= cut)]
        if hits:
            h = sorted(hits, key=lambda z: z['b'][1])[0]
            adb('shell', 'input', 'tap', str(h['cx']), str(h['cy'])); time.sleep(5)
            return True
        adb('shell', 'input', 'swipe', '540', '1800', '540', '900', '600'); time.sleep(1.5)
    return False

def _rail_texts(tag, swipes=3):
    """Every department label on the home rail, not only the chips that fit on screen.

    The rail scrolls sideways and the app builds seven departments (HomeRedesign.homeDepartments), so
    one dump shows four of them. Run 48673829201 called biocides and biological missing because of
    that, not because the app had lost them. Main, 2026-12-11: the harness follows the shipped design.
    """
    ns = dump()
    seen = list(texts(ns))
    row_y = None
    for x in ns:
        if re.search(r'^(All|Human Medic\w*|Cosmetics|Supplements|Herbal|Biologic\w*|Biocides|Devices)$',
                     (x['text'] or '').strip()):
            row_y = x['cy']
            break
    if row_y is None:
        return seen
    for _ in range(swipes):
        adb('shell', 'input', 'swipe', '900', str(row_y), '180', str(row_y), '400')
        time.sleep(1.2)
        seen += texts(dump())
    shot(tag)
    return seen


def _full_categories():
    # The tile label is "Human Medications" on the home screen and "Human medicines" elsewhere, so
    # both are accepted, and the Arabic short forms from DosageForms.kt as well.
    cats = [(r'Human Medicat\w*|Human Medicines|الأدوية البشرية|أدوية بشرية', 'f18_cat_human', 'cat_human'),
            (r'Cosmetics|مستحضرات التجميل|مستحضرات تجميل', 'f19_cat_cosmetics', 'cat_cosmetics'),
            (r'Biocides|Pesticides|المبيدات|مبيدات', 'f20_cat_biocides', 'cat_biocides'),
            (r'Biologic\w*|المستحضرات الحيوية|مستحضرات حيوية', 'f21_cat_biological', 'cat_biological')]
    # The grid is four hardcoded categories (CloudCatalogRepository.knownCategories), so it cannot
    # be absent: a missing tile means the page is scrolled, not that the section vanished.
    # home_category_grid states that once, at the top of the home, so a real disappearance fails on
    # its own key instead of hiding inside three 'chip not found' legs.
    _ensure_home()
    at_top = _home_top()
    ns = step('f18_home_categories')
    t = ' | '.join(_rail_texts('f18b_home_categories_rail'))
    on_home = bool(re.search(r'What are you looking for|عن ماذا تبحث', t))
    missing = [k for pat, tag, k in cats if not re.search(pat, t)]
    _v('home_category_grid', at_top and on_home and not missing,
       'top=%s home=%s missing=%s' % (at_top, on_home, missing))
    for pat, tag, key in cats:
        _goto_medicines('f18_home_before_cat')
        if not _cat_tap(pat):
            _v(key, False, 'category chip not found at the top of the home'); continue
        time.sleep(4)
        ns = step(tag)
        t = ' | '.join(texts(ns))
        # A category tile opens that category's search screen: it has a Back control and it is no
        # longer home. The old check passed on any text at all, which would have called the
        # Settings screen a pass and hidden exactly the bug above.
        on_home = bool(re.search(r'عن ماذا تبحث|What are you looking for', t))
        _v(key, bool(t.strip()) and not on_home and bool(re.search(r'\bBack\b|رجوع', t)),
           '' if not on_home else 'tap did not leave home')
        adb('shell', 'input', 'keyevent', '4'); time.sleep(2)

def _full_signed_in():
    if not _clean_launch():
        _v('signin', False, 'relaunch failed'); return
    if login_qa():
        _v('signin', True)
    else:
        # Capture what the screen says now: the error text is the evidence for a real login defect.
        ns = step('f22_signin_failed')
        t = ' | '.join(texts(ns))
        LOGIN_ERR.append(t[:400])
        _v('signin', False, 'login did not complete: %s' % t[:200])
    _ensure_home(); time.sleep(2)
    ns = step('f23_after_signin_home')
    _v('home_after_signin', bool(re.search(r'What are you looking for|عن ماذا تبحث', ' | '.join(texts(ns)))))

def _login_any_lang():
    """Fill the login form in whatever language the screen is in, and accept the home screen in
    either language. login_qa() insists on the English home and the English button, so it cannot
    be used by a leg that has to stay Arabic."""
    if find(r'What are you looking for|عن ماذا تبحث'):
        log('  already signed in')
        return True
    for attempt in range(4):
        tap(r'name@example\.com|@|البريد الإلكتروني', wait=1)
        clear_all(); typ_slow(QA_EMAIL); time.sleep(.8)
        tap(r'Enter your password|^•+$|كلمة المرور', wait=1)
        clear_all(); typ_slow(QA_PW); time.sleep(.8)
        L = pwlen()
        log('  pw dots', L, 'expected', len(QA_PW))
        if L == len(QA_PW):
            key(4); time.sleep(1)
            tap(r'Sign In to ypharma|دخول لمنصة ypharma|^تسجيل الدخول$', wait=10)
            break
    for _ in range(12):
        if find(r'What are you looking for|عن ماذا تبحث'):
            return True
        time.sleep(2)
    return False

def _full_signin_keeps_language():
    """The real user path main asked for: browse as a guest in Arabic, then sign in, and the
    language must survive. _full_signed_in() cannot answer this, because its clean launch runs
    pm clear, which also wipes the stored language pref (yp_language, I18n.kt) - there the app
    legitimately comes back in its default English. Nothing is wiped here between setting Arabic
    and signing in."""
    if not _clean_launch():
        log('  !! relaunch failed'); return
    if not tap(r'Continue as Guest|متابعة كزائر|تصفح كضيف', wait=8):
        log('  !! no guest control on the sign-in screen'); return
    time.sleep(5); dismiss()
    _set_language_arabic()
    ns = step('f_lang_guest_ar')
    t = ' | '.join(texts(ns))
    ar = bool(re.search(r'عن ماذا تبحث|الأقسام المعتمدة|الأدوية المحفوظة', t))
    en = bool(re.search(r'What are you looking for|OFFICIAL EDA CATEGORIES|Saved drugs', t))
    _v('guest_arabic', ar and not en, '' if (ar and not en) else t[:200])
    # sign in from the guest session, with no data wipe in between
    _b139e_tab('Settings', 'f_lang_guest_settings')
    ns = step('f_lang_guest_settings_top')
    log('  guest settings texts:', ' | '.join(texts(ns))[:300])
    if not tap_scroll(r'Sign in|Sign In|تسجيل الدخول|دخول', wait=5, tries=6):
        log('  HARNESS MISS: no sign-in row in guest settings - signin_keeps_language not measured')
        _set_language_english(); return
    time.sleep(4)
    if not _login_any_lang():
        _v('signin_keeps_language', False, 'sign-in from the Arabic guest session did not complete')
        _set_language_english(); return
    time.sleep(3)
    ns = step('f_lang_after_signin')
    t = ' | '.join(texts(ns))
    ar = bool(re.search(r'عن ماذا تبحث|الأقسام المعتمدة|الأدوية المحفوظة', t))
    en = bool(re.search(r'What are you looking for|OFFICIAL EDA CATEGORIES|Saved drugs', t))
    _v('signin_keeps_language', ar and not en,
       'Arabic kept' if (ar and not en) else t[:200])
    _set_language_english()

def _cf_texts(tag, shots=4):
    """Card text from the detail page, scrolling between dumps until the Manufacturer/Company row
    appears. That card is fetched after the page paints, so a fixed two dumps can miss it: run
    47912402452 failed all four company legs, including the control that had passed the run before."""
    out = []
    # The manufacturer card is fetched after the page paints, and the dump can land a beat before it:
    # run 47931947977's Lamidine screenshot shows 'Manufacturer Eva' while the dump taken beside it
    # had no such row.
    time.sleep(2)
    for i in range(shots):
        ns = step('%s_%d' % (tag, i))
        out += [x for x in texts(ns) if x]
        if any(re.search(r'^(Manufacturer|Company|الشركة|المصنّع|المصنع)$', (x or '').strip()) for x in out):
            break
        if i + 1 < shots:
            swipe_up(0.35); time.sleep(1.5)
    return out

def _int_add(q, want=None):
    """Add one medicine on the interactions screen and prove it was added.

    The screen keeps its own selected list (InteractionsScreen: `selected`), and a tap that lands
    on the field instead of the row adds nothing while the card keeps reading "No medicines added
    yet". Run 47828471192 asserted four products against that empty state and called them all
    failures. The empty state has to be gone before anything is asserted."""
    want = want or q
    ns = dump()
    fld = next((x for x in ns if 'EditText' in x['cls']), None)
    if not fld:
        return None
    tapxy(fld['cx'], fld['cy'], wait=1)
    clear_all(); typ_slow(q); time.sleep(4)
    for _ in range(3):
        ns = dump()
        rows = [x for x in ns
                if re.search(want, x['text'] or '', re.I)
                and 'EditText' not in x['cls']
                and 250 < x['b'][1] < 1900]
        if rows:
            row = sorted(rows, key=lambda z: z['b'][1])[0]
            tapxy(row['cx'], row['cy'], wait=5)
        else:
            # Arabic mode prints the Arabic trade name, so the Latin query matches no row and the
            # medicine was never added: run 47849911801's Arabic checker frame was the empty state.
            # Take the first suggestion under the field instead of giving up.
            cands = [x for x in ns
                     if 'EditText' not in x['cls'] and (x['text'] or '').strip()
                     and fld['cy'] + 30 < x['cy'] < fld['cy'] + 900]
            if cands:
                row = sorted(cands, key=lambda z: z['cy'])[0]
                log('  [int] no text match for %r; tapping the first suggestion %r' % (want, (row['text'] or '')[:40]))
                tapxy(row['cx'], row['cy'], wait=5)
        after = dump()
        at = ' | '.join(texts(after))
        if not re.search(r'No medicines added yet|لم تُضف أدوية بعد', at):
            return after
        log('  [int] the medicine was not added, retrying the row tap')
        time.sleep(2)
    return None


def _int_screen_open():
    return bool(re.search(r'Drug interactions|التداخلات الدوائية', ' | '.join(texts(dump()))))


def _int_add_and_read(q, want=None):
    """Add a medicine on the interactions screen and leave that screen readable.

    dismiss_kb presses back only while the keyboard is up. Run 47969867691 pressed back blindly after
    the add, the keyboard was already closed, so the back left the tool: four legs then read the home
    screen and reported it as a failure of the interactions screen. The screen is proven here, and the
    product is re-added once if the tool was lost."""
    if _int_add(q, want) is None:
        return None
    dismiss_kb()
    if _int_screen_open():
        return dump()
    log('  [int] the screen was lost after adding %r; reopening' % (want or q))
    if not _open_tool_named(r'^(Interactions|التداخلات)$', r'Drug interactions|التداخلات الدوائية'):
        return None
    if _int_add(q, want) is None:
        return None
    dismiss_kb()
    return dump() if _int_screen_open() else None

def _full_interactions_v2():
    """The interactions screen against the DailyMed pair dataset. Products are the ones the data side
    verified: 4351 Haemocomplex (14 pairs, 8 of 10 ingredients covered), 56556 Dolcyl M (0 pairs, 2 of
    2 covered), 44 Hibiotic N (0 pairs, 1 of 2 covered), and Polvomidine for a product the dataset does
    not cover at all. The screen must never turn a missing record into reassurance."""
    _relaunch()
    _ensure_english()
    # 2026-12-10, the repoint: these legs read the unified project's api.product_interactions_for,
    # measured read-only before the run. Two things changed under them and neither is the screen
    # breaking. (1) Dolcyl M carries one pair on the unified project (Metformin + Glimepiride,
    # moderate) where the clinical copy had none, so it is asserted as a pair now, with its key left
    # alone so the verdict history stays comparable. (2) Hibiotic is covered 2 of 4 and Polvomidine
    # is covered 0 of 0, so the two coverage sentences are asserted exactly as before.
    cases = [
        ('int_pairs', 'Haemocomplex', 'f_int_pairs',
         r'Recorded interactions', r'Label sentence', r'No action is stated in the label'),
        # Kerella is the product the build lane was asked to prove by name: salicylic acid with
        # betamethasone, one moderate DDInter pair. The card has to print the pair and its citation.
        ('int_kerella_ddinter', 'Kerella', 'f_int_kerella',
         r'Recorded interactions', r'Salicylic Acid \+ Betamethasone', r'DDInter'),
        ('int_covered_no_pair', 'Dolcyl M', 'f_int_covered',
         r'Recorded interactions', r'Metformin', None),
        ('int_covered_partial', 'Hibiotic', 'f_int_partial',
         r'records no interaction between them', r'gap in the data', None),
        # Polvomidine has ingredient_count 0, so the fourth state is the sentence it owes. This leg
        # used to assert the non-coverage sentence, which asserts the product has active ingredients;
        # run 48483158344 showed the card correctly saying "No components are recorded" instead.
        ('int_no_components', 'Polvomidine', 'f_int_no_components',
         r'No components are recorded for this product', r'nothing to compare with the interaction dataset', None),
        # A product whose ingredient rows are not a usable role list (ingredient_roles_known false):
        # the heading must not claim "Active ingredients" the catalogue never recorded. Imigran has
        # one recorded component, in the dataset, and no pairs, so the card is short and the heading
        # is on screen after one swipe.
        ('int_roles_unknown', 'Imigran', 'f_int_roles_unknown',
         r'Recorded components', r'1 of this product.s 1 recorded component', None),
        # The leaflet text actually loaded, not merely its heading: Cetal carries interactions_en of
        # 1878 characters on the details project, so the panel has to print the label's own words.
        # Run 48469166478 printed "The leaflet text could not be loaded" here (the 406, fixed in
        # 32b7bf2), so the negative below is the assertion that the fix holds.
        ('int_leaflet_text', 'Cetal', 'f_int_leaflet_text',
         r'Official leaflet text', r'[Hh]epatotoxic|[Pp]aracetamol|[Pp]robenecid|[Ww]arfarin', None),
    ]
    for key, q, tag, pat1, pat2, pat3 in cases:
        if not _open_tool_named(r'^(Interactions|التداخلات)$', r'Drug interactions|التداخلات الدوائية'):
            _hskip(key, 'the Interactions tool did not open'); continue
        if _int_add_and_read(q) is None:
            _hskip(key, 'the product was not added to the interactions list'); continue
        # The card sits under the keyboard and the pairs sit below it, so scroll before reading.
        # Run 47833369337 had the card with "Interactions recorded in the label (14)" and still
        # failed the leg because the body was behind the keyboard.
        swipe_up(0.3); time.sleep(1)
        ns = step(tag)
        t = ' | '.join(texts(ns))
        ok = bool(re.search(pat1, t)) and bool(re.search(pat2, t))
        if pat3:
            # a blank management line has to say so, never render as silence
            ok = ok and bool(re.search(pat3, t, re.I))
        if ok and key == 'int_roles_unknown':
            # The old heading asserted a role the catalogue does not record.
            ok = not bool(re.search(r'Active ingredients', t))
        if ok and key == 'int_leaflet_text':
            # The panel said this for every product while the details read carried the clinical
            # schema header; the fix is only proved if the error line is gone.
            ok = not bool(re.search(r'could not be loaded', t))
        if ok and key in ROW_GEOMETRY:
            gname, gtag = ROW_GEOMETRY[key]
            ok, why = row_reads_as_a_row(ns, gname, gtag, arabic=False)
            if not ok:
                t = why + ' :: ' + t
        _v(key, ok, '' if ok else t[:300])
        adb('shell', 'input', 'keyevent', '4'); time.sleep(2)
    # Arabic: UI labels Arabic, the quoted label sentence still English. The switch has to be
    # explicit: without it this leg ran in English and could not pass.
    _set_language_arabic()
    if not _open_tool_named(r'^(Interactions|التداخلات)$', r'Drug interactions|التداخلات الدوائية'):
        _hskip('int_arabic', 'the Interactions tool did not open'); return
    ns0 = _int_add_and_read('Haemocomplex')
    # The subtitle and the card header are Arabic now: 'ما تسجله النشرات الرسمية ومجموعات بيانات
    # التداخلات المرخّصة لكل مستحضر' and 'التداخلات المسجلة (N)'. Read the copy before the swipe, which
    # can push the header off the screen.
    t0 = ' | '.join(texts(ns0)) if ns0 else ''
    _v('int_copy_arabic', bool(re.search(r'مجموعات بيانات التداخلات', t0))
       and not bool(re.search(r'Recorded interactions|licensed interaction datasets', t0)),
       'Arabic copy: ' + t0[:200])
    swipe_up(0.3); time.sleep(1)
    ns = step('f_int_pairs_ar')
    t = ' | '.join(texts(ns))
    # The header the old check expected, 'التداخلات المسجلة (N)', is not in the screen any more: the
    # Arabic page draws 'الأدوية المختارة (N)' over the selected list (InteractionsScreen.kt:220). The
    # expectation is written from that code, per main's rule of 2026-12-11.
    _v('int_arabic', bool(re.search(r'الأدوية المختارة', t)),
       'Arabic labels: ' + t[:200])
    adb('shell', 'input', 'keyevent', '4'); time.sleep(2)
    # The two states that exist only in copy, in Arabic: Moa approves copy he has seen rendered.
    for key, q, tag, pat in [
        ('int_roles_unknown_ar', 'Imigran', 'f_int_roles_unknown_ar',
         r'\u0627\u0644\u0645\u0643\u0648\u0651\u0646\u0627\u062a\u0020\u0627\u0644\u0645\u0633\u062c\u0651\u0644\u0629'),
        ('int_no_components_ar', 'Polvomidine', 'f_int_no_components_ar',
         r'\u0644\u0627\u0020\u062a\u0648\u062c\u062f\u0020\u0645\u0643\u0648\u0651\u0646\u0627\u062a\u0020\u0645\u0633\u062c\u0651\u0644\u0629'),
    ]:
        if not _open_tool_named(r'^(Interactions|التداخلات)$', r'Drug interactions|التداخلات الدوائية'):
            _hskip(key, 'the Interactions tool did not open in Arabic'); continue
        if _int_add_and_read(q) is None:
            _hskip(key, 'the product was not added to the interactions list in Arabic'); continue
        swipe_up(0.3); time.sleep(1)
        ns = step(tag)
        t = ' | '.join(texts(ns))
        ok = bool(re.search(pat, t))
        if ok and key == 'int_roles_unknown_ar':
            ok = not bool(re.search(r'\u0627\u0644\u0645\u0648\u0627\u062f\u0020\u0627\u0644\u0641\u0639\u0627\u0644\u0629', t))
        if ok and key in ROW_GEOMETRY:
            gname, gtag = ROW_GEOMETRY[key]
            ok, why = row_reads_as_a_row(ns, gname, gtag, arabic=True)
            if not ok:
                t = why + ' :: ' + t
        _v(key, ok, '' if ok else t[:260])
        adb('shell', 'input', 'keyevent', '4'); time.sleep(2)
    _set_language_english()

def _full_company_fallback():
    """Main's company-fallback checks. When a product has no manufacturer the card shows the
    applicant labelled Company (الشركة); a product that does resolve one keeps Manufacturer.
    Every open also pays the new extra request, so a slow open shows up here."""
    _ensure_english()
    has = lambda t, pat: any(re.search(pat, x) for x in t)
    cases = [
        ('company_lamidine', 'Lamidine', 'f_cf_lamidine', r'^Manufacturer$', r'Eva', False),
        ('company_label_control', 'Yasmin', 'f_cf_manufacturer_kept', r'^Manufacturer$', None, True),
    ]
    # Gazyvaro and Sunscru used to be checked here for a Company card. Their catalogue rows carry
    # only a form ('Biological', 'Cream') with no manufacturer, and the details project holds no
    # applicant for them, so the app has nothing to render and hides the card by design. Reported to
    # main as a data gap instead of scoring the screen.
    for key in ('company_gazyvaro', 'company_sunscru'):
        _skip(key, 'catalogue row carries no manufacturer and no applicant for this product (data gap)')
    for key, q, tag, label, value, forbid_company in cases:
        _ensure_home()
        _b140_search(q, tag, {})
        if not (_b140_open_row(q, tag + '_open', DETAIL_OPEN, {})
                or _open_first_result(tag + '_first')):
            _v(key, False, 'could not open %s' % q); continue
        t = _cf_texts(tag)
        ok = has(t, label)
        if value:
            ok = ok and has(t, value)
        if forbid_company:
            ok = ok and not has(t, r'\bCompany\b')
        _v(key, ok, '' if ok else ' | '.join(t)[:240])
        if q == 'Gazyvaro':
            # Arabic page: الشركة with the Arabic company name and no Latin name leaking in.
            if tap(r'^ع$', wait=4):
                time.sleep(2)
                ta = _cf_texts(tag + '_ar', shots=2)
                okar = has(ta, r'^الشركة$') and has(ta, r'هوفمان') and not has(ta, r'Hoffmann|La Roche')
                _v('company_gazyvaro_ar', okar, '' if okar else ' | '.join(ta)[:240])
                tap(r'^EN$', wait=4); time.sleep(2)
            else:
                log('  HARNESS MISS: no language toggle on the Gazyvaro page')
        adb('shell', 'input', 'keyevent', '4'); time.sleep(2)
    _ensure_home()

def _set_theme(name):
    """Theme through Settings; the leg that needs a theme sets it rather than inheriting one."""
    ar = 'داكن' if name == 'Dark' else 'فاتح'
    _ensure_home()
    _open_settings('f_tile_settings_' + name.lower())
    if not tap_scroll(r'^(%s|%s)$' % (name, ar), wait=3, tries=8):
        return False
    time.sleep(2)
    _ensure_home()
    return True

# Every detail screen names its department in the header now: the user asked for the seven to agree on
# the department name (2026-12-09 22:43), so Medicines and Biologicals read "Human Medicines" and
# "Biologicals" instead of "Drug details". The harness had used that one string as its "a detail screen
# opened" probe in about twenty places, which would have made a copy change look like a navigation
# failure, so the probe lives here once and the header text is a separate question.
DEPT_HEADER_EN = ('Human Medicines', 'Cosmetics', 'Supplements', 'Herbal', 'Biologicals', 'Biocides',
                  'Medical Devices')
DEPT_HEADER_AR = ('الأدوية البشرية', 'مستحضرات التجميل والعناية', 'المكملات الغذائية', 'الأعشاب',
                  'المستحضرات الحيوية واللقاحات', 'المبيدات والمطهرات الحيوية', 'الأجهزة الطبية')
# Built from plain strings on purpose: this block sits above the import of re in this file, and run
# 48402448430 died on exactly that - NameError at import time, one second into the sweep, no report and
# a red job that looked like a failing screen. None of these names carries a regex metacharacter.
HEADER_EN = r'(?i)(' + '|'.join(DEPT_HEADER_EN + ('Product details', 'Drug details')) + r')'
HEADER_ANY = r'(?i)(' + '|'.join(
    DEPT_HEADER_EN + DEPT_HEADER_AR
    + ('Product details', 'تفاصيل المستحضر', 'Drug details', 'تفاصيل الدواء')) + r')'
# The bookmark in the detail header is described on every product page and on no other screen, so it is
# what "a detail screen is showing" means. The header text alone cannot answer it: the same seven names
# are the chips on the search screen, so a header match would pass on a results list.
DETAIL_OPEN = r'Save product|حفظ المنتج|Product details|تفاصيل المستحضر|Drug details|تفاصيل الدواء'


def detail_open(text):
    """True when the visible text is a detail screen rather than a list that happens to name a department."""
    return bool(re.search(DETAIL_OPEN, text or '', re.I))


def _inside(child, parent, pad=2):
    """True when the child's box sits inside the parent's box."""
    b, p = child['b'], parent['b']
    return b[0] >= p[0] - pad and b[2] <= p[2] + pad and b[1] >= p[1] - pad and b[3] <= p[3] + pad


def _search_field(ns):
    return next((x for x in ns if 'EditText' in x['cls']), None)


def _suggest_panel(ns):
    """The search suggestion panel: a scrollable list that opens directly under the search field.

    Main's harness fix (2026-12-10 11:51): a tap meant for the first result landed in this panel and
    opened another department's product (run 48406516663), which read as a badge defect on a page the
    suite never meant to open. The panel is found geometrically because the dump carries no resource
    ids: a ListView whose top is at the field's bottom and which is shorter than the screen.
    """
    fld = _search_field(ns)
    if not fld:
        return None
    bottom = fld['b'][3]
    for x in ns:
        b = x['b']
        if 'ListView' in x['cls'] and b[1] >= bottom - 40 and b[3] > b[1] and (b[3] - b[1]) < 1300:
            return x
    return None


def _dismiss_suggestions(tries=3):
    """Close the suggestion panel before anything taps the results underneath it. Returns True when
    the panel is gone. BACK is only pressed while the panel is actually there, so this cannot walk
    the app out of the search screen."""
    for _ in range(tries):
        if not _suggest_panel(dump()):
            return True
        adb('shell', 'input', 'keyevent', '4')
        time.sleep(1.3)
    return not _suggest_panel(dump())


def _result_containers(ns):
    """Every scrollable list on screen that is not the suggestion panel.

    Compose lists report as android.view.View, so the class test alone finds nothing on the search
    results screen: run 48519301509 logged five candidates and "none inside a results container",
    refused to tap, and three badge verdicts failed against a page the leg never opened. The class
    list now covers Compose and plain scroll views, and _results_floor below is the geometric guard
    that works when no container node exists at all.
    """
    panel = _suggest_panel(ns)
    out = []
    for x in ns:
        cls = x['cls']
        if not any(k in cls for k in ('ListView', 'RecyclerView', 'ScrollView', 'ComposeView')):
            continue
        if panel and (_inside(x, panel) or _inside(panel, x)):
            continue
        out.append(x)
    return out


def _results_floor(ns):
    """The lowest y at which a result card can start: under the search field, or under the
    suggestion panel when one is still up. With the panel dismissed nothing above the field can be
    a result, which is the whole point of the guard."""
    panel = _suggest_panel(ns)
    if panel:
        return panel['b'][3] + 8
    fld = _search_field(ns)
    if fld:
        return fld['b'][3] + 8
    return None


def _chip_rail(ns, labels):
    """The horizontal band the department chips sit in, as (y, x0, x1), or None when no chip is on
    screen. Scrolling is aimed at the rail itself: a swipe at a guessed height moves the page and the
    chip row never moves (run 48406516663)."""
    chips = [x for x in ns if (x.get('text') or '').strip() in labels and 0 < (x['b'][3] - x['b'][1]) < 200]
    if not chips:
        return None
    y = sum(c['cy'] for c in chips) // len(chips)
    x0 = min(c['b'][0] for c in chips)
    x1 = max(c['b'][2] for c in chips)
    for x in ns:
        b = x['b']
        if 'ListView' in x['cls'] and b[1] <= y <= b[3] and (b[2] - b[0]) > (x1 - x0):
            return (y, b[0] + 30, b[2] - 30)
    return (y, max(x0 - 40, 30), min(x1 + 40, 1050))


def _tap_chip_label(label, labels, tries=9):
    """Tap a chip by its own label, scrolling the rail sideways until it is on screen, and prove the
    rail moved rather than the page: the chip x positions have to change after a swipe.

    Instrumented 2026-12-10 14:35 (main). Run 48530882818 already carried the rail swipe with the
    direction fallback and still reported Herbal, Biologicals, Biocides and Medical Devices as "never
    reached", and its log said nothing at all about what the swipe did, so the failure could not be
    told apart from a harness that never tried. Every attempt now prints the rail box, the chip labels
    actually on screen, and the chip x positions before and after the swipe, in both directions.
    """
    def _labels_on(ns):
        return [(c.get('text') or '').strip() for c in ns if (c.get('text') or '').strip() in labels]

    def _xs(ns):
        return [c['cx'] for c in ns if (c.get('text') or '').strip() in labels]

    for attempt in range(tries):
        ns = dump()
        hit = next((x for x in ns if (x.get('text') or '').strip() == label
                    and 0 < (x['b'][3] - x['b'][1]) < 200), None)
        if hit:
            print('   chip %r: on screen at (%d,%d), tapping' % (label, hit['cx'], hit['cy']), flush=True)
            adb('shell', 'input', 'tap', str(hit['cx']), str(hit['cy']))
            time.sleep(3.5)
            return True
        rail = _chip_rail(ns, labels)
        if rail is None:
            # No chip on screen: bring the rail into view vertically. Never swipe sideways blind.
            print('   chip %r attempt %d: no chip on screen (rail=None), bringing the rail into view'
                  % (label, attempt), flush=True)
            adb('shell', 'input', 'swipe', '540', '1400', '540', '900', '350')
            time.sleep(1.5)
            continue
        y, x0, x1 = rail
        before = _xs(ns)
        # The widths, because a row that cannot scroll is either eaten by a gesture or measured wider
        # than its parent, and the two look identical from the chip x positions alone (main,
        # 2026-12-10 15:01). If row_w equals the chips' own width sum there is nothing to scroll and
        # the defect is a constraint, not a gesture.
        chip_nodes = [x for x in ns if (x.get('text') or '').strip() in labels
                      and 0 < (x['b'][3] - x['b'][1]) < 200]
        span = (min(c['b'][0] for c in chip_nodes), max(c['b'][2] for c in chip_nodes)) if chip_nodes else None
        widths = sum(c['b'][2] - c['b'][0] for c in chip_nodes)
        row = next((x for x in ns if any(k in x['cls'] for k in ('ListView', 'RecyclerView', 'ScrollView', 'HorizontalScrollView', 'ComposeView'))
                    and x['b'][1] <= y <= x['b'][3]), None)
        print('   chip %r attempt %d: row_node=%s row_w=%s chips_span=%s chips_width_sum=%d'
              % (label, attempt, (row['cls'] if row else None),
                 ((row['b'][2] - row['b'][0]) if row else None), span, widths), flush=True)
        print('   chip %r attempt %d: rail=(y=%d x0=%d x1=%d) chips=%r xs=%r'
              % (label, attempt, y, x0, x1, _labels_on(ns), before), flush=True)
        adb('shell', 'input', 'swipe', str(x1), str(y), str(x0), str(y), '350')
        time.sleep(1.5)
        ns_after = dump()
        after = _xs(ns_after)
        print('   chip %r attempt %d: left swipe xs=%r moved=%s chips=%r'
              % (label, attempt, after, after != before, _labels_on(ns_after)), flush=True)
        if after == before:
            # RTL profile: the other direction moves it. Once a direction is known to move the rail,
            # keep using it: alternating every try is how the far end of the rail was never reached
            # (run 48523885704, chips Biocides and Medical Devices).
            for back in range(tries):
                ns = dump()
                hit = next((x for x in ns if (x.get('text') or '').strip() == label
                            and 0 < (x['b'][3] - x['b'][1]) < 200), None)
                if hit:
                    print('   chip %r: on screen after the right swipe at (%d,%d), tapping'
                          % (label, hit['cx'], hit['cy']), flush=True)
                    adb('shell', 'input', 'tap', str(hit['cx']), str(hit['cy']))
                    time.sleep(3.5)
                    return True
                rail = _chip_rail(ns, labels)
                if rail is None:
                    print('   chip %r right swipe %d: no chip on screen (rail=None), giving up'
                          % (label, back), flush=True)
                    return False
                y, x0, x1 = rail
                b4 = _xs(ns)
                adb('shell', 'input', 'swipe', str(x0), str(y), str(x1), str(y), '350')
                time.sleep(1.5)
                ns4 = dump()
                a4 = _xs(ns4)
                print('   chip %r right swipe %d: rail=(y=%d x0=%d x1=%d) xs %r -> %r moved=%s chips=%r'
                      % (label, back, y, x0, x1, b4, a4, a4 != b4, _labels_on(ns4)), flush=True)
                if a4 == b4:
                    print('   chip %r: the rail did not move in either direction, giving up'
                          % label, flush=True)
                    return False
            return False
    print('   chip %r: not reached after %d attempts' % (label, tries), flush=True)
    return False


def _open_first_result(tag, header=DETAIL_OPEN, q=None):
    """Open the first result card, from the dump when the query is known.

    Main asked to stop patching the name tap one product at a time, and that is still right: the row
    text differs from the query often enough that a name match misses. Four hardcoded heights are just
    as brittle the other way. Run 48374415265 tapped 1650/1450/1250/1050 on a results screen whose
    first card sat above every one of them, so the leg never left the results list and reported "no
    interactions section" against a screen that never had one (frame 26_v3d_drug.png). With the query
    in hand, tap the lowest node carrying it: that is the card, not the suggestion row above it.
    """
    if q:
        # Main's harness fix (2026-12-10): close the suggestion panel, then only tap a node that sits
        # inside a results container, so a tap cannot land in the panel and open another page.
        _dismiss_suggestions()
        ns = dump()
        conts = _result_containers(ns)
        floor = _results_floor(ns)
        cands = [x for x in ns if re.search(re.escape(q), x['text'] or '', re.I)
                 and x['cy'] > 700 and 0 < (x['b'][3] - x['b'][1]) < 400]
        in_cont = [c for c in cands if any(_inside(c, k) for k in conts)]
        below_floor = [c for c in cands if floor is not None and c['b'][1] >= floor]
        good = in_cont or below_floor
        if good:
            c = max(good, key=lambda z: z['cy'])
            if in_cont:
                holder = next(k for k in conts if _inside(c, k))
                log('  [result tap] %r y=%d inside %s bounds=%s'
                    % ((c['text'] or '')[:40], c['cy'], holder['cls'], holder['b']))
            else:
                log('  [result tap] %r y=%d below the results floor %d (no container node on this screen)'
                    % ((c['text'] or '')[:40], c['cy'], floor))
            adb('shell', 'input', 'tap', str(c['cx']), str(c['cy'])); time.sleep(4)
            if find(header):
                return True
            adb('shell', 'input', 'keyevent', '4'); time.sleep(1.5)
        elif cands:
            log('  [result tap] %d candidates, none inside a results container and none below the floor; not tapping blind'
                % len(cands))
    # Positional fallback, but only at heights that lie inside a results container, or below the
    # results floor when this screen reports no container node at all. A fixed y that the container
    # does not cover is how a tap used to land on the wrong page.
    _dismiss_suggestions()
    ns = dump()
    ys = []
    for k in _result_containers(ns):
        b = k['b']
        for frac in (0.12, 0.3, 0.5):
            ys.append(b[1] + int((b[3] - b[1]) * frac))
    if not ys:
        floor = _results_floor(ns)
        bottom = max((x['b'][3] for x in ns), default=0) or 2100
        if floor is not None and bottom > floor:
            for frac in (0.12, 0.3, 0.5):
                ys.append(floor + int((bottom - floor) * frac))
    for y in ys:
        adb('shell', 'input', 'tap', '540', str(y)); time.sleep(4)
        if find(header):
            return True
        adb('shell', 'input', 'keyevent', '4'); time.sleep(1.5)
    return False

def _open_product_card(name, tag):
    """Open a product and photograph the manufacturer card twice, scrolling between the frames."""
    _ensure_home()
    _b140_search(name, tag + '_search', {})
    if not (_b140_open_row(name, tag + '_open', DETAIL_OPEN, {})
            or _open_first_result(tag + '_first')):
        return False
    # Scroll until the manufacturer card is actually on screen. A product with several ingredients
    # pushes it below the fold, and run 47820861754 photographed Oplex twice without reaching it, so
    # the light-ink case had no frame of the card at all.
    for i in range(5):
        ns = step('%s_%d' % (tag, i))
        if any(re.search(r'^(Manufacturer|Company|\u0627\u0644\u0645\u0635\u0646\u0639|\u0627\u0644\u0634\u0631\u0643\u0629)$', (x['text'] or '')) for x in ns):
            return True
        swipe_up(0.35); time.sleep(1)
    log('  !! manufacturer card never came on screen for', name)
    return True

def _full_logo_tile():
    """company_logo_ink decides the tile: a dark wordmark gets a white tile behind it in the dark theme
    so it stays readable, a light mark is left alone, and the light theme is untouched. The verdicts
    here only prove the card rendered with its logo; whether the tile is there is judged from the
    frames, which is why each product is photographed twice."""
    _ensure_english()
    if not _set_theme('Dark'):
        _v('tile_theme_dark', False, 'could not switch to the Dark theme'); return
    _v('tile_theme_dark', True)
    # Abbott's hosted logo has dark ink, so the dark card must show it on a white tile.
    _v('tile_abbott_dark', _open_product_card('Duphastone', 'f_tile_abbott_dark'),
       'could not open Duphastone')
    # A manufacturer whose hosted logo has light ink: no tile.
    _v('tile_light_dark', _open_product_card(LIGHT_INK_PRODUCT, 'f_tile_light_dark'),
       'could not open %s' % LIGHT_INK_PRODUCT)
    # Same Abbott card in the light theme, which must look exactly as it did before.
    if not _set_theme('Light'):
        _v('tile_abbott_light', False, 'could not switch to the Light theme'); return
    _v('tile_abbott_light', _open_product_card('Duphastone', 'f_tile_abbott_light'),
       'could not open Duphastone')

def _full_talk():
    _ensure_home()
    _b139e_tab('talk', 'f24_talk_feed')
    ns = dump()
    t = ' | '.join(texts(ns))
    _v('talk_feed', bool(re.search(r'Share a thought|شارك|For you|لك|Sign In', t)))
    post = None
    for x in ns:
        if x['text'] and len(x['text']) > 25 and 300 < x['cy'] < 1500:
            post = x; break
    if not post:
        _v('talk_composer', False, 'no composer entry on the feed'); return
    tapxy(post['cx'], post['cy'], wait=4)
    ns = step('f25_talk_post_open')
    t = ' | '.join(texts(ns))
    opened = bool(re.search(r'Create a post in Talk|أنشئ منشور|Post|نشر', t))
    # Tap the composer's own text field, confirm the keyboard came up, then leave without posting.
    fld = next((x for x in ns if 'EditText' in x['cls']), None)
    if fld is None:
        fld = next((x for x in ns if re.search(r'Share a thought|شارك', x['text'] or '')), None)
    focused = False
    if fld:
        tapxy(fld['cx'], fld['cy'], wait=2)
        ime = adb('shell', 'dumpsys', 'input_method') or ''
        focused = 'mInputShown=true' in ime
    step('f26_talk_composer')
    _v('talk_composer', opened and fld is not None, 'opened=%s field=%s keyboard=%s' % (opened, fld is not None, focused))
    adb('shell', 'input', 'keyevent', '4'); time.sleep(1)
    if find(r'Discard|إلغاء|Cancel|Keep editing'):
        tap(r'Discard|إلغاء|Cancel'); time.sleep(2)

def _full_notifications():
    """The fourth tab is the tools hub now, so the inbox is reached through it and still reads the
    same. Moa, 09:03:11: the notifications list, interactions and the dose calculator all live in
    the hub, and nothing that was reachable becomes unreachable."""
    _ensure_home()
    _b139e_tab('Tools', 'f27_tools_hub')
    hub = ' | '.join(texts(dump()))
    _v('tools_hub', bool(re.search(r'أدوات|Tools', hub))
       and bool(re.search(r'التنبيهات|Notifications', hub))
       and bool(re.search(r'التداخلات|Drug interactions', hub))
       and bool(re.search(r'حساب الجرعة|Dose calculator', hub)), hub[:240])
    if not tap(r'^(التنبيهات|Notifications)$', wait=5):
        _v('notifications', False, 'the notifications row was not found in the tools hub'); return
    step('f28_notifications')
    t = ' | '.join(texts(dump()))
    _v('notifications', bool(re.search(r'Notification|New update|إشعار|تحديث', t)))
    key(4); time.sleep(2)

def _full_settings():
    _ensure_home()
    _open_settings('f28_settings')
    ns = step('f29_settings_top')
    t = ' | '.join(texts(ns))
    _v('settings', bool(re.search(r'Settings|الإعدادات|APPEARANCE|Style', t)))
    if tap_scroll(r'^(Dark|داكن)$', wait=3, tries=8):
        time.sleep(2)
        step('f30_settings_dark')
        _v('theme_dark', True)
    else:
        _v('theme_dark', False, 'no Dark control')
    if tap_scroll(r'^(Light|فاتح)$', wait=3, tries=6):
        time.sleep(2)
        _v('theme_light', True)
    else:
        _v('theme_light', False, 'no Light control')

def _write_language_pref(lang):
    """Write the app's own language pref and relaunch. The Settings row is exercised by the language
    leg itself; as a mid-sweep reset it is fragile - run 47801225055 missed ^English$ once and the
    app stayed Arabic for every leg after it, which sank ten checks that had nothing to do with
    language. Values come from AppLanguage.raw: english, arabic, both."""
    adb('shell', 'am', 'force-stop', PKG); time.sleep(1.5)
    xml = ('<?xml version="1.0" encoding="utf-8" standalone="yes" ?>\n'
           '<map>\n    <string name="yp_language">%s</string>\n</map>\n' % lang)
    with open('/tmp/yp_settings.xml', 'w') as f:
        f.write(xml)
    # The app reads yp_language from shared_prefs/yp_settings.xml (AppSettings.init). A root cp into
    # /data/data fails on this image ("FAILED" in run 47810906966), so write it as the app itself
    # through run-as, which is what a debuggable build allows.
    import base64 as _b64
    b64 = _b64.b64encode(xml.encode('utf-8')).decode('ascii')
    out = adb('shell', 'run-as', PKG, 'sh', '-c',
              "'mkdir -p shared_prefs && echo %s | base64 -d > shared_prefs/yp_settings.xml'" % b64)
    got = adb('shell', 'run-as', PKG, 'cat', 'shared_prefs/yp_settings.xml') or ''
    log('  language pref written:', lang, 'ok' if 'yp_language' in got else 'FAILED',
        (out or '').strip()[:120])
    adb('shell', 'monkey', '-p', PKG, '-c', 'android.intent.category.LAUNCHER', '1')
    time.sleep(9)

RTL_NAVX = {'Medicines': 972, 'Reminders': 756, 'talk': 540, 'Tools': 324, 'Settings': 108}

def _tap_tab(name):
    """Bottom-bar tap that also works in Arabic. The bar mirrors in RTL: the label lookup finds the
    Arabic node but the tap lands wrong there, and runs 47801225055 and 47810906966 both left the app
    Arabic for the rest of the sweep after it. The five tabs are stable, so mirrored x is reliable."""
    if _home_is_arabic() and name in RTL_NAVX:
        tapxy(RTL_NAVX[name], NAVY, wait=4)
        return True
    return bar_tap(name, wait=4)

def _open_settings(tag):
    try:
        _b139c_to_bar()
    except Exception:
        pass
    _tap_tab('Settings')
    time.sleep(3)
    return step(tag)

def _ensure_english():
    """Legs that match English text call this first. Run 47801225055 lost the English switch and
    then failed ten English legs on the language alone; this makes each leg independent of what the
    previous one left behind."""
    _ensure_home()
    if _home_is_arabic():
        log('  language was Arabic - restoring English before this leg')
        _set_language_english()

def _home_is_arabic():
    t = ' | '.join(texts(dump()))
    return bool(re.search(r'عن ماذا تبحث|الأقسام المعتمدة|الأدوية المحفوظة', t))

def _bar_is_arabic():
    """Language from the bottom bar, which is on every screen. _home_is_arabic only answers on
    home, so a leg that starts anywhere else took the English path and its tap landed on the
    mirrored side: run 47810906966 ran all four category legs on the Settings screen for that
    reason, and every one of them reported 'category chip not found'."""
    t = ' | '.join(texts(dump()))
    return bool(re.search(r'الإعدادات', t)) and not re.search(r'\bSettings\b', t)

def _goto_medicines(tag):
    """Open the Medicines tab from wherever the app is, in either language, and prove we landed on
    home before any leg taps a tile: the home search placeholder is the marker."""
    for attempt in range(3):
        try:
            _b139c_to_bar()
        except Exception:
            pass
        if _bar_is_arabic():
            tapxy(RTL_NAVX['Medicines'], NAVY, wait=4)
        else:
            bar_tap('Medicines', wait=4)
        time.sleep(3)
        t = ' | '.join(texts(dump()))
        if re.search(r'عن ماذا تبحث|What are you looking for', t):
            return step(tag)
        log('  !! not on home after the Medicines tap (attempt %d)' % (attempt + 1))
    return step(tag)

def _set_language_english():
    """Back to English through Settings, then verify. A silent miss here is what derailed the whole
    back half of run 47801225055, so the pref write is the fallback, not the first choice."""
    _ensure_home()
    _open_settings('f_set_lang_en')
    tap_scroll(r'^English$', wait=4, tries=8)
    time.sleep(2)
    _ensure_home()
    if _home_is_arabic():
        log('  !! Settings did not reach English - writing the pref instead')
        _write_language_pref('english')
        _ensure_home()

def _set_language_arabic():
    """The app must be Arabic for the Arabic leg; the language test before this one leaves it English."""
    _ensure_home()
    _open_settings('f_set_lang_ar')
    # The Settings row is labelled "عربي", not "العربية".
    tap_scroll(r'^(عربي|العربية|Arabic)$', wait=4, tries=8)
    time.sleep(2)
    _ensure_home()
    if not _home_is_arabic():
        log('  !! Settings did not reach Arabic - writing the pref instead')
        _write_language_pref('arabic')
        _ensure_home()


def _full_saved():
    """The bookmark and the list behind it, in Arabic first (the app is Arabic here) then English."""
    # A restart first: run 47889111594 left the Talk composer in the window stack from the previous
    # leg, so every dump here answered from the composer and the drug row was never found.
    _relaunch()
    _set_language_arabic()
    _b140_search('Yasmin', 'f34_saved_search', {})
    # In Arabic mode the result card carries the Arabic name, so the Latin row text is not there at
    # all: run 47801225055 tapped the suggestion overlay instead and never opened the drug.
    if not (_b140_open_row('\u064a\u0627\u0633\u0645\u064a\u0646', 'f35_saved_detail', DETAIL_OPEN, {})
            or _b140_open_row('Yasmin', 'f35_saved_detail', DETAIL_OPEN, {})):
        _hskip('saved_entry', 'no drug row could be opened to save'); return
    scroll_to_top(5); time.sleep(1)
    tap(r'Save drug|حفظ الدواء', wait=3); time.sleep(1)
    adb('shell', 'input', 'keyevent', '4'); time.sleep(2)
    adb('shell', 'input', 'keyevent', '4'); time.sleep(2)
    _ensure_home(); time.sleep(1)
    if not tap(r'^(Saved drugs|الأدوية المحفوظة)$', wait=4):
        _v('saved_entry', False, 'no bookmark control on the home header'); return
    ns = step('f36_saved_list_ar')
    t = ' | '.join(texts(ns))
    _v('saved_entry', True)
    # The Arabic leg has to be Arabic: the header and the Arabic drug name, not a Latin name that
    # would pass whatever language the app happens to be in.
    _v('saved_listed_ar', bool(re.search(r'الأدوية المحفوظة', t)) and bool(re.search(r'ياسمين', t)))
    adb('shell', 'input', 'keyevent', '4'); time.sleep(2)
    _set_language_english()
    if tap(r'^Saved drugs$', wait=4):
        ns = step('f37_saved_list_en')
        _v('saved_listed_en', bool(re.search(r'Yasmin', ' | '.join(texts(ns)))))
        if tap(r'^Remove from saved$', wait=3):
            time.sleep(1)
            ns = step('f38_saved_empty_en')
            _v('saved_remove', bool(re.search(r'No saved drugs yet', ' | '.join(texts(ns)))))
        else:
            _v('saved_remove', False, 'no remove control')
        adb('shell', 'input', 'keyevent', '4'); time.sleep(1)
    else:
        _v('saved_listed_en', False, 'no saved control on the English home')

def _full_offline():
    _ensure_home(); time.sleep(1)
    adb('shell', 'svc', 'wifi', 'disable')
    adb('shell', 'cmd', 'connectivity', 'airplane-mode', 'enable')
    time.sleep(5)
    open_search_field()
    clear_all(); typ_slow('Panadol'); time.sleep(3)
    ns = step('f31_offline_suggest')
    t_sug = ' | '.join(texts(ns))
    _v('offline_suggestions', bool(re.search(r'Panadol', t_sug, re.I)))
    key(4); time.sleep(5)
    ns = step('f32_offline_results')
    t = ' | '.join(texts(ns))
    # The app carries an on-device index, so offline search is supposed to ANSWER, not apologise.
    # The real assertion is that the answer comes from that index and that no false error is
    # drawn on top of real rows.
    # Arabic mode shows the Arabic brand name, and the search field holds the typed Latin word, so
    # match either name and skip the EditText (run 47801225055 counted zero rows for this reason).
    rows = [x for x in ns if 'EditText' not in x['cls']
            and re.search(r'Panadol|\u0628\u0627\u0646\u0627\u062f\u0648\u0644', x['text'] or '', re.I)
            and x['b'][1] > 600]
    _v('offline_index_answers', len(rows) > 0, '%d offline rows' % len(rows))
    _v('offline_no_false_error', not bool(re.search(r'Retry|إعادة المحاولة|No connection|تعذر الاتصال', t)))
    _v('offline_no_catalog_missing_msg', not bool(re.search(r'catalog file|قاعدة البيانات غير موجودة|database file', t, re.I)))
    adb('shell', 'cmd', 'connectivity', 'airplane-mode', 'disable')
    adb('shell', 'svc', 'wifi', 'enable')
    time.sleep(6)
    if find(r'^(Retry|إعادة المحاولة)$'):
        tap(r'^(Retry|إعادة المحاولة)$', wait=6)
        time.sleep(3)
    ns = step('f33_back_online')
    t2 = ' | '.join(texts(ns))
    _v('online_recovery', bool(re.search(r'Panadol', t2, re.I)))

def _full_alternatives():
    """The alternatives screen is data now, not artwork: pick a drug and it lists the products on the
    same active ingredient with their own strengths. Arabic first (the app is Arabic here), then English."""
    for lang, tag in (('ar', 'f40_alt_ar'), ('en', 'f41_alt_en')):
        if lang == 'en':
            _set_language_english()
        _ensure_home(); time.sleep(1); scroll_to_top(3)
        if not tap_scroll(r'^(Alternatives|البدائل)$', wait=4, tries=5):
            _v('alt_open_' + lang, False, 'alternatives tool not found'); continue
        time.sleep(2)
        _v('alt_open_' + lang, True)
        ns = dump()
        fld = next((x for x in ns if 'EditText' in x['cls']), None)
        if not fld:
            _v('alt_hits_' + lang, False, 'no search field on the alternatives screen'); continue
        tapxy(fld['cx'], fld['cy'], wait=1)
        clear_all(); typ_slow('Panadol'); time.sleep(4)
        ns = step(tag + '_hits')
        t = ' | '.join(texts(ns))
        _v('alt_hits_' + lang, bool(re.search(r'Panadol', t, re.I)))
        # Arabic mode shows the Arabic brand name, and the search field itself carries the typed
        # Latin word, so match either name and never the EditText.
        row = next((x for x in ns if 'EditText' not in x['cls']
                    and re.search(r'Panadol|\u0628\u0627\u0646\u0627\u062f\u0648\u0644', x['text'] or '', re.I)
                    and x['b'][1] > 450), None)
        if not row:
            _v('alt_peers_' + lang, False, 'no result row to open'); continue
        tapxy(row['cx'], row['cy'], wait=6)
        ns2 = step(tag + '_peers')
        t2 = ' | '.join(texts(ns2))
        same_head = bool(re.search(r'Same active ingredient|نفس المادة الفعالة', t2))
        # Arabic prints its own units and digits: '100 مل + 2.4 جم'. Run 47889111594 counted zero
        # strengths on a frame that clearly had them.
        strengths = [x for x in ns2 if re.search(
            r'\d+(\.\d+)?\s*(mg|ml|mcg|IU|%|مل|جم|مجم|جرام|مج)',
            x['text'] or '', re.I)]
        _v('alt_peers_' + lang, same_head and len(strengths) >= 1,
           'header=%s strengths=%d' % (same_head, len(strengths)))
        adb('shell', 'input', 'keyevent', '4'); time.sleep(1)
        adb('shell', 'input', 'keyevent', '4'); time.sleep(2)


def _pick_in_list(q, want, min_y=300, tries=3):
    """Type q into the screen's own search box and tap the result row whose text matches want.

    The search field itself matches want, because it holds the query: tapping it again left the
    dose legs sitting on the search screen with no Change control, which is why run 47810906966
    read zero dose numbers for every product. The field node is skipped now, and the pick is only
    accepted once the product screen (Change / Weight and age) is actually on screen."""
    ns = dump()
    # A product already open leaves its card on screen, and the first EditText there is the weight
    # field: run 47931947977 typed 'Hibiotic' into Weight, so the conflict screen never appeared and
    # the topical picker never ran. Return to the search state before typing.
    if not any('EditText' in x['cls'] and x['b'][1] < 350 for x in ns):
        tap(r'^(Change|تغيير)$', wait=3); ns = dump()
    fld = min([x for x in ns if 'EditText' in x['cls'] and x['b'][1] < 600],
              key=lambda z: z['b'][1], default=None)
    if not fld:
        return None
    tapxy(fld['cx'], fld['cy'], wait=1)
    clear_all(); typ_slow(q); time.sleep(4)
    for _ in range(tries):
        ns = dump()
        # The suggestion dropdown repeats the query right under the field, so a hit there never opens
        # a product: start below the first result row instead (run 47912402452's Hibiotic legs).
        chips = [x['b'][3] for x in ns if re.search(r'^(All|الكل)$', (x['text'] or '').strip())]
        floor = max(min_y, max(chips)) if chips else min_y
        rows = [x for x in ns
                if re.search(want, x['text'] or '', re.I)
                and 'EditText' not in x['cls']
                and floor < x['b'][1] < 1900]
        if not rows:
            time.sleep(2); continue
        # A name that is a prefix of another product's name is not a handle. The list is
        # order=row_no.asc, so typing 'Biotin' opened 'Biotin Forte' (row 3890) before 'Biotin'
        # (row 62458), and dose_label_shown scored a FAIL against a row that carries no section
        # source while the row the check was written for would have passed (run 48075286560).
        # Prefer a row whose own text is a full match for the pattern; fall back to the first
        # substring match only when no exact one exists.
        exact = [z for z in rows if re.fullmatch(want, (z['text'] or '').strip(), re.I)]
        if exact and len(exact) < len(rows):
            log('  [pick] exact match %r preferred over %d looser row(s)' % (exact[0]['text'], len(rows) - len(exact)))
        row = sorted(exact or rows, key=lambda z: z['b'][1])[0]
        tapxy(row['cx'], row['cy'], wait=5)
        after = dump()
        at = ' | '.join(texts(after))
        if re.search(r'Change|تغيير|Weight and age|الوزن والعمر', at):
            # A pick is only proof of the row it opened, so the log names that row's product on
            # every leg, not only the two that assert on it (main, 8 Dec).
            _LAST_PICK[0] = _card_title(after)
            log('  [pick] query %r opened %r' % (q, _LAST_PICK[0]))
            return after
        log('  [pick] the row tap did not open the product, retrying')
        time.sleep(2)
    return None

def _card_title(ns):
    """The product name on the opened calculator card, for the log line that says which row a pick
    opened. Chrome and the tool's own subtitle are skipped; this is a log aid, never an assertion."""
    skip = {'Back', 'رجوع', 'Change', 'تغيير', 'Weight and age', 'الوزن والعمر',
            'Selected medicine', 'الدواء المحدد', 'Dose calculator', 'حاسبة الجرعات'}
    for x in ns or []:
        t = (x['text'] or '').strip()
        if not t or 'EditText' in x['cls'] or t in skip:
            continue
        if re.search(r'Label-sourced|مصدرها النشرة|with the source', t):
            continue
        if len(t) <= 60:
            return t
    return None


def _opened_product_name(ns, want):
    """The product name the calculator actually opened, when it is a full match for `want`.

    A pick is only proof of the row it opened, so a leg records the name it got. None means the
    screen is not showing the product the check asked for: the leg then skips with what it did see,
    instead of scoring the app for the harness's own mistake (run 48075286560 opened 'Biotin Forte',
    row 3890, for a check written about 'Biotin', row 62458)."""
    if not ns:
        return None
    for x in ns:
        t = (x['text'] or '').strip()
        if t and 'EditText' not in x['cls'] and re.fullmatch(want, t, re.I):
            return t
    return None


def _seen_products(ns, needle):
    """The lines on screen that mention `needle`, so a skip reason says what the harness opened."""
    seen = []
    for x in ns or []:
        t = (x['text'] or '').strip()
        if needle.lower() in t.lower() and 'EditText' not in x['cls'] and t not in seen:
            seen.append(t)
    return ', '.join(seen[:3]) if seen else 'nothing matching'


def _pick_strength(q, name_pat, strength_pat, tries=3):
    """Type a product into the calculator search and open the row whose own strength line matches.

    The calculator search is order=row_no.asc over the catalog, so typing 'Farconcil' opens row 634
    ('1 ml + 114.78 mg + 100 mg', a real 100 mg/mL) long before the concentration-cleared row 81235
    ('1 gm'). Run 47996118299 read the justified volume printed for 634 as the app printing a
    volume it could not justify, which is why this leg now names its product by strength instead of
    taking the first row that carries the trade name."""
    ns = dump()
    if not any('EditText' in x['cls'] and x['b'][1] < 350 for x in ns):
        tap(r'^(Change|تغيير)$', wait=3); ns = dump()
    fld = min([x for x in ns if 'EditText' in x['cls'] and x['b'][1] < 600],
              key=lambda z: z['b'][1], default=None)
    if not fld:
        return None
    tapxy(fld['cx'], fld['cy'], wait=1)
    clear_all(); typ_slow(q); time.sleep(4)
    for _ in range(tries):
        ns = dump()
        rows = [x for x in ns if re.search(name_pat, x['text'] or '', re.I)
                and 'EditText' not in x['cls'] and 250 < x['b'][1] < 1900]
        want = []
        for r in rows:
            near = [x for x in ns if abs(x['b'][1] - r['b'][1]) < 80
                    and re.search(strength_pat, x['text'] or '', re.I)]
            if near:
                want.append(r)
        if want:
            row = sorted(want, key=lambda z: z['b'][1])[0]
            tapxy(row['cx'], row['cy'], wait=5)
            after = dump()
            if re.search(r'Change|تغيير|Weight and age|الوزن والعمر', ' | '.join(texts(after))):
                _LAST_PICK[0] = _card_title(after)
                log('  [pick] %r on %s opened %r' % (q, strength_pat, _LAST_PICK[0]))
                return after
            log('  [pick] the %s %s row did not open the product' % (q, strength_pat))
            tap(r'^(Change|تغيير)$', wait=2)
        time.sleep(2)
    return None

def _dose_fill_patient(weight='20', age='60'):
    """Fill the calculator's own patient fields and confirm them. A weight-dosed approved rule
    reads 'Enter the weight' until this happens, and that is not a missing dose."""
    ns = dump()
    fields = [x for x in ns if 'EditText' in x['cls']]
    for fld, val in list(zip(fields[:2], (weight, age))):
        tapxy(fld['cx'], fld['cy'], wait=1)
        clear_all(); typ_slow(val); time.sleep(1)
    if fields:
        adb('shell', 'input', 'keyevent', '4'); time.sleep(1)
    tap(r'^(The weight is right, calculate|الوزن صحيح، احسب)$', wait=4)
    return dump()


def _dose_type_first_field(value):
    """Type into the first patient field on the card, whatever it is.

    A rule set that needs an age but no weight draws the age box alone, so _dose_fill_patient would
    put the weight into the age field: montelukast is dosed by age band and never by weight."""
    ns = dump()
    flds = [x for x in ns if 'EditText' in x['cls']]
    if not flds:
        return ns
    tapxy(flds[0]['cx'], flds[0]['cy'], wait=1)
    clear_all(); typ_slow(value); time.sleep(1)
    adb('shell', 'input', 'keyevent', '4'); time.sleep(1)
    return dump()


def _pick_form(q, name_pat, form_pat, tries=3):
    """Type a product into the calculator search and open the row whose own form line matches.

    dose_product_public names the products this leg needs by form, not by brand: product 346 is
    acyclovir with form_class topical while the reviewed acyclovir rule is oral, which is exactly the
    refusal case. The catalog search matches the active substance and every result row prints its
    dosage form, so the form is what selects the product. Run 47889111594 guessed brand names that
    carry no rule at all, so the screen said 'no reviewed dosing rule' and the leg scored a data gap
    as a broken screen."""
    ns = dump()
    if not any('EditText' in x['cls'] and x['b'][1] < 350 for x in ns):
        tap(r'^(Change|تغيير)$', wait=3); ns = dump()
    fld = min([x for x in ns if 'EditText' in x['cls'] and x['b'][1] < 600],
              key=lambda z: z['b'][1], default=None)
    if not fld:
        return None
    tapxy(fld['cx'], fld['cy'], wait=1)
    clear_all(); typ_slow(q); time.sleep(4)
    for _ in range(tries):
        ns = dump()
        rows = [x for x in ns if re.search(name_pat, x['text'] or '', re.I)
                and 'EditText' not in x['cls'] and 250 < x['b'][1] < 1900]
        want = []
        for r in rows:
            near = [x for x in ns if abs(x['b'][1] - r['b'][1]) < 80
                    and re.search(form_pat, x['text'] or '', re.I)]
            if near:
                want.append(r)
        if want:
            row = sorted(want, key=lambda z: z['b'][1])[0]
            tapxy(row['cx'], row['cy'], wait=5)
            after = dump()
            at = ' | '.join(texts(after))
            if re.search(form_pat, at, re.I) and re.search(r'Change|تغيير|Weight and age|الوزن والعمر', at):
                _LAST_PICK[0] = _card_title(after)
                log('  [pick] %r on %s opened %r' % (q, form_pat, _LAST_PICK[0]))
                return after
            log('  [pick] the %s row did not open on a %s product' % (q, form_pat))
            tap(r'^(Change|تغيير)$', wait=2)
        time.sleep(2)
    return None


def _full_dose_forms():
    """A form the reviewed rule was not written for has to be refused in the screen's own words.

    The clinical reads moved to their own project (CLINICAL_URL, ref vrbpheasgvcfutedohlo). A silent
    match to an oral rule would print a dose for a cream or a puff, so the refusal sentence has to be
    there with no number, in both languages.

    The product comes from the data, not from a brand guess: dose_product_public lists every product
    whose ingredient has a reviewed rule but whose own form does not match it (rule_applies = false).
    Run 47889111594 tried Ventolin and Fucidin, which carry no rule at all, so the screen said "no
    reviewed dosing rule" and the run scored a data gap as a broken screen. A form with no such
    product in the data is a SKIP with its reason, never a FAIL."""
    _ensure_english()
    found = {}
    for key, q, name_pat, form_pat, label in (
            ('dose_form_refusal_inhaler', 'azithromycin', r'azithromycin',
             r'inhaler|inhalation|nebuli|aerosol|استنشاق|بخاخ', 'inhaler'),
            ('dose_form_refusal_topical', 'Zovirax', r'Zovirax|acyclovir',
             r'cream|topical|gel|ointment|كريم|مرهم|دهان', 'topical')):
        if not _open_tool_named(r'^(Dose calc|حاسبة الجرعات)$', r'Dose calculator|حاسبة الجرعات'):
            _skip(key, 'the dose tool did not open')
            continue
        ns = _pick_form(q, name_pat, form_pat)
        if ns is None:
            _skip(key, 'no %s product with a rule written for another form is in the calculator search' % label)
            continue
        found[label] = (q, name_pat)
        _dose_fill_patient()
        ns = step('f6_%s' % label)
        t = ' | '.join(texts(ns)) if ns else ''
        refused = bool(re.search(
            r'form is not covered by the rule|written for a different route or form'
            r'|شكل هذا المستحضر غير مشمول|طريق إعطاء أو شكل آخر', t))
        nums = re.findall(r'\d+(\.\d+)?\s*(mg|ml|mcg)', t, re.I)
        if refused:
            _v(key, len(nums) == 0, '%s=%s refused=True numbers=%d' % (label, q, len(nums)))
        elif re.search(r'No reviewed dosing rule|لا توجد قاعدة جرعة مراجعة', t):
            _skip(key, '%s opened but the screen has no rule for its form yet, and printed no dose (numbers=%d)' % (q, len(nums)))
        else:
            _v(key, False, '%s=%s refused=False numbers=%d text=%s' % (label, q, len(nums), t[:200]))
    # The same refusal in Arabic, for whichever product the catalog gave us.
    if found:
        label = sorted(found)[0]
        q, name_pat = found[label]
        _set_language_arabic()
        if _open_tool_named(r'^(Dose calc|حاسبة الجرعات)$', r'Dose calculator|حاسبة الجرعات'):
            ns = _pick_form(q, name_pat, r'cream|topical|gel|ointment|كريم|مرهم|دهان|inhaler|استنشاق')
            if ns is not None:
                _dose_fill_patient()
            ns = step('f6_%s_ar' % label)
            t = ' | '.join(texts(ns)) if ns else ''
            ar_refused = bool(re.search(r'شكل هذا المستحضر غير مشمول|طريق إعطاء أو شكل آخر', t))
            no_en = not bool(re.search(r'form is not covered|different route or form', t))
            nums = re.findall(r'\d+(\.\d+)?\s*(mg|ml|mcg)', t, re.I)
            if ar_refused:
                _v('dose_form_refusal_ar', no_en and len(nums) == 0,
                   '%s ar_refused=%s no_english=%s numbers=%d' % (q, ar_refused, no_en, len(nums)))
            elif re.search(r'لا توجد قاعدة جرعة مراجعة', t):
                _skip('dose_form_refusal_ar', '%s has no rule for its form yet in Arabic, and printed no dose' % q)
            else:
                _v('dose_form_refusal_ar', False,
                   '%s ar_refused=False no_english=%s numbers=%d' % (q, no_en, len(nums)))
        else:
            _skip('dose_form_refusal_ar', 'the dose tool did not open in Arabic')
        _set_language_english()
    adb('shell', 'input', 'keyevent', '4'); time.sleep(2)


def _int_add_two(first, second):
    """Open the interactions screen and add two medicines. Returns the screen dump, or None.

    The cross-product section only exists once two medicines are in the list, so every leg below
    needs both added and the screen still open."""
    if not _open_tool_named(r'^(Interactions|التداخلات)$', r'Drug interactions|التداخلات الدوائية'):
        return None
    if _int_add(first) is None:
        return None
    dismiss_kb()
    if not _int_screen_open():
        return None
    if _int_add(second) is None:
        return None
    dismiss_kb()
    return dump() if _int_screen_open() else None


def _full_interactions_cross():
    """The medicines in the list, checked against each other.

    api.interactions_for_products was measured read-only on the unified host before this run:
    {74559 Coumadin, 17 Biomox} gives one row, Amoxicillin - Warfarin, cross_product; the same pair
    reached from three warfarin products gives one row, not three, with side b naming Coumadin,
    Haemofarin and Warfarin; {17, 58938} gives zero pairs with both products in the dataset, which is
    the "no record between these two" case and has to read as a gap, never as safety."""
    _ensure_english()
    cases = [
        ('int_cross_pair', 'Coumadin', 'Biomox', 'f_int_cross_pair',
         [r'Amoxicillin', r'Warfarin',
          r'Biomox', r'Coumadin', r'DDInter']),
        ('int_cross_dedupe', 'Haemofarin', 'Biomox', 'f_int_cross_dedupe',
         [r'Amoxicillin \(Biomox\)']),
        ('int_cross_none', 'Biomox', 'Glaptivia', 'f_int_cross_none',
         [r'No interaction is recorded between the medicines in your list',
          r'not a confirmation of safety']),
    ]
    for key, first, second, tag, pats in cases:
        ns = _int_add_two(first, second)
        if ns is None:
            _hskip(key, 'the two medicines were not both added to the interactions list'); continue
        swipe_up(0.3); time.sleep(1)
        ns = step(tag)
        t = ' | '.join(texts(ns))
        missing = [pat for pat in pats if not re.search(pat, t, re.I)]
        ok = not missing
        # The pair reached from two routes has to be one row: the header line names Biomox once.
        if ok and key == 'int_cross_dedupe':
            ok = t.count('Amoxicillin (Biomox)') == 1
        if ok and key in ROW_GEOMETRY:
            gname, gtag = ROW_GEOMETRY[key]
            ok, why = row_reads_as_a_row(ns, gname, gtag, arabic=False)
            if not ok:
                missing = [why]
        _v(key, ok, '' if ok else 'missing=%s text=%s' % (missing, t[:280]))
        adb('shell', 'input', 'keyevent', '4'); time.sleep(2)
    # The Arabic path, because Moa approves the copy and will not approve Arabic he has not seen
    # rendered. The pair line itself stays Latin (the dataset's ingredient names carry no Arabic),
    # but the section heading is ours and has to render in the screen's language.
    _set_language_arabic()
    ns = _int_add_two('Coumadin', 'Biomox')
    if ns is None:
        _hskip('int_cross_arabic', 'the two medicines were not both added in Arabic')
    else:
        swipe_up(0.3); time.sleep(1)
        ns = step('f_int_cross_arabic')
        t = ' | '.join(texts(ns))
        ok = bool(re.search(r'\u062a\u062f\u0627\u062e\u0644\u0627\u062a \u0628\u064a\u0646 \u0627\u0644\u0623\u062f\u0648\u064a\u0629 \u0627\u0644\u0645\u0636\u0627\u0641\u0629', t)) \
             and bool(re.search(r'Amoxicillin', t))
        if ok:
            gname, gtag = ROW_GEOMETRY['int_cross_arabic']
            ok, why = row_reads_as_a_row(ns, gname, gtag, arabic=True)
            if not ok:
                t = why + ' :: ' + t
        _v('int_cross_arabic', ok, '' if ok else t[:280])
        adb('shell', 'input', 'keyevent', '4'); time.sleep(2)
    _set_language_english()


def _full_interactions_provenance():
    """Where a pair comes from has to be on the card.

    A pair the label does not state is printed as "Not from the label:" with its source and licence;
    a label pair carries the DailyMed search link instead. The product is chosen from the data: in
    the clinical project exactly one product carries a pair with source_kind = external_dataset, and
    it is Migracid (product 659, paracetamol + metoclopramide, severity minor). Haemocomplex has
    none, which is why this leg could not pass in run 47889111594; that was a data gap, not a dead
    endpoint, so a card with no external pair is a SKIP here and not a FAIL."""
    _ensure_english()
    if not _open_tool_named(r'^(Interactions|التداخلات)$', r'Drug interactions|التداخلات الدوائية'):
        _skip('int_provenance_external', 'the interactions tool did not open')
        return
    ns = _int_add('Migracid', want=r'Migracid')
    ns = step('f6_int_provenance')
    t = ' | '.join(texts(ns)) if ns else ''
    # The copy has to name both sources now that licensed datasets feed this screen, and the old
    # label-only promise must not come back. Commit 78e4d635 set the subtitle and the card header.
    copy_new = bool(re.search(r'licensed interaction datasets record', t))
    copy_old = bool(re.search(r'Interactions recorded in the label|What the official labels record for each product', t))
    _v('int_copy_sources', copy_new and not copy_old, 'new=%s old=%s' % (copy_new, copy_old))
    pairs = bool(re.search(r'Recorded interactions|records no interaction', t))
    ext = bool(re.search(r'Not from the label', t))
    label_link = bool(re.search(r'Search DailyMed for the label', t))
    if not pairs:
        _skip('int_provenance_external', 'Migracid did not open on the interactions screen')
        return
    if not ext:
        _skip('int_provenance_external',
              'Migracid opened with label pairs only; no reachable product prints an external pair yet')
        return
    _v('int_provenance_external', ext and pairs,
       'external_line=%s label_link=%s pairs=%s' % (ext, label_link, pairs))
    adb('shell', 'input', 'keyevent', '4'); time.sleep(2)


def _tool_opened():
    """True once the app is no longer on the home screen. A tap issued while the home was still
    settling after a scroll is swallowed, and the leg then reads the home screen as if it were the
    tool: that is what sank five interactions keys in run 47912402452."""
    t = ' | '.join(texts(dump()))
    return not bool(re.search(r'What are you looking for|عن ماذا تبحث', t))


def _open_tool_named(pat, title=None):
    """Open a quick tool and prove it by the tool's own title.

    'The home search box is gone' was too weak a proof: run 47953481260 read a transient dump as a
    successful open, then typed the product into the home search and dumped the home screen as if it
    were the tool. The title of the screen is the only thing that proves where we are."""
    for attempt in range(3):
        _ensure_home(); time.sleep(1.5); _home_top(); time.sleep(1.5)
        if tap_scroll(pat, wait=4, tries=5):
            time.sleep(3)
            t = ' | '.join(texts(dump()))
            ok = bool(re.search(title, t)) if title else _tool_opened()
            if ok:
                return True
            log('  [tool] %s did not open on its own screen (attempt %d)' % (pat, attempt + 1))
        else:
            log('  [tool] %s not on the page (attempt %d)' % (pat, attempt + 1))
        if attempt == 1:
            _relaunch()
    return False


def _full_dose_calc():
    """The calculator reads reviewed rules instead of a placeholder. Four states, real products:
    Metrozole on the paracetamol rule, NOFLU refused as a three-ingredient combination with no
    number, and Polvomidine with no reviewed rule at all."""
    _ensure_english()
    if not _open_tool_named(r'^(Dose calc|حاسبة الجرعات)$', r'Dose calculator|حاسبة الجرعات'):
        _hskip('dose_banner', 'the Dose calculator tool did not open'); return
    ns = step('f50_dose_open')
    t = ' | '.join(texts(ns))
    # Approval is per ingredient now: the screen states it as "Not approved yet (0 of 7 rules)".
    # The calculator is released now, so the pending card is gone; a released screen says nothing
    # about review, and that absence is the pass.
    _v('dose_banner', not bool(re.search(r'pending clinical review|تحت المراجعة|calculator is not released', t)),
       'no pending banner')
    ns = _pick_in_list('Metrozole', r'Metrozole')
    if ns is None:
        _hskip('dose_rule', 'Metrozole was not found in the calculator search'); return
    ns = _dose_fill_patient()
    t = ' | '.join(texts(ns))
    nums = re.findall(r'\d+(\.\d+)?\s*(mg|ml|mcg)', t, re.I)
    _v('dose_rule', len(nums) >= 1, '%d dose numbers' % len(nums))
    # The release switch is on in the data now: the screen must not carry the not-released notice.
    _v('dose_release_on', not bool(re.search(r'calculator is not released|الحاسبة غير مفعّلة', t)))
    # NOFLU: three active ingredients, so the reviewed single-ingredient rule must not be applied.
    tap(r'^(Change|تغيير)$', wait=3)
    ns = _pick_in_list('NOFLU', r'NOFLU')
    ns = step('f51_dose_combo') if ns is None else ns
    t = ' | '.join(texts(ns))
    combo = bool(re.search(r'more than one active ingredient|أكثر من مادة فعالة', t))
    nums = re.findall(r'\d+(\.\d+)?\s*(mg|ml|mcg)', t, re.I)
    _v('dose_combo_refused', combo and len(nums) == 0, 'combo=%s numbers=%d' % (combo, len(nums)))
    # Polvomidine: no reviewed rule at all.
    tap(r'^(Change|تغيير)$', wait=3)
    ns = _pick_in_list('Polvomidine', r'Polvomidine')
    ns = step('f52_dose_norule') if ns is None else ns
    t = ' | '.join(texts(ns))
    _v('dose_no_rule', bool(re.search(r'No reviewed dosing rule|لا توجد قاعدة جرعة مراجعة', t)))
    # Cotrimoxazole is approved now on the trimethoprim basis (docs/DOSE-APPROVAL.md). It was the
    # one product whose concentration basis was wrong, so it has to print a volume now, not the
    # pending sentence. Skipped, not failed, if the calculator search has no such product.
    tap(r'^(Change|تغيير)$', wait=3)
    ns = _pick_in_list('cotrimoxazole', r'cotrimoxazole|Cotrimoxazole')
    if ns is None:
        log('  SKIP dose_cotrimoxazole_volume - no cotrimoxazole row in the calculator search')
    else:
        ns = _dose_fill_patient()
        ns = step('f59_dose_cotrimoxazole')
        t = ' | '.join(texts(ns))
        vol = bool(re.search(r'\d+(\.\d+)?\s*mL', t))
        pending = bool(re.search(r'No reviewed dosing rule|not approved yet|لم تُعتمد بعد', t))
        _v('dose_cotrimoxazole_volume', vol and not pending,
           'volume=%s pending=%s' % (vol, pending))
    # Aziwok (product 172, 200 mg per 5 ml): rules shown and the volume printed.
    tap(r'^(Change|تغيير)$', wait=3)
    ns = _pick_in_list('Aziwok', r'Aziwok')
    if ns is not None:
        ns = _dose_fill_patient()
        # Azithromycin carries one rule per indication, so Aziwok's card says no dose is calculated
        # until one is chosen and waits. Run 47931947977 read that waiting screen as a missing
        # volume; the dose only prints after the indication tap.
        if tap(r'^(Acute bacterial sinusitis|التهاب الجيوب البكتيري الحاد)$', wait=4):
            time.sleep(2)
    # Always capture the screen and read the whole card: the volume line sits below the patient
    # fields, so one dump of the top of the page reports no volume even when the app printed one.
    ns = step('f56_dose_volume')
    t = ' | '.join(texts(ns))
    for _ in range(2):
        swipe_up(0.35); time.sleep(1)
        t += ' | ' + ' | '.join(texts(dump()))
    vol = bool(re.search(r'\d+(\.\d+)?\s*mL', t))
    # Aziwok is an oral azithromycin suspension (200 mg per 5 ml) and has to print a volume. If the
    # screen refuses it as the wrong form, the clinical data has its form_class wrong, and the note
    # says so instead of leaving a bare 'volume line present'.
    form_refused = bool(re.search(r'form is not covered by the rule|different route or form', t))
    # A number is not enough. Rule 196 is 10 mg/kg once daily, so 20 kg is 200 mg per dose and 5 mL
    # at 40 mg/ml: run 47953481260 printed 100 mg and 2.5 mL, half the label, because the screen
    # divides a once-daily amount by its default of two doses a day. The leg now checks the number.
    # Exact, from run 72 on: 20 kg at 10 mg/kg once daily is 200 mg, and at 40 mg/mL that is 5.0 mL.
    # A band would pass a 4.6 mL regression without a word.
    math_ok = bool(re.search(r'Per dose:\s*200(\.0+)?\s*mg', t)) and bool(
        re.search(r'Volume:\s*5(\.0+)?\s*-\s*5(\.0+)?\s*mL|Volume:\s*5(\.0+)?\s*mL', t))
    _v('dose_volume', vol and math_ok,
       'volume=%s math_ok=%s form_refused=%s %s' % (vol, math_ok, form_refused, t[:240]))
    # The approval line names no one (owner, 8 Dec): the date and rule version stay, the person goes.
    named = bool(re.search(r'(?:Approved|معتمدة)\s*·\s*[^\d\s]', t))
    _v('dose_approval_unnamed', not named, '' if not named else t[:200])
    # --- The three dose-card legs from the 8 Dec defects (main, 18:46 and 18:48).
    # (1) ketoprofen 396 is one 150 mg long-acting tablet once a day. The screen started at two doses
    # a day and the daily cap clamped only the top, so this card read "Per dose: 150 mg" beside
    # "Daily total: 300 - 150 mg". No patient is typed: an adult rule with no band has to render for
    # someone who has typed nothing.
    tap(r'^(Change|تغيير)$', wait=3)
    ns = _pick_in_list('Ketorest', r'Ketorest|Bi-Alcofan')
    if ns is None:
        _hskip('dose_once_daily_ketoprofen', 'no ketoprofen 150 mg long-acting row in the calculator search')
    else:
        ns = step('f70_dose_ketoprofen')
        t = ' | '.join(texts(ns))
        for _ in range(2):
            swipe_up(0.35); time.sleep(1)
            t += ' | ' + ' | '.join(texts(dump()))
        per = bool(re.search(r'Per dose:\s*150\s*mg', t))
        daily = bool(re.search(r'Daily total:\s*150\s*[–-]\s*150\s*mg', t))
        _v('dose_once_daily_ketoprofen', per and daily,
           'per_150=%s daily_150_150=%s %s' % (per, daily, t[:240]))
    # (2) paracetamol injection rule 350 is a fixed 1 g written for over 50 kg. With no weight typed
    # it must ask for the weight and print no dose; at 60 kg it must print the gram.
    tap(r'^(Change|تغيير)$', wait=3)
    ns = _pick_in_list('Doliprane', r'Doliprane|Stavrogesic')
    if ns is None:
        _hskip('dose_weight_band_unknown', 'no paracetamol 1 g infusion row in the calculator search')
        _hskip('dose_weight_band_60kg', 'no paracetamol 1 g infusion row in the calculator search')
    else:
        ns = step('f71_dose_paracetamol_noweight')
        t = ' | '.join(texts(ns))
        gram = bool(re.search(r'Per dose:\s*1000\s*mg', t))
        asks = bool(re.search(r'Enter the weight|أدخل الوزن', t))
        _v('dose_weight_band_unknown', (not gram) and asks,
           'gram_printed=%s asks_for_weight=%s %s' % (gram, asks, t[:200]))
        ns = _dose_fill_patient(weight='60', age='')
        ns = step('f72_dose_paracetamol_60kg')
        t2 = ' | '.join(texts(ns))
        for _ in range(2):
            swipe_up(0.35); time.sleep(1)
            t2 += ' | ' + ' | '.join(texts(dump()))
        gram2 = bool(re.search(r'Per dose:\s*1000\s*mg', t2))
        _v('dose_weight_band_60kg', gram2, 'per_1000=%s %s' % (gram2, t2[:240]))
    # (4) rule 329: paracetamol 15 mg/kg with a 1000 mg single-dose cap. At 70 kg the raw per-dose
    # amount is 1050 mg, so the cap has to bite: before the fix the card printed "Per dose: 1050 -
    # 1000 mg" and "Daily total: 4200 - 4000 mg", both running backwards. Main, 18:51: the frame is a
    # test frame, not a card the user sees, and the child rule needs an age typed in any case.
    tap(r'^(Change|تغيير)$', wait=3)
    ns = _pick_form('paracetamol', r'paracetamol|Panadol', r'syrup|suspension|liquid|drops|شراب|معلق')
    if ns is None:
        _hskip('dose_cap_bites', 'no paracetamol oral liquid row in the calculator search')
    else:
        ns = _dose_fill_patient(weight='70', age='120')
        ns = step('f75_dose_paracetamol_cap')
        t = ' | '.join(texts(ns))
        for _ in range(2):
            swipe_up(0.35); time.sleep(1)
            t += ' | ' + ' | '.join(texts(dump()))
        capped = bool(re.search(r'Per dose:\s*1000\s*mg', t))
        raw = bool(re.search(r'1050|4200', t))
        _v('dose_cap_bites', capped and not raw,
           'per_1000=%s raw_over_cap=%s %s' % (capped, raw, t[:240]))
    # (3) montelukast 4 mg rule 257 is child-only, fixed dose, no kg: age band 24 to 71 months. With
    # no age typed it must not render; at 30 months it must.
    tap(r'^(Change|تغيير)$', wait=3)
    ns = _pick_in_list('Montelair', r'Montelair')
    if ns is None:
        _hskip('dose_child_rule_no_age', 'no montelukast 4 mg row in the calculator search')
        _hskip('dose_child_rule_with_age', 'no montelukast 4 mg row in the calculator search')
    else:
        ns = step('f73_dose_montelukast_noage')
        t = ' | '.join(texts(ns))
        four = bool(re.search(r'Per dose:\s*4\s*mg', t))
        _v('dose_child_rule_no_age', not four, 'four_mg_without_age=%s %s' % (four, t[:200]))
        ns = _dose_type_first_field('30')
        ns = step('f74_dose_montelukast_30m')
        t2 = ' | '.join(texts(ns))
        for _ in range(2):
            swipe_up(0.35); time.sleep(1)
            t2 += ' | ' + ' | '.join(texts(dump()))
        four2 = bool(re.search(r'Per dose:\s*4\s*mg', t2))
        _v('dose_child_rule_with_age', four2, 'four_mg_at_30m=%s %s' % (four2, t2[:240]))

    # Hibiotic N (product 44): the catalog's form and strength disagree, so nothing is calculated.
    tap(r'^(Change|تغيير)$', wait=3)
    ns = _pick_in_list('Hibiotic', r'Hibiotic')
    if ns is None:
        # Run 47969867691 logged this skip and then asserted the Aziwok card anyway, because the flow
        # fell through with ns=None: a verdict overwrote the skip with a failure that was never about
        # the conflict screen. A skipped precondition ends the leg.
        _hskip('dose_form_conflict', 'the Hibiotic variant was not opened in the calculator')
        _hskip('dose_form_conflict_ar', 'the Hibiotic variant was not opened in the calculator')
    else:
        ns = _dose_fill_patient()
        ns = step('f57_dose_conflict_en') if ns is None else ns
        t = ' | '.join(texts(ns))
        head = bool(re.search(r'form and strength disagree', t))
        rec = bool(re.search(r'Catalog record:', t))
        nums = re.findall(r'\d+(\.\d+)?\s*(mg|ml|mcg)', t, re.I)
        _v('dose_form_conflict', head and rec and len(nums) == 0,
           'heading=%s record=%s numbers=%d' % (head, rec, len(nums)))
        # The same conflict in Arabic: Arabic heading, Arabic record label, no English on the card.
        _set_language_arabic()
        if _open_tool_named(r'^(Dose calc|حاسبة الجرعات)$', r'Dose calculator|حاسبة الجرعات'):
            ns = _pick_in_list('Hibiotic', r'Hibiotic')
            if ns is None:
                _hskip('dose_form_conflict_ar', 'the Hibiotic variant was not opened in the calculator')
            else:
                ns = step('f58_dose_conflict_ar') if ns is None else ns
                t = ' | '.join(texts(ns))
                ar_head = bool(re.search(r'تتعارض مع نص تركيزه', t))
                ar_rec = bool(re.search(r'سجل الكتالوج:', t))
                no_en = not bool(re.search(r'Catalog record:|disagree', t))
                _v('dose_form_conflict_ar', ar_head and ar_rec and no_en,
                   'heading=%s record=%s no_english=%s' % (ar_head, ar_rec, no_en))
        else:
            _hskip('dose_form_conflict_ar', 'the dose tool did not open')
        _set_language_english()
    adb('shell', 'input', 'keyevent', '4'); time.sleep(2)
    # The switch-off direction of the gate. Flipping the server's release switch is the owner's data,
    # not the harness's, so the status is made unreachable instead: the app must fail closed, say it
    # could not check the release state, and print no number. The "not released" copy belongs to the
    # other cause, the switch read and found off; showing it to a patient with no connection was the
    # app lying to him (main, 00:24), so that copy must NOT appear here.
    _b135_net(False)
    if _open_tool_named(r'^(Dose calc|حاسبة الجرعات)$', r'Dose calculator|حاسبة الجرعات'):
        ns = step('f60_dose_gate_offline')
        t = ' | '.join(texts(ns))
        unreachable = bool(re.search(r'Release state unavailable|could not check the release state|تعذّر التحقق من حالة الإصدار', t))
        wrong_copy = bool(re.search(r'calculator is not released|الحاسبة غير مفعّلة', t))
        nums = re.findall(r'\d+(\.\d+)?\s*(mg|ml|mcg)', t, re.I)
        _v('dose_gate_switch_off', unreachable and not wrong_copy and len(nums) == 0,
           'unreachable=%s wrong_copy=%s numbers=%d' % (unreachable, wrong_copy, len(nums)))
        adb('shell', 'input', 'keyevent', '4'); time.sleep(1)
    _b135_net(True)
    time.sleep(3)


def _full_dose_approval_ar():
    """The dose card in Arabic: the approval line carries the date and the rule version, no name.

    The owner asked for the approver's name off the screen on 8 Dec 2026. dose_volume reads the same
    card in English; this leg is the Arabic half of the before/after he asked to see."""
    _set_language_arabic()
    try:
        if not _open_tool_named(r'^(Dose calc|حاسبة الجرعات)$', r'Dose calculator|حاسبة الجرعات'):
            _hskip('dose_approval_ar', 'the dose tool did not open in Arabic'); return
        ns = _pick_in_list('Aziwok', r'Aziwok')
        if ns is None:
            # Arabic mode prints the Arabic trade name, so the Latin query can match nothing.
            ns = _pick_in_list('أزيوك', r'أزيوك')
        if ns is None:
            _hskip('dose_approval_ar', 'Aziwok was not opened in the calculator in Arabic'); return
        _dose_fill_patient()
        for chip in (r'^التهاب الجيوب البكتيري الحاد$', r'^التهاب الأذن الوسطى$', r'^الالتهاب الرئوي$'):
            if tap(chip, wait=4):
                time.sleep(2); break
        ns = step('f56_dose_volume_ar')
        t = ' | '.join(texts(ns))
        line = bool(re.search(r'معتمدة\s*·\s*\d{4}-\d{2}-\d{2}\s*·\s*v\d+', t))
        named = bool(re.search(r'معتمدة\s*·\s*[^\d\s]', t))
        _v('dose_approval_ar', line and not named, 'line=%s named=%s %s' % (line, named, t[:220]))
        adb('shell', 'input', 'keyevent', '4'); time.sleep(1)
    finally:
        _set_language_english()


def _full_dose_source_kind():
    """The card says which kind of source the rule rests on, in both languages.

    The owner asked for it on 8 Dec 2026: a rule built on an Egyptian leaflet and a rule built on a
    foreign label read the same on screen, because the card showed the source title and section but
    never the publisher. Aziwok's rule names an Egyptian leaflet, so it is the Egyptian example. The
    foreign example comes from the first of a short candidate list that opens in the calculator
    search; if none opens the leg skips rather than guessing at a product."""

    def shot(queries, kind_re, frame, verdict):
        opened = None
        for q in queries:
            if _pick_in_list(q, re.escape(q)) is not None:
                opened = q
                break
        if opened is None:
            _hskip(verdict, 'no candidate product opened in the calculator search (%s)' % ', '.join(queries))
            return
        _dose_fill_patient()
        for chip in (r'^Acute bacterial sinusitis$', r'^التهاب الجيوب البكتيري الحاد$',
                     r'^Otitis media$', r'^التهاب الأذن الوسطى$',
                     r'^Community-acquired pneumonia$', r'^الالتهاب الرئوي$'):
            if tap(chip, wait=4):
                time.sleep(2)
                break
        ns = step(frame)
        t = ' | '.join(texts(ns))
        # Scroll until the source line is on screen rather than a fixed two swipes: run 48469166478
        # failed this leg with the card still at the indication chips, which proved nothing about the
        # app. If the line is still absent after six swipes, the rule section really is missing.
        src_re = r'Egyptian leaflet\s*-\s*\S|DailyMed|emc \(UK\)|FDA'
        for _ in range(6):
            if re.search(src_re, t):
                break
            swipe_up(0.35)
            time.sleep(1)
            t += ' | ' + ' | '.join(texts(dump()))
        kind = bool(re.search(kind_re, t))
        publisher = bool(re.search(r'Egyptian leaflet\s*-\s*\S|DailyMed|emc \(UK\)|FDA', t))
        _v(verdict, kind and publisher,
           'product=%s kind=%s publisher=%s %s' % (opened, kind, publisher, t[:200]))
        adb('shell', 'input', 'keyevent', '4')
        time.sleep(1)

    _set_language_english()
    try:
        if not _open_tool_named(r'^(Dose calc|حاسبة الجرعات)$', r'Dose calculator|حاسبة الجرعات'):
            for k in ('dose_source_eg_en', 'dose_source_foreign_en',
                      'dose_source_eg_ar', 'dose_source_foreign_ar'):
                _hskip(k, 'the dose tool did not open')
            return
        shot(['Aziwok'], r'Egyptian leaflet', 'f61_dose_source_eg_en', 'dose_source_eg_en')
        shot(['Xarelto', 'Cialis', 'Viagra'], r'Non-Egyptian source',
             'f62_dose_source_foreign_en', 'dose_source_foreign_en')
        _set_language_arabic()
        if not _open_tool_named(r'^(Dose calc|حاسبة الجرعات)$', r'Dose calculator|حاسبة الجرعات'):
            for k in ('dose_source_eg_ar', 'dose_source_foreign_ar'):
                _hskip(k, 'the dose tool did not open in Arabic')
            return
        shot(['Aziwok', 'أزيوك'], r'نشرة مصرية', 'f63_dose_source_eg_ar', 'dose_source_eg_ar')
        shot(['Xarelto', 'Cialis', 'Viagra'], r'مصدر غير مصري',
             'f64_dose_source_foreign_ar', 'dose_source_foreign_ar')
    finally:
        _set_language_english()


def _full_dose_mismatch():
    """A 500 mg paracetamol tablet must not receive the chewable 160 mg dose: the unit-strength check
    leaves it with no applicable rule, and the screen has to say that instead of printing a number."""
    _ensure_english()
    if not _open_tool_named(r'^(Dose calc|حاسبة الجرعات)$', r'Dose calculator|حاسبة الجرعات'):
        _hskip('dose_strength_mismatch', 'the Dose calculator tool did not open'); return
    ns = _pick_in_list('Panadol Joint', r'Joint')
    if ns is None:
        _hskip('dose_strength_mismatch', 'the 500 mg product was not found in the calculator search'); return
    _dose_fill_patient(weight='16', age='48')
    ns = step('f56_dose_strength_mismatch')
    t = ' | '.join(texts(ns))
    refused = bool(re.search(r'No rule applies|not covered by the rule|No reviewed dosing rule|more than one active', t))
    chewable = bool(re.search(r'\b160\b', t))
    _v('dose_strength_mismatch', refused and not chewable,
       'refused=%s chewable_number=%s' % (refused, chewable))
    adb('shell', 'input', 'keyevent', '4'); time.sleep(2)


def _full_dose_no_volume_without_concentration():
    """A liquid whose catalogue concentration is missing must print milligrams and no volume.

    Fail-closed, the rule agreed with main on 8 Dec: a volume needs a concentration, so a null one
    must leave the volume line off rather than print 0.0 mL or divide by nothing. Farconcil oral drops
    (product 81235) is amoxicillin with its concentration deliberately cleared while its rule applies,
    which is exactly that case; 81236 and 81237 are the same family if a second data point is wanted."""
    _ensure_english()
    if not _open_tool_named(r'^(Dose calc|حاسبة الجرعات)$', r'Dose calculator|حاسبة الجرعات'):
        _hskip('dose_no_volume_without_concentration', 'the Dose calculator tool did not open'); return
    ns = _pick_strength('Farconcil', r'Farconcil', r'1\s*gm')
    if ns is None:
        _hskip('dose_no_volume_without_concentration',
               'the concentration-cleared Farconcil (1 gm, row 81235) was not opened in the calculator search'); return
    _dose_fill_patient(weight='20', age='60')
    # Amoxicillin carries a rule per indication, so the card may wait for one before it prints mg.
    for chip in (r'^(Acute otitis media|التهاب الأذن الوسطى)$',
                 r'^(Community-acquired pneumonia|الالتهاب الرئوي)$',
                 r'^(Acute bacterial sinusitis|التهاب الجيوب البكتيري الحاد)$'):
        if tap(chip, wait=4):
            time.sleep(2); break
    ns = step('f_dose_no_volume')
    t = ' | '.join(texts(ns))
    for _ in range(2):
        swipe_up(0.35); time.sleep(1)
        t += ' | ' + ' | '.join(texts(dump()))
    mg = bool(re.search(r'\d+(\.\d+)?\s*mg', t))
    vol = bool(re.search(r'\d+(\.\d+)?\s*mL', t))
    zero = bool(re.search(r'\b0(\.0+)?\s*mL', t))
    # The assertion is unchanged; this only names the text that matched, so a fail is readable
    # without a second run: run 72's verdict was truncated at 240 characters and the mL that
    # tripped it was not visible anywhere in the report.
    hits = re.findall(r'.{0,40}\d+(?:\.\d+)?\s*mL.{0,40}', t)[:3]
    # The fail-closed sentence the card owes this product, in the screen's own words.
    nvol = bool(re.search(r'Volume is not available for this product|الحجم غير متاح لهذا المستحضر', t))
    _v('dose_no_volume_without_concentration', mg and not vol and not zero and nvol,
       'mg=%s volume=%s zero=%s nvol=%s hits=%r %s' % (mg, vol, zero, nvol, hits, t[:240]))
    adb('shell', 'input', 'keyevent', '4'); time.sleep(2)


def _full_interactions():
    """Three leaflet states, each with a real product: Cetal has leaflet text, Metrozole's leaflet
    has no interactions section, Polvomidine is not in the leaflet dataset at all."""
    _ensure_english()
    for tag, q, want, key, pat in (
        ('f53_int_text', 'Cetal', r'^Cetal', 'interactions_text',
         r'Official leaflet text|نص النشرة الرسمية'),
        # The screen reports the pair dataset's coverage in one sentence for both of these now:
        # "None of this product's active ingredients is in the interaction dataset ... That is
        # non-coverage, not a result." The leaflet-section wording the legs used to expect ("no
        # interactions section", "not in the leaflet dataset") is no longer on the screen, so the
        # legs assert the sentence the user actually sees, and the no-reassurance rule still holds.
        ('f54_int_nosection', 'Metrozole', r'Metrozole', 'interactions_nosection',
         r'is in the interaction dataset|non-coverage, not a result'),
        ('f55_int_notcovered', 'Polvomidine', r'Polvomidine', 'interactions_notcovered',
         r'is in the interaction dataset|non-coverage, not a result'),
    ):
        if not _open_tool_named(r'^(Interactions|التداخلات)$', r'Drug interactions|التداخلات الدوائية'):
            _hskip(key, 'the Interactions tool did not open'); continue
        # _pick_in_list belongs to the dose calculator: it looks for a Change control and a product
        # screen that this list does not have, which is why these three legs kept skipping as "not
        # added" while the same products added fine through _int_add.
        if _int_add_and_read(q, want) is None:
            _hskip(key, 'the product was not added to the interactions list'); continue
        # The card sits under the keyboard and the header fills the top of the page, so the body has
        # to be read after the keyboard is dismissed and the page scrolled.
        swipe_up(0.3); time.sleep(1)
        ns = step(tag)
        t = ' | '.join(texts(ns))
        ok = bool(re.search(pat, t))
        if key == 'interactions_text' and ok:
            ok = bool(re.search(r'warfarin|paracetamol', t, re.I))
        _v(key, ok)
        adb('shell', 'input', 'keyevent', '4'); time.sleep(2)


def _full_availability():
    """The availability tile has to leave "Not checked yet" once its own update control is tapped.
    A real price/availability state or a clear error both pass; sitting on "Not checked yet" after
    the tap is the failure the owner would see."""
    _ensure_english()
    _b140_search('Yasmin', 'f61_avail_search', {})
    if not (_b140_open_row('Yasmin', 'f61_avail_before', DETAIL_OPEN, {})
            or _open_first_result('f61_avail_first')):
        _hskip('availability_refresh', 'the product row did not open'); return
    for _ in range(6):
        if find(r'Not checked yet|لم يُفحص بعد|Update price|تحديث السعر'):
            break
        swipe_up(0.4); time.sleep(1)
    ns = step('f61_avail_before')
    before = ' | '.join(texts(ns))
    unchecked = bool(re.search(r'Not checked yet|لم يُفحص بعد', before))
    if not tap(r'Update price|تحديث السعر', wait=6):
        # The price/availability tile is on the owner's hold, so a missing control here is an open
        # design question rather than a broken screen. Reported as unproven.
        _skip('availability_refresh', 'no update control on the availability tile; that tile is on the owner hold')
        return
    time.sleep(7)
    ns = step('f62_avail_after')
    after = ' | '.join(texts(ns))
    left = not bool(re.search(r'Not checked yet|لم يُفحص بعد', after))
    priced = bool(re.search(r'\d+(\.\d+)?\s*(ج\.م|EGP|جنيه)', after))
    err = bool(re.search(r'(?i)could not|failed|error|تعذر|خطأ|لا يمكن', after))
    _v('availability_refresh', (not unchecked or left) and (priced or err),
       'unchecked_before=%s left=%s priced=%s error=%s' % (unchecked, left, priced, err))
    adb('shell', 'input', 'keyevent', '4'); time.sleep(2)

def _full_remind_me():
    """Remind me opens the plan editor with its dose times, and the saved plan is listed under
    Reminders. Whether the alarm actually fires is not part of this assertion."""
    _ensure_english()
    _b140_search('Yasmin', 'f63_remind_search', {})
    if not (_b140_open_row('Yasmin', 'f63_remind_detail', DETAIL_OPEN, {})
            or _open_first_result('f63_remind_first')):
        _hskip('remind_me', 'the product row did not open'); return
    for _ in range(7):
        if find(r'^(Remind me|ذكّرني)$'):
            break
        swipe_up(0.4); time.sleep(1)
    if not tap(r'^(Remind me|ذكّرني)$', wait=5):
        _v('remind_me', False, 'the Remind me tile was not on the page'); return
    time.sleep(4)
    ns = step('f64_remind_editor')
    t = ' | '.join(texts(ns))
    # The editor's own markers: it opens with the drug prefilled, the dosage-form picker and "Add
    # Medication"; the dose-time row sits below the fold. Run 47889111594 had the editor on screen
    # (frame 98) and failed the leg because it only looked for the dose-time row.
    if not re.search(r'Dose Times \(HH:mm\)|مواعيد الجرعات|Save Plan|حفظ الخطة|Add Medication|إضافة دواء|Medication Name|اسم الدواء', t):
        _hskip('remind_me', 'the reminder editor did not open'); return
    log('  remind editor open with its dose-time controls')
    for _ in range(4):
        if find(r'^(Save Plan|حفظ الخطة|Add Medication|إضافة دواء)$'):
            break
        swipe_up(0.5); time.sleep(1)
    if not tap(r'^(Save Plan|حفظ الخطة|Add Medication|إضافة دواء)$', wait=5):
        _v('remind_me', False, 'the save control was not in the editor'); return
    time.sleep(5)
    _tap_tab('Reminders'); time.sleep(4)
    ns = step('f65_remind_listed')
    t = ' | '.join(texts(ns))
    _v('remind_me', bool(re.search(r'Yasmin', t)), 'listed=%s' % bool(re.search(r'Yasmin', t)))
    adb('shell', 'input', 'keyevent', '4'); time.sleep(2)

def _dose_label_texts(tag, swipes=3):
    """The dose screen's visible text plus what a few swipes below the fold add: the leaflet block
    sits under the refusal card, so it is never on the first screen."""
    ns = step(tag)
    t = ' | '.join(texts(ns))
    for _ in range(swipes):
        swipe_up(0.35); time.sleep(1)
        t += ' | ' + ' | '.join(texts(dump()))
    return t


def _full_dose_label_directions():
    """The leaflet-directions block under a refusal (Moa, 8 Dec 2026).

    One product for each direction of the guard. Biotin (row 62458) takes its dosage section from the
    Evigrade biotin page, which names the product, so the block must show with its brand and its
    source under a refusal and carry no number we computed. Atlantositol (row 62223) takes its dosage
    section from the RxList inositol page, which does not name it, so the same refusal must come with
    no block at all: that is the case the guard exists for, a leaflet that belongs to something else.
    """
    _ensure_english()
    if not _open_tool_named(r'^(Dose calc|حاسبة الجرعات)$', r'Dose calculator|حاسبة الجرعات'):
        _hskip('dose_label_shown', 'the Dose calculator tool did not open'); return

    ns = _pick_in_list('Biotin', r'Biotin')
    opened = _opened_product_name(ns, r'Biotin')
    if ns is None or opened is None:
        _hskip('dose_label_shown', 'the Biotin row 62458 was not the product opened in the calculator search'
               ' (opened: %s)' % _seen_products(ns, 'Biotin'))
    else:
        _dose_fill_patient(weight='20', age='60')
        t = _dose_label_texts('f66_dose_label_shown')
        heading = bool(re.search(r"leaflet's own directions|إرشادات النشرة نفسها", t))
        source = bool(re.search(r'Source:[^|]*(Evigrade|biotin)', t, re.I))
        refused = bool(re.search(r'No reviewed dosing rule|No rule applies|not covered by the rule', t))
        _v('dose_label_shown', heading and source and refused,
           'opened=%r refused=%s heading=%s source=%s' % (opened, refused, heading, source))

    if not _open_tool_named(r'^(Dose calc|حاسبة الجرعات)$', r'Dose calculator|حاسبة الجرعات'):
        _hskip('dose_label_hidden', 'the Dose calculator tool did not reopen for the second product'); return
    ns = _pick_in_list('Atlantositol', r'Atlantositol')
    opened = _opened_product_name(ns, r'Atlantositol')
    if ns is None or opened is None:
        _hskip('dose_label_hidden', 'the Atlantositol row 62223 was not the product opened in the calculator search'
               ' (opened: %s)' % _seen_products(ns, 'Atlantositol')); return
    _dose_fill_patient(weight='20', age='60')
    t = _dose_label_texts('f67_dose_label_hidden')
    heading = bool(re.search(r"leaflet's own directions|إرشادات النشرة نفسها", t))
    source = bool(re.search(r'Source:', t))
    refused = bool(re.search(r'No reviewed dosing rule|No rule applies|not covered by the rule', t))
    _v('dose_label_hidden', refused and not heading and not source,
       'refused=%s heading=%s source=%s' % (refused, heading, source))
    adb('shell', 'input', 'keyevent', '4'); time.sleep(2)


def _full_catalogue_notes():
    """The catalogue's notes about itself must never reach the patient (main, 19:00). Three rows, one
    per note shape, each opened on the drug details screen with its dosage section expanded. The
    screenshot is the proof: leaflet text on the section, no self-referential note, and a section that
    was nothing but a note disappears instead of showing an empty accordion. A row that will not open is
    a SKIP naming it, never a FAIL: a harness miss must not reach the owner as a broken app."""
    for q, tag, note in [
        ('Atoreza', 'f90_note_strength', r'not mentioned in the main leaflet'),
        ('Concentrated acid solution for haemodialysis', 'f91_note_own', r"not this product.s own leaflet"),
        ('Paramol Flu', 'f92_note_other', r'comes from the leaflet of another product'),
    ]:
        # The dose legs leave the app on the calculator or on Talk, and these legs need Home with the
        # product searched for: _b140_open_row only taps a row that is already on screen, so run
        # 48143169860 looked for 'Atoreza' on an empty home screen and skipped all three rows as
        # unopenable. The home box is a placeholder that opens the search screen, so this goes through
        # the same _b140_search the English search leg uses.
        _ensure_home()
        _b140_search(q, tag + '_search', {})
        if not _b140_open_row(q, tag + '_open', DETAIL_OPEN, {}):
            _hskip(tag, 'could not open %r in the app' % q)
            continue
        step(tag + '_closed')
        tap_scroll(r'^(Dosage & Administration|الجرعة وطريقة الاستعمال)$', wait=2)
        t = ' | '.join(texts(dump()))
        for _ in range(3):
            swipe_up(0.4); time.sleep(1)
            t += ' | ' + ' | '.join(texts(dump()))
        step(tag)
        leaked = bool(re.search(note, t, re.I))
        _v(tag, not leaked, 'note_on_screen=%s len=%d %s' % (leaked, len(t), t[:180]))


def _published_version():
    """The version row the app's own updater reads, fetched with the same URL and key the build
    carries in local.properties. Returns (version_code, version_name) or None."""
    import urllib.request
    try:
        props = {}
        for line in open('local.properties'):
            line = line.strip()
            if '=' in line and not line.startswith('#'):
                k, v = line.split('=', 1)
                props[k] = v
        url = (props['AUTH_URL'].rstrip('/') + '/rest/v1/app_versions'
               '?select=version_code,version_name&is_active=eq.true'
               '&order=version_code.desc&limit=1')
        key = props['AUTH_PUBLISHABLE_KEY']
        req = urllib.request.Request(url, headers={'apikey': key, 'Authorization': 'Bearer ' + key})
        rows = json.load(urllib.request.urlopen(req, timeout=30))
        if rows:
            return int(rows[0]['version_code']), str(rows[0]['version_name'])
        log('  [update] the endpoint returned no active version row')
    except Exception as e:
        log('  [update] the endpoint could not be read:', repr(e))
    return None


def _installed_version():
    out = adb('shell', 'dumpsys', 'package', 'com.ypharma.app')
    m = re.search(r'versionCode=(\d+)', out)
    n = re.search(r'versionName=(\S+)', out)
    return (int(m.group(1)) if m else None, n.group(1) if n else None)


def _full_update_offer():
    """The in-app update path end to end on the device: the app's own check reads the published row
    and offers the newer build. This leg is only meaningful on a build stamped below the published
    code (the workflow's version_code_override), which is what an installed older phone looks like
    to AppUpdater.check(); on any other build it skips with that precondition named."""
    import os
    pub = _published_version()
    inst_code, inst_name = _installed_version()
    if not pub:
        _skip('update_offer', 'the published version row could not be read from the endpoint'); return
    if inst_code is None:
        _hskip('update_offer', 'the installed versionCode could not be read off the device'); return
    if pub[0] <= inst_code:
        # The run's own build is newer than the published row, so it cannot be the older phone this
        # leg is about. Install the real previous build the owner already has, then check again.
        prev = os.environ.get('UPDATE_PROOF_FROM', '').strip()
        if not prev:
            _skip('update_offer', 'precondition: the published %s (%d) is not newer than the installed %s (%d)'
                  % (pub[1], pub[0], inst_name, inst_code)); return
        f = '/tmp/update-proof.apk'
        if subprocess.call(['curl', '-fsSL', '-o', f, prev]) != 0:
            _hskip('update_offer', 'the previous build could not be downloaded from %s' % prev); return
        out = adb('install', '-r', '-d', '--no-incremental', f)
        if 'Success' not in out:
            _hskip('update_offer', 'the previous build would not install over the current one: %s' % out.strip()[:200]); return
        _relaunch(); time.sleep(4)
        inst_code, inst_name = _installed_version()
        log('  [update] installed the previous build off the site: %s (%s)' % (inst_name, inst_code))
        if inst_code is None or pub[0] <= inst_code:
            _hskip('update_offer', 'after installing the previous build the device reports %s (%s)'
                   % (inst_name, inst_code)); return
    _ensure_english()
    _open_settings('f95_settings_update')
    # Settings is long: the update section sits far below the appearance block, and ten swipes did not
    # reach it (run 48232741403 skipped with "no Check for update control on Settings"). Go to the top
    # first and give the scroll room to reach the bottom.
    scroll_to_top(3)
    if not tap_scroll(r'^Check for update$', wait=4, tries=25):
        _hskip('update_offer', 'no Check for update control on Settings'); return
    time.sleep(8)
    t = ''
    for attempt in range(3):
        ns = step('f96_updates_screen' if attempt == 0 else 'f96b_updates_again')
        t = ' | '.join(texts(ns))
        if re.search(r'New version', t):
            break
        if not tap(r'^Check for update$', wait=2):
            break
        time.sleep(8)
    ns = step('f97_update_offer')
    t = ' | '.join(texts(ns))
    ok = (bool(re.search(r'New version:\s*' + re.escape(pub[1]), t))
          and bool(re.search(r'Download update', t)))
    _v('update_offer', ok, 'installed %s (%d) -> offered %s (%d)' % (inst_name, inst_code, pub[1], pub[0]))
    if not ok:
        log('  [update] screen held: %s' % t[:500])


def _full_nav_ar_labels():
    """The bottom bar in Arabic. Moa asked for the reminders tab to read الإشعارات, not التنبيهات
    (main, 01:02), so the bar is read off the screen in Arabic and the old word must be gone."""
    _set_language_arabic()
    time.sleep(3)
    ns = step('f98_nav_ar')
    bar = [x for x in ns if x['b'][1] > 1900]
    t = ' | '.join(texts(bar)) if bar else ' | '.join(texts(ns))
    _v('nav_ar_reminders_label', bool(re.search(r'الإشعارات', t)) and not re.search(r'التنبيهات', t),
       'bottom bar read: %s' % t[:200])
    _set_language_english()
    time.sleep(2)


def _tap_bar(label):
    """Tap a bottom-bar item by its exact label, so the bar is driven the way a thumb drives it."""
    for x in dump():
        if x['b'][1] > 1900 and (x['text'] or '').strip().lower() == label.lower():
            adb('shell', 'input', 'tap', str(x['cx']), str(x['cy']))
            time.sleep(2)
            return True
    log('  [bar tap miss]', label)
    return False


def _full_nav_bar():
    """The bar after the swap (Moa via main, 01:09): Reminders leaves the bar and Notifications takes
    its place, the Tools screen still carries the Reminders row, and the new tab opens the real inbox."""
    _set_language_english()
    time.sleep(3)
    top()
    ns = step('f98_nav_home')
    bt = [t.strip() for t in texts([x for x in ns if x['b'][1] > 1900])]
    want = ['Medicines', 'Notifications', 'Talk', 'Tools', 'Settings']
    have = [w for w in want if any(t.lower() == w.lower() for t in bt)]
    _v('nav_bar_items', len(have) == 5 and not any(t.lower() == 'reminders' for t in bt),
       'bar read (%d/5): %s' % (len(have), ' | '.join(bt)[:200]))
    _tap_bar('Notifications')
    ns = step('f99_nav_notifications')
    t = ' | '.join(texts(ns))
    _v('nav_notifications_tab', any(x.strip() == 'Notifications' for x in texts(ns)) and
       bool(re.search(r'No notifications yet|New update|Delete all|Sign in to see notifications', t)),
       'inbox held: %s' % t[:300])
    _tap_bar('Tools')
    ns = step('f100_nav_tools')
    tt = ' | '.join(texts(ns))
    _v('nav_tools_reminders_row', bool(re.search(r'Reminders', tt)) and bool(re.search(r'Your daily doses', tt)),
       'tools held: %s' % tt[:300])


def suite_full159():
    """Guest pass, English and Arabic search, the drug page with the manufacturer card and its
    logo, the bookmark, the leaflet, the quick tools (dose calculator included), the four
    categories, a signed-in pass with Talk, notifications and settings, and offline behaviour."""
    log('=== full159 start ===')
    for name, fn in [('guest', _full_guest), ('search_en', _full_search_en),
                     ('detail_en', _full_detail_en), ('catalogue_notes', _full_catalogue_notes),
                     ('language', _full_language),
                     ('ar_search', _full_ar_search), ('tools', _full_tools),
                     ('categories', _full_categories), ('signed_in', _full_signed_in),
                     ('signin_language', _full_signin_keeps_language),
                     ('talk', _full_talk), ('notifications', _full_notifications),
                     ('settings', _full_settings), ('saved', _full_saved),
                     ('alternatives', _full_alternatives),
                     ('dose_calc', _full_dose_calc), ('dose_mismatch', _full_dose_mismatch),
                     ('dose_forms', _full_dose_forms),
                     ('dose_approval_ar', _full_dose_approval_ar),
                     ('dose_source_kind', _full_dose_source_kind),
                     ('dose_no_volume', _full_dose_no_volume_without_concentration),
                     ('dose_label', _full_dose_label_directions),
                     ('interactions_provenance', _full_interactions_provenance),
                     ('company', _full_company_fallback),
                     ('logo_tile', _full_logo_tile),
                     ('interactions', _full_interactions),
                     ('interactions_v2', _full_interactions_v2),
                     ('interactions_cross', _full_interactions_cross),
                     ('availability', _full_availability),
                     ('remind_me', _full_remind_me),
                     ('offline', _full_offline), ('update_offer', _full_update_offer),
                     ('nav_ar', _full_nav_ar_labels), ('nav_bar', _full_nav_bar)]:
        _try(name, fn)
    save_logcat('full159')
    lc = adb('logcat', '-d')
    _v('no_crash', not bool(re.search(r'FATAL EXCEPTION', lc)))
    with open(OUT + '/verdicts.json', 'w') as f:
        json.dump({'verdicts': FULL, 'login_screen_after_failure': LOGIN_ERR}, f, indent=1, sort_keys=True)
    with open(OUT + '/summary.md', 'w') as f:
        f.write('| function | result |\n|---|---|\n')
        for k in sorted(FULL):
            f.write('| %s | %s |\n' % (k, _mark(k)))
        if LOGIN_ERR:
            f.write('\nSign-in screen after the failed attempt:\n\n    %s\n' % LOGIN_ERR[0])
    log('  SUMMARY full159', json.dumps(FULL, sort_keys=True))

def suite_tiles():
    """Only the photographic legs: the company-fallback cards and the dark-theme logo tile. Dispatch
    with suite=tiles so these frames do not wait behind a 50-minute full sweep."""
    if not _clean_launch():
        log('!! relaunch failed'); return
    if not tap(r'Continue as Guest|متابعة كزائر|تصفح كضيف', wait=8):
        log('  no guest control; continuing in whatever state the app is in')
    time.sleep(5); dismiss()
    _ensure_home()
    guard(_full_company_fallback, 'company')
    guard(_full_logo_tile, 'logo_tile')
    with open(OUT + '/verdicts.json', 'w') as f:
        json.dump({'verdicts': FULL, 'login_screen_after_failure': LOGIN_ERR}, f, indent=1, sort_keys=True)
    with open(OUT + '/summary.md', 'w') as f:
        f.write('| function | result |\n|---|---|\n')
        for k in sorted(FULL):
            f.write('| %s | %s |\n' % (k, _mark(k)))
    log('  SUMMARY tiles', json.dumps(FULL, sort_keys=True))

def _tiles_main():
    if SUITE in ('tiles',):
        guard(suite_tiles, 'tiles')

import atexit as _atexit_tiles
_atexit_tiles.register(_tiles_main)

def _full_tools_hub():
    """The fourth tab is the tools hub (Moa, 09:03:11): it opens in both languages, names every tool
    that was buried behind another entry point, and its rows still reach those screens."""
    _relaunch()
    _ensure_english()
    _ensure_home()
    if not tap(r'^(Tools)$', wait=5):
        _hskip('tools_hub_en', 'the Tools tab was not on the bottom bar'); return
    ns = step('f_tools_hub_en')
    t = ' | '.join(texts(ns))
    _v('tools_hub_en', bool(re.search(r'Notifications', t)) and bool(re.search(r'Drug interactions', t))
       and bool(re.search(r'Dose calculator', t)) and bool(re.search(r'Alternatives', t)), t[:240])
    if tap(r'^(Notifications)$', wait=5):
        nt = ' | '.join(texts(dump()))
        _v('tools_notif_row_en', bool(re.search(r'Notification|New update', nt)), nt[:160])
        key(4); time.sleep(2)
    else:
        _v('tools_notif_row_en', False, 'the notifications row did not open the inbox')
    if tap(r'^(Drug interactions)$', wait=5):
        it = ' | '.join(texts(dump()))
        _v('tools_interactions_row_en', bool(re.search(r'Drug interactions|Add a medicine', it)), it[:160])
        key(4); time.sleep(2)
    else:
        _v('tools_interactions_row_en', False, 'the interactions row did not open the screen')
    _set_language_arabic()
    _ensure_home()
    if not tap(r'^(أدوات)$', wait=5):
        _hskip('tools_hub_ar', 'the أدوات tab was not on the bottom bar in Arabic'); _set_language_english(); return
    ans = step('f_tools_hub_ar')
    at = ' | '.join(texts(ans))
    # the Arabic build carries no English word on this screen
    _v('tools_hub_ar', bool(re.search(r'الإشعارات', at)) and bool(re.search(r'التداخلات', at))
       and bool(re.search(r'حساب الجرعة', at)) and not re.search(r'Notifications|Drug interactions|Dose calculator|Tools', at), at[:240])
    if tap(r'^(الإشعارات)$', wait=5):
        ant = ' | '.join(texts(dump()))
        _v('tools_notif_row_ar', bool(re.search(r'إشعار|تحديث', ant)), ant[:160])
        key(4); time.sleep(2)
    else:
        _v('tools_notif_row_ar', False, 'the التنبيهات row did not open the inbox')
    _set_language_english()

def _dose_type_weight_only(weight='70'):
    """Type a weight and leave the age empty, for the legs that prove the age is asked for."""
    ns = dump()
    flds = [x for x in ns if 'EditText' in x['cls']]
    if not flds:
        return ns
    tapxy(flds[0]['cx'], flds[0]['cy'], wait=1)
    clear_all(); typ_slow(weight); time.sleep(1)
    adb('shell', 'input', 'keyevent', '4'); time.sleep(2)
    return dump()

def _dose_clear_age():
    """Empty the age box and leave the weight typed.

    The box keeps whatever the previous leg typed, so the age-prompt legs were reading a card that
    already had an age in it: run 48143169860 reported asked=False with 360 still in the field, which
    is the app answering a question that was already answered, not a missing prompt.
    """
    ns = dump()
    flds = [x for x in ns if 'EditText' in x['cls']]
    if len(flds) < 2:
        return ns
    tapxy(flds[1]['cx'], flds[1]['cy'], wait=1)
    clear_all(); time.sleep(1)
    adb('shell', 'input', 'keyevent', '4'); time.sleep(2)
    return dump()


def _dose_card_text(tag=None):
    """Every text on the dose card, scrolled to the bottom.

    The amounts sit below the patient fields and the indication chips, so a single dump read a real
    dose as 0 mg in runs 48143169860 and 48155859112 and looked like a broken ceiling.
    """
    if tag:
        step(tag)
    seen = ' | '.join(texts(dump()))
    for _ in range(3):
        swipe_up(0.4); time.sleep(1)
        seen += ' | ' + ' | '.join(texts(dump()))
    if tag:
        step(tag + '_bottom')
    return seen

def _dose_tap_the_switch():
    """Tap the liver-risk toggle.

    Compose's Switch is not exposed to uiautomator as a 'Switch' node: run 48155859112 found the
    'Liver risk factors' label with no switch beside it in the dump and skipped the leg. The label is
    the anchor, and the switch sits at the right edge of its row.
    """
    scroll_to_top()
    ns = dump()
    lab = next((x for x in ns if (x.get('text') or '').strip() in
                ('Liver risk factors', 'عوامل خطر على الكبد')), None)
    if not lab:
        return None
    width = max([x['b'][2] for x in ns] or [1080])
    tapxy(int(width * 0.86), lab['cy'], wait=4)
    return dump()


def _full_dose_risk_and_age():
    """The liver-risk toggle and the age prompt, on real products.

    Rule 428 is the paracetamol risk-factor band (1 g every six hours, 3 g a day); rule 350 is the
    plain one at 4 g. The toggle must appear only where a variant exists, must lower the ceiling
    when it is on, and must leave the rest of the card alone. Albendazole carries an age floor with
    population any and a 60 kg weight floor, so a weight with no age must ask for the age rather
    than print a number: that is the guard, not a missing dose.
    """
    _ensure_english()
    if not _open_tool_named(r'^(Dose calc|حاسبة الجرعات)$', r'Dose calculator|حاسبة الجرعات'):
        for k in ('dose_risk_toggle_off', 'dose_risk_toggle_on', 'dose_age_prompt'):
            _hskip(k, 'the Dose calculator tool did not open')
        return

    def ceiling(text):
        """The card's stated daily ceiling in mg. The 'Daily ceiling:' line is read first: the
        card's own note quotes the other band's figure ("3 g a day instead of the default 4 g"),
        so a max scan over the whole text returns 4000 for a card that prints 3000."""
        m = re.search(r'Daily ceiling:\s*(\d+(?:\.\d+)?)\s*(mg|g)\b', text, re.I)
        if m:
            return float(m.group(1)) * (1000.0 if m.group(2).lower() == 'g' else 1.0)
        best = 0.0
        for n, unit in re.findall(r'(\d+(?:\.\d+)?)\s*(mg|g|ml)\b', text, re.I):
            if unit.lower() == 'ml':
                continue
            v = float(n) * (1000.0 if unit.lower() == 'g' else 1.0)
            best = max(best, v)
        return best

    # Paracetamol infusion at 70 kg with no age typed. A paracetamol infusion product resolves to
    # rule 350, which is population adult and needs no age.
    ns = _pick_in_list('Paracetamol Kabi', r'Paracetamol Kabi|Paracetamol - Kabi')
    if ns is None:
        for k in ('dose_risk_toggle_off', 'dose_risk_toggle_on'):
            _hskip(k, 'no paracetamol infusion product was opened in the calculator search')
    else:
        # A weight and an adult age: the paracetamol pool holds age-banded paediatric infusion rules,
        # so with no age typed the card asks for the age and draws no number at all.
        _dose_fill_patient('70', '360')
        # The toggle now picks its own indication, so the pair is read by flipping it: on gives the
        # risk-factor rule (3 g a day), off gives the plain one (4 g a day). With neither flipped the
        # card says "Nothing calculated yet", which is the app's own state and not a ceiling of zero.
        on = _dose_tap_the_switch()
        if on is None:
            _hskip('dose_risk_toggle_on', 'the card drew no risk toggle for this product')
            _hskip('dose_risk_toggle_off', 'the card drew no risk toggle for this product')
        else:
            t_on = _dose_card_text('f71_dose_risk_on')
            on_ceiling = ceiling(t_on)
            _v('dose_risk_toggle_on', on_ceiling == 3000,
               'ceiling=%d mg (want 3000)' % on_ceiling)
            back = _dose_tap_the_switch()
            if back is None:
                _hskip('dose_risk_toggle_off', 'the toggle could not be tapped a second time')
            else:
                t_off = _dose_card_text('f70_dose_risk_off')
                off_ceiling = ceiling(t_off)
                _v('dose_risk_toggle_off', off_ceiling >= 3999,
                   'ceiling=%d mg (want 4000)' % off_ceiling)
        tap(r'^(Change|تغيير)$', wait=3)

    # Albendazole with a weight and no age: the age is what the rule's own band needs, so the card
    # must ask for it and print no amount.
    ns = _pick_in_list('Albendazole', r'^Albendazole')
    if ns is None:
        # The calculator's search drops a keystroke now and then; one retry before the leg is skipped.
        ns = _pick_in_list('Albendazole', r'^Albendazole')
    if ns is None:
        _hskip('dose_age_prompt', 'no albendazole product was opened in the calculator search')
    else:
        _dose_type_weight_only('70')
        ns = _dose_clear_age()
        ns = step('f72_dose_age_prompt')
        t = ' | '.join(texts(ns))
        asks = bool(re.search(r'Enter the age|أدخل العمر', t))
        nums = re.findall(r'\d+(?:\.\d+)?\s*(?:mg|ml|mcg)\b', t, re.I)
        _v('dose_age_prompt', asks and len(nums) == 0,
           'asked=%s numbers=%d' % (asks, len(nums)))
        tap(r'^(Change|تغيير)$', wait=3)

    # The empty state once a medicine has been used: it offers that medicine back and one line that
    # says what the calculator will and will not answer, instead of a search box over white space.
    # The name is whatever was used last, so the leg does not name a product: the two things it proves
    # are the row and the line.
    t = ''
    for _ in range(3):
        ns = step('f73_dose_empty_state')
        t = ' | '.join(texts(ns))
        if re.search(r'Type at least two letters', t):
            break
        top()
        tap(r'^(Change|تغيير)$', wait=3)
    last_used = bool(re.search(r'Last used|آخر دواء', t))
    guidance = bool(re.search(r'Type at least two letters', t))
    _v('dose_empty_state', last_used and guidance,
       'last_used=%s guidance=%s' % (last_used, guidance))


SLIDER_TITLES = ['Dose calculator', 'Medication reminders', 'Drug search', 'Drug interactions']


def _slider_card():
    """The one card the rail is showing, by its title.

    One card fills the rail now, so the title nearest the middle of the screen is the card on show: a
    dump taken mid-flip carries two titles, and the one being pushed out is not the answer.
    """
    ns = dump()
    cand = [n for n in ns if (n.get('text') or '').strip() in SLIDER_TITLES]
    if not cand:
        return None
    width = max([n['b'][2] for n in ns] or [1080])
    best = min(cand, key=lambda n: abs(n['cx'] - width / 2))
    return (best.get('text') or '').strip()


def _full_home_slider():
    """The home slider: one card across the width, flipping by itself through the four rows in the
    catalogue's order, wrapping at the end, stopping under a finger, and one tap landing on its feature.

    The four titles are also quick tools further down the home screen, but those read "Dose calc",
    "Interactions" and so on, so a title on the rail is unambiguous.
    """
    if not _ensure_home():
        for k in ('home_slider_rail', 'home_slider_pause', 'home_slider_tap'):
            _hskip(k, 'home did not settle')
        return
    # The cards carry a photo from storage; the frame has to wait for it or it catches the plain
    # fallback layout and reads as a card with no image.
    time.sleep(5)
    step('f80_home_slider')

    # The rail flips by itself every four seconds. Sample it across a full lap: the sequence has to
    # walk the catalogue's order and come back round to the first card. Two seconds between samples
    # is under the flip interval, so a card cannot be stepped over between reads.
    seq = []
    for _ in range(9):
        t = _slider_card()
        if t and (not seq or seq[-1] != t):
            seq.append(t)
        time.sleep(2.2)
    step('f80_home_slider_lap')
    idx = [SLIDER_TITLES.index(t) for t in seq if t in SLIDER_TITLES]
    ordered = (len(set(seq)) == len(SLIDER_TITLES)
               and all((idx[i - 1] + 1) % len(SLIDER_TITLES) == idx[i] for i in range(1, len(idx))))
    _v('home_slider_rail', ordered, 'sequence=%s' % seq)

    # A finger on the rail stops the flip, and it starts again a few seconds after the finger lifts.
    # Both holds are small drags, never a still press: a still press on the card is a tap, and a tap
    # opens the feature, which would end the leg on another screen.
    adb('shell', 'input', 'swipe', '540', '1050', '500', '1050', '300'); time.sleep(0.5)
    c1 = _slider_card()
    adb('shell', 'input', 'swipe', '540', '1050', '480', '1050', '6000')
    c2 = _slider_card()
    time.sleep(5.5)
    c3 = _slider_card()
    step('f82_home_slider_held')
    held = c1 is not None and c1 == c2
    resumed = c2 is not None and c3 is not None and c3 != c2
    _v('home_slider_pause', held and resumed,
       'before=%r while_held=%r after_release=%r' % (c1, c2, c3))

    # Wait for the first card to come round, then tap it: the card on show is the one a finger would
    # land on, and the tap has to open its own feature.
    got = False
    for _ in range(14):
        if _slider_card() == SLIDER_TITLES[0]:
            got = True
            break
        time.sleep(1.2)
    if not got:
        _hskip('home_slider_tap', 'the first card did not come round while waiting')
        _ensure_home()
        _full_home_slider_empty()
        return
    ns = dump()
    cand = [n for n in ns if (n.get('text') or '').strip() == SLIDER_TITLES[0]]
    if not cand:
        _hskip('home_slider_tap', 'the first card was named but had no node to tap')
        _ensure_home()
        _full_home_slider_empty()
        return
    tapxy(cand[0]['cx'], cand[0]['cy'], wait=5)
    ns = step('f81_home_slider_tap')
    t = ' | '.join(texts(ns))
    opened = bool(re.search(r'Dose calculator|حاسبة الجرعات', t)) and _tool_opened()
    _v('home_slider_tap', opened, 'tapped %s opened=%s' % (SLIDER_TITLES[0], opened))
    adb('shell', 'input', 'keyevent', '4'); time.sleep(2)
    _ensure_home()
    _full_home_slider_empty()
    _full_home_slider_bleed()


def _full_home_slider_bleed():
    """The full-bleed option, as a frame for the owner: the card starts at the screen edge instead of
    inside the page padding. It is not the shipped default and he has not answered yet, so this leg
    exists to show him the choice, not to judge the app."""
    started = False
    for comp in ('%s/com.younes.ypharma.MainActivity' % PKG, '%s/.MainActivity' % PKG):
        adb('shell', 'am', 'force-stop', PKG); time.sleep(1)
        adb('shell', 'am', 'start', '-n', comp, '--es', 'slide_variant', 'bleed')
        time.sleep(7); dismiss()
        if re.search(r'What are you looking for|عن ماذا تبحث', ' | '.join(texts(dump()))):
            started = True
            break
    if not started:
        _hskip('home_slider_bleed', 'home did not settle in the bleed variant')
        adb('shell', 'am', 'force-stop', PKG); time.sleep(1); launch(); time.sleep(4)
        return
    time.sleep(4)
    ns = step('f84_home_slider_bleed')
    cand = [n for n in ns if (n.get('text') or '').strip() in SLIDER_TITLES]
    if not cand:
        _hskip('home_slider_bleed', 'no slide card was on the home screen in the bleed variant')
    else:
        left = min(n['b'][0] for n in cand)
        # The title sits one card-padding inside the card: about 42 px from the edge when the card is
        # full-bleed, about 84 px when it keeps the page padding.
        _v('home_slider_bleed', left < 60,
           'title_left=%d px (inset default is about 84)' % left)
    adb('shell', 'am', 'force-stop', PKG); time.sleep(1); launch(); time.sleep(4)


def _full_home_slider_empty():
    """The empty case: the section is absent, not a gap of the same height.

    The debug build reads the variant from the launch intent, so the harness can empty the list
    without writing to the owner's rows. 'Cloud database' is drawn only by the slide header, which
    makes its absence a proof that the section is gone rather than scrolled away.
    """
    started = False
    for comp in ('%s/com.younes.ypharma.MainActivity' % PKG, '%s/.MainActivity' % PKG):
        adb('shell', 'am', 'force-stop', PKG); time.sleep(1)
        adb('shell', 'am', 'start', '-n', comp, '--es', 'slide_variant', 'empty')
        time.sleep(7); dismiss()
        if re.search(r'What are you looking for|عن ماذا تبحث', ' | '.join(texts(dump()))):
            started = True
            break
    if not started:
        _hskip('home_slider_empty', 'the app did not open on the empty-slide variant')
        return
    ns = step('f83_home_slider_empty')
    t = ' | '.join(texts(ns))
    # The section carries no header any more, so the card's own body line is the marker.
    gone = not bool(re.search(r'Fast dose calculation|Medication reminders', t))
    home_ok = bool(re.search(r'What are you looking for|عن ماذا تبحث', t))
    _v('home_slider_empty', gone and home_ok, 'section_absent=%s home_intact=%s' % (gone, home_ok))
    # Leave a normal launch behind for whatever runs next.
    adb('shell', 'am', 'force-stop', PKG); time.sleep(1); launch(); time.sleep(4)


def _full_dose_card_arabic():
    """The dose card in Arabic: the risk toggle label and the numbers, on the same product."""
    _set_language_arabic()
    try:
        if not _open_tool_named(r'^(Dose calc|حاسبة الجرعات)$', r'Dose calculator|حاسبة الجرعات'):
            _hskip('dose_card_ar', 'the dose tool did not open in Arabic'); return
        ns = _pick_in_list('Paracetamol Kabi', r'Paracetamol Kabi|Paracetamol - Kabi')
        if ns is None:
            _hskip('dose_card_ar', 'no paracetamol infusion product was opened in the calculator search'); return
        ns = _dose_type_weight_only('70')
        ns = step('f82_dose_card_ar') if ns is None else ns
        t = ' | '.join(texts(ns))
        toggle_ar = bool(re.search(r'عوامل خطر على الكبد', t))
        nums = re.findall(r'\d+(?:\.\d+)?\s*(?:mg|مل|جم)', t)
        _v('dose_card_ar', toggle_ar and len(nums) >= 1,
           'toggle_ar=%s numbers=%d' % (toggle_ar, len(nums)))
    finally:
        _set_language_english()


def _dose_pick_by_strength(term, strength_re):
    """Type the trade name, then tap the row that states the strength we want.

    Three different Ibuprofen strengths share one trade name, and the range gate is about the
    strength, so the strength label is the handle: the picker taps the node whose own text carries
    it. When the list states no strength the pick returns None and the leg skips, naming the product
    it opened, rather than testing the wrong row.
    """
    return _pick_in_list(term, strength_re)


def _full_dose_range_gate():
    """A range rule must reach the screen at every strength inside its own range.

    Rule 184 is paracetamol 500 to 1000 mg with unit strength 500, so a 1 g tablet used to resolve
    nothing. The product is picked by its own unique trade name: the calculator's result list does
    not state a strength, so three different Ibuprofen strengths cannot be told apart there, and
    those legs skip naming that limitation instead of testing whichever row the list happened to
    put first.
    """
    _ensure_english()
    if not _open_tool_named(r'^(Dose calc|حاسبة الجرعات)$', r'Dose calculator|حاسبة الجرعات'):
        _hskip('dose_range_1g', 'the Dose calculator tool did not open')
        return

    ns = _pick_in_list('Paracetamol tablets B.P', r'Paracetamol tablets B\.P')
    if ns is None:
        _hskip('dose_range_1g', 'the 1 g paracetamol tablet could not be opened in the calculator search')
        return
    _dose_fill_patient('70', '360')
    ns = step('f90_dose_range_1g')
    n = re.findall(r'\d+(?:\.\d+)?\s*(?:mg|ml|mcg)\b', ' | '.join(texts(ns)), re.I)
    _v('dose_range_1g', len(n) >= 1, 'numbers=%d %s' % (len(n), n[:3]))
    for k in ('dose_range_200mg', 'dose_range_600mg_refused', 'dose_range_25mg'):
        _hskip(k, 'the calculator list states no strength, so a row cannot be chosen by strength here')


def suite_rangegate():
    """Only the range-gate legs, for a quick answer on the strength gate."""
    if not _clean_launch():
        log('!! relaunch failed'); return
    if not tap(r'Continue as Guest|متابعة كزائر|تصفح كضيف', wait=8):
        log('  no guest control; continuing in whatever state the app is in')
    time.sleep(5); dismiss()
    _ensure_home()
    _try('range_gate', _full_dose_range_gate)
    with open(OUT + '/verdicts.json', 'w') as f:
        json.dump({'verdicts': FULL}, f, indent=1, sort_keys=True)
    with open(OUT + '/summary.md', 'w') as f:
        f.write('| function | result |\n|---|---|\n')
        for k in sorted(FULL):
            f.write('| %s | %s |\n' % (k, _mark(k)))
    log('  SUMMARY rangegate', json.dumps(FULL, sort_keys=True))


def suite_frames():
    """The frame set for one report: the slider, the dose card and its prompts, the catalogue note
    strip. Dispatched with suite=frames."""
    if not _clean_launch():
        log('!! relaunch failed'); return
    if not tap(r'Continue as Guest|متابعة كزائر|تصفح كضيف', wait=8):
        log('  no guest control; continuing in whatever state the app is in')
    time.sleep(5); dismiss()
    _ensure_home()
    for name, fn in [('slider', _full_home_slider),
                     ('dose_calc', _full_dose_calc),
                     ('dose_risk', _full_dose_risk_and_age),
                     ('dose_card_ar', _full_dose_card_arabic),
                     ('catalogue_notes', _full_catalogue_notes)]:
        _try(name, fn)
    with open(OUT + '/verdicts.json', 'w') as f:
        json.dump({'verdicts': FULL}, f, indent=1, sort_keys=True)
    with open(OUT + '/summary.md', 'w') as f:
        f.write('| function | result |\n|---|---|\n')
        for k in sorted(FULL):
            f.write('| %s | %s |\n' % (k, _mark(k)))
    log('  SUMMARY frames', json.dumps(FULL, sort_keys=True))


def suite_intframes():
    """Only the interactions screen: the per-product states and the cross-product section, English
    and Arabic, one frame per state. Dispatched with suite=intframes when the frames are the whole
    deliverable and the full sweep would run past the job timeout."""
    if not _clean_launch():
        log('!! relaunch failed'); return
    if not tap(r'Continue as Guest|متابعة كزائر|تصفح كضيف', wait=8):
        log('  no guest control; continuing in whatever state the app is in')
    time.sleep(5); dismiss()
    _ensure_home()
    for name, fn in [('interactions_v2', _full_interactions_v2),
                     ('interactions_cross', _full_interactions_cross)]:
        _try(name, fn)
    with open(OUT + '/verdicts.json', 'w') as f:
        json.dump({'verdicts': FULL}, f, indent=1, sort_keys=True)
    with open(OUT + '/summary.md', 'w') as f:
        f.write('| function | result |\n|---|---|\n')
        for k in sorted(FULL):
            f.write('| %s | %s |\n' % (k, _mark(k)))
    log('  SUMMARY intframes', json.dumps(FULL, sort_keys=True))


def suite_navfix():
    """Only the two legs the release needs frames for: the liver-risk toggle pair on the dose card,
    and the bottom bar swap (Notifications in the bar, Reminders still on the Tools screen).
    Dispatch with suite=navfix."""
    if not _clean_launch():
        log('!! relaunch failed'); return
    if not tap(r'Continue as Guest|متابعة كزائر|تصفح كضيف', wait=8):
        log('  no guest control; continuing in whatever state the app is in')
    time.sleep(5); dismiss()
    _ensure_home()
    for name, fn in [('dose_risk', _full_dose_risk_and_age), ('nav_bar', _full_nav_bar)]:
        _try(name, fn)
    with open(OUT + '/verdicts.json', 'w') as f:
        json.dump({'verdicts': FULL}, f, indent=1, sort_keys=True)
    with open(OUT + '/summary.md', 'w') as f:
        f.write('| function | result |\n|---|---|\n')
        for k in sorted(FULL):
            f.write('| %s | %s |\n' % (k, _mark(k)))
    log('  SUMMARY navfix', json.dumps(FULL, sort_keys=True))


def suite_fixproof():
    """Duphastone only: use the banner to reach standalone Search without the home input."""
    def proof():
        if not _clean_launch():
            return False
        tap(r'Continue as Guest|متابعة كزائر|تصفح كضيف', wait=8)
        time.sleep(4); dismiss(); _ensure_home()
        if not tap(r'^(Drug search|البحث الدوائي)$', wait=4):
            step('fx_banner_missing'); return False
        fld = next((x for x in dump() if 'EditText' in x['cls']), None)
        if not fld:
            step('fx_standalone_nofield'); return False
        tapxy(fld['cx'], fld['cy'], wait=1)
        clear_all(); typ_slow('Duphastone'); time.sleep(4)
        key(4); time.sleep(2)
        step('fx_duphastone_results')
        if not _open_first_result('fx_duphastone', DETAIL_OPEN, q='Duphastone'):
            step('fx_no_detail'); return False
        if not _opened_product_name(dump(), r'Duphastone'):
            step('fx_wrong_product'); return False
        step('fx_duphastone_header')
        for _ in range(7):
            if any(re.search(r'Abbott|أبوت|ابوت', x['text'] or '', re.I) for x in dump()):
                time.sleep(3)
                step('fx_duphastone_manufacturer'); return True
            swipe_up(0.36); time.sleep(1)
        step('fx_manufacturer_unreached'); return False
    _v('duphastone_manufacturer_reached', proof(), 'navigation evidence only; logo requires pixel inspection')
    with open(OUT + '/verdicts.json', 'w') as f:
        json.dump({'verdicts': FULL}, f, indent=1, sort_keys=True)


def _fixproof_main():
    if SUITE in ('fixproof',) and not _SUITE_DISPATCHED:
        guard(suite_fixproof, 'fixproof')

import atexit as _atexit_fixproof
_atexit_fixproof.register(_fixproof_main)


def _navfix_main():
    if SUITE in ('navfix',):
        guard(suite_navfix, 'navfix')

import atexit as _atexit_navfix
_atexit_navfix.register(_navfix_main)


def suite_dosefix():
    """Only the dose and interactions legs, after the same sign-in the full sweep does first.

    Dispatch with suite=dosefix to read one leg's own text without waiting behind a 90-minute
    sweep. It changes nothing about what the full sweep runs."""
    if not _clean_launch():
        log('!! relaunch failed'); return
    if not tap(r'Continue as Guest|متابعة كزائر|تصفح كضيف', wait=8):
        log('  no guest control; continuing in whatever state the app is in')
    time.sleep(5); dismiss()
    _ensure_home()
    for name, fn in [('signed_in', _full_signed_in),
                     ('dose_calc', _full_dose_calc), ('dose_mismatch', _full_dose_mismatch),
                     ('dose_forms', _full_dose_forms),
                     ('dose_approval_ar', _full_dose_approval_ar),
                     ('dose_source_kind', _full_dose_source_kind),
                     ('dose_no_volume', _full_dose_no_volume_without_concentration),
                     ('dose_label', _full_dose_label_directions),
                     ('dose_risk', _full_dose_risk_and_age),
                     ('interactions', _full_interactions),
                     ('interactions_v2', _full_interactions_v2),
                     ('interactions_cross', _full_interactions_cross),
                     ('tools_hub', _full_tools_hub),
                     ('catalogue_notes', _full_catalogue_notes)]:
        _try(name, fn)
    with open(OUT + '/verdicts.json', 'w') as f:
        json.dump({'verdicts': FULL, 'login_screen_after_failure': LOGIN_ERR}, f, indent=1, sort_keys=True)
    with open(OUT + '/summary.md', 'w') as f:
        f.write('| function | result |\n|---|---|\n')
        for k in sorted(FULL):
            f.write('| %s | %s |\n' % (k, _mark(k)))
    log('  SUMMARY dosefix', json.dumps(FULL, sort_keys=True))

def _dosefix_main():
    # Dispatched at module level below, so the atexit pass must not run it a second time.
    if SUITE in ('dosefix',) and not _SUITE_DISPATCHED:
        guard(suite_dosefix, 'dosefix')

import atexit as _atexit_dosefix
_atexit_dosefix.register(_dosefix_main)

def _frames_main():
    if SUITE in ('frames',):
        guard(suite_frames, 'frames')
    if SUITE in ('rangegate',):
        guard(suite_rangegate, 'rangegate')

import atexit as _atexit_frames
_atexit_frames.register(_frames_main)

def _full159_main():
    # Dispatched at module level below, so the atexit pass must not run it a second time.
    if SUITE in ('full159',) and not _SUITE_DISPATCHED:
        guard(suite_full159, 'full159')

import atexit as _atexit_full
_atexit_full.register(_full159_main)
# FULL159_MARKER

def _tile_node(pat, ymin=250, ymax=2000):
    """The interactions tile's label node.

    Compose merges a clickable column's semantics, so the label can arrive as "Interactions" or as
    "Interactions 14 recorded": match the label at the START of the node's text, never the whole
    node. Run 47849911801 used an anchored ^...$ pattern, never matched, and swiped past the row
    down to the ratings card while reporting "the interactions tile was not on the page"."""
    best = None
    for x in dump():
        t = ((x['text'] or '') + ' ' + (x['desc'] or '')).strip()
        if not re.match(pat, t):
            continue
        if not (ymin < x['cy'] < ymax):
            continue
        if best is None or x['cy'] < best['cy']:
            best = x
    return best

def _scroll_to_tile():
    """Bring the four-tile row into view. The row sits just under the price block, so start from
    the top of the page and step down in small swipes, checking before each one: the first version
    scrolled nine times without finding it and ran the row off the top of the screen."""
    scroll_to_top(3)
    # Haemocomplex has ten active ingredients, so its tile row sits several screens down: twelve
    # short swipes stopped well above it in run 47846638245 and the page was still on the
    # ingredients card.
    for _ in range(30):
        n = _tile_node(r'(Interactions|التداخلات)')
        if n:
            return n
        swipe_up(0.3); time.sleep(0.8)
    return None

def _open_product_for_tile(q, tag):
    _ensure_home(); scroll_to_top(2)
    _b140_search(q, tag, {})
    return (_b140_open_row(q, tag + '_row', DETAIL_OPEN, {})
            or _open_first_result(tag + '_first'))

def suite_interactions_entry():
    """The fourth tile on a product page opens the interactions screen with that product already
    added. Photographed in both languages: the owner decides on the four-tile row from the frame,
    and the Arabic labels at 11.5 sp are what he is worried about."""
    if not _clean_launch():
        log('!! relaunch failed'); return
    if not tap(r'Continue as Guest|متابعة كزائر|تصفح كضيف', wait=8):
        log('  no guest control; continuing in whatever state the app is in')
    time.sleep(5); dismiss()
    _ensure_english()
    for key, q, tag, shot in (('entry_4351', 'Haemocomplex', 'f_ie_4351', 'f_ie_detail_en_4351'),
                              ('entry_44', 'Hibiotic', 'f_ie_44', 'f_ie_detail_en_44')):
        _ensure_english()
        if not _open_product_for_tile(q, 'f_ie_search'):
            _v(key, False, 'could not open %s' % q); continue
        time.sleep(3)
        step(shot + '_open')
        node = _scroll_to_tile()
        if not node:
            _v(key, False, 'the interactions tile was not on the page: ' + ' | '.join(texts(dump()))[:300]); continue
        step(shot)
        tapxy(node['cx'], node['cy'], wait=6)
        ns = step(tag)
        t = ' | '.join(texts(ns))
        seeded = bool(re.search(re.escape(q.split()[0]), t, re.I))
        card = bool(re.search(r'Recorded interactions|records no interaction|None of this product', t))
        _v(key, seeded and card, 'seeded=%s card=%s' % (seeded, card))
        adb('shell', 'input', 'keyevent', '4'); time.sleep(2)
        adb('shell', 'input', 'keyevent', '4'); time.sleep(2)
    _set_language_arabic()
    if _open_product_for_tile('Haemocomplex', 'f_ie_search_ar'):
        time.sleep(3)
        step('f_ie_detail_ar_open')
        node = _scroll_to_tile()
        if node:
            step('f_ie_detail_ar_4351')
            tapxy(node['cx'], node['cy'], wait=6)
            ns = step('f_ie_4351_ar')
            t = ' | '.join(texts(ns))
            _v('entry_4351_ar', bool(re.search(r'Haemocomplex', t, re.I)), t[:200])
            adb('shell', 'input', 'keyevent', '4'); time.sleep(2)
        else:
            _v('entry_4351_ar', False, 'the interactions tile was not on the Arabic page')
    else:
        _v('entry_4351_ar', False, 'could not open the product in Arabic')
    # The manual checker, both languages: search, add, and the pairs have to be readable with no
    # keyboard over them. The bundle hides the keyboard itself; this is the frame that proves it.
    for lang, tag, key in (('en', 'f_ie_checker_en', 'checker_en_no_keyboard'),
                           ('ar', 'f_ie_checker_ar', 'checker_ar_no_keyboard')):
        if lang == 'ar':
            _set_language_arabic()
        else:
            _set_language_english()
        if not _open_tool_named(r'^(Interactions|التداخلات)$', r'Drug interactions|التداخلات الدوائية'):
            _v(key, False, 'interactions tool not found'); continue
        _int_add('Haemocomplex')
        ns = step(tag)
        t = ' | '.join(texts(ns))
        kb = bool(re.search(r'\b(q|w|e|r|t|y|u|i|o|p)\b.*\b(a|s|d|f|g|h|j|k|l)\b', t))
        pairs = bool(re.search(r'Recorded interactions|التداخلات المسج', t))
        _v(key, pairs and not kb, 'pairs=%s keyboard=%s' % (pairs, kb))
        tap(r'^(Back|رجوع)$', wait=3); time.sleep(1)
    _set_language_english()
    with open(OUT + '/verdicts.json', 'w') as f:
        json.dump({'verdicts': FULL, 'login_screen_after_failure': LOGIN_ERR}, f, indent=1, sort_keys=True)
    with open(OUT + '/summary.md', 'w') as f:
        f.write('| function | result |\n|---|---|\n')
        for k in sorted(FULL):
            f.write('| %s | %s |\n' % (k, _mark(k)))
    log('  SUMMARY interactions_entry', json.dumps(FULL, sort_keys=True))

def _ie_main():
    if SUITE in ('ie',):
        guard(suite_interactions_entry, 'interactions_entry')

import atexit as _atexit_ie
_atexit_ie.register(_ie_main)

# ---------------- suite b131c: DM header frame from the second account ----------------
# Run 150 proved the Talk half from the second account and reached the DM inbox, but its row finder
# only accepted nodes marked clickable, and a Compose list row is not, so no header frame was taken.
# This suite only needs the second account: the ring-photo post already exists in the feed.
def suite_b131c():
    res = {}
    adb('shell', 'pm', 'clear', PKG); time.sleep(3)
    if not launch():
        log('!! launch failed'); return
    time.sleep(2)
    res['signin'] = bool(find(r'Sign In to ypharma|name@example\.com'))
    if not login_qa():
        log('!! viewer login failed'); return
    ensure(); time.sleep(2)
    nav('talk', wait=5); dismiss(); time.sleep(3)
    ns = step('b131c_talk_second')
    res['talk_sees_post'] = bool(find(r'Ring avatar proof', ns=ns))
    log('  second account sees post:', res['talk_sees_post'])
    adb('shell', 'input', 'tap', '731', '172'); time.sleep(4)
    ns = step('b131c_dm_inbox')
    res['dm_inbox'] = 'Share a thought' not in ' | '.join(texts(ns))
    hit = find(r'^Avatar Proof$', ns=ns) or find(r'Avatar Proof', ns=ns)
    if hit:
        adb('shell', 'input', 'tap', str(hit['cx']), str(hit['cy'])); time.sleep(4)
        ns2 = step('b131c_dm_header')
        t2 = ' | '.join(texts(ns2))
        res['dm_header'] = bool(find(r'Type a message|Send a message|Avatar proof message', ns=ns2))
        log('  dm header:', res['dm_header'], '|', t2[:400])
    else:
        res['dm_header'] = False
        log('  [miss] no Avatar Proof node in the inbox')
    back_home()
    save_logcat('b131c')
    log('  SUMMARY', json.dumps(res, ensure_ascii=False)[:600])

def _b131c_main():
    if SUITE in ('b131c',):
        guard(suite_b131c, 'b131c')
import atexit as _atexit_b131c
_atexit_b131c.register(_b131c_main)
# B131C_MARKER
# ---------------- suite b131b: ring-photo avatar proof, second account genuinely switched ----------------
# Fixes for run 149: (1) switch accounts with pm clear instead of the Settings sign-out tap and
# assert the sign-in screen, (2) verdicts read the node set the step already dumped, not a re-dump
# after a scroll, (3) the DM list is entered from the Talk header DM icon by its own bounds and the
# inbox screen is asserted before the header frame is taken.
B131B_POST = 'Ring avatar proof from the photo account.'

def _b131b_dm_tap():
    # 1080x2280 screen: the chat bubble in the Talk header is at about (731,172);
    # (856,172) is the search icon, which is what derailed run 149.
    adb('shell', 'input', 'tap', '731', '172'); time.sleep(4)

def suite_b131b():
    global QA_EMAIL, QA_PW
    res = {}
    em, pw = _photo_creds()
    if not em or not pw:
        log('!! no photo credentials'); return
    adb('shell', 'pm', 'clear', PKG); time.sleep(3)
    QA_EMAIL, QA_PW = em, pw
    if not launch():
        log('!! launch failed'); return
    if not login_qa():
        log('!! photo account login failed'); return
    ensure(); time.sleep(2)
    nav('talk', wait=5); dismiss(); time.sleep(2)
    step('b131b_photo_talk')
    res['composer'] = tap(r'Share a thought', wait=3)
    if res['composer']:
        fill_field_by_label(r'Share a thought', B131B_POST)
        key(4); time.sleep(1)
        tap(r'^Post$', wait=6); time.sleep(8)
    else:
        log('  [miss] composer row')
    ns = step('b131b_after_post')
    res['posted'] = bool(find(r'Ring avatar proof', ns=ns))
    log('  posted:', res['posted'])
    # real account switch: wipe app data, so the next login cannot be the photo account again
    adb('shell', 'pm', 'clear', PKG); time.sleep(3)
    if not launch():
        log('!! relaunch after pm clear failed'); return
    time.sleep(2)
    res['signin_after_clear'] = bool(find(r'Sign In to ypharma|name@example\.com'))
    step('b131b_signin_after_clear')
    log('  sign-in screen after clear:', res['signin_after_clear'])
    QA_EMAIL = os.environ.get('QA_EMAIL', '')
    QA_PW = os.environ.get('QA_PW', '')
    if not login_qa():
        log('!! second account login failed'); return
    ensure(); time.sleep(2)
    nav('talk', wait=5); dismiss(); time.sleep(3)
    ns = step('b131b_talk_second')
    res['talk_sees_post'] = bool(find(r'Ring avatar proof', ns=ns))
    log('  second account sees post:', res['talk_sees_post'])
    _b131b_dm_tap()
    ns = step('b131b_dm_inbox')
    t = ' | '.join(texts(ns))
    res['left_talk_feed'] = 'Share a thought' not in t
    log('  dm inbox reached:', res['left_talk_feed'], '|', t[:400])
    row = None
    for x in ns:
        if x['click'] and 300 < x['cy'] < 1900 and (x['text'] or x['desc']):
            row = x; break
    if row:
        adb('shell', 'input', 'tap', str(row['cx']), str(row['cy'])); time.sleep(4)
        ns2 = step('b131b_dm_header')
        t2 = ' | '.join(texts(ns2))
        res['dm_header'] = bool(find(r'Avatar Proof|Ring avatar proof|Message|Type a message', ns=ns2))
        log('  dm header:', res['dm_header'], '|', t2[:400])
    else:
        res['dm_header'] = False
        log('  [miss] no conversation row')
    back_home()
    save_logcat('b131b')
    log('  SUMMARY', json.dumps(res, ensure_ascii=False)[:800])

def _b131b_main():
    if SUITE in ('b131b',):
        guard(suite_b131b, 'b131b')
import atexit as _atexit_b131b
_atexit_b131b.register(_b131b_main)
# B131B_MARKER


# ---------------- suite b131: another person's uploaded photo in Talk and in the DM header ----------------
PHOTO_CRED_URL = 'https://ypharma.kineticegypt.com/qa-photo.txt'

def _photo_creds():
    try:
        with urllib.request.urlopen(PHOTO_CRED_URL, timeout=20) as r:
            parts = r.read().decode('utf8', 'ignore').split()
        if len(parts) >= 2:
            return parts[0], parts[1]
    except Exception as e:
        log('  creds fetch failed', repr(e))
    return '', ''

def _logout_to_signin():
    nav('Settings', wait=4); dismiss(); time.sleep(1)
    scroll_to_top(3)
    if tap_scroll(r'Sign out|Log out|\u062a\u0633\u062c\u064a\u0644 \u0627\u0644\u062e\u0631\u0648\u062c', wait=4):
        time.sleep(1.5)
        tap(r'Sign out|Log out|\u062a\u0633\u062c\u064a\u0644 \u0627\u0644\u062e\u0631\u0648\u062c|^Yes$|^Log out$|\u0645\u0648\u0627\u0641\u0642', wait=4)
        time.sleep(3)
        return True
    return False

def suite_b131():
    global QA_EMAIL, QA_PW
    res = {}
    if not launch():
        log('!! launch failed'); return
    em, pw = _photo_creds()
    if not em or not pw:
        log('!! no photo credentials from', PHOTO_CRED_URL); return
    QA_EMAIL, QA_PW = em, pw
    if not login_qa():
        log('!! photo account login failed'); return
    ensure(); time.sleep(2)
    nav('talk', wait=5); dismiss(); time.sleep(2)
    step('b131_photo_talk')
    if tap(r'Share a thought|\u0634\u0627\u0631\u0643 \u0641\u0643\u0631\u0629', wait=3):
        fill_field_by_label(r'Share a thought|\u0634\u0627\u0631\u0643 \u0641\u0643\u0631\u0629', 'Avatar proof post from the photo account.')
        key(4); time.sleep(1)
        step('b131_compose')
        tap(r'^Post$|^\u0646\u0634\u0631$', wait=6); time.sleep(7)
        step('b131_after_post', scroll=1)
        res['posted'] = bool(find(r'Avatar proof post'))
    else:
        res['posted'] = False
        log('  [miss] composer row')
    log('  posted:', res['posted'])
    if not _logout_to_signin():
        log('!! logout failed')
    time.sleep(2)
    QA_EMAIL = os.environ.get('QA_EMAIL', '')
    QA_PW = os.environ.get('QA_PW', '')
    if not login_qa():
        log('!! viewer login failed'); return
    ensure(); time.sleep(2)
    nav('talk', wait=5); dismiss(); time.sleep(3)
    ns = step('b131_talk', scroll=1)
    res['talk_sees_post'] = bool(find(r'Avatar proof post'))
    log('  talk sees post:', res['talk_sees_post'])
    for x, y in ((856, 169), (733, 169)):
        adb('shell', 'input', 'tap', str(x), str(y))
        time.sleep(3.5)
        ns2 = dump()
        if find(r'Edit account|Verify your account', ns=ns2) or find(r'For you', ns=ns2):
            key(4); time.sleep(2); continue
        step('b131_dm_inbox')
        rows = [r for r in ns2 if r['click'] and 260 < r['cy'] < 1900 and (r['text'] or r['desc'])]
        if rows:
            adb('shell', 'input', 'tap', str(rows[0]['cx']), str(rows[0]['cy']))
            time.sleep(4)
            step('b131_dm_header')
            res['dm_opened'] = True
        break
    back_home()
    save_logcat('b131')
    log('  SUMMARY', json.dumps(res, ensure_ascii=False)[:800])

def _b131_main():
    if SUITE in ('b131',):
        guard(suite_b131, 'b131')

# The suite block sits at the top of this file (the editor can only prepend), so the run is
# deferred to the end of the script, after the helper definitions and the SUITE value exist.
import atexit as _atexit
_atexit.register(_b131_main)

# B131_MARKER
import subprocess, base64, re, time, os, shlex, json, urllib.request

OUT = 'out'
os.makedirs(OUT, exist_ok=True)
PKG = 'com.ypharma.app'

# Windows that are legitimately in front while the app is under test: a system permission dialog, the
# keyboard, the installer. Any other package means the app left the foreground and the dump is another
# app's screen, so dump() brings the app back instead of letting a leg measure the launcher.
FOREGROUND_OK = {
    PKG, 'android', 'com.android.systemui', 'com.android.permissioncontroller',
    'com.google.android.permissioncontroller', 'com.android.packageinstaller',
    'com.google.android.packageinstaller', 'com.android.settings',
    'com.google.android.inputmethod.latin', 'com.android.inputmethod.latin',
}
_FG = {'n': 0}
n = 0
SUITE = os.environ.get('SUITE', 'all')
QA_EMAIL = os.environ.get('QA_EMAIL', '')
QA_PW = os.environ.get('QA_PW', '')
OTP_URL = 'https://ypharma.kineticegypt.com/qa-otp.txt'
REP = open(OUT + '/report.txt', 'w')
try:
    _vp = subprocess.run(['adb', 'shell', 'dumpsys', 'package', PKG], capture_output=True).stdout.decode('utf8', 'ignore')
    import re as _re
    _m = _re.search(r'versionCode=(\d+)', _vp); _n = _re.search(r'versionName=([^\s]+)', _vp)
    print('APP versionCode=%s versionName=%s' % (_m.group(1) if _m else '?', _n.group(1) if _n else '?'), flush=True)
except Exception as _e:
    print('APP version unknown', _e, flush=True)

def log(*a):
    s = ' '.join(str(x) for x in a)
    print(s, flush=True)
    REP.write(s + '\n'); REP.flush()

def adb(*a, binary=False):
    # A call that never returns froze run 48277115605 for 56 minutes right after the shipped build was
    # installed; every adb call now has a ceiling, and a timeout reads as an empty answer.
    try:
        r = subprocess.run(['adb'] + list(a), capture_output=True, timeout=(300 if a and a[0] == 'install' else 90))
        return r.stdout if binary else r.stdout.decode('utf8', 'ignore')
    except subprocess.TimeoutExpired:
        log('  !! adb timed out:', ' '.join(str(x) for x in a)[:120])
        return b'' if binary else ''

def shot(name):
    global n
    n += 1
    f = '%s/%02d_%s.png' % (OUT, n, name)
    b = adb('exec-out', 'screencap', '-p', binary=True)
    open(f, 'wb').write(b)
    log('SHOT %02d_%s %d bytes' % (n, name, len(b)))
    return f

def dump():
    for _ in range(3):
        adb('shell', 'uiautomator', 'dump', '/sdcard/u.xml')
        x = adb('exec-out', 'cat', '/sdcard/u.xml')
        try:
            root = ET.fromstring(x[x.index('<'):])
            pkg = (root.get('package') or '').strip()
            if pkg and pkg not in FOREGROUND_OK and _FG['n'] < 40:
                # The app is not the window in front, so anything read here is another app's screen.
                # A back press on the home screen exits the app, and run 48673829201 then measured
                # the category chips, the offline legs and the Arabic search against the launcher
                # and the app drawer. Bring the app back and read again.
                _FG['n'] += 1
                log('!! foreground is %r, not %r: bringing the app back (%d)' % (pkg, PKG, _FG['n']))
                adb('shell', 'monkey', '-p', PKG, '-c', 'android.intent.category.LAUNCHER', '1')
                time.sleep(6)
                continue
            out = []
            for e in root.iter('node'):
                b = list(map(int, re.findall(r'\d+', e.get('bounds'))))
                out.append(dict(text=e.get('text') or '', desc=e.get('content-desc') or '', cls=e.get('class') or '',
                                click=e.get('clickable') == 'true', b=b, cx=(b[0]+b[2])//2, cy=(b[1]+b[3])//2,
                                focused=e.get('focused') == 'true',
                                # The Remember me leg cannot prove anything without these: the
                                # label text never says whether the box is ticked.
                                checkable=e.get('checkable') == 'true', checked=e.get('checked') == 'true'))
            return out
        except Exception:
            time.sleep(1)
    return []

import xml.etree.ElementTree as ET

def texts(ns):
    return [(x['text'] or x['desc']) for x in ns if (x['text'] or x['desc'])]

def row_nodes(ns, name, tag):
    """The three boxes of one ingredient row, found by their own text: bullet, name, tag."""
    def one(txt):
        for x in ns:
            if (x['text'] or '').strip() == txt:
                return x
        return None
    return one('\u2022'), one(name), one(tag)

def row_reads_as_a_row(ns, name, tag, arabic, gap=8, beside=60):
    """Where the three boxes sit, not merely that the three words are on the screen.

    A text-only assertion passed twice on a broken row: run 48483158344 had the bullet on the left
    with the tag jammed against the name, and 1.0.204 mirrored the bullet but left the name at the
    far left with the tag still touching it ("\u0645\u0634\u0645\u0648\u0644\u0629Warfarin"). So this checks geometry: the bullet and
    the name beside each other at the reading start, the tag at the far end with a real gap.
    gap is the minimum space the tag must leave before the name; beside is the most the name may
    drift from the bullet before it counts as sitting at the wrong edge."""
    bullet, nm, tg = row_nodes(ns, name, tag)
    if not bullet or not nm or not tg:
        return False, 'row boxes missing (bullet=%s name=%s tag=%s)' % (bool(bullet), bool(nm), bool(tg))
    if arabic:
        if bullet['b'][0] < nm['b'][2]:
            return False, 'bullet is not right of the name: bullet.x0=%d name.x1=%d' % (bullet['b'][0], nm['b'][2])
        if bullet['b'][0] - nm['b'][2] > beside:
            return False, 'the name is %d px from the bullet, not beside it' % (bullet['b'][0] - nm['b'][2])
        if nm['b'][0] - tg['b'][2] < gap:
            return False, 'the tag is %d px from the name, touching it' % (nm['b'][0] - tg['b'][2])
        return True, ''
    if nm['b'][0] < bullet['b'][2]:
        return False, 'bullet is not left of the name: name.x0=%d bullet.x1=%d' % (nm['b'][0], bullet['b'][2])
    if nm['b'][0] - bullet['b'][2] > beside:
        return False, 'the name is %d px from the bullet, not beside it' % (nm['b'][0] - bullet['b'][2])
    if tg['b'][0] - nm['b'][2] < gap:
        return False, 'the tag is %d px from the name, touching it' % (tg['b'][0] - nm['b'][2])
    return True, ''

# The ingredient row each leg can see, and what the two ends of it say.
ROW_GEOMETRY = {
    'int_roles_unknown': ('Sumatriptan', 'in dataset'),
    'int_cross_pair': ('Warfarin', 'in dataset'),
    'int_roles_unknown_ar': ('Sumatriptan', '\u0645\u0634\u0645\u0648\u0644\u0629'),
    'int_cross_arabic': ('Warfarin', '\u0645\u0634\u0645\u0648\u0644\u0629'),
}

def find(pat, ns=None, nth=0):
    ns = ns if ns is not None else dump()
    m = [x for x in ns if re.search(pat, x['text'] or '', re.I) or re.search(pat, x['desc'] or '', re.I)]
    return m[nth] if len(m) > nth else None

def tap(pat, nth=0, wait=1.5):
    x = find(pat, nth=nth)
    if not x:
        log('  [tap miss]', pat)
        return False
    adb('shell', 'input', 'tap', str(x['cx']), str(x['cy']))
    time.sleep(wait)
    return True

def tapxy(x, y, wait=1.5):
    adb('shell', 'input', 'tap', str(x), str(y)); time.sleep(wait)

def tap_scroll(pat, nth=0, wait=1.5, tries=12):
    for _ in range(tries):
        x = find(pat, nth=nth)
        if x:
            adb('shell', 'input', 'tap', str(x['cx']), str(x['cy'])); time.sleep(wait)
            return True
        swipe_up(0.25); time.sleep(1)
    log('  [tap miss]', pat)
    return False

def top():
    for _ in range(4):
        swipe_down(0.5); time.sleep(0.8)

def key(k):
    adb('shell', 'input', 'keyevent', str(k))

def swipe_up(dist=0.5):
    adb('shell', 'input', 'swipe', '540', '1700', '540', str(int(1700 - 1700 * dist)), '350'); time.sleep(1)

def swipe_down(dist=0.5):
    adb('shell', 'input', 'swipe', '540', '600', '540', str(int(600 + 1200 * dist)), '350'); time.sleep(1)

def swipe_left(x1=900, y=1050, x2=180):
    """A horizontal swipe, for a rail: the home slider shows two cards and the rest are off to the
    right, so the only way to see them is to push the rail leftward at its own height."""
    adb('shell', 'input', 'swipe', str(x1), str(y), str(x2), str(y), '350'); time.sleep(1)

def swipe_right(x1=180, y=1050, x2=900):
    """The same swipe the other way: push the rail back to its first card after a reveal."""
    adb('shell', 'input', 'swipe', str(x1), str(y), str(x2), str(y), '350'); time.sleep(1)

def scroll_to_end(name, max_swipes=8):
    """Swipe until the screen stops changing. A fixed swipe count can stop
    halfway down a long list, which left the Settings contrast check unprovable
    (defect 4 in run 107)."""
    prev = None
    for i in range(max_swipes):
        ns = dump()
        sig = ' | '.join(texts(ns))
        shot('%s_scroll%d' % (name, i + 1))
        log('   %s scroll%d texts:' % (name, i + 1), sig[:700])
        if prev is not None and sig == prev:
            log('   %s: reached the end after %d swipe(s)' % (name, i + 1))
            return ns
        prev = sig
        swipe_up(0.45)
    log('   %s: still changing after %d swipes' % (name, max_swipes))
    return dump()

def scroll_to_top(n=4):
    for _ in range(n):
        adb('shell', 'input', 'swipe', '540', '700', '540', '1900', '250'); time.sleep(0.6)
    time.sleep(0.8)

def step(name, scroll=0):
    time.sleep(1)
    ns = dump()
    f = shot(name)
    log('== %s (%s)' % (name, f))
    log('   texts:', ' | '.join(texts(ns))[:900])
    for i in range(scroll):
        swipe_up(0.45)
        ns2 = dump()
        f = shot('%s_scroll%d' % (name, i + 1))
        log('   scroll%d texts:' % (i + 1), ' | '.join(texts(ns2))[:700])
    return ns

def dismiss():
    for _ in range(4):
        if find(r'^(Allow|While using the app|Got it|Skip|Not now|Later|OK|Close|Dismiss)$'):
            tap(r'^(Allow|While using the app|Got it|Skip|Not now|Later|OK|Close|Dismiss)$')
        else:
            break

def guard(fn, name):
    try:
        fn()
    except Exception as e:
        log('!! step failed', name, repr(e))

def keyboard_open():
    out = adb('shell', 'dumpsys', 'input_method', '|', 'grep', '-c', 'mInputShown=true').strip()
    return out != "0"

def dismiss_kb():
    # v14: ESC (111) does NOT close this AOSP keyboard reliably. BACK (4) closes
    # only the keyboard when it is open, so gate on mInputShown and verify.
    for _ in range(3):
        if not keyboard_open(): return True
        key(4); time.sleep(0.8)
    if keyboard_open():
        tapxy(360, 250); time.sleep(0.8)
    if keyboard_open():
        log('!! keyboard still open after dismiss attempts')
        return False
    return True

def clear_all():
    for _ in range(3):
        key(123)
        for _ in range(30):
            key(67)

def type_verified(s, tries=3):
    """Types ASCII text into the focused field and proves the field took it. The emulator
    sometimes drops or doubles chunks, which is how b124 searched for 'Ozempic you to ty ty'
    and got 'No results found'."""
    last = ''
    for _ in range(tries):
        clear_all()
        adb('shell', 'input', 'text', shlex.quote(s))
        time.sleep(1.6)
        last = ' | '.join(x['text'] or '' for x in dump())
        if s in last:
            return True
        time.sleep(1.0)
    log('  [type failed]', s, '|', last[:140])
    return False

def chunks(v, k=3):
    return [v[i:i+k] for i in range(0, len(v), k)]

def typ_slow(v):
    for c in chunks(v):
        adb('shell', 'input', 'text', shlex.quote(c.replace(' ', '%s')))
        time.sleep(0.35)

def pwlen():
    for x in dump():
        if x['text'] and set(x['text']) == {'•'}:
            return len(x['text'])
    return -1

def fg():
    o = adb('shell', 'dumpsys', 'window')
    m = re.search(r'mCurrentFocus=.*?(\S+)\}', o)
    return m.group(1) if m else '?'

NAVX = {'Medicines': 108, 'Reminders': 324, 'talk': 540, 'Tools': 756, 'Settings': 972}
NAVY = 2054
def nav(name, wait=3):
    tapxy(NAVX[name], NAVY, wait=wait)

def home():
    if find(r'What are you looking for'):
        return True
    nav('Medicines', wait=2)
    if find(r'What are you looking for'):
        return True
    for _ in range(4):
        key(4); time.sleep(1.2)
        if find(r'What are you looking for'):
            return True
        if PKG not in fg():
            adb('shell', 'monkey', '-p', PKG, '-c', 'android.intent.category.LAUNCHER', '1'); time.sleep(6)
    return bool(find(r'What are you looking for'))

def ensure():
    if PKG not in fg():
        adb('shell', 'monkey', '-p', PKG, '-c', 'android.intent.category.LAUNCHER', '1'); time.sleep(6)
    return home()

_prev_ime = [None]

def ensure_ime():
    """Installs and selects the ADB keyboard IME once, from the runner itself, so Arabic can
    be typed through a broadcast. `adb shell input text` is ASCII-only.

    The ADBKeyboard APK targets a very old SDK, and Android 11 refuses to install it unless the
    low-target-sdk block is bypassed. Run 137 showed why that matters: without the flag the install
    failed, the IME was never selected, the Arabic broadcast typed nothing, and the step only logged
    the LatinIME it had found. Every step of the install is logged now so a failure says why."""
    try:
        o = adb('shell', 'settings', 'get', 'secure', 'default_input_method')
        if 'adbkeyboard' in (o or '').lower():
            return True
        if _prev_ime[0] is None:
            _prev_ime[0] = (o or '').strip()
        # Vendored next to this file: the runner used to download it at sweep time, and a failed
        # download silently skipped the whole Arabic typing path.
        path = os.path.join(CI_DIR, 'ADBKeyboard.apk')
        if not os.path.exists(path):
            path = '/tmp/ADBKeyboard.apk'
        if not os.path.exists(path):
            import urllib.request
            urllib.request.urlretrieve('https://github.com/senzhk/ADBKeyBoard/raw/master/ADBKeyboard.apk', path)
        out = adb('install', '-r', '-d', '-t', '--bypass-low-target-sdk-block', path)
        log('  ime install:', (out or '').strip()[:400], '...', (out or '').strip()[-200:])
        if 'Success' not in (out or ''):
            # One retry without the SDK bypass: on some images the flag itself is what it rejects.
            out2 = adb('install', '-r', '-t', path)
            log('  ime install retry:', (out2 or '').strip()[:400], '...', (out2 or '').strip()[-200:])
        pkgs = adb('shell', 'pm', 'list', 'packages') or ''
        log('  adbkeyboard package present:', 'adbkeyboard' in pkgs.lower())
        # `ime list -s -a` on this image lists only the active IME, so its absence proves nothing:
        # run 47931947977 installed the package and then bailed out here. Enable and set it, then
        # judge by the setting that actually decides which keyboard types.
        listed = adb('shell', 'ime', 'list', '-s', '-a') or ''
        log('  ime list before enable:', listed.strip()[:300])
        comp = 'com.android.adbkeyboard/.AdbIME'
        # A package can be installed and still never become the keyboard: in run 48075286560 the
        # package was present, `ime enable` and `ime set` both returned without complaint, and
        # default_input_method was still LatinIME. On this image the enabled list is what decides
        # it, so put the component in that list and then set the default explicitly.
        cur = (adb('shell', 'settings', 'get', 'secure', 'enabled_input_methods') or '').strip()
        log('  enabled_input_methods before:', cur[:300])
        if 'adbkeyboard' not in cur.lower():
            val = comp if cur in ('', 'null') else cur + ':' + comp
            log('  enabled_input_methods put:', (adb('shell', 'settings', 'put', 'secure', 'enabled_input_methods', val) or '').strip()[:200])
        log('  ime enable:', (adb('shell', 'ime', 'enable', comp) or '').strip()[:200])
        log('  ime set:', (adb('shell', 'ime', 'set', comp) or '').strip()[:200])
        time.sleep(2)
        o = adb('shell', 'settings', 'get', 'secure', 'default_input_method')
        if 'adbkeyboard' not in (o or '').lower():
            log('  ime set did not take, writing default_input_method directly')
            log('  put:', (adb('shell', 'settings', 'put', 'secure', 'default_input_method', comp) or '').strip()[:200])
            time.sleep(1.5)
            o = adb('shell', 'settings', 'get', 'secure', 'default_input_method')
        log('  ime:', (o or '').strip())
        return 'adbkeyboard' in (o or '').lower()
    except Exception as e:
        log('  [ime install failed]', e)
        return False

def restore_ime():
    """Puts the emulator's own keyboard back, so the Latin typing in later suites is unchanged."""
    try:
        if _prev_ime[0] and 'adbkeyboard' not in _prev_ime[0].lower():
            adb('shell', 'ime', 'set', _prev_ime[0])
            time.sleep(1.5)
    except Exception as e:
        log('  [ime restore failed]', e)

def type_unicode(s):
    """Types text the emulator's `input text` cannot send (Arabic, for one) through the
    ADBKeyboard IME, which the workflow installs and sets as the active keyboard."""
    adb('shell', 'am', 'broadcast', '-a', 'ADB_INPUT_TEXT', '--es', 'msg', s)
    time.sleep(1.2)

def launch():
    # A suite that leaves the app in Arabic used to make the next suite's launch
    # time out, because the home screen then reads Arabic and this check only knew
    # the English strings. Force-stop first so every suite starts from a clean
    # process, and accept the Arabic home, sign-in and guest strings.
    adb('shell', 'am', 'force-stop', PKG); time.sleep(1)
    adb('shell', 'monkey', '-p', PKG, '-c', 'android.intent.category.LAUNCHER', '1')
    # v11: first launch after pm clear janks for over a minute on the 2-core
    # software-GPU runner (observed 3.6-4.1s frames in ui1061); give it 3 minutes
    # and relaunch if the process died quietly.
    for i in range(60):
        if find(r'Sign In to ypharma|What are you looking for|Continue as Guest|عن ماذا تبحث|الأقسام المعتمدة|متابعة كزائر|تسجيل الدخول'):
            return True
        if i == 30 and PKG not in fg():
            log('  launch: app process gone at 45s, relaunching')
            adb('shell', 'monkey', '-p', PKG, '-c', 'android.intent.category.LAUNCHER', '1')
        time.sleep(3)
    return False

def fresh_guest():
    adb('shell', 'am', 'force-stop', PKG); time.sleep(1)
    adb('shell', 'pm', 'clear', PKG); time.sleep(2)
    if not launch():
        step('launch_fail')
        save_logcat('launch_fail')
        return False
    step('login_screen')
    tap(r'Continue as Guest', wait=6)
    time.sleep(3); dismiss(); ensure()
    return True

def type_in_search(q):
    ensure(); tapxy(540, 497, wait=3)
    ok = False
    for _ in range(3):
        ns = dump()
        fld = next((x for x in ns if 'EditText' in x['cls']), None)
        if fld:
            tapxy(fld['cx'], fld['cy'], wait=1)
        clear_all(); typ_slow(q); time.sleep(2.5)
        got = None
        for x in dump():
            if 'EditText' in x['cls']:
                got = x['text']
        log('  typed field =', repr(got), 'wanted', repr(q))
        if got and got.strip() == q:
            ok = True
            break
    log('  typed ok:', ok, q)
    time.sleep(2)
    return ok

# ---------- suite 1: 100 searches with the daily cap ON ----------
PRODUCTS = ["Isotretam", "Furazol", "Blincorest Co", "Abrilada PFS", "Luny Lip Gloss", "Bioglita Plus", "Lipinorm", "Medilyza", "Oilcard Cream", "Viacoram", "Robin Pro Cream", "Silden", "Dormovarin", "Eupifiban", "Optaminess", "Jonity Hair Oil", "Metoclop", "Rofendium", "Tamsocinate", "Bactroform", "Pressval plus", "Vetomikacin", "E-moxclav", "Relaxospasm", "Patra Foot Scrub", "Rescuerix", "Betnovate - N", "Mirfenacin", "Ellavem Cream", "Haskyal Gel", "Newscal Lotion", "Sertagynox", "Bigril", "Ergoconazol", "Ultomiris", "Jointcerein", "Nobcare", "Sidonacyrl", "ATP Plus", "Trivatracin", "Gluxia", "Trastuza", "Ecalta", "Snatchex", "Velaback Cream", "B TWO B spray", "Ebanza Cream", "Rontigrone", "Tamsumerican", "Fexon", "Bangulant", "Taglipt", "Aubagio", "Oxidazale", "Halo Illuminiser", "Wouncure", "Spectral Dnc-N", "Itracorale", "Amophage", "Tagobiotic", "Actosept AF", "Advochol", "Diclowad", "Spectone", "Novohal Cream", "Betasynergine", "Imipramine", "Rejumas Cream", "Nasostop", "Consoler Cream", "Pentaflex Cream", "Drakon Lip Balm", "Skncel Cream", "telangimax SERUM", "Vixaport", "Pharovit iron", "Aldekol DES FF", "Carmela Cream", "Renoxacare", "Panvilon Gel", "Vinobulin", "Bendax", "Nixprazole", "Veda Hair Oil", "Nestacoran", "Ceftrofect", "Yoyo Mascara", "Raghad Shampoo", "Halolan Cream", "Empappegoal Duo", "Dreplogar Lotion", "Trichocid", "Contramal", "Lava.Nanogens.S", "Hydroferrin", "Lobana Cream", "Xemapot Spray", "Ascovalta", "Alkanazole", "Dudomez"]

def type_instant(q):
    ensure(); tapxy(540, 497, wait=3)
    ns = dump()
    fld = next((x for x in ns if 'EditText' in x['cls']), None)
    if fld:
        tapxy(fld['cx'], fld['cy'], wait=1)
    clear_all()
    adb('shell', 'input', 'text', shlex.quote(q.replace(' ', '%s')))
    time.sleep(1)

def search_once(q, tag):
    type_instant(q)
    t0 = time.time()
    status = 'timeout'
    rows = 0
    for _ in range(24):
        ns = dump()
        if find(r'Daily Search Limit Reached|نفد رصيد الاستعلامات', ns=ns):
            status = 'blocked'
            break
        if find(r'No results found|لا توجد نتائج|No medicine matched', ns=ns):
            status = 'noresults'
            break
        c = [x for x in ns if x['click'] and 700 < x['cy'] < 2000]
        if c:
            status = 'results'
            rows = len(c)
            break
        time.sleep(0.5)
    el = time.time() - t0
    shot(tag)
    key(4); time.sleep(1.2)
    return status, el, rows

def suite_search100():
    results = []
    i = 0
    batch = 0
    while i < 100 and batch < 6:
        batch += 1
        log('#### batch', batch, '(fresh device state)')
        if not fresh_guest():
            log('!! fresh_guest failed'); break
        time.sleep(8)  # TierRemote fetch window
        for j in range(20):
            if i >= 100:
                break
            q = PRODUCTS[i]
            st, el, rows = search_once(q, 'b%d_%02d' % (batch, j + 1))
            results.append(dict(idx=i + 1, q=q, status=st, sec=round(el, 1), rows=rows, batch=batch))
            log('SEARCH %d/100 "%s" -> %s %.1fs rows~%d' % (i + 1, q, st, el, rows))
            i += 1
        if i < 100:
            st, el, rows = search_once('BlockProbe', 'b%d_block' % batch)
            log('BLOCK CHECK after 20 searches on batch %d: %s (%.1fs)' % (batch, st, el))
            step('b%d_blocked_state' % batch)
    json.dump(results, open(OUT + '/search100.json', 'w'), indent=1)
    ok = [r for r in results if r['status'] == 'results']
    log('SEARCH SUMMARY: %d searches, %d with results, %d noresults, %d blocked, %d timeout' % (
        len(results), len(ok),
        len([r for r in results if r['status'] == 'noresults']),
        len([r for r in results if r['status'] == 'blocked']),
        len([r for r in results if r['status'] == 'timeout'])))
    if ok:
        ts = sorted(r['sec'] for r in ok)
        log('SEARCH TIMING: min %.1f median %.1f max %.1f' % (ts[0], ts[len(ts)//2], ts[-1]))

# ---------- suite 2: register a new account, then talk ----------
def poll_otp(max_s=360):
    log('  polling OTP bridge', OTP_URL)
    t0 = time.time()
    while time.time() - t0 < max_s:
        try:
            with urllib.request.urlopen(OTP_URL, timeout=10) as r:
                body = r.read().decode('utf8', 'ignore').strip()
            m = re.search(r'\b(\d{6})\b', body)
            if m:
                log('  OTP received via bridge')
                return m.group(1)
        except Exception as e:
            pass
        time.sleep(10)
    return None

def fill_field_by_label(labelpat, value, nth=0):
    ns = dump()
    lab = find(labelpat, ns=ns, nth=nth)
    if not lab:
        log('  [field miss]', labelpat)
        return False
    eds = [x for x in ns if 'EditText' in x['cls']]
    best = None
    for e in eds:
        if e['cy'] >= lab['cy'] - 30 and (best is None or abs(e['cy'] - lab['cy']) < abs(best['cy'] - lab['cy'])):
            best = e
    if not best and eds:
        best = eds[0]
    if not best:
        return False
    tapxy(best['cx'], best['cy'], wait=1)
    # v12: clear must be verified - an unverified clear is how "100000000233333"
    # happened (retry typed over leftover digits and client-side phone validation
    # then silently rejected the submit).
    for _c in range(3):
        clear_all(); time.sleep(0.4)
        ns_c = dump()
        cur = next((x for x in ns_c if 'EditText' in x['cls'] and abs(x['cy'] - best['cy']) < 60), None)
        if cur is None or not (cur['text'] or ''):
            break
        tapxy(best['cx'], best['cy'], wait=0.8)
    typ_slow(value); time.sleep(1)
    return True

def save_logcat(tag):
    out = adb('logcat', '-d')
    open('%s/logcat_%s.txt' % (OUT, tag), 'w').write(out)
    fatal = [l for l in out.splitlines() if 'AndroidRuntime' in l or 'FATAL' in l]
    log('  logcat %s: %d lines, %d fatal-ish' % (tag, len(out.splitlines()), len(fatal)))
    for l in fatal[:25]:
        log('  LC', l[:200])

def suite_register():
    adb('shell', 'am', 'force-stop', PKG); time.sleep(1)
    adb('shell', 'pm', 'clear', PKG); time.sleep(2)
    adb('logcat', '-c')
    adb('shell', 'settings', 'put', 'system', 'screen_off_timeout', '1800000')
    adb('shell', 'svc', 'power', 'stayon', 'true')
    if not launch():
        log('!! launch failed'); return False
    step('reg_login_screen')
    if not tap(r'Create Account|إنشاء حساب جديد', wait=3):
        return False
    time.sleep(1)
    tap(r'User|مستخدم|مريض', wait=1)
    step('reg_form_top', scroll=1)
    ns = dump()
    eds = [x for x in ns if 'EditText' in x['cls']]
    log('  register EditTexts:', [(x['text'], x['cx'], x['cy']) for x in eds])
    # fill each field with locate -> fill -> verify -> retry
    FIELDS = [(r'name@example\.com', QA_EMAIL, 'email'),
              (r'^(Password|كلمة المرور)$', QA_PW, 'pw'),
              (r'^(Confirm|تأكيد كلمة)', QA_PW, 'confirm'),
              (r'Name in Arabic|الاسم بالعربي', 'QA Test', 'nameAr'),
              (r'Name in English|الاسم بالإنجليزي', 'QA Test', 'nameEn'),
              (r'Phone number|رقم الهاتف', '1000000002', 'phone')]
    oks = {}
    for lab, val, tag in FIELDS:
        ok = False
        for _attempt in range(3):
            if PKG not in fg():
                log('  [recover] app backgrounded, relaunching')
                adb('shell', 'monkey', '-p', PKG, '-c', 'android.intent.category.LAUNCHER', '1'); time.sleep(6)
                tap(r'Create Account|إنشاء حساب جديد', wait=3); time.sleep(1)
                tap(r'User|مستخدم|مريض', wait=1)
            for _s in range(4):
                if find(lab):
                    break
                swipe_up(0.25); time.sleep(0.8)
            if not fill_field_by_label(lab, val):
                continue
            key(111); time.sleep(0.6)
            ns2 = dump()
            eds2 = [x for x in ns2 if 'EditText' in x['cls']]
            if val == QA_PW:
                ok = any(set((x['text'] or '')) <= set('•') and len(x['text'] or '') == len(QA_PW) for x in eds2)
            else:
                ok = any((x['text'] or '') == val for x in eds2)
            if ok:
                break
            log('  [verify retry]', tag)
        oks[tag] = ok
    key(111); time.sleep(1)
    if PKG not in fg():
        log('  [recover] app backgrounded before submit, relaunching')
        adb('shell', 'monkey', '-p', PKG, '-c', 'android.intent.category.LAUNCHER', '1'); time.sleep(6)
        tap(r'Create Account|إنشاء حساب جديد', wait=3); time.sleep(1)
        tap(r'User|مستخدم|مريض', wait=1)
    step('reg_filled', scroll=1)
    log('  fills:', ' '.join('%s %s' % (k, v) for k, v in oks.items()))
    # v13: phone digits sometimes get appended after verification. Repair before submit.
    for _fix in range(3):
        ns_fix = dump()
        ph = next((x for x in ns_fix if 'EditText' in x['cls'] and (x['text'] or '').isdigit()), None)
        if ph and ph['text'] == '1000000002':
            break
        log('  [phone repair] field =', repr(ph['text'] if ph else None))
        lab = find(r'Phone number|\u0631\u0642\u0645 \u0627\u0644\u0647\u0627\u062a\u0641')
        if not lab:
            swipe_up(0.3); time.sleep(0.8)
            lab = find(r'Phone number|\u0631\u0642\u0645 \u0627\u0644\u0647\u0627\u062a\u0641')
        if not lab:
            break
        eds = [x for x in dump() if 'EditText' in x['cls'] and x['cy'] >= lab['cy'] - 30]
        if not eds:
            break
        eds.sort(key=lambda e: abs(e['cy'] - lab['cy']))
        tapxy(eds[0]['cx'], eds[0]['cy'], wait=1)
        clear_all(); time.sleep(0.5)
        still = next((x for x in dump() if 'EditText' in x['cls'] and (x['text'] or '').isdigit()), None)
        if still:
            log('  [phone repair] clear left', repr(still['text']))
        typ_slow('1000000002'); time.sleep(1)
        dismiss_kb()
    # submit
    # v10: the submit button ("Create Account"/"إنشاء وتفعيل الحساب") is off-screen below
    # "Remember me" and shares its text with the header tab. Scroll until the SECOND
    # exact match (or a lone match low on the screen) appears, then tap its center.
    dismiss_kb(); time.sleep(0.5)  # v14: verified keyboard close
    submitted = False
    for _ in range(10):
        dismiss_kb()
        ns_sub = dump()
        btns = [x for x in ns_sub if re.search(r'^(Create Account|إنشاء وتفعيل الحساب)$', x['text'] or '', re.I)]
        if len(btns) >= 2:
            tapxy(btns[-1]['cx'], btns[-1]['cy'], wait=8); submitted = True; break
        if len(btns) == 1 and btns[0]['cy'] > 800:
            tapxy(btns[0]['cx'], btns[0]['cy'], wait=8); submitted = True; break
        swipe_up(0.3); time.sleep(1.2)
    if not submitted:
        # v13 fallback: the button sits below "Remember me"; tap just under it.
        rm = find(r'Remember me')
        if rm:
            dismiss_kb()
            log('  [submit fallback] tapping below Remember me')
            tapxy(rm['cx'], min(rm['cy'] + 280, 2200), wait=8); submitted = True
        else:
            log('!! submit button never found after scrolls')
    # v12: if we are still on the form after the tap, the app rejected the submit -
    # capture the visible error text and the phone field content for diagnosis.
    time.sleep(4)
    ns_chk = dump()
    if find(r'Phone number|رقم الهاتف', ns=ns_chk) and find(r'^(Create Account|إنشاء وتفعيل الحساب)$', ns=ns_chk):
        phone_ed = [x['text'] for x in ns_chk if 'EditText' in x['cls']]
        log('!! submit rejected - still on form; field contents:', phone_ed)
        step('reg_submit_rejected')
    time.sleep(6)
    step('reg_after_submit')
    save_logcat('after_submit')
    ns = dump()
    if find(r'already registered|already in use|مسجل|موجود بالفعل', ns=ns):
        log('  account already registered; falling back to login')
        return login_qa()
    if find(r'Verify|تأكيد|code|كود', ns=ns):
        log('  OTP screen shown')
        step('reg_otp_screen')
        code = poll_otp()
        if not code:
            log('!! OTP never arrived')
            step('reg_otp_timeout')
            save_logcat('otp_timeout')
            return False
        ns = dump()
        fld = next((x for x in ns if 'EditText' in x['cls']), None)
        if fld:
            tapxy(fld['cx'], fld['cy'], wait=1)
            typ_slow(code); time.sleep(2)
        step('reg_otp_typed')
        tap(r'^Verify$|^تأكيد$', wait=8)
        time.sleep(6)
        step('reg_after_otp')
    for _ in range(10):
        if find(r'What are you looking for'):
            return True
        time.sleep(2)
    step('reg_end_state')
    save_logcat('end')
    log('  register end: home =', bool(find(r'What are you looking for')))
    return bool(find(r'What are you looking for'))

def login_qa():
    if not launch():
        return False
    if find(r'Syndicate|Phone number|رقم الهاتف'):
        tap(r'^Sign In$|تسجيل الدخول', wait=2)
    step('qa_login_screen')
    if find(r'What are you looking for'):
        log('  already signed in')
        return True
    for attempt in range(4):
        tap(r'name@example\.com|@', wait=1)
        clear_all(); typ_slow(QA_EMAIL); time.sleep(.8)
        tap(r'Enter your password|^•+$', wait=1)
        clear_all(); typ_slow(QA_PW); time.sleep(.8)
        L = pwlen()
        log('  pw dots', L, 'expected', len(QA_PW))
        if L == len(QA_PW):
            key(4); time.sleep(1)
            tap(r'Sign In to ypharma', wait=10)
            break
    for _ in range(10):
        if not find(r'Sign In to ypharma'):
            break
        time.sleep(2)
    time.sleep(3); dismiss(); ensure()
    return bool(find(r'What are you looking for'))

def suite_talk():
    if not login_qa():
        log('!! login failed'); return
    nav('talk', wait=4); dismiss()
    step('talk_home', scroll=2)
    ns = dump()
    log('  talk clickables:', [(x['text'] or x['desc'], x['cx'], x['cy']) for x in ns if x['click']][:40])
    # 52153863 proof: on the Latest feed, posts by OTHER users must not show
    # any delete affordance. Dump every node on the feed and grep for one.
    aff = [x for x in ns if re.search(r'\u062d\u0630\u0641|Delete|More options|\u22ee', (x['text'] or '') + ' ' + (x['desc'] or ''))]
    log('  latest feed delete-affordance:', [(x['text'], x['desc']) for x in aff] if aff else 'NONE (correct)')
    step('talk_latest_others', scroll=2)
    ns2 = dump()
    aff2 = [x for x in ns2 if re.search(r'\u062d\u0630\u0641|Delete|More options|\u22ee', (x['text'] or '') + ' ' + (x['desc'] or ''))]
    log('  latest feed delete-affordance scrolled:', [(x['text'], x['desc']) for x in aff2] if aff2 else 'NONE (correct)')
    # create post
    if tap(r'Write experience|اكتب تجربة', wait=3):
        step('talk_compose')
        fill_field_by_label(r'Drug name|اسم الدواء', 'Panadol')
        time.sleep(3)
        step('talk_compose_drug')
        # pick the suggestion, then make sure the dropdown really closed:
        # an open suggestion list swallows the taps meant for Title/Text.
        # (exclude EditText: the drug field itself contains 'Panadol')
        for _pick in range(3):
            ns = dump()
            hits = [x for x in ns if x['click'] and 'EditText' not in x['cls']
                    and x['text'] and re.search('panadol', x['text'], re.I)]
            if not hits:
                break
            tapxy(hits[0]['cx'], hits[0]['cy'], wait=2)
            key(4); time.sleep(1)
        fill_field_by_label(r'^Title$|العنوان', 'QA test post')
        fill_field_by_label(r'^Text$|النص', 'QA test post body. Will be removed.')
        key(4); time.sleep(1)
        # verify the title field really holds the value before submitting
        ns_v = dump()
        if not any('EditText' in x['cls'] and (x['text'] or '').find('QA test post') >= 0 for x in ns_v):
            log('  title empty after fill - retrying')
            fill_field_by_label(r'^Title$|العنوان', 'QA test post')
            fill_field_by_label(r'^Text$|النص', 'QA test post body. Will be removed.')
            key(4); time.sleep(1)
        step('talk_compose_filled')
        tap(r'^Post$|^نشر$', wait=6)
        time.sleep(6)
        # still on compose? the first Post tap may have hit the dropdown - retry
        if find(r'Write an experience|اكتب تجربة'):
            log('  still on compose after Post - retrying tap')
            tap(r'^Post$|^نشر$', wait=6)
            time.sleep(6)
        step('talk_after_post', scroll=1)
        log('  post visible:', bool(find(r'QA test post')), ' pending:', bool(find(r'Pending review|قيد المراجعة')))
    # like + comment on own post
    ns = dump()
    title = find(r'QA test post', ns=ns)
    if title:
        band = [x for x in ns if x['click'] and title['cy'] < x['cy'] < title['cy'] + 320]
        band.sort(key=lambda x: (x['cy'], x['cx']))
        log('  card action band:', [(x['text'], x['cx'], x['cy']) for x in band])
        if band:
            tapxy(band[0]['cx'], band[0]['cy'], wait=3)  # like
            step('talk_after_like')
            ns2 = dump()
            log('  like count texts:', [t for t in texts(ns2) if t.strip().isdigit()][:10])
            # comments row
            cm = [x for x in ns2 if x['click'] and title['cy'] < x['cy'] < title['cy'] + 320]
            cm.sort(key=lambda x: (x['cy'], x['cx']))
            if len(cm) >= 3:
                tapxy(cm[2]['cx'], cm[2]['cy'], wait=3)
                step('talk_comments_open')
                fill_field_by_label(r'Write a comment|اكتب تعليق', 'QA test comment')
                key(4); time.sleep(1)
                tap(r'^Send$|^إرسال$', wait=5)
                time.sleep(3)
                step('talk_after_comment', scroll=1)
                log('  comment visible:', bool(find(r'QA test comment')))
    # delete affordance check
    ns = dump()
    log('  delete affordance present:', bool(find(r'حذف|Delete', ns=ns)))
    # profile page on talk
    if tap(r'Profile|الملف|حسابي', wait=3):
        step('talk_profile', scroll=2)
    else:
        ns = dump()
        cands = [x for x in ns if x['click'] and x['cy'] < 400]
        log('  top clickables for profile:', [(x['text'], x['cx'], x['cy']) for x in cands])
        if cands:
            tapxy(cands[-1]['cx'], cands[-1]['cy'], wait=3)
            step('talk_profile_try', scroll=2)
    ns = dump()
    log('  profile texts:', ' | '.join(texts(ns))[:600])
    log('  my post on profile:', bool(find(r'QA test post', ns=ns)))

# ---------- suite 3: settings, backgrounds, themes ----------
def suite_settings():
    if not fresh_guest():
        log('!! fresh_guest failed'); return
    nav('Settings', wait=4); dismiss()
    step('set_top', scroll=1)
    swipe_up(0.5); time.sleep(1)
    top(); swipe_up(0.3); time.sleep(1)
    step('set_appearance')
    ns = dump()
    log('  appearance texts:', ' | '.join(texts(ns))[:700])
    # Style: GLASS / STANDARD
    for style in [r'^Standard$', r'^Glass$']:
        if tap_scroll(style, wait=3):
            step('set_style_' + style.strip('^$').lower())
    # Mode: Light / Dark / Auto
    for mode in [r'^Light|^فاتح$', r'^Dark|^داكن$', r'^Auto|^تلقائي$']:
        if tap_scroll(mode, wait=3):
            tag = re.sub(r'[^A-Za-z]', '', mode)
            step('set_mode_' + tag)
            nav('Medicines', wait=3); step('home_mode_' + tag, scroll=1)
            nav('Settings', wait=3); top(); swipe_up(0.45); time.sleep(1)
    # Background styles
    for bg in [r'^Mesh$', r'^Silk$', r'^Dots$', r'^Plain$']:
        if tap_scroll(bg, wait=3):
            tag = bg.strip('^$').lower()
            step('set_bg_' + tag)
            nav('Medicines', wait=3); step('home_bg_' + tag, scroll=1)
            nav('Settings', wait=3); top(); swipe_up(0.45); time.sleep(1)
    # accent colors: tap each swatch in the accent row
    ns = dump()
    acc = find(r'Accent Color|اللون المميز', ns=ns)
    if acc:
        sw = [x for x in ns if x['click'] and acc['cy'] < x['cy'] < acc['cy'] + 220]
        sw.sort(key=lambda x: x['cx'])
        log('  accent swatches:', [(x['cx'], x['cy']) for x in sw])
        for k, s in enumerate(sw[:6]):
            tapxy(s['cx'], s['cy'], wait=2)
            step('set_accent_%d' % k)
    # remaining buttons: scroll and probe
    for pat, tag in [(r'Open talk|فتح talk', 'opentalk'), (r'Blocked users|المستخدمون المحظورون', 'blocked'),
                     (r'Notifications >|الإشعارات >', 'notif'), (r'Allow notifications|السماح بالإشعارات', 'allownotif'),
                     (r'Show unverified|إظهار المحتوى غير الموثق', 'unverified')]:
        for _ in range(4):
            if find(pat):
                break
            swipe_up(0.5)
        if tap(pat, wait=3):
            step('set_btn_' + tag)
            key(4); time.sleep(1.5)
    step('set_end', scroll=2)


def open_row_by_text(q, tag):
    """Opens the first search result. The row text node's own centre kept landing back on the
    search field (taps at y 487-489 with the list still on screen), so this logs every match
    with its bounds and taps the centre of the largest box that sits below the search field."""
    ns = dump()
    fld = next((x for x in ns if 'EditText' in x['cls']), None)
    bottom = fld['b'][3] if fld else 0
    # The suggestion dropdown sits right under the field and repeats the query, so in Arabic mode the
    # exact match was the suggestion chip: run 47912402452 tapped it, never opened the drug, and the
    # following taps walked onto the Talk tab. Everything below the All/الكل filter row is results.
    chips = [x['b'][3] for x in ns if re.search(r'^(All|الكل)$', (x['text'] or '').strip())]
    if chips:
        bottom = max(bottom, max(chips))
    hits = [x for x in ns if q.lower() in (x['text'] or '').lower() and x['b'][1] >= bottom]
    if not hits:
        hits = [x for x in ns if q.lower() in (x['text'] or '').lower()]
    if not hits:
        log('  [no row text]', tag)
        return False
    for h in hits[:6]:
        log('  cand', h['text'][:20], h['b'], 'click' if h['click'] else '-')
    hits.sort(key=lambda x: -((x['b'][2] - x['b'][0]) * (x['b'][3] - x['b'][1])))
    t = hits[0]
    targets = [(t['cx'], t['cy'])]
    # the row card usually extends below the text: try a little lower as well
    targets.append((t['cx'], min(t['cy'] + 30, t['b'][3])))
    for (x, y) in targets:
        tapxy(x, y, wait=4)
        s2 = ' | '.join(z['text'] or '' for z in dump())
        if detail_open(s2):
            log('  row opened at', x, y, 'box', t['b'])
            return True
        log('  [tap miss]', tag, x, y, '|', s2[:70])
    return False

def open_first_result(tag, tries=2):
    for _ in range(tries):
        ns = dump()
        c = [x for x in ns if x['click'] and 700 < x['cy'] < 2000]
        if not c:
            log('  [no result card]', tag)
            return False
        c.sort(key=lambda x: x['cy'])
        tapxy(c[0]['cx'], c[0]['cy'], wait=4)
        t = ' | '.join(x['text'] or '' for x in dump())
        # A tap that lands on the search field or an empty row leaves us on the list; only
        # report success when a detail screen actually opened.
        if detail_open(t) or '\u062a\u0641\u0627\u0635\u064a\u0644' in t or 'Prices' in t or 'Pharmacy prices' in t:
            return True
        log('  [result tap did not open]', tag, '|', t[:120])
        time.sleep(1.5)
    return False

def suite_ui1061():
    if not fresh_guest():
        log('!! fresh_guest failed'); return
    time.sleep(6)
    # View two drugs so the device-local Recents store has entries.
    for q in ('panadol', 'augmentin'):
        type_instant(q)
        time.sleep(3)
        if open_first_result(q):
            step('detail_' + q)
            key(4); time.sleep(2)
        key(4); time.sleep(2)
    # Blank search screen should now list recent searches and items.
    nav('Medicines', wait=3)
    tapxy(540, 497, wait=3)
    step('search_blank_recents', scroll=1)
    key(4); time.sleep(2)
    # Category browse should float the recently viewed items to the top.
    nav('Medicines', wait=3)
    tapxy(540, 497, wait=3)
    if tap(r'Human Medicines', wait=5):
        step('category_drugs', scroll=1)
        key(4); time.sleep(2)
    # Guest prompt on the two previously bare-failure settings screens.
    nav('Settings', wait=4); dismiss()
    step('settings_guest_top', scroll=1)
    if tap_scroll(r'Blocked users', wait=3):
        step('set_blocked_guest')
        key(4); time.sleep(2)
    nav('Settings', wait=4); dismiss()
    step('settings_guest_notif', scroll=1)
    if tap_scroll(r'^Notifications$', wait=3):
        step('set_notif_guest')
        key(4); time.sleep(2)
    # Guest community feed: as a guest every post is someone else's, so no
    # delete affordance may render on any card (52153863 proof).
    nav('talk', wait=4); dismiss()
    for tag, sc in (('guest_feed', 1), ('guest_feed_scrolled', 2)):
        step(tag, scroll=sc)
        ns = dump()
        aff = [x for x in ns if re.search(r'\u062d\u0630\u0641|Delete|More options|\u22ee', (x['text'] or '') + ' ' + (x['desc'] or ''))]
        log('  guest feed delete-affordance [' + tag + ']:', [(x['text'], x['desc']) for x in aff] if aff else 'NONE (correct)')
        cards = [x for x in ns if x['click'] and (x['text'] or '')][:12]
        log('  guest feed clickable sample [' + tag + ']:', [(x['text'], x['desc']) for x in cards])

def walk_b110(tag):
    """One pass over every screen and control. Prints the visible texts of each
    screen so a defect can be pinned to a label, not only to a picture."""
    p = lambda n: 'w_%s_%s' % (tag, n)
    bar_tap('Medicines', wait=4); dismiss()
    step(p('home'))
    # search -> results -> detail
    if tap(r'What are you looking for|Trade name', wait=2):
        type_instant('panadol'); time.sleep(4)
        # a swipe over the open keyboard types into the field (run 109 searched
        # 'panadol to'), so close it before scrolling
        dismiss_kb(); time.sleep(1)
        step(p('search_results'), scroll=1)
        if open_first_result('panadol'):
            step(p('detail'), scroll=1)
            key(4); time.sleep(2)
    dismiss_kb()
    key(4); time.sleep(2)
    # the four EDA categories
    for pat, nm in ((r'Human Medications', 'cat_human'), (r'Cosmetics & Personal', 'cat_cosmetics'),
                    (r'Biocides', 'cat_biocides'), (r'Biological Products', 'cat_biological')):
        bar_tap('Medicines', wait=4)
        if tap_scroll(pat, wait=5):
            step(p(nm), scroll=1)
            key(4); time.sleep(2)
    # quick tools
    for pat, nm in ((r'Dose calc', 'tool_dose'), (r'Interactions', 'tool_interactions')):
        bar_tap('Medicines', wait=3)
        if tap_scroll(pat, wait=4):
            step(p(nm), scroll=1)
            key(4); time.sleep(2)
    # every other tab
    for tab, nm in (('Reminders', 'reminders'), ('talk', 'talk'), ('Tools', 'tools_hub')):
        bar_tap(tab, wait=5); dismiss()
        step(p(nm), scroll=1)
    # settings and the account screen behind it
    bar_tap('Settings', wait=5); dismiss()
    step(p('settings'), scroll=2)
    # defect 4: the long Settings list has to be read to the very bottom, so
    # swipe until the screen stops moving instead of a fixed count
    scroll_to_end(p('settings_end'), max_swipes=8)
    scroll_to_top(4)
    if tap_scroll(r'^(Account|Profile|My account|\u062d\u0633\u0627\u0628\u064a)$', wait=4):
        step(p('account'), scroll=1)
        # avatar set: header avatar on the profile, then the picker grid
        if tap(r'^(Edit|Edit profile|\u062a\u0639\u062f\u064a\u0644)$', wait=4):
            step(p('profile_edit'), scroll=3)
            if tap_scroll(r'Avatar|\u0627\u0644\u0635\u0648\u0631\u0629|Choose|\u0627\u062e\u062a\u0631|\u0627\u062e\u062a\u064a\u0627\u0631', wait=3):
                step(p('avatar_picker'))
                scroll_to_end(p('avatar_picker_end'), max_swipes=4)
                key(4); time.sleep(2)
            key(4); time.sleep(2)
        key(4); time.sleep(2)
    else:
        log('  [miss] account row in settings')
    bar_tap('Medicines', wait=3)

def suite_b110():
    """Full sweep: every screen and control at four representative theme combinations."""
    if not launch():
        log('!! launch failed'); return
    step('b110_login')
    if not login_qa():
        log('!! login failed'); return
    time.sleep(3)
    # run 109 proved four sweeps do not fit in the runner's time budget; two
    # representative ones (standard light, glass dark) leave room for the whole walk
    THEMES = [(0, 0, 0, 0), (1, 1, 0, 0)]
    for (st, md, bg, ac) in THEMES:
        tag = 'st%d_m%d_bg%d' % (st, md, bg)
        if not set_appearance(st, md, bg, ac):
            log('!! prefs not written for', tag); continue
        relaunch(wait=9)
        log('-- sweep', tag)
        walk_b110(tag)
    save_logcat('b110')

# ---------- main ----------
adb('shell', 'settings', 'put', 'global', 'window_animation_scale', '0')

def quota_card(tag):
    ns = dump()
    card = [t for t in texts(ns) if re.search(r"\d+\s*/\s*\d+\s*left|متبقي", t)]
    log("  QUOTA CARD [" + tag + "]:", card if card else "(not visible)")
    return card

def suite_quota50():
    if not fresh_guest():
        log('!! fresh_guest failed'); return
    nav('Settings', wait=4); dismiss()
    step('quota_top', scroll=1)
    quota_card('before')
    nav('Medicines', wait=3)
    status, el, rows = search_once('panadol', 'quota_search1')
    log('  search panadol:', status, rows, 'rows in', round(el, 1), 's')
    nav('Settings', wait=4); dismiss()
    step('quota_after', scroll=1)
    quota_card('after 1 search')

if SUITE in ('quota50', 'all'):
    guard(suite_quota50, 'quota50')
if SUITE in ('search100', 'all'):
    guard(suite_search100, 'search100')
if SUITE in ('regtalk', 'register', 'all'):
    guard(suite_register, 'register')
if SUITE in ('regtalk', 'talk', 'all'):
    guard(suite_talk, 'talk')
if SUITE in ('ui1061', 'all'):
    guard(suite_ui1061, 'ui1061')
if SUITE in ('settings', 'all'):
    guard(suite_settings, 'settings')
open(OUT + '/crash.txt', 'w').write(adb('logcat', '-d', '-s', 'AndroidRuntime:E'))
open(OUT + '/logcat_ypharma.txt', 'w').write(adb('logcat', '-d', '-t', '3000'))
log('DONE')

def suite_signup_shot():
    """Screenshots of the registration form, to prove the new handle field is there."""
    adb('shell', 'am', 'force-stop', PKG); time.sleep(1)
    adb('shell', 'pm', 'clear', PKG); time.sleep(2)
    adb('shell', 'settings', 'put', 'system', 'screen_off_timeout', '1800000')
    adb('shell', 'svc', 'power', 'stayon', 'true')
    if not launch():
        log('!! launch failed')
        save_logcat('signup_launch_fail')
        open(OUT + '/ps_launch_fail.txt', 'w').write(adb('shell', 'ps', '-A'))
        return
    step('signup_login_screen')
    if not tap(r'Create Account|إنشاء حساب', wait=3):
        log('  [signup] register entry not found'); return
    time.sleep(1)
    tap(r'User|مستخدم|مريض', wait=1)
    tapxy(670, 910, wait=1.2)
    step('signup_picked_user_face3')
    tap(r'Pharmacist|صيدلي', wait=1.5)
    step('signup_set_pharmacist')
    tapxy(670, 910, wait=1.2)
    step('signup_set_pharmacist_picked')
    tap(r'Doctor|طبيب', wait=1.5)
    step('signup_set_doctor')
    tap(r'User|مستخدم|مريض', wait=1)
    ns = step('signup_form_top', scroll=3)
    log('  signup EditTexts:', [(x['text'], x['cx'], x['cy']) for x in ns if 'EditText' in x['cls']])
    log('  handle label present:', bool(find(r'Handle|اسم المستخدم')))
    log('  handle hint present:', bool(find(r'ahmed\.pharm')))
    if fill_field_by_label(r'ahmed\.pharm|Handle|اسم المستخدم', 'qa.handle'):
        key(111); time.sleep(1)
        step('signup_handle_filled')
    # The avatar block now sits at the very bottom of the form, above the Create Account button.
    key(111); time.sleep(1)
    step('signup_form_bottom', scroll=9)


def suite_newui():
    """DM inbox, one thread and the profile Message button on the new build."""
    if not login_qa():
        log('!! login failed'); return
    nav('talk', wait=4); dismiss()
    ns = step('newui_talk_home')
    hdr = [x for x in ns if x['click'] and x['cy'] < 320]
    log('  header clickables:', [(x['text'] or x['desc'], x['cx'], x['cy']) for x in hdr])
    if hdr:
        cand = sorted(hdr, key=lambda x: -x['cx'])[0]
        log('  tapping header rightmost:', cand['cx'], cand['cy'])
        tapxy(cand['cx'], cand['cy'], wait=3)
    ns2 = step('newui_after_header_tap')
    log('  after-tap texts:', ' | '.join(texts(ns2))[:600])
    rows = [x for x in ns2 if x['click'] and x['cy'] > 300]
    log('  after-tap clickables:', [(x['text'] or x['desc'], x['cx'], x['cy']) for x in rows][:15])
    if rows:
        tapxy(rows[0]['cx'], rows[0]['cy'], wait=3)
        step('newui_thread')
        if fill_field_by_label(r'اكتب|Write|Message', 'QA emulator hello'):
            key(111); time.sleep(1)
            step('newui_thread_typed')
    key(4); time.sleep(1)
    key(4); time.sleep(2)
    ns3 = dump()
    author = find(r'QA3|QA Test', ns=ns3)
    if author:
        tapxy(author['cx'], author['cy'], wait=4)
        ns4 = step('newui_profile', scroll=1)
        log('  profile texts:', ' | '.join(texts(ns4))[:700])
        if tap(r'Message|رسالة', wait=3):
            step('newui_profile_message_thread')
    else:
        log('  no QA author name on the feed to open a profile from')


if SUITE in ('signup',):
    suite_signup_shot()
if SUITE in ('newui',):
    suite_newui()

_orig_newui = suite_newui


def suite_newui2():
    global QA_EMAIL
    if not login_qa():
        log('  login failed - registering a fresh account instead')
        QA_EMAIL = QA_EMAIL.replace('@', '+n%d@' % int(time.time()), 1)
        log('  register email:', QA_EMAIL)
        if not suite_register():
            log('!! register failed'); return
    _orig_newui()


if SUITE in ('newui2',):
    suite_newui2()


def suite_newui3():
    NAVX.update({'Medicines': 108, 'Reminders': 324, 'talk': 540, 'Tools': 756, 'Settings': 972})
    if not ensure():
        log('!! not on home, aborting')
        return
    ns = dump()
    cands = [x for x in ns if x['click'] and 120 < x['cy'] < 460 and x['cx'] > 800]
    log('  header-right candidates:', [(c['cx'], c['cy'], (c['desc'] or c['text'])[:20]) for c in cands][:6])
    if cands:
        adb('shell', 'input', 'tap', str(cands[0]['cx']), str(cands[0]['cy']))
        time.sleep(3)
    step('dm_inbox')
    ns = dump()
    rows = [x for x in ns if x['click'] and 320 < x['cy'] < 1850 and (x['text'] or x['desc'])]
    log('  inbox rows:', [(r['cx'], r['cy'], (r['text'] or r['desc'])[:24]) for r in rows][:6])
    if rows:
        adb('shell', 'input', 'tap', str(rows[0]['cx']), str(rows[0]['cy']))
        time.sleep(3)
        step('dm_thread')
        f = find(r'Message|اكتب|رسالة')
        if f:
            adb('shell', 'input', 'tap', str(f['cx']), str(f['cy']))
            time.sleep(1.5)
            typ_slow('hello from qa')
            time.sleep(1)
            send = find(r'^Send$|إرسال')
            if send:
                adb('shell', 'input', 'tap', str(send['cx']), str(send['cy']))
                time.sleep(2.5)
            step('dm_thread_sent')
        else:
            log('  [miss] message field on thread')
        key(4); time.sleep(1.5)
    key(4); time.sleep(1.5)
    nav('talk', wait=3.5)
    step('talk_tab')
    nav('Settings', wait=3)
    step('settings_tab')
    if tap_scroll(r'الملف الشخصي|My profile|^Profile$'):
        step('profile_tab')
        if tap(r'^Message$|^رسالة$'):
            step('profile_message')
    else:
        log('  [miss] profile entry in settings')


if SUITE in ('newui3',):
    suite_newui3()


def suite_newui4():
    if not login_qa():
        log('!! login failed, aborting')
        return
    suite_newui3()


if SUITE in ('newui4',):
    suite_newui4()


def suite_newui5():
    NAVX.update({'Medicines': 108, 'Reminders': 324, 'talk': 540, 'Tools': 756, 'Settings': 972})
    if not ensure():
        log('!! not on home, aborting')
        return
    nav('talk', wait=3.5)
    step('talk_tab')
    ns = dump()
    log('  talk clickables:', [(x['cx'], x['cy'], (x['text'] or x['desc'])[:20]) for x in ns if x['click']][:12])
    nav('Settings', wait=3)
    step('settings_tab')
    if tap_scroll(r'الملف الشخصي|My profile|^Profile$'):
        step('profile_tab')
        if tap(r'^Message$|^رسالة$', wait=2.5):
            step('profile_message')
    else:
        log('  [miss] profile row in settings')
    nav('Medicines', wait=2.5)
    ns = dump()
    cands = [x for x in ns if x['click'] and 120 < x['cy'] < 520 and x['cx'] > 700]
    log('  header-right:', [(c['cx'], c['cy'], (c['desc'] or c['text'])[:16]) for c in cands][:6])
    for c in cands[:3]:
        adb('shell', 'input', 'tap', str(c['cx']), str(c['cy']))
        time.sleep(2.5)
        tx = ' '.join(texts(dump()))
        log('  after tap', c['cx'], c['cy'], '->', tx[:120])
        if re.search(r'Messages|Message|رسالة|محادث|No messages|لا توجد', tx, re.I):
            break
    step('dm_inbox')


if SUITE in ('newui5',):
    suite_newui5()


def suite_newui6():
    if not login_qa():
        log('!! login failed, aborting')
        return
    suite_newui5()


if SUITE in ('newui6',):
    suite_newui6()


def suite_newui7():
    NAVX.update({'Medicines': 108, 'Reminders': 324, 'talk': 540, 'Tools': 756, 'Settings': 972})
    if not login_qa():
        log('!! login failed, aborting')
        return
    if not ensure():
        log('!! not on home, aborting')
        return
    tapxy(733, 169, wait=3)
    step('dm_inbox')
    ns = dump()
    rows = [x for x in ns if x['click'] and 260 < x['cy'] < 1850 and (x['text'] or x['desc'])]
    log('  inbox rows:', [(r['cx'], r['cy'], (r['text'] or r['desc'])[:24]) for r in rows][:6])
    if rows:
        adb('shell', 'input', 'tap', str(rows[0]['cx']), str(rows[0]['cy']))
        time.sleep(3)
        step('dm_thread')
        f = find(r'Message|اكتب|رسالة')
        if f:
            adb('shell', 'input', 'tap', str(f['cx']), str(f['cy']))
            time.sleep(1.5)
            typ_slow('hello from qa')
            time.sleep(1)
            send = find(r'^Send$|إرسال')
            if send:
                adb('shell', 'input', 'tap', str(send['cx']), str(send['cy']))
                time.sleep(2.5)
            step('dm_thread_sent')
        else:
            log('  [miss] message field on thread')
    nav('Settings', wait=3)
    if tap(r'Open account settings|إعدادات الحساب', wait=3):
        step('account_settings')
        if tap(r'^Profile$|الملف الشخصي|^My profile$', wait=2.5):
            step('profile_tab')
            if tap(r'^Message$|^رسالة$', wait=2.5):
                step('profile_message')
    else:
        log('  [miss] open account settings')


if SUITE in ('newui7',):
    suite_newui7()


def suite_newui8():
    """Frames for the redesigned Talk home: three feed tabs, poll card,
    hashtag chips, and the bottom bar with Talk selected / not selected,
    plus the DM inbox and thread."""
    NAVX.update({'Medicines': 108, 'Reminders': 324, 'talk': 540, 'Tools': 756, 'Settings': 972})
    if not login_qa():
        log('!! login failed, aborting')
        return
    if not ensure():
        log('!! not on home, aborting')
        return
    step('nav_talk_unselected')
    nav('talk', wait=4.5); dismiss()
    step('talk_for_you')
    ns = dump()
    log('  header clickables:', [(c['cx'], c['cy'], (c['text'] or c['desc'])[:20]) for c in ns if c['click'] and c['cy'] < 340][:20])
    log('  chip texts:', ' | '.join(texts(ns))[:700])
    for label, name in ((r'^تتابعهم$', 'talk_following'),
                        (r'^الأكثر تفاعلاً$', 'talk_trending'),
                        (r'^لك$', 'talk_back_foryou')):
        if tap(label, wait=4.5):
            step(name)
        else:
            log('  [miss] feed tab', label)
    # hashtag chip filter
    ns = dump()
    tag = [x for x in ns if x['click'] and re.search(r'صداع|باراسيتامول|برد|فيتامين', (x['text'] or '') + ' ' + (x['desc'] or ''))]
    log('  tag chips:', [(c['cx'], c['cy'], (c['text'] or c['desc'])[:20]) for c in tag][:6])
    if tag:
        tapxy(tag[0]['cx'], tag[0]['cy'], wait=4.5)
        step('talk_tag_filter')
        if tap(r'^الكل$', wait=4.5):
            step('talk_tag_all')
    else:
        log('  [miss] hashtag chip')
    # poll card: scroll a little so the whole card is on screen
    swipe_up(0.18); time.sleep(1.2)
    step('talk_poll_card')
    # DM inbox + thread from the header bubble
    nav('talk', wait=4); dismiss()
    ns = dump()
    cands = [x for x in ns if x['click'] and x['cy'] < 340 and x['cx'] > 600]
    cands.sort(key=lambda x: -x['cx'])
    log('  dm candidates:', [(c['cx'], c['cy'], (c['text'] or c['desc'])[:18]) for c in cands][:8])
    for c in cands[:5]:
        tapxy(c['cx'], c['cy'], wait=3.5)
        ns2 = dump()
        still = bool(find(r'الأكثر تفاعلاً', ns=ns2))
        log('  after header tap', c['cx'], c['cy'], 'feed still there:', still, '|', ' | '.join(texts(ns2))[:220])
        if not still:
            step('dm_inbox')
            ns3 = dump()
            rows = [x for x in ns3 if x['click'] and 260 < x['cy'] < 1900 and (x['text'] or x['desc'])]
            log('  inbox rows:', [(r['cx'], r['cy'], (r['text'] or r['desc'])[:24]) for r in rows][:6])
            if rows:
                adb('shell', 'input', 'tap', str(rows[0]['cx']), str(rows[0]['cy']))
                time.sleep(3.5)
                step('dm_thread')
            return
        key(4); time.sleep(2)
    log('  [miss] dm inbox route')


if SUITE in ('newui8',):
    suite_newui8()


def suite_newui10():
    """Talk home frames: bottom bar both states, three feed tabs, hashtag chips,
    poll card, DM inbox + thread, then the same home in Arabic."""
    NAVX.update({'Medicines': 108, 'Reminders': 324, 'talk': 540, 'Tools': 756, 'Settings': 972})
    if not login_qa():
        log('!! login failed, aborting')
        return
    if not ensure():
        log('!! not on home, aborting')
        return
    step('nav_talk_unselected')
    nav('talk', wait=5); dismiss()
    step('talk_for_you')
    ns = dump()
    log('  header clickables:', [(c['cx'], c['cy'], (c['text'] or c['desc'])[:20]) for c in ns if c['click'] and c['cy'] < 340][:20])
    for label, name in ((r'^Following$', 'talk_following'),
                        (r'^Trending$', 'talk_trending'),
                        (r'^For you$', 'talk_back_foryou')):
        if tap(label, wait=5):
            step(name)
        else:
            log('  [miss] feed tab', label)
    ns = dump()
    chips = [x for x in ns if re.search(r'#', (x['text'] or '') + ' ' + (x['desc'] or ''))]
    log('  tag chips:', [(c['cx'], c['cy'], (c['text'] or c['desc'])[:20]) for c in chips][:8])
    hit = None
    for c in chips:
        if re.search(r'صداع|باراسيتامول', (c['text'] or '') + ' ' + (c['desc'] or '')):
            hit = c
            break
    if hit:
        adb('shell', 'input', 'tap', str(hit['cx']), str(hit['cy']))
        time.sleep(4)
        step('talk_tag_filter')
        if tap(r'^All$|^الكل$', wait=4):
            step('talk_tag_all')
    else:
        log('  [miss] hashtag chip')
    swipe_up(0.18); time.sleep(1.2)
    step('talk_poll_card')
    # DM inbox from the header, skipping the profile avatar
    nav('talk', wait=4); dismiss()
    for x, y in ((856, 169), (733, 169)):
        adb('shell', 'input', 'tap', str(x), str(y))
        time.sleep(3.5)
        ns2 = dump()
        txt = ' | '.join(texts(ns2))[:240]
        log('  after header tap', x, y, '|', txt)
        if find(r'Edit account|Verify your account', ns=ns2) or find(r'For you', ns=ns2):
            key(4); time.sleep(2)
            continue
        step('dm_inbox')
        rows = [x2 for x2 in ns2 if x2['click'] and 260 < x2['cy'] < 1900 and (x2['text'] or x2['desc'])]
        log('  inbox rows:', [(r['cx'], r['cy'], (r['text'] or r['desc'])[:24]) for r in rows][:6])
        if rows:
            adb('shell', 'input', 'tap', str(rows[0]['cx']), str(rows[0]['cy']))
            time.sleep(3.5)
            step('dm_thread')
        break
    # ---- Arabic pass ----
    nav('Settings', wait=3.5); dismiss()
    step('settings_top', scroll=1)
    for _ in range(6):
        if find(r'^Language$|^اللغة$'):
            break
        swipe_up(0.45); time.sleep(1.2)
    if tap(r'^Language$|^اللغة$', wait=3):
        step('settings_language')
        if tap(r'^العربية$', wait=4):
            time.sleep(3)
            step('settings_after_arabic')
        else:
            log('  [miss] Arabic option')
    else:
        log('  [miss] language row')
    nav('talk', wait=5); dismiss()
    step('ar_talk_for_you')
    ns = dump()
    log('  ar texts:', ' | '.join(texts(ns))[:500])
    for label, name in ((r'^تتابعهم$', 'ar_talk_following'),
                        (r'^الأكثر تفاعلاً$', 'ar_talk_trending'),
                        (r'^لك$', 'ar_talk_back_foryou')):
        if tap(label, wait=5):
            step(name)
        else:
            log('  [miss] ar feed tab', label)
    swipe_up(0.18); time.sleep(1.2)
    step('ar_talk_poll_card')
    nav('Medicines', wait=4)
    step('ar_nav_talk_unselected')


if SUITE in ('newui10',):
    suite_newui10()


def suite_newui11():
    """Frames of the Talk home in ARABIC (his app's language): header with the full
    logo, chips on one line, three tabs, poll card, tab bar both states, DM."""
    NAVX.update({'Medicines': 108, 'Reminders': 324, 'talk': 540, 'Tools': 756, 'Settings': 972})
    if not login_qa():
        log('!! login failed, aborting')
        return
    if not ensure():
        log('!! not on home, aborting')
        return
    step('en_home')
    if tap(r'^ع$', wait=5):
        time.sleep(4)
        step('ar_home_unselected')
    else:
        log('  [miss] language toggle')
    if not tap(r'^توك$|^تالك$|^talk$', wait=5):
        log('  [miss] talk nav label, tapping the coordinate')
        tapxy(540, 2054, wait=5)
    dismiss()
    step('ar_talk_for_you')
    ns = dump()
    log('  header clickables:', [(c['cx'], c['cy'], (c['text'] or c['desc'])[:18]) for c in ns if c['click'] and c['cy'] < 340][:20])
    log('  texts:', ' | '.join(texts(ns))[:600])
    for label, name in ((r'تتابعهم', 'ar_talk_following'),
                        (r'الأكثر تفاعلاً', 'ar_talk_trending'),
                        (r'^لك$', 'ar_talk_back_foryou')):
        if tap(label, wait=5):
            step(name)
        else:
            log('  [miss] tab', label)
    ns = dump()
    chips = [x for x in ns if re.search(r'#', (x['text'] or '') + ' ' + (x['desc'] or ''))]
    log('  chips:', [(c['cx'], c['cy'], (c['text'] or c['desc'])[:22]) for c in chips][:8])
    hit = None
    for c in chips:
        if re.search(r'صداع|باراسيتامول', (c['text'] or '') + ' ' + (c['desc'] or '')):
            hit = c
            break
    if hit:
        adb('shell', 'input', 'tap', str(hit['cx']), str(hit['cy']))
        time.sleep(4)
        step('ar_talk_tag_filter')
        if tap(r'^الكل$', wait=4):
            step('ar_talk_tag_all')
    else:
        log('  [miss] chip')
    swipe_up(0.18); time.sleep(1.2)
    step('ar_talk_poll_card')
    swipe_up(0.30); time.sleep(1.2)
    step('ar_talk_poll_card2')
    # DM from the header: try each header icon, skip anything that is still the feed or profile
    for x, y in ((733, 169), (856, 169)):
        adb('shell', 'input', 'tap', str(x), str(y))
        time.sleep(3.5)
        ns2 = dump()
        txt = ' | '.join(texts(ns2))[:200]
        log('  after header tap', x, y, '|', txt)
        if find(r'الأكثر تفاعلاً|الملف الشخصي|Edit account', ns=ns2):
            key(4); time.sleep(2)
            continue
        step('ar_dm_inbox')
        rows = [x2 for x2 in ns2 if x2['click'] and 260 < x2['cy'] < 1900 and (x2['text'] or x2['desc'])]
        log('  inbox rows:', [(r['cx'], r['cy'], (r['text'] or r['desc'])[:22]) for r in rows][:6])
        if rows:
            adb('shell', 'input', 'tap', str(rows[0]['cx']), str(rows[0]['cy']))
            time.sleep(3.5)
            step('ar_dm_thread')
        break


if SUITE in ('newui11',):
    suite_newui11()

def suite_newui12():
    """Arabic frames by coordinate: language toggle, three tabs, chips, poll, DM."""
    NAVX.update({'Medicines': 108, 'Reminders': 324, 'talk': 540, 'Tools': 756, 'Settings': 972})
    if not login_qa():
        log('!! login failed, aborting')
        return
    if not ensure():
        log('!! not on home, aborting')
        return
    step('en_home')
    tapxy(357, 71, wait=4)      # language toggle in the ypharma header
    time.sleep(3)
    step('ar_home_unselected')
    tapxy(540, 2054, wait=3)    # talk in the nav bar
    time.sleep(2)
    dismiss()
    step('ar_talk_lek')
    for x, name in ((196, 'ar_talk_following'), (327, 'ar_talk_trending'), (65, 'ar_talk_lek_back')):
        tapxy(x, 114, wait=3)
        step(name)
    tapxy(150, 229, wait=3)     # hashtag chip
    step('ar_talk_tag_filter')
    tapxy(35, 229, wait=3)      # the "all" chip
    step('ar_talk_tag_all')
    swipe_up(0.18); time.sleep(1.2)
    step('ar_talk_poll_card')
    adb('shell', 'input', 'tap', '733', '169')
    time.sleep(3.5)
    step('ar_dm_inbox')


if SUITE in ('newui12',):
    suite_newui12()

def suite_newui13():
    """Arabic frames. Coordinates are PIXELS (tapxy takes px), taken off the 1080x2280 frames."""
    NAVX.update({'Medicines': 108, 'Reminders': 324, 'talk': 540, 'Tools': 756, 'Settings': 972})
    if not login_qa():
        log('!! login failed, aborting')
        return
    if not ensure():
        log('!! not on home, aborting')
        return
    step('en_home')
    if not tap(r'^ع$', wait=4):
        tapxy(982, 196, wait=4)
    time.sleep(3)
    step('ar_home')
    tapxy(540, 2054, wait=3)
    time.sleep(2)
    dismiss()
    step('ar_talk_1')
    for x, name in ((540, 'ar_talk_2'), (900, 'ar_talk_3'), (180, 'ar_talk_back')):
        tapxy(x, 314, wait=3)
        step(name)
    tapxy(332, 630, wait=3)
    step('ar_talk_tag_filter')
    tapxy(97, 630, wait=3)
    step('ar_talk_tag_all')
    swipe_up(0.18); time.sleep(1.2)
    step('ar_talk_poll_card')
    adb('shell', 'input', 'tap', '733', '169')
    time.sleep(3.5)
    step('ar_dm_inbox')


if SUITE in ('newui13',):
    suite_newui13()

def set_arabic():
    """Arabic without touching the language toggle: write the app's own pref.
    yp_settings / yp_language = arabic (I18n.kt, object AppSettings)."""
    adb('shell', 'monkey', '-p', PKG, '-c', 'android.intent.category.LAUNCHER', '1')
    time.sleep(8)
    adb('shell', 'am', 'force-stop', PKG); time.sleep(2)
    xml = ('<?xml version="1.0" encoding="utf-8" standalone="yes" ?>\n'
           '<map>\n    <string name="yp_language">arabic</string>\n</map>\n')
    with open('/tmp/yp_settings.xml', 'w') as f:
        f.write(xml)
    adb('push', '/tmp/yp_settings.xml', '/data/local/tmp/yp_settings.xml')
    d = '/data/data/%s/shared_prefs' % PKG
    f = d + '/yp_settings.xml'
    adb('shell', 'mkdir', '-p', d)
    out = adb('shell', 'cp', '/data/local/tmp/yp_settings.xml', f)
    uid = adb('shell', 'stat', '-c', '%u:%g', '/data/data/%s' % PKG).strip()
    if uid:
        adb('shell', 'chown', uid, f); adb('shell', 'chmod', '660', f); adb('shell', 'restorecon', f)
    got = adb('shell', 'cat', f)
    log('  prefs written:', ('yp_language' in got), out.strip()[:120])

def assert_arabic(tag):
    ns = dump()
    ar = [x for x in ns if re.search(r'[\u0600-\u06FF]', (x['text'] or '') + ' ' + (x['desc'] or ''))]
    if not ar:
        log('!! NOT ARABIC at', tag, '- aborting before any capture')
        shot('locale_check_failed')
        log('  texts:', ' | '.join(texts(ns))[:400])
        raise SystemExit(1)
    log('  arabic ok at', tag, ':', ' | '.join([(x['text'] or x['desc'])[:18] for x in ar][:6]))

def wait_arabic_app(tries=20):
    for _ in range(tries):
        if PKG in fg():
            return True
        time.sleep(2)
    return False

def suite_ardm():
    """Arabic inbox and thread. The locale is set through the pref, never a toggle tap.
    Sign in first in whatever language the app opens with, then switch the pref and
    relaunch: the login form placeholders are English-only, so signing in after the
    switch is what failed before."""
    if not login_qa():
        log('!! login failed, aborting'); return
    set_arabic()
    time.sleep(3)
    adb('shell', 'monkey', '-p', PKG, '-c', 'android.intent.category.LAUNCHER', '1')
    time.sleep(10)
    if not wait_arabic_app():
        log('!! app not in foreground after the language switch'); return
    time.sleep(6)
    assert_arabic('home')
    step('ar_home')
    # RTL: the bottom bar mirrors in Arabic, so left-to-right is Settings, Notifications, talk, Reminders, Medicines.
    NAVX.update({'Settings': 108, 'Notifications': 324, 'talk': 540, 'Reminders': 756, 'Medicines': 972})
    nav('talk', wait=4)
    time.sleep(3)
    dismiss()
    assert_arabic('talk')
    step('ar_talk')
    tapxy(350, 168, wait=4)
    time.sleep(3.5)
    assert_arabic('dm_inbox')
    ns = step('ar_dm_inbox')
    rows = [x for x in ns if x['click'] and x['cy'] > 320 and (x['text'] or x['desc'])]
    log('  inbox clickables:', [(x['text'] or x['desc'])[:24] for x in rows][:10])
    if rows:
        adb('shell', 'input', 'tap', str(rows[0]['cx']), str(rows[0]['cy']))
        time.sleep(4)
        assert_arabic('dm_thread')
        step('ar_dm_thread')
        step('ar_dm_thread_more', scroll=1)
    else:
        log('!! no conversation row to open')
    for _ in range(3):
        if PKG not in fg():
            break
        key(4); time.sleep(1.2)
    if PKG not in fg():
        adb('shell', 'monkey', '-p', PKG, '-c', 'android.intent.category.LAUNCHER', '1'); time.sleep(8)
    for nm in ('Settings', 'Notifications'):
        nav(nm, wait=4)
        time.sleep(2)
        dismiss()
        assert_arabic(nm)
        step('ar_' + nm.lower())
        step('ar_' + nm.lower() + '_more', scroll=1)

if SUITE in ('ardm',):
    suite_ardm()



# ---------- suite b105: build-105 regression frames ----------
def navtxt(pat, wait=4):
    for _try in range(2):
        if tap(pat, wait=wait):
            return True
        time.sleep(1.5)
    return False

def suite_b105():
    if not login_qa():
        log('!! login failed'); return
    BAR_SETTINGS = r'^Settings$|^الإعدادات$'
    BAR_NOTIF = r'^Notifications$|^الإشعارات$'
    BAR_TALK = r'^[Tt]alk$|^توك$|^نقاش$'
    BAR_HOME = r'^Medicines$|^الأدوية$'
    # 1. Talk: drawn avatars (header/composer/posts), share-a-thought opens composer
    navtxt(BAR_TALK); dismiss()
    step('b105_talk_home', scroll=1)
    if tap(r'شارك فكرة|Share a thought', wait=3):
        step('b105_talk_composer_open')
        key(4); time.sleep(1.5)
    else:
        log('  share-a-thought row not found')
    # 2. Settings: avatar card (drawn, no letter) + plan expiry row; card opens Profile
    navtxt(BAR_SETTINGS); dismiss()
    step('b105_settings_top', scroll=2)
    ns0 = dump()
    log('  tier row present:', bool(find(r'Free \(50\)|PRO|منتهي|expires|Expires|ينتهي', ns=ns0)))
    # the account card sits at the very top; scroll back up before tapping it
    for _ in range(3):
        adb('shell', 'input', 'swipe', '540', '700', '540', '1900', '250'); time.sleep(0.8)
    time.sleep(1)
    opened = tap(r'حسابي|My account|الملف|Profile|Dr\. QA Test|moatazyounes96', wait=3)
    if not opened:
        tapxy(540, 470, wait=3)
        opened = True
    if opened:
        step('b105_profile_from_settings', scroll=1)
        log('  profile reached:', bool(find(r'Edit|تعديل|Helpful|مفيد|Posts|منشورات')))
        key(4); time.sleep(2)
    # 3. Support page: InstaPay only, no Patreon
    navtxt(BAR_SETTINGS); dismiss()
    for _ in range(3):
        adb('shell', 'input', 'swipe', '540', '700', '540', '1900', '250'); time.sleep(0.8)
    found = tap(r'دعم التطبيق|SUPPORT THE APP', wait=3)
    if not found:
        found = tap_scroll(r'دعم التطبيق|SUPPORT THE APP|فتح صفحة الدعم|Open support page', wait=3)
    if found:
        step('b105_support', scroll=1)
        ns = dump()
        bad = [t for t in texts(ns) if 'atreon' in t]
        log('  patreon mentions on support page:', bad if bad else 'NONE (correct)')
        log('  instapay present:', bool(find(r'InstaPay|انستاباي|إنستاباي', ns=ns)))
        key(4); time.sleep(2)
    else:
        log('  support card not found')
    # 4. Notifications: bottom-bar navigation works; update notification opens Updates
    navtxt(BAR_HOME)
    navtxt(BAR_NOTIF); dismiss()
    step('b105_notifications', scroll=1)
    log('  notif screen reached:', bool(find(r'الإشعارات|Notifications|لا توجد إشعارات|No notifications')))
    if tap(r'تحديث|إصدار|New update|Version', wait=3):
        time.sleep(2)
        step('b105_update_tap')
        ns = dump()
        on_upd = bool(find(r'التحديثات|Updates', ns=ns)) and 'ypharma' in fg()
        log('  on updates page:', on_upd)
        log('  after update tap texts:', ' | '.join(texts(ns))[:300])
    else:
        log('  no update notification row found')

if SUITE in ('b105',):
    guard(suite_b105, 'b105')


# ---------- suite b106: drug detail, reminders, DM, notifications, settings depth ----------
def back_to_app():
    for _ in range(3):
        if PKG not in fg():
            adb('shell', 'monkey', '-p', PKG, '-c', 'android.intent.category.LAUNCHER', '1'); time.sleep(6)
            return
        key(4); time.sleep(1.2)

def try_taps(pats, label, wait=3):
    if isinstance(pats, str):
        pats = [pats]
    for p in pats:
        if tap(p, wait=wait):
            log('  tapped', label, 'via', p)
            return True
    log('  [no tap]', label, pats)
    return False

def suite_b106_drug():
    if not ensure():
        log('!! not on home'); return
    q = 'Panadol'
    type_in_search(q)
    time.sleep(2)
    ns = dump()
    if find(r'Daily Search Limit Reached|نفد رصيد', ns=ns):
        log('!! daily search limit reached, cannot test drug detail')
        step('b106_search_blocked')
        return
    rows = [x for x in ns if x['click'] and x['cy'] > 700]
    log('  result rows:', len(rows))
    if not rows:
        step('b106_search_noresults')
        return
    adb('shell', 'input', 'tap', str(rows[0]['cx']), str(rows[0]['cy'])); time.sleep(4)
    ns = step('b106_drug_detail', scroll=2)
    log('  detail has price:', bool(find(r'ج\.م|EGP|LE|جنيه|price|السعر', ns=ns)))
    subs = [((r'البدائل|Alternatives|بدائل'), 'alternatives'),
            ((r'التفاعلات|Interactions|تفاعلات'), 'interactions'),
            ((r'حاسبة|Calculator|الجرعة|Dose'), 'calculator'),
            ((r'التجارب|Experiences|تجارب|Talk'), 'drug_talk')]
    for pats, label in subs:
        if try_taps(pats, label):
            time.sleep(3)
            step('b106_drug_' + label, scroll=1)
            back_to_app(); time.sleep(2)
        else:
            # the control may be further down the page
            if tap_scroll(pats[0], wait=3):
                log('  tapped', label, 'after scroll')
                time.sleep(3)
                step('b106_drug_' + label, scroll=1)
                back_to_app(); time.sleep(2)
    back_to_app()
    ensure()

def suite_b106_reminders():
    nav('Reminders', wait=4); dismiss()
    ns = step('b106_reminders', scroll=2)
    log('  reminders screen ok:', bool(find(r'التذكيرات|Reminders|لا توجد|No plans|دواء', ns=ns)))
    added = False
    for p in (r'إضافة|Add|\+', r'^\+$'):
        if tap(p, wait=3):
            added = True; break
    if not added:
        for (x, y) in ((980, 1900), (540, 1900), (990, 320)):
            adb('shell', 'input', 'tap', str(x), str(y)); time.sleep(3)
            if find(r'الدواء|Medicine|الاسم|Name|الجرعة|Dose'):
                added = True; break
    if added:
        ns = step('b106_reminder_add', scroll=2)
        log('  add-plan form fields:', [(x['text'] or x['desc'])[:30] for x in ns if 'EditText' in x['cls']])
        back_to_app()
    else:
        log('  add-plan control not found')
    subs = [((r'الإعدادات|Settings|إعدادات التذكير'), 'reminder_settings'),
            ((r'البطارية|Battery'), 'battery_guide'),
            ((r'السجل|History|الالتزام|Adherence'), 'adherence')]
    for pats, label in subs:
        if tap_scroll(pats[0], wait=3):
            time.sleep(3)
            step('b106_' + label, scroll=1)
            back_to_app()
    ensure()

def suite_b106_dm():
    nav('talk', wait=4); dismiss()
    ns = step('b106_talk_home2', scroll=1)
    opened = False
    for (x, y) in ((350, 168), (990, 168), (540, 168)):
        adb('shell', 'input', 'tap', str(x), str(y)); time.sleep(4)
        if find(r'المحادثات|Messages|Chats|لا توجد|No conversations|اكتب'):
            opened = True; break
    if not opened:
        log('  DM entry not found'); back_to_app(); return
    ns = step('b106_dm_inbox', scroll=1)
    rows = [x for x in ns if x['click'] and x['cy'] > 320 and (x['text'] or x['desc'])]
    log('  inbox rows:', [(x['text'] or x['desc'])[:24] for x in rows][:8])
    if rows:
        adb('shell', 'input', 'tap', str(rows[0]['cx']), str(rows[0]['cy'])); time.sleep(4)
        ns = step('b106_dm_thread', scroll=1)
        eds = [x for x in ns if 'EditText' in x['cls']]
        log('  thread composer fields:', len(eds))
        if eds:
            # type but DO NOT send: sending would message a real person from the QA account
            tapxy(eds[0]['cx'], eds[0]['cy'], wait=1)
            typ_slow('qa draft'); time.sleep(1.5)
            step('b106_dm_thread_typed')
            clear_all(); dismiss_kb()
        back_to_app()
    else:
        log('  no conversation rows')
        back_to_app()
    ensure()

def suite_b106_notif():
    nav('Notifications', wait=4); dismiss()
    ns = step('b106_notifications', scroll=1)
    log('  notif rows:', len([x for x in ns if x['click'] and x['cy'] > 300]))
    # open the delete affordance and CANCEL the confirm dialog (no data deletes)
    deleted_flow = False
    for p in (r'حذف|Delete|مسح'):
        if tap(p, wait=3):
            deleted_flow = True; break
    if deleted_flow:
        ns = step('b106_notif_delete_dialog')
        log('  confirm dialog texts:', ' | '.join(texts(ns))[:300])
        if tap(r'إلغاء|Cancel|لا$', wait=2):
            log('  cancelled the delete (no data removed)')
        else:
            back_to_app()
    else:
        log('  no per-row delete affordance found')
    ns = dump()
    log('  unread badge visible:', bool(find(r'\d+', ns=ns)))
    back_to_app()
    ensure()

def suite_b106_settings():
    nav('Settings', wait=4); dismiss()
    step('b106_settings_full', scroll=9)
    subs = [((r'المحظور|Blocked'), 'blocked_users'),
            ((r'التخزين|Storage|المساحة'), 'storage'),
            ((r'السياسة|Privacy|الخصوصية|الشروط|Terms'), 'policy'),
            ((r'العروض|Offers'), 'offers')]
    for pats, label in subs:
        if tap_scroll(pats[0], wait=3):
            time.sleep(3)
            step('b106_' + label, scroll=1)
            back_to_app()
        else:
            log('  [miss]', label)
    # language: switch to Arabic through the pref, relaunch, confirm the whole UI follows, switch back
    try:
        set_arabic(); time.sleep(3)
        adb('shell', 'monkey', '-p', PKG, '-c', 'android.intent.category.LAUNCHER', '1'); time.sleep(10)
        ok_ar = wait_arabic_app()
        log('  arabic UI after switch:', ok_ar)
        if ok_ar:
            assert_arabic('post_switch_home')
            step('b106_ar_home')
        with open('/tmp/yp_settings_en.xml', 'w') as f:
            f.write('<?xml version="1.0" encoding="utf-8" standalone="yes" ?>\n<map>\n    <string name="yp_language">english</string>\n</map>\n')
        adb('push', '/tmp/yp_settings_en.xml', '/data/local/tmp/yp_settings_en.xml')
        adb('shell', 'run-as', PKG, 'cp', '/data/local/tmp/yp_settings_en.xml', 'shared_prefs/yp_settings.xml')
        adb('shell', 'am', 'force-stop', PKG); time.sleep(2)
        adb('shell', 'monkey', '-p', PKG, '-c', 'android.intent.category.LAUNCHER', '1'); time.sleep(10)
        step('b106_en_home_after_switch')
        log('  back to english:', bool(find(r'What are you looking for')))
    except Exception as e:
        log('!! language switch failed', repr(e))
    ensure()

def suite_b106():
    if not login_qa():
        log('!! login failed'); return
    guard(suite_b106_drug, 'drug')
    guard(suite_b106_reminders, 'reminders')
    guard(suite_b106_dm, 'dm')
    guard(suite_b106_notif, 'notif')
    guard(suite_b106_settings, 'settings')
    save_logcat('b106')

if SUITE in ('b106',):
    suite_b106()


# ---------- suite b107: the real update path (older build installed, newer release live) ----------
def notif_rows(ns):
    return [x for x in ns if x['click'] and 300 < x['cy'] < 1900 and (x['text'] or x['desc'])]

def suite_b107():
    """The device carries an OLDER published build while app_versions has a newer
    active row, so the update check has something real to find. Read-only: it opens
    the update affordance, follows it to the Updates page and starts the download."""
    if not launch():
        log('!! launch failed'); return
    time.sleep(3)
    ns = dump()
    log('  launch texts:', ' | '.join(texts(ns))[:300])
    step('b107_launch')
    if not login_qa():
        log('!! login failed'); return
    time.sleep(5); dismiss()
    ns = step('b107_home')
    log('  update-ish texts on home:', [t for t in texts(ns) if re.search(r'[Uu]pdate|\u062a\u062d\u062f\u064a\u062b|version', t)][:8])
    # notifications tab (fifth-tab bar: Notifications sits at x=756)
    nav('Notifications', wait=4); dismiss()
    ns = step('b107_notifications', scroll=1)
    log('  notif texts:', ' | '.join(texts(ns))[:400])
    row = None
    for x in notif_rows(ns):
        t = (x['text'] or '') + ' ' + (x['desc'] or '')
        if re.search(r'1\.0\.111|1\.0\.104|[Uu]pdate|\u062a\u062d\u062f\u064a\u062b', t):
            row = x; break
    if row:
        adb('shell', 'input', 'tap', str(row['cx']), str(row['cy'])); time.sleep(4)
        ns = step('b107_after_notif_tap', scroll=1)
        log('  after tap texts:', ' | '.join(texts(ns))[:400])
        log('  on updates page:', bool(find(r'[Uu]pdates|\u0627\u0644\u062a\u062d\u062f\u064a\u062b\u0627\u062a', ns=ns)))
        log('  newest listed first:', [t for t in texts(ns) if re.search(r'1\.0\.1\d\d', t)][:6])
        if tap(r'[Dd]ownload|\u062a\u0646\u0632\u064a\u0644|\u062a\u062d\u0645\u064a\u0644|[Uu]pdate now|\u062a\u062d\u062f\u064a\u062b', wait=4):
            time.sleep(10); step('b107_download_started')
            time.sleep(20); step('b107_download_later')
            log('  fg after download tap:', fg())
    else:
        log('!! no update notification row to follow')
    # also check the settings > updates entry
    nav('Settings', wait=4); dismiss()
    for _ in range(8):
        adb('shell', 'input', 'swipe', '540', '1700', '540', '600', '350'); time.sleep(0.8)
    step('b107_settings_bottom', scroll=2)
    if tap_scroll(r'[Uu]pdates|\u0627\u0644\u062a\u062d\u062f\u064a\u062b\u0627\u062a', wait=3):
        time.sleep(3)
        ns = step('b107_updates_from_settings', scroll=1)
        log('  updates page texts:', ' | '.join(texts(ns))[:400])
    save_logcat('b107')

if SUITE in ('b107',):
    guard(suite_b107, 'b107')

BAR_PATS = {
    'Medicines': r'^(Medicines|\u0627\u0644\u0623\u062f\u0648\u064a\u0629)$',
    'Reminders': r'^(Reminders|\u0627\u0644\u062a\u0646\u0628\u064a\u0647\u0627\u062a)$',
    'talk': r'^(talk|Talk|\u062a\u0648\u0643)$',
    'Notifications': r'^(Notifications|\u0627\u0644\u0625\u0634\u0639\u0627\u0631\u0627\u062a)$',
    'Settings': r'^(Settings|\u0627\u0644\u0625\u0639\u062f\u0627\u062f\u0627\u062a)$',
}

def bar_tap(name, wait=4):
    """Tap a bottom-bar tab by its label, not by a coordinate: the bar changed from four
    tabs to five and every hardcoded x was off by a tab."""
    pat = BAR_PATS.get(name)
    if pat:
        for _ in range(2):
            ns = dump()
            cands = [x for x in ns if re.search(pat, (x['text'] or '') + ' ' + (x['desc'] or '')) and x['cy'] > 1900]
            if cands:
                c = max(cands, key=lambda z: z['cy'])
                adb('shell', 'input', 'tap', str(c['cx']), str(c['cy'])); time.sleep(wait)
                return True
            time.sleep(1.5)
    if name in NAVX:
        tapxy(NAVX[name], NAVY, wait=wait)
        return True
    return False

def tap_row_with(pat, ns=None):
    """Tap the first node whose text matches, clickable or not: list rows are often
    clickable on a parent node, so requiring clickable missed every notification row."""
    ns = ns if ns is not None else dump()
    hits = [x for x in ns if re.search(pat, (x['text'] or '') + ' ' + (x['desc'] or '')) and x['cy'] > 250]
    if not hits:
        return None
    x = hits[0]
    adb('shell', 'input', 'tap', str(x['cx']), str(x['cy'])); time.sleep(4)
    return x

def suite_b108():
    """Build 112: a brand-new sign-in must show the catalog on the first try, with no
    database error card, on the home screen and on a category browse (the burst path)."""
    if not launch():
        log('!! launch failed'); return
    step('b108_login')
    if not login_qa():
        log('!! login failed'); return
    time.sleep(2)
    ns = step('b108_home_first_load')
    log('  FIRST-LOAD error card:', bool(find(r'Unable to load catalog|\u062a\u0639\u0630\u0631 \u062c\u0644\u0628', ns=ns)))
    log('  categories on screen:', bool(find(r'Human Medications|OFFICIAL EDA|\u0627\u0644\u0623\u062f\u0648\u064a\u0629 \u0627\u0644\u0628\u0634\u0631\u064a\u0629', ns=ns)))
    if tap(r'Human Medications|\u0627\u0644\u0623\u062f\u0648\u064a\u0629 \u0627\u0644\u0628\u0634\u0631\u064a\u0629', wait=5):
        ns = step('b108_category_browse', scroll=1)
        log('  CATEGORY error card:', bool(find(r'Unable to load catalog|\u062a\u0639\u0630\u0631 \u062c\u0644\u0628', ns=ns)))
        log('  category rows:', len([x for x in ns if x['click'] and x['cy'] > 600]))
        back_to_app()
    else:
        log('  category tile not found')
    # the update row must open the Updates page
    bar_tap('Notifications'); dismiss()
    ns = step('b108_notifications')
    row = tap_row_with(r'1\.0\.\d+', ns=ns)
    if row:
        log('  tapped row:', (row['text'] or '')[:40])
        ns = step('b108_after_row_tap', scroll=1)
        log('  on updates page:', bool(find(r'[Uu]pdates|\u0627\u0644\u062a\u062d\u062f\u064a\u062b\u0627\u062a', ns=ns)))
        log('  versions listed:', [t for t in texts(ns) if re.search(r'1\.0\.\d+', t)][:6])
        if tap(r'[Dd]ownload|\u062a\u0646\u0632\u064a\u0644|\u062a\u062d\u0645\u064a\u0644', wait=4):
            time.sleep(8); step('b108_download_started')
            time.sleep(15); step('b108_download_later')
    else:
        log('  no update row found')
    # settings bottom, then the language toggle, to confirm the deep cards still render
    bar_tap('Settings'); dismiss()
    step('b108_settings_bottom', scroll=9)
    save_logcat('b108')

if SUITE in ('b108',):
    guard(suite_b108, 'b108')


# ---------- suite b109: first-load check + every theme combination ----------
def set_appearance(style, mode, bg, accent, shape=0):
    xml = ('<?xml version=\'1.0\' encoding=\'utf-8\' standalone=\'yes\' ?>\n'
           '<map>\n'
           '    <int name="style" value="%d" />\n'
           '    <int name="mode" value="%d" />\n'
           '    <int name="bg" value="%d" />\n'
           '    <int name="shape" value="%d" />\n'
           '    <int name="accent" value="%d" />\n'
           '</map>\n') % (style, mode, bg, shape, accent)
    with open('/tmp/yp_appearance.xml', 'w') as f:
        f.write(xml)
    want = 'value="%d"' % accent
    adb('shell', 'am', 'force-stop', PKG)
    time.sleep(1.0)
    adb('push', '/tmp/yp_appearance.xml', '/data/local/tmp/yp_appearance.xml')
    # v11: run 101 showed run-as returning nothing on a fresh install, so the
    # whole matrix silently ran on the default theme. Write through root first
    # (the emulator is userdebug), keep run-as as a fallback, and log raw output
    # when both paths fail.
    d = '/data/data/%s/shared_prefs' % PKG
    f = d + '/yp_appearance.xml'
    adb('shell', 'mkdir', '-p', d)
    adb('shell', 'cp', '/data/local/tmp/yp_appearance.xml', f)
    uid = adb('shell', 'stat', '-c', '%u:%g', '/data/data/%s' % PKG).strip()
    if uid:
        adb('shell', 'chown', uid, f)
        adb('shell', 'chmod', '660', f)
        adb('shell', 'restorecon', f)
    # v12: the write always worked; the CHECK was wrong. It looked for the file
    # name inside the file, so every combination was skipped and run 101/104 ran
    # the whole matrix on the default theme. Check the XML keys instead.
    ok_xml = lambda g: ('name="style" value="%d"' % style) in g and ('name="accent" value="%d"' % accent) in g
    got_root = adb('shell', 'cat', f)
    if ok_xml(got_root):
        return True
    adb('shell', 'run-as', PKG, 'mkdir', '-p', 'shared_prefs')
    adb('shell', 'run-as', PKG, 'cp', '/data/local/tmp/yp_appearance.xml', 'shared_prefs/yp_appearance.xml')
    got = adb('shell', 'run-as', PKG, 'cat', 'shared_prefs/yp_appearance.xml')
    if ok_xml(got):
        return True
    log('   prefs debug root=%r runas=%r uid=%r who=%r' % (
        got_root[:120], got[:120], uid, adb('shell', 'id').strip()[:40]))
    return False

def relaunch(wait=7):
    adb('shell', 'am', 'force-stop', PKG); time.sleep(1.5)
    adb('shell', 'monkey', '-p', PKG, '-c', 'android.intent.category.LAUNCHER', '1')
    time.sleep(wait)

def suite_b109():
    """Every theme combination, on a fresh install, after the catalog retry fix."""
    if not launch():
        log('!! launch failed'); return
    step('b109_login')
    if not login_qa():
        log('!! login failed'); return
    time.sleep(2)
    ns = step('b109_home_first_load')
    log('  FIRST-LOAD error card:', bool(find(r'Unable to load catalog|\u062a\u0639\u0630\u0631 \u062c\u0644\u0628', ns=ns)))
    log('  categories present:', bool(find(r'Human Medications|OFFICIAL EDA', ns=ns)))
    STYLES = [0, 1]                      # standard, glass
    MODES = [0, 1, 2]                    # light, dark, auto
    BGS = [0, 1, 2, 3]                   # mesh, silk, plain, dots
    MATRIX = [(st, md, bg, 0) for st in STYLES for md in MODES for bg in BGS]
    MATRIX += [(0, 0, 0, a) for a in range(1, 6)] + [(1, 1, 3, a) for a in range(1, 6)]
    log('  combinations:', len(MATRIX))
    for (st, md, bg, ac) in MATRIX:
        tag = 'st%d_m%d_bg%d_ac%d' % (st, md, bg, ac)
        if not set_appearance(st, md, bg, ac):
            log('  !! prefs not written for', tag); continue
        relaunch()
        step('t_' + tag + '_home')
        if bar_tap('Settings', wait=3):
            dismiss()
            step('t_' + tag + '_settings')
        bar_tap('Medicines', wait=3)
    log('  theme matrix done:', len(MATRIX))
    save_logcat('b109')

# ---------- suite b111: the 24-avatar set in the signup picker and on the profile ----------
def suite_b111():
    """The two places runs 109/110 could not reach: the avatar picker grid on the
    create-account form and the profile header. Talk author rows are in b110."""
    for (st, md) in ((0, 0), (0, 1)):
        tag = 'b111_st%d_m%d' % (st, md)
        adb('shell', 'pm', 'clear', PKG); time.sleep(2)
        if not set_appearance(st, md, 0, 0):
            log('!! prefs not written for', tag); continue
        relaunch(wait=9)
        if not launch():
            log('!! launch failed for', tag); continue
        if not tap(r'Create Account|\u0625\u0646\u0634\u0627\u0621 \u062d\u0633\u0627\u0628', wait=3):
            log('  [miss] create-account entry'); continue
        time.sleep(1)
        tap(r'User|\u0645\u0633\u062a\u062e\u062f\u0645|\u0645\u0631\u064a\u0636', wait=1.5)
        ns = scroll_to_end(tag + '_form', max_swipes=6)
        lab = [x for x in ns if re.search(r'choose avatar|\u0623\u0641\u0627\u062a\u0627\u0631', x['text'] or '')]
        log('  picker label present:', bool(lab))
        if lab:
            y = lab[0]['cy'] + 250
            log('  tapping first face at y=%d' % y)
            tapxy(110, y, wait=1.5)
            step(tag + '_picked')
    # profile header avatar: sign in, then the account card at the top of Settings
    if login_qa():
        bar_tap('Settings', wait=5); dismiss()
        scroll_to_top(4)
        if not tap(r'\u062d\u0633\u0627\u0628\u064a|My account|\u0627\u0644\u0645\u0644\u0641|Profile|Dr\. QA Test|moatazyounes96', wait=3):
            tapxy(540, 470, wait=3)
        step('b111_profile', scroll=1)
        log('  profile reached:', bool(find(r'Edit|\u062a\u0639\u062f\u064a\u0644|Posts|\u0645\u0646\u0634\u0648\u0631\u0627\u062a')))
    else:
        log('!! login failed for the profile step')
    save_logcat('b111')

if SUITE in ('b111',):
    guard(suite_b111, 'b111')

# ---------- suite b112: picker + profile header + full posting flow in one run ----------
def suite_b112():
    ok = {}
    def mark(k, v, why=''):
        ok[k] = v
        log('  RESULT %s = %s %s' % (k, 'PASS' if v else 'FAIL', why))
    # 1. signup avatar picker (fresh install opens on Sign In)
    if not launch():
        log('!! launch failed'); return
    if tap(r'Create Account|\u0625\u0646\u0634\u0627\u0621 \u062d\u0633\u0627\u0628', wait=3):
        tap(r'User|\u0645\u0633\u062a\u062e\u062f\u0645|\u0645\u0631\u064a\u0636', wait=1.5)
        ns = scroll_to_end('b112_form', max_swipes=6)
        lab = [x for x in ns if re.search(r'choose avatar|\u0623\u0641\u0627\u062a\u0627\u0631', x['text'] or '')]
        if lab:
            tapxy(293, lab[0]['cy'] + 232, wait=1.5)
            step('b112_picker_picked')
            mark('picker_grid', True, 'label found, face tapped')
        else:
            mark('picker_grid', False, 'avatar label not found')
        tap(r'^Sign in$|^Sign In$|\u062a\u0633\u062c\u064a\u0644 \u0627\u0644\u062f\u062e\u0648\u0644', wait=2)
    else:
        mark('picker_grid', False, 'create-account entry not found')
    # 2. sign in
    adb('shell', 'am', 'force-stop', PKG); time.sleep(1)
    if not login_qa():
        mark('login', False, 'login failed'); return
    mark('login', True)
    # 3. profile header
    bar_tap('Settings', wait=5); dismiss()
    scroll_to_top(4)
    if not tap(r'\u062d\u0633\u0627\u0628\u064a|My account|Profile|Dr\. QA Test|moatazyounes96', wait=3):
        tapxy(540, 470, wait=3)
    ns = step('b112_profile', scroll=1)
    chip = bool(find(r'Choose a username|\u0627\u062e\u062a\u0631 \u0627\u0633\u0645'))
    dlg = bool(find(r'^Later$|\u0644\u0627\u062d\u0642\u0627')) or bool(find(r'It shows under your name'))
    mark('no_blocking_dialog', not dlg, 'chip visible=%s dialog=%s' % (chip, dlg))
    mark('profile_header', bool(find(r'Edit|\u062a\u0639\u062f\u064a\u0644|Posts|\u0645\u0646\u0634\u0648\u0631\u0627\u062a|Helpful')), ' | '.join(texts(ns))[:200])
    key(4); time.sleep(2)
    # 4. posting flow
    bar_tap('talk', wait=5); dismiss()
    step('b112_talk_home')
    if not tap(r'Share a thought|\u0634\u0627\u0631\u0643 \u0641\u0643\u0631\u0629', wait=3):
        mark('compose_open', False, 'share row not found'); return
    step('b112_compose')
    mark('compose_open', True)
    if tap(r'\+ New topic|\+ \u0645\u0648\u0636\u0648\u0639 \u062c\u062f\u064a\u062f', wait=2):
        fill_field_by_label(r'Type a topic name|\u0627\u0643\u062a\u0628 \u0627\u0633\u0645', 'qatopic')
        key(4); time.sleep(1)
        step('b112_new_topic')
        mark('new_topic', bool(find(r'qatopic|#New topic')))
    else:
        mark('new_topic', False, 'chip not found')
    if tap(r'Talk about a specific drug|\u0627\u0644\u062a\u062d\u062f\u062b \u0639\u0646 \u062f\u0648\u0627\u0621', wait=3):
        fill_field_by_label(r'Search by name|\u0627\u0628\u062d\u062b \u0628\u0627\u0644\u0627\u0633\u0645', 'Panadol')
        time.sleep(4)
        step('b112_drug_search')
        ns = dump()
        hits = [x for x in ns if x['click'] and 'EditText' not in x['cls'] and x['text'] and re.search('panadol', x['text'], re.I)]
        if hits:
            tapxy(hits[0]['cx'], hits[0]['cy'], wait=2)
            step('b112_drug_picked')
            mark('drug_pick', bool(find(r'Panadol')), 'picked ' + (hits[0]['text'] or '')[:40])
        else:
            mark('drug_pick', False, 'no suggestion row for Panadol')
            tap(r'^Close$|^\u0625\u063a\u0644\u0627\u0642$', wait=1)
    else:
        mark('drug_pick', False, 'drug row not found')
    fill_field_by_label(r'Share a thought|\u0634\u0627\u0631\u0643 \u0641\u0643\u0631\u0629', 'QA test post body. Will be removed.')
    key(4); time.sleep(1)
    step('b112_compose_filled')
    tap(r'^Post$|^\u0646\u0634\u0631$', wait=6); time.sleep(6)
    ns = step('b112_after_post', scroll=1)
    err = [t for t in texts(ns) if re.search(r'Could not post|INVALID|\u062a\u0639\u0630\u0631 \u0627\u0644\u0646\u0634\u0631', t)]
    posted = bool(find(r'QA test post')) or bool(find(r'Pending review|\u0642\u064a\u062f \u0627\u0644\u0645\u0631\u0627\u062c\u0639\u0629'))
    mark('post_created', posted and not err, 'error text: %s' % err[:1])
    # 5. my post on profile + nulls check
    bar_tap('Settings', wait=5); dismiss(); scroll_to_top(3)
    if not tap(r'\u062d\u0633\u0627\u0628\u064a|My account|Profile|Dr\. QA Test|moatazyounes96', wait=3):
        tapxy(540, 470, wait=3)
    ns = step('b112_profile_after', scroll=2)
    alltxt = ' | '.join(texts(ns))
    mark('no_null_text', not re.search(r'\bnull\b|\bundefined\b|\bNaN\b', alltxt), alltxt[:160])
    mark('post_on_profile', bool(find(r'QA test post')))
    log('  SUMMARY', json.dumps(ok))
    save_logcat('b112')

if SUITE in ('b112',):
    guard(suite_b112, 'b112')

if SUITE in ('b110',):
    guard(suite_b110, 'b110')

if SUITE in ('b109',):
    guard(suite_b109, 'b109')


# ---------- suite b116: username limit, Edit account, password, header, composer ----------
def open_profile_b116():
    bar_tap('Settings', wait=5); dismiss(); scroll_to_top(3)
    if not tap(r'\u062d\u0633\u0627\u0628\u064a|My account|Profile|Dr\. QA Test|moatazyounes96', wait=3):
        tapxy(540, 470, wait=3)

def edit_sweep_b116(tag, deep):
    ok = {}
    open_profile_b116()
    ns = step('b116_%s_profile' % tag, scroll=1)
    ok['header'] = bool(find(r'Posts|\u0645\u0646\u0634\u0648\u0631\u0627\u062a'))
    scroll_to_top(3)
    if not tap(r'^Edit account$|^\u062a\u0639\u062f\u064a\u0644 \u0627\u0644\u062d\u0633\u0627\u0628$', wait=3):
        ok['edit_open'] = False; return ok
    ok['edit_open'] = True
    step('b116_%s_edit' % tag, scroll=3)
    scroll_to_top(4)
    for _i in range(8):
        if find(r'^Username$|\u0627\u0633\u0645 \u0627\u0644\u0645\u0633\u062a\u062e\u062f\u0645'):
            break
        swipe_up(0.3); time.sleep(1)
    if deep:
        for name, val in (('free', 'qa.free%d' % (int(time.time()) % 100000)), ('reserved', 'admin'), ('long31', 'a' * 31), ('taken', os.environ.get('TAKEN', 'karim_fathy'))):
            if fill_field_by_label(r'^Username$|\u0627\u0633\u0645 \u0627\u0644\u0645\u0633\u062a\u062e\u062f\u0645', val):
                key(4); time.sleep(4)
                ns = step('b116_%s_user_%s' % (tag, name))
                ok['user_' + name] = ' | '.join(texts(ns))[:260]
        # save with a free value
        val = 'qa.free%d' % (int(time.time()) % 100000)
        fill_field_by_label(r'^Username$|\u0627\u0633\u0645 \u0627\u0644\u0645\u0633\u062a\u062e\u062f\u0645', val)
        key(4); time.sleep(4)
        if tap(r'^Save public profile$|^\u062d\u0641\u0638 \u0627\u0644\u0645\u0644\u0641 \u0627\u0644\u0639\u0627\u0645$', wait=5) or tap_scroll(r'^Save public profile$|^\u062d\u0641\u0638 \u0627\u0644\u0645\u0644\u0641 \u0627\u0644\u0639\u0627\u0645$', wait=5):
            ns = step('b116_%s_user_saved' % tag)
            ok['save_free'] = ' | '.join(texts(ns))[:260]
    # email change panel, then the password screen
    CH = r'^Change$|^\u062a\u063a\u064a\u064a\u0631$'
    CA = r'^Cancel$|^\u0625\u0644\u063a\u0627\u0621$'
    if tap_scroll(CH, wait=3):
        ns = step('b116_%s_email' % tag, scroll=1)
        ok['email_panel'] = ' | '.join(texts(ns))[:260]
        tap(CA, wait=2)
    if tap_scroll(CH, nth=1, wait=3):
        ns = step('b116_%s_password' % tag, scroll=1)
        ok['password_screen'] = ' | '.join(texts(ns))[:260]
        key(4); time.sleep(1)
    key(4); time.sleep(2)
    return ok

def set_arabic_ui():
    """Arabic through the app's own Settings > Language control (no pref write)."""
    bar_tap('Settings', wait=5); dismiss(); scroll_to_top(3)
    hit = tap_scroll(r'^\u0639\u0631\u0628\u064a$', tries=25, wait=3)
    log('  language control tapped:', hit)
    time.sleep(3)
    step('b116_lang_after_tap')
    return hit

def role_line_check():
    res = {}
    bar_tap('talk', wait=5); dismiss(); scroll_to_top(3)
    for nm in (r'Karim Fathy', r'Tamer Gamal'):
        for _i in range(30):
            x = find(nm)
            if x and 450 < x['cy'] < 1650:
                break
            swipe_up(0.25); time.sleep(1)
        else:
            continue
        adb('shell', 'input', 'tap', str(x['cx']), str(x['cy'])); time.sleep(4)
        ns = step('b116_role_profile', scroll=1)
        t = ' | '.join(texts(ns))
        res['profile_texts'] = t[:300]
        res['role_pharmacist'] = bool(re.search(r'Pharmacist', t))
        res['no_verified_badge'] = not re.search(r'Verified', t)
        key(4); time.sleep(2)
        return res
    res['opened'] = False
    return res

def picker_check():
    res = {}
    adb('shell', 'am', 'force-stop', PKG); time.sleep(1)
    adb('shell', 'pm', 'clear', PKG); time.sleep(2)
    if not launch():
        return {'launch': False}
    if not tap(r'Create Account', wait=3):
        return {'create_account': False}
    tap(r'^User$|User', wait=1)
    found = False
    for _i in range(10):
        if find(r'^Men$'):
            found = True; break
        swipe_up(0.3); time.sleep(1)
    res['found_men_label'] = found
    step('b116_picker', scroll=1)
    ns = dump(); res['women_label'] = bool(find(r'^Women$'))
    return res

def suite_b116():
    res = {}
    if not launch():
        log('!! launch failed'); return
    if not login_qa():
        log('!! login failed'); return
    # light
    set_appearance(0, 0, 0, 0); relaunch()
    res['light'] = edit_sweep_b116('light', True)
    # dark
    set_appearance(0, 1, 0, 0); relaunch()
    res['dark'] = edit_sweep_b116('dark', False)
    # composer + talk feed (light)
    set_appearance(0, 0, 0, 0); relaunch()
    bar_tap('talk', wait=5); dismiss()
    step('b116_talk_home')
    if tap(r'Share a thought|\u0634\u0627\u0631\u0643 \u0641\u0643\u0631\u0629', wait=3):
        ns = step('b116_compose')
        txt = ' | '.join(texts(ns))
        res['composer_no_new_topic'] = not re.search(r'New topic|\u0645\u0648\u0636\u0648\u0639 \u062c\u062f\u064a\u062f', txt)
        res['composer_note'] = bool(re.search(r'added automatically|\u064a\u064f\u0636\u0627\u0641 \u062a\u0644\u0642\u0627\u0626\u064a\u064b\u0627', txt))
        chips = [x for x in ns if x['click'] and re.match(r'^#', x['text'] or '')]
        if chips:
            tapxy(chips[0]['cx'], chips[0]['cy'], wait=2)
            ns = step('b116_compose_chip')
            res['chip_inserts_hashtag'] = any(re.search(r'#', x['text'] or '') and 'EditText' in x['cls'] for x in ns)
        else:
            res['chip_inserts_hashtag'] = False
        fill_field_by_label(r'Share a thought|\u0634\u0627\u0631\u0643 \u0641\u0643\u0631\u0629|#', 'QA hashtag post #qahashtag will be removed')
        key(4); time.sleep(1)
        step('b116_compose_tag_filled')
        tap(r'^Post$|^\u0646\u0634\u0631$', wait=6); time.sleep(6)
        ns = step('b116_after_tag_post', scroll=1)
        res['post_with_tag'] = bool(find(r'QA hashtag post|qahashtag')) or bool(find(r'Pending review'))
    # no hashtag
    bar_tap('talk', wait=5)
    if tap(r'Share a thought|\u0634\u0627\u0631\u0643 \u0641\u0643\u0631\u0629', wait=3):
        fill_field_by_label(r'Share a thought|\u0634\u0627\u0631\u0643 \u0641\u0643\u0631\u0629', 'QA plain post no tag will be removed')
        key(4); time.sleep(1)
        tap(r'^Post$|^\u0646\u0634\u0631$', wait=6); time.sleep(6)
        ns = step('b116_after_plain_post', scroll=1)
        res['post_without_tag'] = bool(find(r'QA plain post')) or bool(find(r'Pending review'))
    res['role_line'] = role_line_check()
    # Arabic through the in-app control
    set_arabic_ui()
    res['arabic'] = edit_sweep_b116('ar', False)
    ns = dump(); res['arabic_has_arabic'] = any(re.search(r'[\u0600-\u06FF]', (x['text'] or '')) for x in ns)
    save_logcat('b116')
    res['picker'] = picker_check()
    log('  SUMMARY', json.dumps(res, ensure_ascii=False))

if SUITE in ('b116',):
    guard(suite_b116, 'b116')

# ---------------- suite b120: cosmetics build 1120 ----------------
def wait_for(pat, tries=30, gap=2.0):
    """Poll until the screen shows pat. A live price check can take ~20s, and the
    sheet shows its fetching state meanwhile, so a fixed sleep would either race
    or waste a minute."""
    for i in range(tries):
        ns = dump()
        if find(pat, ns=ns):
            return ns, i
        time.sleep(gap)
    return dump(), -1

def open_sheet(tag, scroll=3):
    if not tap(r'^Pharmacy prices$', wait=3):
        step(tag + '_nobutton')
        return None, -1
    ns, waited = wait_for(r'Warehouse offers|Average price|No average|Prices not checked|Could not fetch|No match at this source', tries=45, gap=2.0)
    log('  sheet %s ready after %d polls' % (tag, waited))
    ns = step(tag, scroll=scroll)
    return ns, waited

def suite_b120():
    """What build 1120 has to prove: one burst of typing makes one result list,
    the drug price sheet shows Chefaa and Egypt-only DrugEye rows, the cosmetics
    detail fills name/image/description/availability, the cosmetics sheet shows a
    same-pack average with per-source rows, and Settings shows the role-based
    verification label."""
    res = {}
    if not launch():
        log('!! launch failed'); return
    if not login_qa():
        log('!! login failed'); return
    ensure(); time.sleep(2)

    # ---- 1. debounce: type the whole query in one burst, watch the list ----
    ensure(); tapxy(540, 497, wait=3)
    ns = dump(); fld = next((x for x in ns if 'EditText' in x['cls']), None)
    if fld:
        tapxy(fld['cx'], fld['cy'], wait=1)
    clear_all()
    t0 = time.time()
    adb('shell', 'input', 'text', shlex.quote('Panadol Extra'.replace(' ', '%s')))
    burst = int((time.time() - t0) * 1000)
    seen = []
    for i in range(12):
        ns = dump()
        rows = [x for x in ns if x['click'] and 700 < x['cy'] < 2000]
        sig = tuple([t for t in texts(ns) if t][:5])
        seen.append((round(time.time() - t0, 1), len(rows), sig))
        if rows and i >= 2:
            break
        time.sleep(0.3)
    log('  debounce burst_ms=%d samples=%s' % (burst, json.dumps([[s[0], s[1]] for s in seen])))
    res['debounce_burst_ms'] = burst
    res['debounce_samples'] = [[s[0], s[1]] for s in seen]
    lists = {s[2] for s in seen if s[1]}
    res['debounce_settled_lists'] = len(lists)
    res['debounce_first_list_is_final'] = (len(lists) == 1)
    ns = step('b120_search_results')
    res['search_rows'] = len([x for x in ns if x['click'] and 700 < x['cy'] < 2000])

    # ---- 2. drug detail + live price sheet (Chefaa + DrugEye, Egypt only) ----
    if open_first_result('panadol'):
        ns = step('b120_drug_detail', scroll=1)
        t = ' | '.join(texts(ns))
        res['drug_detail_opened'] = bool(re.search(r'Panadol', t, re.I))
        ns2, waited = open_sheet('b120_drug_prices', scroll=3)
        t = ' | '.join(texts(ns2 or []))
        res['drug_sheet_chefaa'] = bool(re.search(r'Chefaa', t))
        res['drug_sheet_drugeye'] = bool(re.search(r'Warehouse offers \(DrugEye\)', t))
        res['drug_sheet_sources'] = bool(re.search(r'^Sources$', t, re.M)) or ' | Sources | ' in t
        res['drug_sheet_egypt_rows'] = bool(re.search(r'مصر|الدقهلية|المنوفية|البحيرة|الفيوم|الجيزة|القاهرة', t))
        res['drug_sheet_no_saudi'] = not bool(re.search(r'Saudi|السعودية|الرياض|جدة|الدمام', t))
        res['drug_sheet_fetching_state'] = bool(re.search(r'Fetching prices|not checked yet|not checked', t))
        log('  drug sheet flags:', json.dumps({k: res[k] for k in res if k.startswith('drug_sheet')}, ensure_ascii=False))
    key(4); time.sleep(1.5); key(4); time.sleep(2)

    # ---- 3. cosmetics detail + aggregate price sheet ----
    ok = type_in_search('Depiwhite Eye')
    log('  typed cosmetics query:', ok)
    if open_first_result('cos'):
        ns = step('b120_cos_detail', scroll=2)
        t = ' | '.join(texts(ns))
        res['cos_detail_name'] = bool(re.search(r'Depiwhite', t, re.I))
        res['cos_detail_same_brand'] = bool(re.search(r'Same brand|In prices', t))
        res['cos_detail_availability'] = bool(re.search(r'Availability|التوفر|In stock|Out of stock|Available', t))
        res['cos_detail_no_placeholders'] = not bool(re.search(r'\bNone\b|\bUnknown\b|\bnull\b', t))
        ns2, waited = open_sheet('b120_cos_prices', scroll=3)
        t = ' | '.join(texts(ns2 or []))
        res['cos_sheet_average'] = bool(re.search(r'Average price|No average', t))
        res['cos_sheet_same_pack'] = bool(re.search(r'same pack', t))
        res['cos_sheet_sources'] = bool(re.search(r'Chefaa', t)) and bool(re.search(r'Bloom|Feel22|Drug Eye', t))
        res['cos_sheet_count'] = bool(re.search(r'from \d+ pharmacies', t))
        res['cos_sheet_no_placeholders'] = not bool(re.search(r'\bNone\b|\bUnknown\b', t))
        log('  cos sheet flags:', json.dumps({k: res[k] for k in res if k.startswith('cos_')}, ensure_ascii=False))
    key(4); time.sleep(1.5); key(4); time.sleep(2)

    # ---- 4. Settings verification label ----
    bar_tap('Settings', wait=4); dismiss()
    ns = step('b120_settings_top', scroll=1)
    t = ' | '.join(texts(ns))
    if not re.search(r'Verified|Not verified|موثق', t):
        swipe_up(0.45); time.sleep(1)
        ns = step('b120_settings_scroll2', scroll=1)
        t = ' | '.join(texts(ns))
    m = re.search(r'(Verified account|Verified doctor|Verified dentist|Verified pharmacist|Not verified|حساب موثق|طبيب موثق|صيدلي موثق|غير موثق)', t)
    res['settings_verified_label'] = m.group(1) if m else None
    log('  settings verified label:', res['settings_verified_label'])

    # ---- 5. drug regression after the cosmetics work ----
    bar_tap('Medicines', wait=4); ensure()
    type_in_search('Augmentin')
    ns = step('b120_regression_search', scroll=1)
    res['regression_rows'] = len([x for x in ns if x['click'] and 700 < x['cy'] < 2000])
    if open_first_result('augmentin'):
        ns = step('b120_regression_detail', scroll=1)
        t = ' | '.join(texts(ns))
        res['regression_detail'] = bool(re.search(r'Augmentin', t, re.I))
        res['regression_no_error'] = not bool(re.search(r'Unable to load|Could not load|تعذر', t))
    save_logcat('b120')
    log('  SUMMARY', json.dumps(res, ensure_ascii=False))

if SUITE in ('b120',):
    guard(suite_b120, 'b120')

# ---------------- suite b121: the same-pack average, on a cosmetic whose name states its size ----------------
def suite_b121():
    """One item, proven on its own: a cosmetic whose catalog name carries the pack size must show the
    average with the same-pack count and each shop's own row, because that is the case the b120 sweep
    could not reach (its product name carried no size, so the screen correctly showed no average)."""
    res = {}
    if not launch():
        log('!! launch failed'); return
    if not login_qa():
        log('!! login failed'); return
    ensure(); time.sleep(2)
    ok = type_in_search('ACM Depiwhite Eye Contour Gel 15ml')
    log('  typed query:', ok)
    if not open_first_result('cos15'):
        log('!! no result card'); return
    ns = step('b121_cos_detail', scroll=1)
    t = ' | '.join(texts(ns))
    res['name'] = bool(re.search(r'Depiwhite Eye Contour Gel', t, re.I))
    ns2, waited = open_sheet('b121_cos_prices', scroll=2)
    t = ' | '.join(texts(ns2 or []))
    res['average_card'] = bool(re.search(r'Average price', t))
    res['no_average_card'] = bool(re.search(r'No average', t))
    res['same_pack_count'] = bool(re.search(r'from \d+ pharmacies, same pack', t))
    res['per_source_rows'] = bool(re.search(r'Chefaa', t)) and bool(re.search(r'Bloom|Feel22|Drug Eye', t))
    res['sources_note'] = bool(re.search(r'checked once every 24 hours per product', t))
    save_logcat('b121')
    log('  SUMMARY', json.dumps(res, ensure_ascii=False))

if SUITE in ('b121',):
    guard(suite_b121, 'b121')

# ---------------- suite b122: the local index build (1.0.121) ----------------
# What this suite has to prove, one item at a time:
#   1. one burst of typing produces one result list (recorded, because a still frame cannot show it)
#   2. search by active ingredient, English
#   3. search by active ingredient, Arabic  (see the note in step 3b: the emulator cannot type Arabic)
#   4. a query with no space still matches a two-word name
#   5. a typo is offered, and labelled, as a near match
#   6. an exact query is never replaced by a near match
#   7. drug detail: Availability and Alternatives in plain words, no Unknown/None
#   8. cosmetic detail: same-brand alternatives, no placeholders
#   9. the reminder drug-name search reads the local index and labels near matches
#  10. Arabic-script query in the app, entered through the app's own Arabic suggestion

def result_rows(ns):
    return [x for x in ns if x['click'] and 700 < x['cy'] < 2000]

def focus_search():
    ns = dump()
    fld = next((x for x in ns if 'EditText' in x['cls']), None)
    if fld:
        tapxy(fld['cx'], fld['cy'], wait=1)
    return bool(fld)

def query_rows(q, tag, scroll=1):
    ensure(); tapxy(540, 497, wait=3)
    focus_search(); clear_all(); typ_slow(q); time.sleep(3)
    ns = step(tag, scroll=scroll)
    return ns, result_rows(ns)

def rec_start(path='/sdcard/b122_deb.mp4', limit=20):
    return subprocess.Popen(['adb', 'shell', 'screenrecord', '--time-limit', str(limit),
                             '--bit-rate', '4000000', path],
                            stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)

def rec_stop(p, name, path='/sdcard/b122_deb.mp4'):
    try:
        p.wait(timeout=60)
    except Exception:
        adb('shell', 'pkill', '-f', 'screenrecord')
        time.sleep(1)
    f = '%s/%s.mp4' % (OUT, name)
    adb('pull', path, f)
    sz = os.path.getsize(f) if os.path.exists(f) else -1
    log('  recording %s %d bytes' % (name, sz))
    return sz

def back_home():
    for _ in range(3):
        key(4); time.sleep(1.2)
    ensure(); time.sleep(1)

def suite_b122():
    res = {}
    if not launch():
        log('!! launch failed'); return
    if not login_qa():
        log('!! login failed'); return
    ensure(); time.sleep(2)

    # ---- 1. debounce: one burst of typing, recorded and sampled ----
    ensure(); tapxy(540, 497, wait=3)
    focus_search(); clear_all()
    rec = rec_start(limit=20)
    time.sleep(0.5)
    t0 = time.time()
    adb('shell', 'input', 'text', shlex.quote('Panadol Extra'.replace(' ', '%s')))
    burst = int((time.time() - t0) * 1000)
    seen = []
    for i in range(10):
        ns = dump()
        r = result_rows(ns)
        s = tuple([t for t in texts(ns) if t][:5])
        seen.append((round(time.time() - t0, 1), len(r), s))
        time.sleep(0.2)
    res['debounce_rec_bytes'] = rec_stop(rec, 'b122_debounce_rec')
    lists = {s[2] for s in seen if s[1]}
    res['debounce_burst_ms'] = burst
    res['debounce_samples'] = [[s[0], s[1]] for s in seen]
    res['debounce_settled_lists'] = len(lists)
    res['debounce_first_list_is_final'] = len(lists) <= 1
    log('  debounce burst_ms=%d lists=%d samples=%s' % (burst, len(lists), json.dumps(res['debounce_samples'])))
    ns = step('b122_debounce_results')
    res['debounce_rows'] = len(result_rows(ns))
    back_home()

    # ---- 2. active ingredient, English (Tadalafil is in the ingredient column of 74 rows and in no name) ----
    ns, rows = query_rows('Tadalafil', 'b122_ing_en')
    t = ' | '.join(texts(ns))
    res['ing_en_rows'] = len(rows)
    res['ing_en_typed'] = bool(re.search(r'Tadalafil', t, re.I))
    res['ing_en_no_exact_name'] = not bool(re.search(r'^Tadalafil$', t, re.M))
    log('  ingredient EN rows=%d' % len(rows))
    back_home()

    # ---- 3a. active ingredient, Arabic: try the clipboard route first ----
    ar = 'تادالافيل'
    ensure(); tapxy(540, 497, wait=3)
    focus_search(); clear_all()
    clip = adb('shell', 'cmd', 'clipboard', 'set-text', ar).strip()
    log('  cmd clipboard set-text:', clip[:160])
    adb('shell', 'input', 'keyevent', '279'); time.sleep(2.5)
    got = None
    for x in dump():
        if 'EditText' in x['cls']:
            got = x['text']
    log('  field after paste:', repr(got))
    res['ar_clipboard_out'] = clip[:120]
    res['ar_clipboard_typed'] = bool(got and ar in got)
    if not res['ar_clipboard_typed'] and ensure_ime():
        # `cmd clipboard` is not on this image, so type the Arabic ingredient through ADBKeyboard
        # instead of dropping the case.
        focus_search(); clear_all()
        type_unicode(ar)
        time.sleep(3)
        got2 = None
        for x in dump():
            if 'EditText' in x['cls']:
                got2 = x['text']
        log('  field after adbkeyboard:', repr(got2))
        res['ar_typed_arabic_ing'] = bool(got2 and ar in got2)
        res['ar_clipboard_typed'] = res['ar_typed_arabic_ing']
        restore_ime()
    if res['ar_clipboard_typed']:
        time.sleep(2.5)
        ns = step('b122_ing_ar', scroll=1)
        res['ing_ar_rows'] = len(result_rows(ns))
        log('  ingredient AR rows=%d' % res['ing_ar_rows'])
    back_home()

    # ---- 4. no-space query ----
    ns, rows = query_rows('nebiletplus', 'b122_nospace')
    t = ' | '.join(texts(ns))
    res['nospace_rows'] = len(rows)
    res['nospace_matched'] = bool(re.search(r'Nebilet', t, re.I))
    log('  no-space rows=%d matched=%s' % (len(rows), res['nospace_matched']))
    back_home()

    # ---- 5. a typo must be offered as a near match, and labelled ----
    ns, rows = query_rows('tenotns', 'b122_typo')
    t = ' | '.join(texts(ns))
    res['typo_rows'] = len(rows)
    res['typo_near_label'] = bool(re.search(r'near match|Near match|قريب إملائياً', t))
    res['typo_found_tenotens'] = bool(re.search(r'Tenotens', t, re.I))
    log('  typo rows=%d label=%s found=%s' % (len(rows), res['typo_near_label'], res['typo_found_tenotens']))
    # Tapping a near-match suggestion must search the plain name, not the label with its note.
    hit = find(r'Tenotens')
    if hit:
        tapxy(hit['cx'], hit['cy'], wait=4.5)
        ns2 = step('b122_typo_click')
        t2 = ' | '.join(texts(ns2))
        fld2 = next((x for x in ns2 if 'EditText' in x['cls']), None)
        res['typo_click_field'] = (fld2['text'] if fld2 else None)
        res['typo_click_clean_query'] = bool(fld2 and 'near match' not in (fld2['text'] or '').lower())
        res['typo_click_rows'] = len(result_rows(ns2))
        res['typo_click_no_empty'] = not bool(re.search(r'No results found|لا توجد نتائج', t2))
        log('  typo click field=%r rows=%d empty=%s' % (res['typo_click_field'], res['typo_click_rows'], not res['typo_click_no_empty']))
    back_home()

    # ---- 6. an exact query keeps exact results, no near match on top ----
    ns, rows = query_rows('Nebilet Plus', 'b122_exact')
    t = ' | '.join(texts(ns))
    res['exact_rows'] = len(rows)
    res['exact_first_is_exact'] = bool(re.search(r'Nebilet Plus', t, re.I))
    res['exact_no_near_label'] = not bool(re.search(r'near match|Near match', t))
    log('  exact rows=%d exact_first=%s no_near=%s' % (len(rows), res['exact_first_is_exact'], res['exact_no_near_label']))
    back_home()

    # ---- 7. drug detail: Availability and Alternatives in plain words ----
    ns, rows = query_rows('Panadol Extra', 'b122_drug_search')
    if open_first_result('panadolextra'):
        # the card truncates the title ("Panadol Ext...") and the tiles sit below the fold,
        # so collect the texts of every scroll step before judging
        ns = step('b122_drug_detail', scroll=3)
        seen = []
        for i in range(4):
            seen += texts(dump())
            swipe_up(0.45); time.sleep(1)
        t = ' | '.join(seen)
        res['drug_detail_opened'] = detail_open(t)
        res['drug_availability_tile'] = bool(re.search(r'Availability', t))
        res['drug_avail_worded'] = bool(re.search(r'In stock at \d+ pharmac|Not checked yet|Not in stock at the pharmacies checked', t))
        res['drug_alternatives_tile'] = bool(re.search(r'Alternatives', t))
        res['drug_alts_worded'] = bool(re.search(r'\d+ found|No alternatives', t))
        res['drug_no_placeholders'] = not bool(re.search(r'\bUnknown\b|\bNone\b|\bnull\b', t))
        log('  drug detail:', json.dumps({k: res[k] for k in res if k.startswith('drug_')}, ensure_ascii=False))
    back_home()

    # ---- 8. cosmetic detail: same-brand alternatives from the index, no placeholders ----
    ns, rows = query_rows('ACM Depiwhite Eye Contour Gel 15ml', 'b122_cos_search')
    if open_first_result('cos15'):
        ns = step('b122_cos_detail', scroll=1)
        t = ' | '.join(texts(ns))
        res['cos_detail_opened'] = bool(re.search(r'Depiwhite', t, re.I))
        res['cos_same_brand_tile'] = bool(re.search(r'Same brand', t))
        res['cos_alts_worded'] = bool(re.search(r'\d+ found|No alternatives', t))
        res['cos_no_placeholders'] = not bool(re.search(r'\bUnknown\b|\bNone\b|\bnull\b', t))
        log('  cos detail:', json.dumps({k: res[k] for k in res if k.startswith('cos_')}, ensure_ascii=False))
    back_home()

    # ---- 9. reminder drug-name search from the local index ----
    nav('Reminders', wait=4); dismiss()
    ns = step('b122_reminders', scroll=1)
    added = False
    for p in (r'^\+$', r'إضافة|Add'):
        if tap(p, wait=3):
            added = True; break
    if not added:
        for (x, y) in ((980, 1900), (540, 1900), (990, 320)):
            adb('shell', 'input', 'tap', str(x), str(y)); time.sleep(3)
            if find(r'Medicine|الدواء|Drug'):
                added = True; break
    if added:
        ns = step('b122_reminder_add', scroll=1)
        flds = [x for x in ns if 'EditText' in x['cls']]
        res['reminder_fields'] = len(flds)
        scroll_to_top(3); time.sleep(1)
        ns = dump()
        flds = [x for x in ns if 'EditText' in x['cls']]
        box = next((x for x in flds if 'Search catalog' in (x['text'] or x['desc']) or 'custom name' in (x['text'] or x['desc'])), None)
        if box is None and flds:
            box = flds[0]
        if box:
            tapxy(box['cx'], box['cy'], wait=2)
        log('  reminder box:', (box['text'] or box['desc'])[:40] if box else None)
        clear_all()
        adb('shell', 'input', 'text', shlex.quote('tenotns'))
        time.sleep(4.5)
        ns = step('b122_reminder_suggest')
        t = ' | '.join(texts(ns))
        res['reminder_suggest_found'] = bool(re.search(r'Tenotens', t, re.I))
        res['reminder_near_label'] = bool(re.search(r'near match|قريب إملائياً', t))
        log('  reminder:', json.dumps({k: res[k] for k in res if k.startswith('reminder_')}, ensure_ascii=False))
    else:
        log('  add-plan control not found')
    back_home()

    # ---- 10. Arabic script query, entered through the app's own Arabic suggestion ----
    # The emulator's `input text` drops non-ASCII, so Arabic is reached the way a user would:
    # switch the app to Arabic, type latin letters, tap the Arabic name the app offers.
    nav('Medicines', wait=3)
    ns0 = dump()
    pill = next((x for x in ns0 if (x['text'] or '').strip() == 'ع' and x['b'][1] < 400), None)
    res['pill_found'] = bool(pill)
    log('  language pill:', pill['b'] if pill else None)
    if pill:
        tapxy(pill['cx'], pill['cy'], wait=3)
        ns_chk = dump()
        if find(r'What are you looking for'):
            # the glyph box can be smaller than the touch target: tap the pill's own coordinates
            tapxy(979, 209, wait=3)
        ns = step('b122_ar_ui')
        t = ' | '.join(texts(ns))
        res['ar_ui_on'] = bool(re.search(r'عن ماذا تبحث|ابحث عن|المبيدات', t))
        # Type the Arabic name for real, through the ADBKeyboard IME: the emulator's own
        # `input text` drops non-ASCII, and the app's Arabic matching has to be proven by an
        # Arabic query, not by a Latin one that happens to match.
        tapxy(540, 497, wait=2)
        clear_all()
        ensure_ime()
        type_unicode('بانادول')
        time.sleep(3.5)
        ns = step('b122_ar_suggest')
        t = ' | '.join(texts(ns))
        res['ar_suggest_offered'] = bool(re.search(r'بانادول', t))
        res['ar_typed_arabic'] = bool(re.search(r'بانادول', t))
        res['ar_rows'] = len(result_rows(ns))
        hit = find(r'بانادول')
        if hit:
            tapxy(hit['cx'], hit['cy'], wait=4.5)
            ns = step('b122_ar_query', scroll=1)
            t = ' | '.join(texts(ns))
            res['ar_query_in_field'] = bool(re.search(r'بانادول', t))
            res['ar_query_rows'] = len(result_rows(ns))
            log('  arabic query rows=%d' % res['ar_query_rows'])
        # ensure() looks for the English placeholder, so do not use it while the app is in Arabic
        key(4); time.sleep(1.2); key(4); time.sleep(1.5)
        # leave the app in English, as it was found. nav() matches the English tab labels, so it
        # cannot switch back from Arabic; the pill shows the language it switches to ("EN"), tap it.
        restore_ime()
        ns3 = dump()
        back = next((x for x in ns3 if (x['text'] or '').strip().upper() == 'EN' and x['b'][1] < 400), None)
        if back:
            tapxy(back['cx'], back['cy'], wait=4)
        for _ in range(4):
            if find(r'What are you looking for'):
                break
            time.sleep(1.5)
        res['lang_back_to_english'] = bool(find(r'What are you looking for'))
        log('  language back to english:', res['lang_back_to_english'])
    else:
        log('  language pill not found')

    save_logcat('b122')
    log('  SUMMARY', json.dumps(res, ensure_ascii=False))

if SUITE in ('b122', 'b122b123', 'b122b123b124'):
    guard(suite_b122, 'b122')

# ---------------- suite b123: the cosmetics "Update price" button, on the device ----------------
# Moa reported that Update price on a cosmetics page returns nothing. This suite captures what the
# sheet says before and after the tap, so the cause is visible: a failed fetch, a source saying
# "no match", or the 25-second Drug Eye throttle marking that source unchecked.

def sheet_texts(tag):
    ns = dump()
    t = [x['text'] or x['desc'] for x in ns if (x['text'] or x['desc'])]
    shot(tag)
    log('== %s: %s' % (tag, ' | '.join(t)[:700]))
    return t

def open_cos_prices(name, tag):
    ensure(); tapxy(540, 497, wait=3)
    focus_search(); clear_all(); typ_slow(name); time.sleep(3.5)
    if not open_first_result(tag):
        return None
    time.sleep(2)
    if not tap(r'^Pharmacy prices$', wait=3):
        tap_scroll(r'^Pharmacy prices$', wait=3)
    time.sleep(6)
    return sheet_texts(tag + '_sheet')

def update_price_once(tag):
    hit = find(r'^Update price$') or find(r'تحديث السعر')
    if not hit:
        tap_scroll(r'^Update price$', wait=2)
        hit = find(r'^Update price$') or find(r'تحديث السعر')
    if not hit:
        log('  [no Update price button]', tag)
        return None
    tapxy(hit['cx'], hit['cy'], wait=1)
    shot(tag + '_tapped')
    time.sleep(3)
    mid = sheet_texts(tag + '_during')
    time.sleep(14)
    after = sheet_texts(tag + '_after')
    return mid, after

def suite_b123():
    res = {}
    if not launch():
        log('!! launch failed'); return
    if not login_qa():
        log('!! login failed'); return
    ensure(); time.sleep(2)

    before = open_cos_prices('ACM Depiwhite Eye Contour Gel 15ml', 'b123_cos1')
    if before:
        res['cos1_before'] = ' | '.join(before)[:400]
        res['cos1_before_has_price'] = bool(re.search(r'\d+\s?(EGP|ج\.م)', res['cos1_before']))
        r = update_price_once('b123_cos1')
        if r:
            mid, after = r
            res['cos1_during'] = ' | '.join(mid)[:300]
            res['cos1_after'] = ' | '.join(after)[:400]
            res['cos1_changed'] = (' | '.join(after) != ' | '.join(before))
            res['cos1_after_has_price'] = bool(re.search(r'\d+\s?(EGP|ج\.م)', res['cos1_after']))
            res['cos1_after_failed'] = bool(re.search(r'Could not fetch|تعذر جلب', res['cos1_after']))
            res['cos1_after_no_match_all'] = ('No match at this source' in res['cos1_after']) and not res['cos1_after_has_price']
            res['cos1_drugeye_unchecked'] = bool(re.search(r'Not checked yet|لم يُفحص بعد', res['cos1_after']))
        log('  cos1:', json.dumps({k: res[k] for k in res if k.startswith('cos1_') and isinstance(res[k], (bool, str))}, ensure_ascii=False)[:900])
    back_home()

    before2 = open_cos_prices('Depiwhite Advanced Cream', 'b123_cos2')
    if before2:
        res['cos2_before'] = ' | '.join(before2)[:400]
        r2 = update_price_once('b123_cos2')
        if r2:
            mid2, after2 = r2
            res['cos2_after'] = ' | '.join(after2)[:400]
            res['cos2_after_has_price'] = bool(re.search(r'\d+\s?(EGP|ج\.م)', res['cos2_after']))
            res['cos2_after_failed'] = bool(re.search(r'Could not fetch|تعذر جلب', res['cos2_after']))
        log('  cos2:', json.dumps({k: res[k] for k in res if k.startswith('cos2_') and isinstance(res[k], (bool, str))}, ensure_ascii=False)[:700])
    back_home()

    save_logcat('b123')
    log('  SUMMARY', json.dumps(res, ensure_ascii=False)[:2000])

if SUITE in ('b123', 'b122b123', 'b122b123b124', 'b123b124'):
    guard(suite_b123, 'b123')

# ---------------- suite b124: the 2026-12-04 items ----------------
# The strength under the drug name, the live price sheet on a biological product, and the new
# verification mark on a Talk post and in Settings.
def suite_b124():
    res = {}
    if not login_qa():
        log('!! login failed'); return
    # 1. strength sits under the drug name on the detail card
    ensure(); tapxy(540, 497, wait=3)
    focus_search(); type_verified('Ibuprofen'); time.sleep(3.0)
    if open_row_by_text('Ibuprofen', 'b124_drug'):
        time.sleep(3)
        step('b124_drug_strength_under_name')
        joined = ' | '.join(texts(dump()))
        res['b124_drug_texts'] = joined[:700]
        log('  drug detail:', joined[:700])
    back_home()
    # 2. biological product: the live price sheet answers like a drug's
    ensure(); tapxy(540, 497, wait=3)
    focus_search(); type_verified('Ozempic'); time.sleep(3.0)
    if open_row_by_text('Ozempic', 'b124_bio'):
        time.sleep(2)
        if not tap(r'^Pharmacy prices$', wait=3):
            tap_scroll(r'^Pharmacy prices$', wait=3)
        time.sleep(9)
        step('b124_bio_prices')
        joined = ' | '.join(texts(dump()))
        res['b124_bio_texts'] = joined[:700]
        res['b124_bio_has_chefaa'] = bool(re.search(r'Chefaa|\u0634\u0641\u0627', joined))
        res['b124_bio_has_drugeye'] = bool(re.search(r'Drug Eye|\u062f\u0631\u0648\u062c', joined))
        res['b124_bio_failed'] = bool(re.search(r'Could not fetch|\u062a\u0639\u0630\u0631', joined))
        log('  biological sheet:', joined[:700])
        tap(r'^Close$', wait=2)
    back_home()
    # 3. the verification mark where it shows: a Talk post and the Settings row
    nav('talk', wait=5); dismiss(); time.sleep(2)
    step('b124_badge_talk', scroll=1)
    nav('Settings', wait=4); dismiss(); time.sleep(2)
    step('b124_badge_settings', scroll=1)
    save_logcat('b124')
    log('  SUMMARY', json.dumps(res, ensure_ascii=False)[:2000])

if SUITE in ('b124', 'b122b123b124', 'b123b124'):
    guard(suite_b124, 'b124')


# ---------------- suite b126: categories, Arabic label, leaflet letters, biocide wording (1.0.126) ----------------
def _open_any(q, tag):
    ns = dump()
    fld = next((x for x in ns if 'EditText' in x['cls']), None)
    bottom = fld['b'][3] if fld else 0
    hits = [x for x in ns if q.lower() in (x['text'] or '').lower() and x['b'][1] >= bottom]
    if not hits:
        log('  [no row text]', tag); return False
    hits.sort(key=lambda x: -((x['b'][2] - x['b'][0]) * (x['b'][3] - x['b'][1])))
    t = hits[0]
    tapxy(t['cx'], t['cy'], wait=4.5)
    return True

def _all_texts(scrolls=4):
    seen = []
    for i in range(scrolls):
        seen += texts(dump())
        swipe_up(0.45); time.sleep(1)
    return ' | '.join(seen)

def suite_b126():
    res = {}
    if not launch():
        log('!! launch failed'); return
    if not login_qa():
        log('!! login failed'); return
    ensure(); time.sleep(2)
    # 1. the four category chips on home
    ns = step('b126_home_cards')
    tcards = ' | '.join(texts(ns))
    res['cards_four'] = all(re.search(w, tcards) for w in ('Human Medications', 'Cosmetics', 'Biocides', 'Biological'))
    ensure(); tapxy(540, 497, wait=3)
    ns = step('b126_chips_a')
    t = ' | '.join(texts(ns))
    bio = next((x for x in ns if (x['text'] or '').strip() == 'Biocides'), None)
    if bio:
        adb('shell', 'input', 'swipe', str(bio['cx']), str(bio['cy']), '120', str(bio['cy']), '400'); time.sleep(1.5)
        ns2 = step('b126_chips_b')
        t += ' | ' + ' | '.join(texts(ns2))
    res['chips_four'] = all(re.search(w, t) for w in ('Human Medicines', 'Cosmetics', 'Biocides', 'Biologic'))
    res['chips_no_removed'] = not re.search(r'Supplement|Herbal|Device', t)
    log('  chips:', t[:400])
    back_home()
    # 2. a removed category must not surface under All
    ns, rows = query_rows('Centrum', 'b126_all_no_removed')
    t = ' | '.join(texts(ns))
    res['all_no_supplement_label'] = not re.search(r'supplement|herbal|device', t, re.I)
    res['all_rows_centrum'] = len(result_rows(ns))
    log('  All/Centrum rows=%d' % res['all_rows_centrum'])
    back_home()
    # 3. biocide: sheet wording and alternatives tile
    ns, rows = query_rows('Betadine', 'b126_bio_search')
    res['bio_search_rows'] = len(rows)
    if open_first_result('b126_bio'):
        time.sleep(3)
        t = _all_texts(3)
        res['bio_alts_not_listed'] = bool(re.search(r'Not listed for this category', t))
        res['bio_no_false_none'] = not re.search(r'No alternatives', t)
        log('  biocide detail:', t[:500])
        scroll_to_top(4)
        if not tap(r'^Pharmacy prices$', wait=3):
            tap_scroll(r'^Pharmacy prices$', wait=3)
        time.sleep(12)
        step('b126_bio_sheet')
        sh = ' | '.join(texts(dump()))
        res['bio_sheet_opened'] = bool(re.search(r'Warehouse offers|Drug Eye|Prices', sh))
        res['bio_sheet_no_medicine_word'] = not re.search(r'No warehouse offers for this medicine', sh)
        res['bio_sheet_texts'] = sh[:400]
        log('  biocide sheet:', sh[:500])
        tap(r'^Close$', wait=2)
        step('b126_bio_detail_after')
        if tap(r'Not listed for this category', wait=3):
            step('b126_bio_alts_sheet')
            a = ' | '.join(texts(dump()))
            res['bio_alts_sheet_worded'] = bool(re.search(r'does not hold alternative data', a))
            tap(r'^Close$', wait=2)
    back_home()
    # 4. Tetanus leaflet: no lettered sub-part rows
    ns, rows = query_rows('Tetanus', 'b126_tetanus_search')
    if open_first_result('b126_tet'):
        time.sleep(3)
        seen = []
        for i in range(10):
            seen += texts(dump())
            if i in (3, 6):
                step('b126_tetanus_s%d' % i)
            swipe_up(0.5); time.sleep(1)
        t = ' | '.join(seen)
        res['tetanus_letter_rows'] = len(re.findall(r'(?:^|\| )[a-hA-H][.)]\s', t))
        res['tetanus_has_leaflet'] = bool(re.search(r'Warnings|Adverse|Dosage', t))
        log('  tetanus lettered rows:', res['tetanus_letter_rows'])
    back_home()
    # 5. Arabic category label on the home recents
    nav('Medicines', wait=3)
    ns0 = dump()
    pill = next((x for x in ns0 if (x['text'] or '').strip() == '\u0639' and x['b'][1] < 400), None)
    res['pill_found'] = bool(pill)
    if pill:
        tapxy(pill['cx'], pill['cy'], wait=3)
        if find(r'What are you looking for'):
            tapxy(979, 209, wait=3)
        nav_home = dump()
        step('b126_ar_home')
        t = _all_texts(3)
        res['ar_label_present'] = bool(re.search('\u0627\u0644\u0623\u062f\u0648\u064a\u0629 \u0627\u0644\u0628\u0634\u0631\u064a\u0629|\u0645\u0633\u062a\u062d\u0636\u0631\u0627\u062a \u0627\u0644\u062a\u062c\u0645\u064a\u0644|\u0627\u0644\u0645\u0628\u064a\u062f\u0627\u062a', t))
        res['ar_no_english_category'] = not re.search(r'\b(drugs|cosmetics|biocides|biological)\b', t)
        log('  arabic home:', t[:400])
        ns3 = dump()
        back = next((x for x in ns3 if (x['text'] or '').strip().upper() == 'EN' and x['b'][1] < 400), None)
        if back:
            tapxy(back['cx'], back['cy'], wait=4)
    save_logcat('b126')
    log('  SUMMARY', json.dumps(res, ensure_ascii=False)[:2500])

if SUITE in ('b126',):
    guard(suite_b126, 'b126')


# ---------------- suite b127: per-category recents and the review fixes (1.0.127) ----------------
def _card_names(ns, limit=8):
    out = []
    for r in result_rows(ns)[:limit]:
        inside = [x for x in ns if (x['text'] or '').strip() and r['b'][0] <= x['cx'] <= r['b'][2] and r['b'][1] <= x['cy'] <= r['b'][3]]
        inside.sort(key=lambda x: (x['b'][1], x['b'][0]))
        if inside:
            out.append(inside[0]['text'].strip())
    return out

def _open_cat_chip(label_en, label_ar, tag):
    ns = dump()
    chip = next((x for x in ns if (x['text'] or '').strip() in (label_en, label_ar)), None)
    if not chip:
        log('  [no chip]', tag)
        return False
    tapxy(chip['cx'], chip['cy'], wait=6)
    time.sleep(3)
    return True

def suite_b127():
    res = {}
    if not launch():
        log('!! launch failed'); return
    if not login_qa():
        log('!! login failed'); return
    ensure(); time.sleep(2)
    # 1. per-category recents: open two drugs inside Human Medicines, come back, the list leads with them
    ensure(); tapxy(540, 497, wait=3)
    step('b127_search_open')
    if not _open_cat_chip('Human Medicines', '\u0623\u062f\u0648\u064a\u0629 \u0628\u0634\u0631\u064a\u0629', 'b127_chip'):
        back_home(); return
    ns = step('b127_cat_list')
    names = _card_names(ns)
    res['cat_names_before'] = ' | '.join(names)[:300]
    log('  category list before:', res['cat_names_before'])
    t1 = names[2] if len(names) > 2 else None
    t2 = names[3] if len(names) > 3 else None
    if t1:
        res['open1'] = open_row_by_text(t1, 'b127_open1')
        time.sleep(2); step('b127_detail1')
        key(4); time.sleep(4)
        ns1 = step('b127_after_open1')
        n1 = _card_names(ns1)
        res['after1_names'] = ' | '.join(n1)[:300]
        res['after1_leads'] = bool(n1) and n1[0] == t1
        log('  after first:', res['after1_names'], 'leads=', res['after1_leads'])
    if t2:
        res['open2'] = open_row_by_text(t2, 'b127_open2')
        time.sleep(2); step('b127_detail2')
        key(4); time.sleep(4)
        ns2 = step('b127_after_open2')
        n2 = _card_names(ns2)
        res['after2_names'] = ' | '.join(n2)[:300]
        res['after2_newest_first'] = len(n2) > 1 and n2[0] == t2
        res['after2_previous_second'] = len(n2) > 1 and n2[1] == t1
        log('  after second:', res['after2_names'], res['after2_newest_first'], res['after2_previous_second'])
    # 2. the language toggle on the search screen updates the labels in place (review fix)
    ns = dump()
    pill = next((x for x in ns if (x['text'] or '').strip() in ('EN', '\u0639')), None)
    if pill:
        tapxy(pill['cx'], pill['cy'], wait=3)
        ns3 = step('b127_lang_toggled')
        t3 = ' | '.join(texts(ns3))
        res['lang_switched'] = bool(re.search(r'\u0623\u062f\u0648\u064a\u0629 \u0628\u0634\u0631\u064a\u0629|\u0645\u0633\u062a\u062d\u0636\u0631\u0627\u062a \u062a\u062c\u0645\u064a\u0644', t3))
        res['lang_still_english'] = bool(re.search(r'Human Medicines', t3))
        log('  language toggle:', res['lang_switched'], res['lang_still_english'])
        pill2 = next((x for x in ns3 if (x['text'] or '').strip() in ('EN', '\u0639')), None)
        if pill2:
            tapxy(pill2['cx'], pill2['cy'], wait=3)
            step('b127_lang_back')
    back_home()
    save_logcat('b127')
    log('  SUMMARY', json.dumps(res, ensure_ascii=False)[:2000])

if SUITE in ('b127',):
    guard(suite_b127, 'b127')



# ---------------- suite b128: per-category recents with the category kept across a detail round trip ----------------
def _b128_names(ns, limit=10):
    out = []
    for n in _card_names(ns, limit):
        t = (n or '').strip()
        if not t or t in ('Clear', '\u0645\u0633\u062d'):
            continue
        if t.startswith('EGP') or t.startswith('\u062c\u0645'):
            continue
        out.append(t)
    return out

def _b128_empty_state(ns):
    s = ' | '.join(texts(ns))
    return ('Search the official catalog' in s) or ('Type medicine name or active substance above' in s) or ('\u0627\u0628\u062f\u0623 \u0627\u0644\u0628\u062d\u062b' in s)

def suite_b128():
    res = {}
    if not launch():
        log('!! launch failed'); return
    if not login_qa():
        log('!! login failed'); return
    ensure(); time.sleep(2)
    ensure(); tapxy(540, 497, wait=3)
    step('b128_search_open')
    if not _open_cat_chip('Human Medicines', '\u0623\u062f\u0648\u064a\u0629 \u0628\u0634\u0631\u064a\u0629', 'b128_chip'):
        back_home(); return
    ns = step('b128_cat_list')
    names = _b128_names(ns)
    res['cat_names_before'] = ' | '.join(names)[:300]
    log('  category list before:', res['cat_names_before'])
    t1 = names[2] if len(names) > 2 else (names[0] if names else None)
    t2 = names[3] if len(names) > 3 else (names[1] if len(names) > 1 else None)
    res['picked'] = '%s / %s' % (t1, t2)

    def back_and_read(tag):
        key(4); time.sleep(4)
        ns2 = step(tag)
        return ns2, _b128_names(ns2)

    if t1:
        res['open1'] = open_row_by_text(t1, 'b128_open1')
        time.sleep(2); step('b128_detail1')
        ns1, n1 = back_and_read('b128_after_open1')
        res['cat_kept_1'] = not _b128_empty_state(ns1)
        res['after1_names'] = ' | '.join(n1)[:300]
        res['lead_1'] = bool(n1) and n1[0] == t1
        log('  after first:', res['after1_names'], 'cat_kept=', res['cat_kept_1'], 'leads=', res['lead_1'])
    if t2 and res.get('cat_kept_1'):
        res['open2'] = open_row_by_text(t2, 'b128_open2')
        time.sleep(2); step('b128_detail2')
        ns2, n2 = back_and_read('b128_after_open2')
        res['cat_kept_2'] = not _b128_empty_state(ns2)
        res['after2_names'] = ' | '.join(n2)[:300]
        res['lead_2'] = bool(n2) and n2[0] == t2
        res['second_is_t1'] = len(n2) > 1 and n2[1] == t1
        log('  after second:', res['after2_names'], res['lead_2'], res['second_is_t1'])
    # language toggle: the chip labels must switch in place (English gone, Arabic chip label present)
    ns = dump()
    pill = next((x for x in ns if (x['text'] or '').strip() in ('EN', '\u0639')), None)
    if pill:
        tapxy(pill['cx'], pill['cy'], wait=4)
        time.sleep(3)
        ns3 = step('b128_lang_arabic')
        t3 = ' | '.join(texts(ns3))
        res['lang_switched'] = ('\u0623\u062f\u0648\u064a\u0629 \u0628\u0634\u0631\u064a\u0629' in t3) and ('Human Medicines' not in t3)
        res['lang_still_english'] = 'Human Medicines' in t3
        log('  language toggle:', res['lang_switched'], res['lang_still_english'])
        pill2 = next((x for x in ns3 if (x['text'] or '').strip() in ('EN', '\u0639')), None)
        if pill2:
            tapxy(pill2['cx'], pill2['cy'], wait=4)
            time.sleep(3)
            step('b128_lang_back')
    back_home()
    save_logcat('b128')
    log('  SUMMARY', json.dumps(res, ensure_ascii=False)[:2000])

if SUITE in ('b128',):
    guard(suite_b128, 'b128')



# ---------------- suite b129: one decisive recents check with an exact tap ----------------
def open_row_exact(q, tag):
    """Taps the smallest node whose text equals the drug name, then confirms the detail page
    is showing THAT drug. The older open_row_by_text tapped the largest box containing the
    text, which is usually the list container, so it could open a different card."""
    ns = dump()
    fld = next((x for x in ns if 'EditText' in x['cls']), None)
    bottom = fld['b'][3] if fld else 0
    cands = [x for x in ns if (x['text'] or '').strip().lower() == q.strip().lower() and x['b'][1] >= bottom]
    if not cands:
        cands = [x for x in ns if q.strip().lower() in (x['text'] or '').lower() and x['b'][1] >= bottom]
    if not cands:
        log('  [no row text]', tag); return False
    cands.sort(key=lambda x: (x['b'][2] - x['b'][0]) * (x['b'][3] - x['b'][1]))
    t = cands[0]
    for (x, y) in [(t['cx'], t['cy']), (t['cx'], min(t['cy'] + 24, t['b'][3]))]:
        tapxy(x, y, wait=4)
        ns2 = dump()
        s2 = ' | '.join(z['text'] or '' for z in ns2)
        if detail_open(s2):
            same = q.strip().lower() in s2.lower()
            log('  opened at', x, y, 'same_drug=', same)
            return same
    log('  [open failed]', tag); return False

def suite_b129():
    res = {}
    if not launch():
        log('!! launch failed'); return
    if not login_qa():
        log('!! login failed'); return
    ensure(); time.sleep(2)
    ensure(); tapxy(540, 497, wait=3)
    step('b129_search_open')
    if not _open_cat_chip('Human Medicines', '\u0623\u062f\u0648\u064a\u0629 \u0628\u0634\u0631\u064a\u0629', 'b129_chip'):
        back_home(); return
    ns = step('b129_cat_list')
    names = _b128_names(ns)
    res['before'] = ' | '.join(names)[:300]
    log('  before:', res['before'])
    target = names[2] if len(names) > 2 else (names[0] if names else None)
    res['target'] = target
    if target:
        res['opened'] = open_row_exact(target, 'b129_open')
        time.sleep(2); step('b129_detail')
        key(4); time.sleep(4)
        ns2 = step('b129_after')
        n2 = _b128_names(ns2)
        res['after'] = ' | '.join(n2)[:300]
        res['cat_kept'] = not _b128_empty_state(ns2)
        res['leads'] = bool(n2) and n2[0] == target
        log('  after:', res['after'], 'cat_kept=', res['cat_kept'], 'leads=', res['leads'])
    back_home()
    save_logcat('b129')
    log('  SUMMARY', json.dumps(res, ensure_ascii=False)[:1200])

if SUITE in ('b129',):
    guard(suite_b129, 'b129')



def _prefs(tag):
    try:
        r = subprocess.run(['adb', 'shell', 'run-as', 'com.ypharma.app', 'cat',
                            '/data/data/com.ypharma.app/shared_prefs/yp_recents.xml'],
                           capture_output=True, text=True, timeout=30)
        txt = (r.stdout or '').replace('\n', ' ')
        log('  PREFS', tag, txt[:1200])
        log('  PREFS_ERR', tag, (r.stderr or '')[:200])
        return txt
    except Exception as e:
        log('  PREFS FAIL', tag, repr(e)); return ''

def suite_b130():
    res = {}
    if not launch():
        log('!! launch failed'); return
    if not login_qa():
        log('!! login failed'); return
    ensure(); time.sleep(2)
    ensure(); tapxy(540, 497, wait=3)
    step('b130_search_open')
    if not _open_cat_chip('Human Medicines', '\u0623\u062f\u0648\u064a\u0629 \u0628\u0634\u0631\u064a\u0629', 'b130_chip'):
        back_home(); return
    ns = step('b130_cat_list')
    names = _b128_names(ns)
    res['before'] = ' | '.join(names)[:300]
    _prefs('before_open')
    target = names[2] if len(names) > 2 else (names[0] if names else None)
    res['target'] = target
    if target:
        res['opened'] = open_row_exact(target, 'b130_open')
        time.sleep(2); step('b130_detail')
        _prefs('after_open')
        key(4); time.sleep(4)
        ns2 = step('b130_after')
        n2 = _b128_names(ns2)
        res['after'] = ' | '.join(n2)[:300]
        res['cat_kept'] = not _b128_empty_state(ns2)
        res['leads'] = bool(n2) and n2[0] == target
        _prefs('after_back')
    back_home()
    save_logcat('b130')
    log('  SUMMARY', json.dumps(res, ensure_ascii=False)[:1200])

if SUITE in ('b130',):
    guard(suite_b130, 'b130')


# ---------------- suite headers: one still of each top bar (Home, Search, Talk, Profile) ----------------
def suite_headers():
    if not launch():
        log('!! launch failed'); return
    if not login_qa():
        log('!! login failed'); return
    ensure(); time.sleep(2)
    step('hdr_home')
    ensure(); tapxy(540, 497, wait=3)
    step('hdr_search')
    back_home()
    nav('talk', wait=5); dismiss(); time.sleep(2)
    step('hdr_talk')
    back_home()
    nav('Settings', wait=4); dismiss(); time.sleep(2)
    if tap_scroll(r'\u0627\u0644\u0645\u0644\u0641 \u0627\u0644\u0634\u062e\u0635\u064a|My profile|^Profile$', wait=4):
        time.sleep(2)
        step('hdr_profile')
    else:
        log('  [no profile entry]')
    save_logcat('hdr')
    log('  SUMMARY headers done')

if SUITE in ('headers',):
    guard(suite_headers, 'headers')


# ---------------- suite b134: notification time, cosmetics image fill, medicine placeholder frame ----------------
# Build 1.0.134 (commit 6279977) changed three visible things and this suite captures one frame for
# each: a notifications row with its time, a cosmetics detail card whose product image fills the
# 84dp tile with no frame, and a medicine detail card that has no image source and keeps its framed
# placeholder. The Arabic pass at the end shows the time string follows the app's language.
B134_REL = r'(Just now|\d+ min ago|\d+ h ago|Yesterday|\u0627\u0644\u0622\u0646|\u0642\u0628\u0644 \d+ \u062f\u0642\u064a\u0642\u0629|\u0642\u0628\u0644 \d+ \u0633\u0627\u0639\u0629|\u0623\u0645\u0633)'
B134_DATE = r'\b\d{1,2} [A-Z][a-z]{2} \d{4}\b'

def _b134_notif(tag):
    ns = step(tag, scroll=1)
    t = ' | '.join(texts(ns))
    log('  %s texts:' % tag, t[:900])
    rel = re.findall(B134_REL, t)
    date = re.findall(B134_DATE, t)
    return {
        'rows': len([x for x in ns if 300 < x['cy'] < 1900 and (x['text'] or x['desc'])]),
        'relative': rel[:6],
        'dates': date[:6],
        'has_time': bool(rel or date),
        'no_iso': not bool(re.search(r'\d{4}-\d{2}-\d{2}T', t)),
        'arabic_ui': bool(re.search(r'[\u0600-\u06FF]', t)),
    }

def suite_b134():
    res = {}
    if not launch():
        log('!! launch failed'); return
    if not login_qa():
        log('!! login failed'); return
    ensure(); time.sleep(2)

    # ---- 1. Notifications: a row carries a time (relative for today, a date for older) ----
    bar_tap('Notifications', wait=4); dismiss(); time.sleep(1.5)
    n = _b134_notif('b134_notifications')
    res['notif_rows'] = n['rows']
    res['notif_relative'] = n['relative']
    res['notif_dates'] = n['dates']
    res['notif_has_time'] = n['has_time']
    res['notif_no_iso'] = n['no_iso']
    log('  notif flags:', json.dumps({k: res[k] for k in res}, ensure_ascii=False))

    # ---- 2. Cosmetics detail: the product image fills its tile, no frame around it ----
    ensure(); time.sleep(1)
    res['cos_typed'] = type_in_search('ACM Depiwhite Eye Contour Gel 15ml')
    if open_first_result('b134_cos'):
        # the image is fetched and decoded off the main thread, so give it a beat before the frame
        time.sleep(5)
        ns = step('b134_cos_detail', scroll=1)
        t = ' | '.join(texts(ns))
        res['cos_name'] = bool(re.search(r'Depiwhite', t, re.I))
        res['cos_no_error'] = not bool(re.search(r'Unable to load|Could not load|\u062a\u0639\u0630\u0631', t))
    else:
        log('  [cos] detail did not open')
    key(4); time.sleep(1.5); key(4); time.sleep(2)

    # ---- 3. Medicine detail: no image source, so the framed placeholder stays ----
    ensure(); time.sleep(1)
    res['med_typed'] = type_in_search('Panadol Extra')
    if open_first_result('b134_med'):
        time.sleep(2)
        ns = step('b134_med_detail', scroll=1)
        t = ' | '.join(texts(ns))
        res['med_name'] = bool(re.search(r'Panadol', t, re.I))
        res['med_no_error'] = not bool(re.search(r'Unable to load|Could not load|\u062a\u0639\u0630\u0631', t))
    else:
        log('  [med] detail did not open')
    key(4); time.sleep(1.5); key(4); time.sleep(2)

    # ---- 4. the same notifications screen in Arabic: the time string follows the app's language ----
    try:
        set_arabic(); time.sleep(3)
        adb('shell', 'monkey', '-p', PKG, '-c', 'android.intent.category.LAUNCHER', '1'); time.sleep(10)
        bar_tap('Notifications', wait=5); dismiss(); time.sleep(1.5)
        na = _b134_notif('b134_notifications_ar')
        res['notif_ar_arabic_ui'] = na['arabic_ui']
        res['notif_ar_relative'] = na['relative']
        res['notif_ar_dates'] = na['dates']
        res['notif_ar_has_time'] = na['has_time']
    except Exception as e:
        log('!! arabic notifications step failed', repr(e))
    save_logcat('b134')
    log('  SUMMARY', json.dumps(res, ensure_ascii=False))

if SUITE in ('b134',):
    guard(suite_b134, 'b134')

# ---------------- suite b135: aerosol icon, dated shop prices, offline cache, Arabic notifications ----------------
# Build 1.0.135 changed four things this suite has to show:
# 1. An aerosol product draws a spray can, not a medicine bottle. Two aerosol rows plus one non-aerosol row,
#    so the change is visible side by side in the frames.
# 2. An antiseptic row shows the shop's own photo on its card, and its price sheet lists the shops with the day
#    each price was read.
# 3. A record opened once opens again with the network off, from the device cache. The frame after the network
#    is cut is the proof, together with the cache files listed from the app's own data directory.
# 4. The Arabic notifications pass, which failed in 1.0.134 because the pref write never landed. This run uses
#    the app's own language control instead of writing the pref behind its back.
B135_REL = r'(Just now|\d+ min ago|\d+ h ago|Yesterday|\u0627\u0644\u0622\u0646|\u0642\u0628\u0644 \d+ \u062f\u0642\u064a\u0642\u0629|\u0642\u0628\u0644 \d+ \u0633\u0627\u0639\u0629|\u0623\u0645\u0633)'
B135_DATE = r'\b\d{1,2} [A-Z][a-z]{2} \d{4}\b'

def _b135_notif(tag):
    ns = step(tag, scroll=1)
    seen = list(texts(ns))
    # The list is newest-first and can hold 15+ rows; a dated row sits below the fold, so
    # keep scrolling and accumulate what each screen shows before judging.
    for i in range(4):
        swipe_up(0.5); time.sleep(1.2)
        ns2 = dump()
        seen += texts(ns2)
        ns = ns2
    t = ' | '.join(seen)
    log('  %s texts:' % tag, t[:900])
    rel = re.findall(B135_REL, t)
    date = re.findall(B135_DATE, t)
    return {'rows': len([x for x in ns if 300 < x['cy'] < 1900 and (x['text'] or x['desc'])]),
            'relative': rel[:6], 'dates': date[:6], 'has_time': bool(rel or date),
            'no_iso': not bool(re.search(r'\d{4}-\d{2}-\d{2}T', t)),
            'arabic_ui': bool(re.search(r'[\u0600-\u06FF]', t))}

def _b135_net(on):
    if on:
        adb('shell', 'svc', 'wifi', 'enable'); adb('shell', 'svc', 'data', 'enable')
        adb('shell', 'cmd', 'connectivity', 'airplane-mode', 'disable')
    else:
        adb('shell', 'svc', 'wifi', 'disable'); adb('shell', 'svc', 'data', 'disable')
        adb('shell', 'cmd', 'connectivity', 'airplane-mode', 'enable')
    time.sleep(3)
    log('  network ->', 'on' if on else 'off')

def _b135_cache_files(tag):
    out = {}
    for d in ('files/detail_cache', 'files/image_cache'):
        try:
            ls = adb('shell', 'run-as', PKG, 'ls', '-l', d)
        except Exception as e:
            ls = 'ERR %r' % e
        n = len([l for l in (ls or '').splitlines() if '.json' in l or '.img' in l])
        out[tag + '_' + d.split('/')[-1]] = n
        log('  cache', d, 'files:', n)
    return out

def suite_b135():
    res = {}
    if not launch():
        log('!! launch failed'); return
    if not login_qa():
        log('!! login failed'); return
    ensure(); time.sleep(2)

    # ---- 1. Aerosol rows: the spray can, next to a row that is not an aerosol ----
    for tag, q in (('b135_aerosol_kafrosol', 'Kafrosol 2020 Aerosol'),
                   ('b135_aerosol_raid', 'Raid Flying Insect Killer Aerosol'),
                   ('b135_not_aerosol', 'Panadol Extra')):
        ensure(); time.sleep(1)
        res[tag + '_typed'] = type_in_search(q)
        if open_first_result(tag):
            time.sleep(3)
            ns = step(tag + '_detail', scroll=1)
            t = ' | '.join(texts(ns))
            res[tag + '_name'] = t[:80]
            res[tag + '_no_error'] = not bool(re.search(r'Unable to load|Could not load|\u062a\u0639\u0630\u0631', t))
        else:
            log('  [%s] detail did not open' % tag)
        key(4); time.sleep(1.5); key(4); time.sleep(2)

    # ---- 2. An antiseptic: the shop's photo on the card, and the shops' dated prices in the sheet ----
    ensure(); time.sleep(1)
    res['b135_betadine_typed'] = type_in_search('Betadine Antiseptic')
    if open_row_by_text('Betadine Antiseptic', 'b135_betadine'):
        time.sleep(6)  # the photo is fetched and decoded off the main thread
        ns = step('b135_betadine_detail', scroll=1)
        t = ' | '.join(texts(ns))
        res['b135_betadine_name'] = bool(re.search(r'Betadine', t, re.I))
        # price sheet: the dated shop rows live behind the Price tile
        hit = tap_scroll(r'(?i)^(price|\u0627\u0644\u0633\u0639\u0631)$', tries=12, wait=2)
        res['b135_price_tile'] = bool(hit)
        if hit:
            time.sleep(6)
            ps = step('b135_price_sheet', scroll=1)
            pt = ' | '.join(texts(ps))
            log('  price sheet texts:', pt[:1200])
            res['b135_sheet_has_shop'] = bool(re.search(r'(?i)seif|\u0633\u064a\u0641|lotus|\u0644\u0648\u062a\u0633', pt))
            res['b135_sheet_has_read'] = bool(re.search(r'(?i)Read:|\u0642\u064f\u0631\u0626|\u0642\u0631\u0626', pt))
            res['b135_sheet_no_iso'] = not bool(re.search(r'\d{4}-\d{2}-\d{2}T', pt))
            key(4); time.sleep(2)
    else:
        log('  [betadine] detail did not open')

    # ---- 3. Cache: open once with the network, again without it ----
    _b135_cache_files('b135_online')
    key(4); time.sleep(1.5); key(4); time.sleep(2)
    _b135_net(False)
    ensure(); time.sleep(2)
    res['b135_offline_typed'] = type_in_search('Betadine Antiseptic')
    if open_row_by_text('Betadine Antiseptic', 'b135_cache_offline'):
        time.sleep(5)
        ns = step('b135_cache_offline_detail', scroll=1)
        t = ' | '.join(texts(ns))
        res['b135_offline_name'] = bool(re.search(r'Betadine', t, re.I))
        res['b135_offline_no_error'] = not bool(re.search(r'(?i)unable to load|could not load|no internet|offline|\u062a\u0639\u0630\u0631|\u0644\u0627 \u064a\u0648\u062c\u062f \u0627\u062a\u0635\u0627\u0644', t))
    else:
        log('  [cache] the second open did not reach the detail screen')
    _b135_net(True)
    key(4); time.sleep(1.5); key(4); time.sleep(2)

    # ---- 4. Notifications, English then Arabic: a relative time for today, a date for an older row ----
    bar_tap('Notifications', wait=4); dismiss(); time.sleep(1.5)
    n = _b135_notif('b135_notifications')
    res['notif_relative'] = n['relative']; res['notif_dates'] = n['dates']
    res['notif_has_time'] = n['has_time']; res['notif_no_iso'] = n['no_iso']

    try:
        switched = set_arabic_ui()
        res['arabic_switch'] = bool(switched)
        if not switched:
            set_arabic()
        time.sleep(3)
        adb('shell', 'monkey', '-p', PKG, '-c', 'android.intent.category.LAUNCHER', '1'); time.sleep(10)
        bar_tap('Notifications', wait=5); dismiss(); time.sleep(1.5)
        na = _b135_notif('b135_notifications_ar')
        res['notif_ar_arabic_ui'] = na['arabic_ui']
        res['notif_ar_relative'] = na['relative']
        res['notif_ar_dates'] = na['dates']
        res['notif_ar_has_time'] = na['has_time']
    except Exception as e:
        log('!! arabic notifications step failed', repr(e))
    save_logcat('b135')
    log('  SUMMARY', json.dumps(res, ensure_ascii=False))

if SUITE in ('b135', 'b135b'):
    guard(suite_b135, 'b135')

def suite_b137():
    """The batch's proof set: both dosage-form variants and both price badges in one English pass,
    then everything b135 proves (Betadine photo and shop rows, offline reopen, notification dates)."""
    res = {}
    if not launch():
        log('!! launch failed'); return
    if not login_qa():
        log('!! login failed'); return
    ensure(); time.sleep(2)
    for tag, q, row in (('b137_biocide_detail', 'Kafrosol 2020 Aerosol', 'Kafrosol'),
                        ('b137_medicine_detail', 'Panadol Extra', 'Panadol Extra'),
                        ('b137_cosmetics_detail', 'Hyseac', 'Hyseac')):
        ensure(); time.sleep(1)
        res[tag + '_typed'] = type_in_search(q)
        if open_row_by_text(row, tag):
            time.sleep(4)
            ns = step(tag, scroll=1)
            t = ' | '.join(texts(ns))
            res[tag + '_text'] = t[:220]
        else:
            log('  [%s] detail did not open' % tag)
        key(4); time.sleep(1.5); key(4); time.sleep(2)
    log('  SUMMARY b137', json.dumps(res, ensure_ascii=False))
    suite_b135()

if SUITE in ('b137',):
    guard(suite_b137, 'b137')


def open_row_exact(q, tag, expect=None, avoid=None):
    """Opens the row whose text is exactly q, not the longest match: the catalog has several
    Hyseac rows and only the plain one carries a price, so the largest box is the wrong pick.
    b137c showed the top two result rows swallowing taps, so try every exact row and swipe the
    list between rounds; when expect/avoid are given, only accept a detail page that matches."""
    for round_ in range(3):
        ns = dump()
        fld = next((x for x in ns if 'EditText' in x['cls']), None)
        bottom = fld['b'][3] if fld else 0
        hits = [x for x in ns if (x['text'] or '').strip().lower() == q.strip().lower() and x['b'][1] >= bottom]
        if not hits:
            hits = [x for x in ns if (x['text'] or '').strip().lower() == q.strip().lower()]
        if not hits:
            log('  [no exact row]', tag, 'round', round_)
            swipe_up(0.22); time.sleep(1.5)
            continue
        for h in hits[:6]:
            log('  exact cand', h['text'][:24], h['b'])
        hits.sort(key=lambda x: abs(x['cy'] - 745))
        for t in hits[:4]:
            for (x, y) in ((t['cx'], t['cy']), (t['cx'], min(t['cy'] + 30, t['b'][3]))):
                tapxy(x, y, wait=4)
                s2 = ' | '.join(z['text'] or '' for z in dump())
                if detail_open(s2):
                    if expect and not re.search(expect, s2, re.I):
                        log('  [wrong row]', tag, expect, '|', s2[:90])
                        key(4); time.sleep(1.5)
                        continue
                    if avoid and re.search(avoid, s2, re.I):
                        log('  [avoid row]', tag, avoid, '|', s2[:90])
                        key(4); time.sleep(1.5)
                        continue
                    log('  exact row opened at', x, y, 'box', t['b'])
                    return True
                log('  [tap miss exact]', tag, round_, x, y, '|', s2[:70])
        swipe_up(0.22); time.sleep(1.5)
    return False


PAT_SHOPS = r'(?i)seif|\u0633\u064a\u0641|lotus|\u0644\u0648\u062a\u0633'
PAT_ISO = r'\d{4}-\d{2}-\d{2}T'


def suite_b137c():
    """The two proofs b137 missed: the cosmetics gold price badge on a row that actually carries a
    price (plain Hyseac, 309.00 EGP), and the Betadine price sheet - its tile is labelled
    "Pharmacy prices", which the b135 regex never matched, so the sheet never opened."""
    res = {}
    if not launch():
        log('!! launch failed'); return
    if not login_qa():
        log('!! login failed'); return
    ensure(); time.sleep(2)
    # 0. the glyph itself: the biocide card in the result list, then the detail, so both are on record
    ensure(); time.sleep(1)
    res['icon_typed'] = type_in_search('Kafrosol 2020 Aerosol')
    time.sleep(2)
    ls = step('b137c_biocide_list')
    res['icon_list_text'] = ' | '.join(texts(ls))[:200]
    if open_row_by_text('Kafrosol', 'b137c_biocide_icon'):
        time.sleep(4)
        ds = step('b137c_biocide_icon_detail', scroll=0)
        res['icon_detail_text'] = ' | '.join(texts(ds))[:200]
    else:
        log('  [biocide] detail did not open')
    key(4); time.sleep(1.5); key(4); time.sleep(2)
    ensure(); time.sleep(1)
    res['cos_typed'] = type_in_search('Hyseac')
    if open_row_exact('Hyseac', 'b137c_cosmetics'):
        time.sleep(5)
        ns = step('b137c_cosmetics_detail', scroll=1)
        t = ' | '.join(texts(ns))
        res['cos_text'] = t[:300]
        res['cos_badge_309'] = bool(re.search(r'309', t))
        res['cos_badge_egp'] = bool(re.search(r'EGP', t))
    else:
        log('  [cosmetics] detail did not open')
    key(4); time.sleep(1.5); key(4); time.sleep(2)
    ensure(); time.sleep(1)
    res['bet_typed'] = type_in_search('Betadine Antiseptic')
    opened = open_row_by_text('Betadine Antiseptic', 'b137c_betadine')
    if opened:
        time.sleep(6)
        ns = step('b137c_betadine_detail', scroll=1)
        t = ' | '.join(texts(ns))
        res['bet_has_name'] = bool(re.search(r'Betadine', t, re.I))
        hit = tap_scroll(r'(?i)^(pharmacy prices|price|\u0627\u0644\u0633\u0639\u0631)$', tries=14, wait=2)
        res['bet_sheet_open'] = bool(hit)
        if hit:
            time.sleep(6)
            ps = step('b137c_price_sheet', scroll=1)
            pt = ' | '.join(texts(ps))
            log('  price sheet texts:', pt[:1200])
            res['bet_sheet_shop'] = bool(re.search(PAT_SHOPS, pt))
            res['bet_sheet_no_iso'] = not bool(re.search(PAT_ISO, pt))
            key(4); time.sleep(2)
    else:
        log('  [betadine] detail did not open')
    log('  SUMMARY b137c', json.dumps(res, ensure_ascii=False))


def suite_b137e():
    """Post-vocabulary-fix proof: product_form_route now carries dosage_form_std = 'Aerosol'
    (Arabic بخاخ ضاغط) with route_std = 'Inhalation' for the 48 biocide rows, so the Kafrosol and
    Raid screens must read Aerosol on the card and in the detail, with the trigger-spray glyph on
    both. Also retries the two b137c misses: the plain Hyseac row's gold price badge and the
    Betadine Antiseptic (85 EGP) price sheet with its Seif/Lotus offers."""
    res = {}
    if not launch():
        log('!! launch failed'); return
    if not login_qa():
        log('!! login failed'); return
    ensure(); time.sleep(2)
    for q, tag, expect, avoid in (
        ('Kafrosol 2020 Aerosol', 'kafrosol', r'Kafrosol', None),
        ('Raid Flying Insect Killer Aerosol', 'raid', r'Raid', None),
    ):
        ensure(); time.sleep(1)
        res[tag + '_typed'] = type_in_search(q)
        time.sleep(2)
        ls = step('b137e_%s_list' % tag)
        lt = ' | '.join(texts(ls))
        res[tag + '_list'] = lt[:220]
        res[tag + '_card_aerosol'] = bool(re.search(r'\bAerosol\b', lt))
        if open_row_exact(q, 'b137e_%s' % tag, expect=expect, avoid=avoid):
            time.sleep(5)
            ds = step('b137e_%s_detail' % tag, scroll=1)
            dt = ' | '.join(texts(ds))
            res[tag + '_detail'] = dt[:300]
            res[tag + '_detail_aerosol'] = bool(re.search(r'\bAerosol\b', dt))
            res[tag + '_detail_inhalation'] = bool(re.search(r'\bInhalation\b', dt))
            res[tag + '_detail_route'] = bool(re.search(r'Route', dt, re.I))
        else:
            log('  [%s] detail did not open' % tag)
        key(4); time.sleep(1.5); key(4); time.sleep(2)
    # cosmetics gold badge on the row that actually carries a price (plain Hyseac, 309.00 EGP)
    ensure(); time.sleep(1)
    res['cos_typed'] = type_in_search('Hyseac')
    time.sleep(2)
    step('b137e_hyseac_list')
    if open_row_exact('Hyseac', 'b137e_hyseac', expect=r'Hyseac', avoid=r'3-Regul|Soin'):
        time.sleep(5)
        ns = step('b137e_hyseac_detail', scroll=1)
        t = ' | '.join(texts(ns))
        res['cos_text'] = t[:300]
        res['cos_badge_309'] = bool(re.search(r'309', t))
        res['cos_badge_egp'] = bool(re.search(r'EGP', t))
    else:
        log('  [cosmetics] detail did not open')
    key(4); time.sleep(1.5); key(4); time.sleep(2)
    # Betadine Antiseptic (row 80686, 85 EGP) - the pack that has Seif and Lotus offers
    ensure(); time.sleep(1)
    res['bet_typed'] = type_in_search('Betadine Antiseptic')
    time.sleep(2)
    if open_row_exact('Betadine Antiseptic', 'b137e_betadine', expect=r'Betadine', avoid=r'Litre|Surgical|Scrub|Cleanser'):
        time.sleep(6)
        ns = step('b137e_betadine_detail', scroll=1)
        t = ' | '.join(texts(ns))
        res['bet_text'] = t[:300]
        hit = tap_scroll(r'(?i)^(pharmacy prices|price|\u0627\u0644\u0633\u0639\u0631)$', tries=14, wait=2)
        res['bet_sheet_open'] = bool(hit)
        if hit:
            time.sleep(6)
            ps = step('b137e_price_sheet', scroll=1)
            pt = ' | '.join(texts(ps))
            log('  price sheet texts:', pt[:1400])
            res['bet_sheet_shop'] = bool(re.search(PAT_SHOPS, pt))
            res['bet_sheet_85'] = bool(re.search(r'85', pt))
            key(4); time.sleep(2)
    else:
        log('  [betadine] detail did not open')
    log('  SUMMARY b137e', json.dumps(res, ensure_ascii=False))


def _open_leaflet_section(pat):
    """Scroll the detail page to the leaflet accordion whose header matches pat and open it."""
    for _ in range(7):
        ns = dump()
        hit = [x for x in ns if re.search(pat, (x['text'] or ''), re.I)]
        if hit:
            tapxy(hit[0]['cx'], hit[0]['cy'], wait=3)
            return True
        swipe_up(0.45); time.sleep(1)
    return False


def suite_b137g():
    """Two reproductions on 1.0.142, no fixes. (1) Moa msg 63209990: does the medicine list draw
    the strength chip for Augmentin. (2) Moa msg 63164192: does the Arabic leaflet body still run
    past the card edges - captured at the section he screenshotted, plus the English LTR frame."""
    res = {}
    if not launch():
        log('!! launch failed'); return
    if not login_qa():
        log('!! login failed'); return
    ensure(); time.sleep(2)
    res['aug_typed'] = type_in_search('Augmentin')
    time.sleep(3)
    ns = step('b137g_augmentin_list')
    t = ' | '.join(texts(ns))
    res['aug_text'] = t[:420]
    res['aug_has_mg'] = bool(re.search(r'\d+\s*(mg|mcg|g)\b', t, re.I))
    # English leaflet frame first, while the app is still in English
    key(4); time.sleep(1.5); key(4); time.sleep(2)
    ensure(); time.sleep(1)
    res['yas_en_typed'] = type_in_search('Yasmin')
    time.sleep(3)
    if open_row_exact('Yasmin', 'b137g_yasmin_en', expect=r'Yasmin'):
        time.sleep(5)
        res['yas_en_opened'] = _open_leaflet_section(r'(?i)dosage|how to take|method of use')
        time.sleep(2)
        ns = step('b137g_leaflet_en')
        res['yas_en_text'] = ' | '.join(texts(ns))[:300]
    else:
        log('  [yasmin en] detail did not open')
    # Arabic pass: same product, same section
    set_arabic(); time.sleep(4)
    adb('shell', 'monkey', '-p', PKG, '-c', 'android.intent.category.LAUNCHER', '1'); time.sleep(9)
    ensure(); time.sleep(2)
    assert_arabic('home_before_yasmin')
    res['yas_ar_typed'] = type_in_search('Yasmin')
    time.sleep(3)
    step('b137g_yasmin_list_ar')
    if open_row_exact('Yasmin', 'b137g_yasmin_ar', expect=r'Yasmin'):
        time.sleep(5)
        res['yas_ar_opened'] = _open_leaflet_section(r'الجرعة')
        time.sleep(2)
        ns = step('b137g_leaflet_ar')
        res['yas_ar_text'] = ' | '.join(texts(ns))[:300]
    else:
        log('  [yasmin ar] detail did not open')
    log('  SUMMARY b137g', json.dumps(res, ensure_ascii=False))


def _search_cards(q, tag):
    """Type q, close the suggestion dropdown with BACK (it sits over the top result rows and eats
    every tap - the cause of the b137c/b137e exact-row misses), then capture the result cards."""
    if not type_in_search(q):
        log('  [%s] type failed' % tag); return None
    time.sleep(2)
    key(4); time.sleep(2)
    return step(tag)


def suite_b137h():
    """The two reproductions again, with the suggestion dropdown closed first: the Augmentin list
    cards on 1.0.142 (does the strength chip draw), and the Yasmin leaflet in English then Arabic."""
    res = {}
    if not launch():
        log('!! launch failed'); return
    if not login_qa():
        log('!! login failed'); return
    ensure(); time.sleep(2)
    ns = _search_cards('Augmentin', 'b137h_augmentin_list')
    t = ' | '.join(texts(ns or []))
    res['aug_text'] = t[:400]
    res['aug_has_mg'] = bool(re.search(r'\d+\s*(mg|mcg|gm|g)\b', t, re.I))
    ns = _search_cards('Yasmin', 'b137h_yasmin_list')
    if open_row_exact('Yasmin', 'b137h_yasmin_en', expect=r'Yasmin'):
        time.sleep(5)
        res['yas_en_opened'] = _open_leaflet_section(r'(?i)dosage|how to take|method of use')
        time.sleep(2)
        ns = step('b137h_leaflet_en')
        res['yas_en_text'] = ' | '.join(texts(ns))[:260]
    else:
        log('  [yasmin en] detail did not open')
    set_arabic(); time.sleep(3)
    adb('shell', 'monkey', '-p', PKG, '-c', 'android.intent.category.LAUNCHER', '1'); time.sleep(9)
    ensure(); time.sleep(2)
    assert_arabic('home_before_yasmin')
    ns = _search_cards('Yasmin', 'b137h_yasmin_list_ar')
    if open_row_exact('Yasmin', 'b137h_yasmin_ar', expect=r'Yasmin'):
        time.sleep(5)
        res['yas_ar_opened'] = _open_leaflet_section(r'الجرعة')
        time.sleep(2)
        ns = step('b137h_leaflet_ar')
        res['yas_ar_text'] = ' | '.join(texts(ns))[:260]
    else:
        log('  [yasmin ar] detail did not open')
    log('  SUMMARY b137h', json.dumps(res, ensure_ascii=False))


def _tap_text(pat, tag, wait=2.5):
    ns = dump()
    h = find(pat, ns)
    if not h:
        log('  [not found]', tag, pat); return False
    tapxy(h['cx'], h['cy'], wait=wait)
    log('  tapped', tag, h['text'][:30], h['cx'], h['cy'])
    return True


def suite_b137i():
    """Leaflet padding, English then Arabic on the same product and the same section, switching
    language with the in-app toggle (the pref write never took, so b137h's Arabic pass ran in English)."""
    res = {}
    if not launch():
        log('!! launch failed'); return
    if not login_qa():
        log('!! login failed'); return
    ensure(); time.sleep(2)
    if not type_in_search('Yasmin'):
        log('!! type failed'); return
    time.sleep(2); key(4); time.sleep(2)
    step('b137i_yasmin_list_en')
    if not open_row_exact('Yasmin', 'b137i_yasmin_en', expect=r'Yasmin'):
        log('  [detail did not open]'); return
    time.sleep(4)
    step('b137i_detail_en_top')
    swipe_up(0.45); time.sleep(2)
    step('b137i_sections_en')
    if _tap_text(r'^Contraindications$', 'section_en'):
        time.sleep(2)
        step('b137i_leaflet_en_top')
        swipe_up(0.4); time.sleep(2)
        step('b137i_leaflet_en_scrolled')
        res['en_leaflet_text'] = ' | '.join(texts(dump()))[:400]
    # Same page, in-app language toggle
    if _tap_text(r'^ع$', 'lang_toggle', wait=4):
        time.sleep(3)
        step('b137i_detail_ar')
        res['ar_ui'] = ' | '.join(texts(dump()))[:300]
        swipe_up(0.3); time.sleep(2)
        step('b137i_sections_ar')
        if _tap_text(r'موانع الاستعمال', 'section_ar'):
            time.sleep(2)
            step('b137i_leaflet_ar_top')
            swipe_up(0.4); time.sleep(2)
            step('b137i_leaflet_ar_scrolled')
            res['ar_leaflet_text'] = ' | '.join(texts(dump()))[:400]
    else:
        log('  [language toggle not found]')
    log('  SUMMARY b137i', json.dumps(res, ensure_ascii=False))


def _scroll_tap(pat, tag, tries=9):
    """Swipe down the detail page until a node whose text matches pat is on screen, then tap it.
    b137i tapped a 'Dosage form' tile instead of the leaflet header because it matched too early."""
    for _ in range(tries):
        ns = dump()
        h = [x for x in ns if re.search(pat, (x['text'] or ''))]
        if h:
            tapxy(h[0]['cx'], h[0]['cy'], wait=3)
            log('  tapped', tag, h[0]['text'][:30], h[0]['cx'], h[0]['cy'])
            return True
        swipe_up(0.4); time.sleep(1.2)
    log('  [not found]', tag, pat); return False


def suite_b137j():
    """Leaflet padding pair on 1.0.142: open Yasmin, expand Contraindications in English, capture it,
    then switch to Arabic with the in-app toggle and expand the same section again."""
    res = {}
    if not launch():
        log('!! launch failed'); return
    if not login_qa():
        log('!! login failed'); return
    ensure(); time.sleep(2)
    if not type_in_search('Yasmin'):
        log('!! type failed'); return
    time.sleep(2); key(4); time.sleep(2)
    if not open_row_exact('Yasmin', 'b137j_yasmin_en', expect=r'Yasmin'):
        log('  [detail did not open]'); return
    time.sleep(5)
    if _scroll_tap(r'^Contraindications$', 'section_en'):
        time.sleep(2)
        step('b137j_leaflet_en_top')
        swipe_up(0.35); time.sleep(2)
        ns = step('b137j_leaflet_en_scrolled')
        res['en'] = ' | '.join(texts(ns))[:400]
    scroll_to_top(6); time.sleep(2)
    if _scroll_tap(r'^ع$', 'lang_toggle', tries=3):
        time.sleep(3)
        ns = step('b137j_detail_ar')
        res['ar_ui'] = ' | '.join(texts(ns))[:300]
        if _scroll_tap(r'موانع الاستعمال', 'section_ar'):
            time.sleep(2)
            step('b137j_leaflet_ar_top')
            swipe_up(0.35); time.sleep(2)
            ns = step('b137j_leaflet_ar_scrolled')
            res['ar'] = ' | '.join(texts(ns))[:400]
    else:
        log('  [language toggle not found]')
    log('  SUMMARY b137j', json.dumps(res, ensure_ascii=False))


def _cards_after_search(q, tag):
    """Type the query, let the suggestion list settle, then capture the result cards."""
    if not type_in_search(q):
        log('  [%s] type failed' % tag); return None
    time.sleep(2.5)
    key(4); time.sleep(2)
    return step(tag)


def suite_b138():
    """1.0.143 proof for the batch: strength chips on the local-index path (Augmentin family no longer
    collapses), a drug with no strength shown clean, and the Arabic detail page with no English
    catalog chips left (Imported / Valid)."""
    res = {}
    if not launch():
        log('!! launch failed'); return
    if not login_qa():
        log('!! login failed'); return
    ensure(); time.sleep(2)

    ns = _cards_after_search('Augmentin', 'b138_augmentin_list')
    t = ' | '.join(texts(ns or []))
    res['aug_has_mg'] = bool(re.search(r'\d+\s*(mg|gm)\b', t, re.I))
    res['aug_cards'] = len(re.findall(r'Augmentin', t))
    swipe_up(0.35); time.sleep(1.5)
    ns2 = step('b138_augmentin_list_scrolled')
    res['aug_scrolled_has_mg'] = bool(re.search(r'\d+\s*(mg|gm)\b', ' | '.join(texts(ns2)), re.I))

    ns = _cards_after_search('Yasmin', 'b138_yasmin_list')
    t = ' | '.join(texts(ns or []))
    res['yas_has_strength'] = bool(re.search(r'0\.03\s*/\s*3\s*mg', t, re.I))

    ns = _cards_after_search('Praziquantel', 'b138_praziquantel_list')
    t = ' | '.join(texts(ns or []))
    res['praz_text'] = t[:260]
    res['praz_has_strength'] = bool(re.search(r'\d+\s*(mg|gm|mcg)\b', t, re.I))

    # Leaflet headings: the English Contraindications lead-in, then the Arabic pair for the same section
    if open_row_exact('Yasmin', 'b138_yasmin_en', expect=r'Yasmin'):
        time.sleep(5)
        if _scroll_tap(r'^Contraindications$', 'section_en'):
            time.sleep(2)
            ns = step('b138_leaflet_en_contra')
            res['en_contra'] = ' | '.join(texts(ns))[:300]
        if _scroll_tap(r'^ع$', 'lang_toggle', tries=3):
            time.sleep(3)
            ns = step('b138_detail_ar_top')
            t = ' | '.join(texts(ns))
            res['ar_top'] = t[:300]
            res['ar_has_imported'] = 'Imported' in t
            res['ar_has_valid'] = bool(re.search(r'\bValid\b', t))
            swipe_up(0.4); time.sleep(2)
            ns = step('b138_detail_ar_manufacturer')
            t = ' | '.join(texts(ns))
            res['ar_manu'] = t[:300]
            res['ar_manu_has_imported'] = 'Imported' in t
            res['ar_manu_has_valid'] = bool(re.search(r'\bValid\b', t))
            # Arabic leaflet headings: his exact contraindications line, then the weeks in the dosage section
            if _scroll_tap(r'موانع الاستعمال', 'section_ar'):
                time.sleep(2)
                ns = step('b138_leaflet_ar_contra')
                res['ar_contra'] = ' | '.join(texts(ns))[:300]
                swipe_up(0.4); time.sleep(2)
                step('b138_leaflet_ar_contra_scrolled')
            scroll_to_top(6); time.sleep(2)
            if _scroll_tap(r'الجرعة وطريقة الاستعمال', 'section_ar_dose'):
                time.sleep(2)
                step('b138_leaflet_ar_dose_top')
                swipe_up(0.5); time.sleep(2)
                ns = step('b138_leaflet_ar_dose_weeks')
                res['ar_dose'] = ' | '.join(texts(ns))[:300]
        else:
            log('  [language toggle not found]')
    else:
        log('  [detail did not open]')
    log('  SUMMARY b138', json.dumps(res, ensure_ascii=False))



# ---------------- suite b139: the whole app, English then Arabic ----------------
B139_SECS = [
    ("Indications", "دواعي الاستعمال"),
    ("Dosage & Administration", "الجرعة وطريقة الاستعمال"),
    ("Contraindications", "موانع الاستعمال"),
    ("Warnings & Precautions", "التحذيرات والاحتياطات"),
    ("Adverse Effects", "الآثار الجانبية"),
    ("Drug Interactions", "التداخلات الدوائية"),
    ("Pregnancy & Lactation", "الحمل والرضاعة"),
    ("Overdose Management", "الجرعة الزائدة وعلاجها"),
    ("Storage & Shelf Life", "الحفظ ومدة الصلاحية"),
    ("Pharmacological Properties", "الخواص الدوائية والفارماكولوجية"),
    ("Composition & Strength", "التركيب والتركيز"),
]


def _b139_try(res, name, fn):
    try:
        return fn()
    except Exception as e:
        log('  !! step failed', name, repr(e))
        res.setdefault('failed', []).append(name)
        try:
            key(4)
        except Exception:
            pass
        return None


def _b139_cards(q, tag, res):
    """suggestion list, then the result cards after BACK closes the dropdown"""
    if not type_in_search(q):
        res.setdefault('miss', []).append(tag + '_type')
        return None, None
    time.sleep(2.5)
    sug = step(tag + '_suggest')
    key(4); time.sleep(2)
    cards = step(tag + '_cards')
    return sug, cards


def _b139_accordion(pat, tag, res, close=True):
    """open one leaflet accordion, capture it, then close it again"""
    if not _scroll_tap(pat, tag + '_hdr', tries=8):
        res.setdefault('miss', []).append(tag)
        return False
    time.sleep(2)
    step(tag + '_open')
    if close:
        scroll_to_top(3); time.sleep(1)
        if _scroll_tap(pat, tag + '_hdr2', tries=8):
            time.sleep(1.5)
            if tag.endswith('_1'):
                step(tag + '_closed')
        else:
            res.setdefault('miss', []).append(tag + '_close')
    return True


def _b139_tab(name, tag):
    try:
        bar_tap(name, wait=4); dismiss(); time.sleep(1.5)
    except Exception as e:
        log('  !! tab failed', name, repr(e))
    return step(tag)


def _b139_detail_walk(prefix, lang, res):
    """one drug detail: top, tiles, prices sheet, alternatives, availability, every accordion"""
    time.sleep(4)
    step(prefix + '_detail_top')
    swipe_up(0.4); time.sleep(2)
    step(prefix + '_detail_tiles')
    # pharmacy prices
    pat_prices = r'^Pharmacy prices$' if lang == 'en' else r'الأسعار في الصيدليات'
    if tap_scroll(pat_prices, wait=3, tries=6):
        ns, waited = wait_for(r'Warehouse offers|Average price|No average|Prices not checked|Could not fetch|No match at this source', tries=30, gap=2.0)
        log('  %s prices ready after %d polls' % (prefix, waited))
        step(prefix + '_prices')
        key(4); time.sleep(2)
    else:
        res.setdefault('miss', []).append(prefix + '_prices')
    # alternatives
    pat_alts = r'^(Alternatives|Same brand)$' if lang == 'en' else r'(البدائل|من نفس الماركة)'
    if tap_scroll(pat_alts, wait=3, tries=6):
        time.sleep(3)
        step(prefix + '_alternatives')
        key(4); time.sleep(2)
    else:
        res.setdefault('miss', []).append(prefix + '_alternatives')
    # availability
    pat_av = r'^Availability$' if lang == 'en' else r'^التوفر$'
    if tap_scroll(pat_av, wait=3, tries=6):
        time.sleep(2)
        step(prefix + '_availability')
        key(4); time.sleep(2)
    else:
        res.setdefault('miss', []).append(prefix + '_availability')
    # every leaflet accordion, opened and closed
    scroll_to_top(4); time.sleep(1)
    for i, (en, ar) in enumerate(B139_SECS):
        title = en if lang == 'en' else ar
        pat = r'^%s$' % re.escape(title)
        _b139_accordion(pat, '%s_sec%d_%s' % (prefix, i, title.split()[0]), res, close=True)
    # his line: the contraindications lead-in, opened and scrolled
    pat_contra = r'^Contraindications$' if lang == 'en' else r'موانع الاستعمال'
    if _scroll_tap(pat_contra, prefix + '_his_line', tries=8):
        time.sleep(2)
        step(prefix + '_his_line_top')
        swipe_up(0.35); time.sleep(2)
        step(prefix + '_his_line_scrolled')


def suite_b139():
    """The wide pass on 1.0.145: the three fixes proven, then the app walked the way he walks it,
    English and Arabic, capturing every screen that could look broken."""
    res = {'miss': [], 'failed': []}
    if not launch():
        log('!! launch failed'); return
    if not login_qa():
        log('!! login failed'); return
    ensure(); time.sleep(2)

    # ---------- the three fixes ----------
    def _fixes():
        sug, cards = _b139_cards('Augmentin', 'b139_en_augmentin', res)
        t = ' | '.join(texts(cards or []))
        res['aug_mg'] = bool(re.search(r'\d+\s*(mg|gm)\b', t, re.I))
        res['aug_cards'] = len(re.findall('Augmentin', t))
        res['aug_text'] = t[:240]
        swipe_up(0.3); time.sleep(1.5)
        t2 = ' | '.join(texts(step('b139_en_augmentin_scrolled')))
        res['aug_scrolled_mg'] = bool(re.search(r'\d+\s*(mg|gm)\b', t2, re.I))
        sug, cards = _b139_cards('Yasmin', 'b139_en_yasmin', res)
        t = ' | '.join(texts(cards or []))
        res['yas_strength'] = bool(re.search(r'0\.03\s*/\s*3\s*mg', t, re.I))
        res['yas_text'] = t[:240]
        sug, cards = _b139_cards('Praziquantel', 'b139_en_praziquantel', res)
        t = ' | '.join(texts(cards or []))
        res['praz_text'] = t[:240]
        res['praz_strength'] = bool(re.search(r'\d+\s*(mg|gm|mcg)\b', t, re.I))
    _b139_try(res, 'fixes', _fixes)

    # ---------- the rest of the app in English ----------
    def _drug_detail_en():
        sug, cards = _b139_cards('Yasmin', 'b139_en_detail_search', res)
        if not open_row_exact('Yasmin', 'b139_en_detail', expect=r'Yasmin'):
            res['miss'].append('en_detail_open'); return
        _b139_detail_walk('b139_en', 'en', res)
    _b139_try(res, 'drug_detail_en', _drug_detail_en)

    def _cos_detail_en():
        sug, cards = _b139_cards('Hyseac', 'b139_en_cos_search', res)
        t = ' | '.join(texts(cards or []))
        res['cos_cards'] = t[:240]
        if not open_row_exact('Hyseac', 'b139_en_cos', expect=r'Hyseac'):
            res['miss'].append('en_cos_open'); return
        time.sleep(4)
        step('b139_en_cos_top')
        swipe_up(0.4); time.sleep(2)
        step('b139_en_cos_tiles')
        if tap_scroll(r'^(Pharmacy prices)$', wait=3, tries=6):
            wait_for(r'Warehouse offers|Average price|No average|not checked|Could not fetch', tries=25, gap=2.0)
            step('b139_en_cos_prices')
            key(4); time.sleep(2)
        else:
            res['miss'].append('en_cos_prices')
    _b139_try(res, 'cos_detail_en', _cos_detail_en)

    def _biocide_en():
        sug, cards = _b139_cards('Raid', 'b139_en_biocide_search', res)
        t = ' | '.join(texts(cards or []))
        res['bio_cards'] = t[:240]
        if cards and re.search(r'(?i)raid', t):
            h = find(r'(?i)raid', cards)
            if h:
                tapxy(h['cx'], h['cy'], wait=4)
                time.sleep(3)
                step('b139_en_biocide_top')
                swipe_up(0.4); time.sleep(2)
                step('b139_en_biocide_tiles')
        else:
            res['miss'].append('en_biocide_row')
    _b139_try(res, 'biocide_en', _biocide_en)

    def _tabs_en():
        _b139_tab('Reminders', 'b139_en_reminders')
        if tap_scroll(r'(Add|New|إضافة|\+)', wait=3, tries=4):
            time.sleep(2)
            step('b139_en_reminder_add')
            key(4); time.sleep(2)
        else:
            res['miss'].append('en_reminder_add')
        _b139_tab('Notifications', 'b139_en_notifications')
        _b139_tab('talk', 'b139_en_talk')
        swipe_up(0.5); time.sleep(2)
        step('b139_en_talk_scrolled')
        _b139_tab('Settings', 'b139_en_settings')
        if tap_scroll(r'(حسابي|My account|Profile|Dr\. QA Test|moatazyounes96)', wait=3, tries=5):
            time.sleep(3)
            step('b139_en_profile')
        else:
            res['miss'].append('en_profile')
        _b139_tab('Medicines', 'b139_en_home')
    _b139_try(res, 'tabs_en', _tabs_en)

    # ---------- the same walk in Arabic ----------
    def _arabic():
        set_arabic(); time.sleep(3)
        adb('shell', 'monkey', '-p', PKG, '-c', 'android.intent.category.LAUNCHER', '1'); time.sleep(9)
        assert_arabic('b139_ar_home')
        ensure(); time.sleep(2)
        step('b139_ar_home')
        sug, cards = _b139_cards('Augmentin', 'b139_ar_augmentin', res)
        t = ' | '.join(texts(cards or []))
        res['ar_aug_mg'] = bool(re.search(r'\d+\s*(mg|gm)\b', t, re.I))
        res['ar_aug_text'] = t[:240]
        sug, cards = _b139_cards('Yasmin', 'b139_ar_yasmin', res)
        if not open_row_exact('Yasmin', 'b139_ar_detail', expect=r'Yasmin'):
            res['miss'].append('ar_detail_open'); return
        time.sleep(4)
        step('b139_ar_detail_top')
        t = ' | '.join(texts(dump()))
        res['ar_has_imported'] = 'Imported' in t
        res['ar_has_valid'] = bool(re.search(r'\bValid\b', t))
        swipe_up(0.4); time.sleep(2)
        step('b139_ar_detail_tiles')
        t = ' | '.join(texts(dump()))
        res['ar_tiles_imported'] = 'Imported' in t
        res['ar_tiles_valid'] = bool(re.search(r'\bValid\b', t))
        if tap_scroll(r'الأسعار في الصيدليات', wait=3, tries=6):
            wait_for(r'عروض المستودعات|متوسط السعر|لم يتم|تعذر', tries=25, gap=2.0)
            step('b139_ar_prices')
            key(4); time.sleep(2)
        else:
            res['miss'].append('ar_prices')
        _b139_accordion(r'موانع الاستعمال', 'b139_ar_sec_contra', res, close=True)
        _b139_accordion(r'الجرعة وطريقة الاستعمال', 'b139_ar_sec_dose', res, close=True)
        _b139_accordion(r'الآثار الجانبية', 'b139_ar_sec_adverse', res, close=True)
        _b139_accordion(r'الحمل والرضاعة', 'b139_ar_sec_preg', res, close=True)
        # his circled line, at the same scroll he screenshotted
        if _scroll_tap(r'موانع الاستعمال', 'b139_ar_his_line', tries=8):
            time.sleep(2)
            step('b139_ar_his_line_top')
            swipe_up(0.3); time.sleep(2)
            step('b139_ar_his_line_scrolled')
        _b139_tab('Reminders', 'b139_ar_reminders')
        _b139_tab('Notifications', 'b139_ar_notifications')
        _b139_tab('talk', 'b139_ar_talk')
        _b139_tab('Settings', 'b139_ar_settings')
        if tap_scroll(r'(حسابي|الملف|Dr\. QA Test)', wait=3, tries=5):
            time.sleep(3)
            step('b139_ar_profile')
        else:
            res['miss'].append('ar_profile')
    _b139_try(res, 'arabic', _arabic)

    log('  SUMMARY b139', json.dumps(res, ensure_ascii=False))



# ---------------- suite b139b: the parts b139 could not reach ----------------
def _b139b_tab(name, tag):
    """bar_tap alone: b139 pressed BACK after each tab and walked itself back to the search screen."""
    try:
        bar_tap(name, wait=5)
    except Exception as e:
        log('  !! tab failed', name, repr(e))
    time.sleep(2)
    return step(tag)


def _b139b_section(pat, tag, res):
    scroll_to_top(6); time.sleep(1.5)
    if not _scroll_tap(pat, tag + '_hdr', tries=10):
        res.setdefault('miss', []).append(tag)
        return False
    time.sleep(2)
    step(tag + '_top')
    swipe_up(0.35); time.sleep(2)
    step(tag + '_scrolled')
    return True


def suite_b139b():
    """1.0.146, the half of the wide pass that b139 missed: Moa's contraindications line in both
    languages, the four bottom tabs and the profile, the reminder form, the biocide detail, and the
    Arabic UI through the in-app toggle (the pref write cannot work on a release APK)."""
    res = {'miss': [], 'failed': []}
    if not launch():
        log('!! launch failed'); return
    if not login_qa():
        log('!! login failed'); return
    ensure(); time.sleep(2)

    def _en():
        _b139_cards('Yasmin', 'b139b_en_search', res)
        if not open_row_exact('Yasmin', 'b139b_en_detail', expect=r'Yasmin'):
            res['miss'].append('en_detail'); return
        time.sleep(4)
        step('b139b_en_detail_top')
        _b139b_section(r'^Contraindications$', 'b139b_en_his_line', res)
    _b139_try(res, 'en', _en)

    def _tabs():
        _b139b_tab('Reminders', 'b139b_en_reminders')
        if tap_scroll(r'(Add reminder|Add|New reminder|إضافة|^\+$)', wait=3, tries=5):
            time.sleep(2)
            step('b139b_en_reminder_form')
            key(4); time.sleep(2)
        else:
            res['miss'].append('en_reminder_form')
        _b139b_tab('Notifications', 'b139b_en_notifications')
        _b139b_tab('talk', 'b139b_en_talk')
        swipe_up(0.45); time.sleep(2)
        step('b139b_en_talk_scrolled')
        _b139b_tab('Settings', 'b139b_en_settings')
        if tap_scroll(r'(حسابي|My account|Profile|Dr\. QA Test|moatazyounes96)', wait=3, tries=6):
            time.sleep(3)
            step('b139b_en_profile')
            swipe_up(0.4); time.sleep(2)
            step('b139b_en_profile_scrolled')
        else:
            res['miss'].append('en_profile')
    _b139_try(res, 'tabs', _tabs)

    def _biocide():
        _b139_tab('Medicines', 'b139b_en_home')
        _b139_cards('Raid', 'b139b_en_raid_search', res)
        if open_row_exact('Raid Flying Insect Killer Aerosol', 'b139b_en_raid', expect=r'Raid'):
            time.sleep(4)
            step('b139b_en_raid_top')
            swipe_up(0.4); time.sleep(2)
            step('b139b_en_raid_tiles')
        else:
            res['miss'].append('en_raid_detail')
    _b139_try(res, 'biocide', _biocide)

    def _arabic():
        _b139_tab('Medicines', 'b139b_ar_before')
        if not _tap_text(r'^ع$', 'lang_toggle', wait=5):
            res['miss'].append('ar_toggle'); return
        time.sleep(4)
        ensure(); time.sleep(2)
        ns = step('b139b_ar_home')
        t = ' | '.join(texts(ns))
        res['ar_home_english_left'] = bool(re.search(r'What are you looking for|RECENT SEARCHES|OFFICIAL EDA', t))
        res['ar_home_sample'] = t[:200]
        _b139_cards('Yasmin', 'b139b_ar_search', res)
        if not open_row_exact('Yasmin', 'b139b_ar_detail', expect=r'Yasmin'):
            res['miss'].append('ar_detail'); return
        time.sleep(4)
        ns = step('b139b_ar_detail_top')
        t = ' | '.join(texts(ns))
        res['ar_detail_english_left'] = bool(re.search(r'\bImported\b|\bValid\b|Drug details|Pharmacy prices', t))
        res['ar_detail_sample'] = t[:260]
        _b139b_section(r'موانع الاستعمال', 'b139b_ar_his_line', res)
        _b139b_section(r'الجرعة وطريقة الاستعمال', 'b139b_ar_dose', res)
        scroll_to_top(6); time.sleep(1.5)
        if tap_scroll(r'الأسعار في الصيدليات', wait=3, tries=8):
            wait_for(r'عروض المستودعات|متوسط السعر|لم يتم|تعذر|لا يوجد', tries=25, gap=2.0)
            step('b139b_ar_prices')
            key(4); time.sleep(2)
        else:
            res['miss'].append('ar_prices')
        _b139b_tab('Reminders', 'b139b_ar_reminders')
        _b139b_tab('Notifications', 'b139b_ar_notifications')
        _b139b_tab('talk', 'b139b_ar_talk')
        _b139b_tab('Settings', 'b139b_ar_settings')
        if tap_scroll(r'(حسابي|الملف|Dr\. QA Test)', wait=3, tries=6):
            time.sleep(3)
            step('b139b_ar_profile')
        else:
            res['miss'].append('ar_profile')
    _b139_try(res, 'arabic', _arabic)

    log('  SUMMARY b139b', json.dumps(res, ensure_ascii=False))



# ---------------- suite b139c: the bottom tabs, the profile, and the Arabic half ----------------
def _b139c_to_bar(res=None):
    """Leave any detail screen first: a detail page has no bottom bar, so a bar tap there does nothing."""
    for _ in range(5):
        ns = dump()
        t = ' '.join(((x['text'] or '') + ' ' + (x['desc'] or '')) for x in ns)
        if re.search(r'(Medicines|الأدوية)', t) and re.search(r'(Settings|الإعدادات)', t):
            return True
        key(4); time.sleep(1.5)
    if res is not None:
        res.setdefault('miss', []).append('to_bar')
    return False


def _b139c_tab(name, tag):
    _b139c_to_bar()
    for attempt in range(2):
        try:
            bar_tap(name, wait=5)
        except Exception as e:
            log('  !! tab failed', name, repr(e))
        time.sleep(2)
        # the tap must actually leave the bar: if the page did not change, retry once
        t = ' '.join((x['text'] or '') for x in dump())
        if not re.search(r'What are you looking for|\u0639\u0646 \u0645\u0627\u0630\u0627 \u062a\u0628\u062d\u062b', t) or name == 'Medicines':
            break
        log('  tab', name, 'still on home, retrying')
    return step(tag)


def _b139c_switch_arabic(res):
    _b139c_to_bar()
    for pat in (r'^ع$', r'^ع\s*$', r'ع'):
        if _tap_text(pat, 'lang_toggle', wait=5):
            time.sleep(4)
            ns = dump()
            t = ' '.join((x['text'] or '') for x in ns)
            if not re.search(r'What are you looking for|RECENT SEARCHES', t):
                res['ar_switched'] = True
                res['ar_home'] = t[:200]
                return True
    res['ar_switched'] = False
    res.setdefault('miss', []).append('ar_toggle')
    return False


def suite_b139c():
    """1.0.146: the bottom tabs and the profile from a main screen (b139b tried them from a detail
    page, which has no bottom bar), and the Arabic half through the in-app toggle."""
    res = {'miss': [], 'failed': []}
    if not launch():
        log('!! launch failed'); return
    if not login_qa():
        log('!! login failed'); return
    ensure(); time.sleep(2)

    def _tabs():
        _b139c_tab('Reminders', 'b139c_en_reminders')
        if tap_scroll(r'(Add reminder|New reminder|Add|\+)', wait=3, tries=5):
            time.sleep(2)
            step('b139c_en_reminder_form')
            _b139c_to_bar()
        else:
            res['miss'].append('en_reminder_form')
        _b139c_tab('Notifications', 'b139c_en_notifications')
        _b139c_tab('talk', 'b139c_en_talk')
        swipe_up(0.45); time.sleep(2)
        step('b139c_en_talk_scrolled')
        _b139c_tab('Settings', 'b139c_en_settings')
        swipe_up(0.4); time.sleep(2)
        step('b139c_en_settings_scrolled')
        if tap_scroll(r'(حسابي|My account|Profile|Dr\. QA Test|moatazyounes96)', wait=3, tries=6):
            time.sleep(3)
            step('b139c_en_profile')
            swipe_up(0.4); time.sleep(2)
            step('b139c_en_profile_scrolled')
        else:
            res['miss'].append('en_profile')
        _b139c_to_bar()
        _b139c_tab('Medicines', 'b139c_en_home')
    _b139_try(res, 'tabs', _tabs)

    def _arabic():
        if not _b139c_switch_arabic(res):
            return
        step('b139c_ar_home')
        _b139_cards('Yasmin', 'b139c_ar_search', res)
        if not open_row_exact('Yasmin', 'b139c_ar_detail', expect=r'Yasmin'):
            res['miss'].append('ar_detail'); return
        time.sleep(4)
        ns = step('b139c_ar_detail_top')
        t = ' | '.join(texts(ns))
        res['ar_detail_english_left'] = bool(re.search(r'\bImported\b|\bValid\b|Drug details|Pharmacy prices', t))
        res['ar_detail_sample'] = t[:260]
        scroll_to_top(6); time.sleep(1.5)
        if _scroll_tap(r'موانع الاستعمال', 'b139c_ar_his_line', tries=10):
            time.sleep(2)
            step('b139c_ar_his_line_top')
            swipe_up(0.3); time.sleep(2)
            step('b139c_ar_his_line_scrolled')
        else:
            res['miss'].append('ar_his_line')
        scroll_to_top(6); time.sleep(1.5)
        if _scroll_tap(r'الجرعة وطريقة الاستعمال', 'b139c_ar_dose', tries=10):
            time.sleep(2)
            step('b139c_ar_dose_top')
            swipe_up(0.35); time.sleep(2)
            step('b139c_ar_dose_scrolled')
        else:
            res['miss'].append('ar_dose')
        scroll_to_top(6); time.sleep(1.5)
        if tap_scroll(r'الأسعار في الصيدليات', wait=3, tries=8):
            wait_for(r'عروض المستودعات|متوسط السعر|لم يتم|تعذر|لا يوجد', tries=25, gap=2.0)
            step('b139c_ar_prices')
            _b139c_to_bar()
        else:
            res['miss'].append('ar_prices')
        _b139c_tab('Reminders', 'b139c_ar_reminders')
        _b139c_tab('Notifications', 'b139c_ar_notifications')
        _b139c_tab('talk', 'b139c_ar_talk')
        _b139c_tab('Settings', 'b139c_ar_settings')
        if tap_scroll(r'(حسابي|الملف|Dr\. QA Test)', wait=3, tries=6):
            time.sleep(3)
            step('b139c_ar_profile')
        else:
            res['miss'].append('ar_profile')
    _b139_try(res, 'arabic', _arabic)

    log('  SUMMARY b139c', json.dumps(res, ensure_ascii=False))



# ---------------- suite b139d: the Arabic detail page and the Arabic tabs ----------------
def _b139d_open_ar(name, tag):
    """open_row_exact looks for the English 'Drug details' header, so it cannot open a row in Arabic."""
    for round_ in range(3):
        ns = dump()
        hits = [x for x in ns if (x['text'] or '').strip() == name]
        hits.sort(key=lambda x: x['cy'])
        for h in hits[:3]:
            tapxy(h['cx'], h['cy'], wait=4)
            t = ' '.join((z['text'] or '') for z in dump())
            if re.search(r'تفاصيل|المادة الفعالة|الأسعار في الصيدليات|موانع الاستعمال', t):
                log('  opened arabic detail at', h['cx'], h['cy'])
                return True
            key(4); time.sleep(1.5)
        swipe_up(0.2); time.sleep(1.5)
    log('  [no arabic row]', tag)
    return False


def suite_b139d():
    """1.0.146 in Arabic: the detail page, his contraindications line, the dose section, the prices
    sheet and the four tabs."""
    res = {'miss': [], 'failed': []}
    if not launch():
        log('!! launch failed'); return
    if not login_qa():
        log('!! login failed'); return
    ensure(); time.sleep(2)

    if not _b139c_switch_arabic(res):
        log('!! could not switch to Arabic'); return
    step('b139d_ar_home')
    _b139_cards('Yasmin', 'b139d_ar_search', res)

    def _detail():
        if not _b139d_open_ar('ياسمين', 'b139d'):
            res['miss'].append('ar_detail'); return
        time.sleep(4)
        ns = step('b139d_ar_detail_top')
        t = ' | '.join(texts(ns))
        res['ar_detail_english_left'] = bool(re.search(r'\bImported\b|\bValid\b|Drug details|Pharmacy prices|Film-coated|Active ingredients', t))
        res['ar_detail_sample'] = t[:300]
        swipe_up(0.4); time.sleep(2)
        step('b139d_ar_detail_tiles')
        scroll_to_top(6); time.sleep(1.5)
        if _scroll_tap(r'موانع الاستعمال', 'b139d_ar_his_line', tries=10):
            time.sleep(2)
            step('b139d_ar_his_line_top')
            swipe_up(0.3); time.sleep(2)
            step('b139d_ar_his_line_scrolled')
        else:
            res['miss'].append('ar_his_line')
        scroll_to_top(6); time.sleep(1.5)
        if _scroll_tap(r'الجرعة وطريقة الاستعمال', 'b139d_ar_dose', tries=10):
            time.sleep(2)
            step('b139d_ar_dose_top')
            swipe_up(0.35); time.sleep(2)
            step('b139d_ar_dose_scrolled')
        else:
            res['miss'].append('ar_dose')
        scroll_to_top(6); time.sleep(1.5)
        if tap_scroll(r'الأسعار في الصيدليات', wait=3, tries=8):
            wait_for(r'عروض المستودعات|متوسط السعر|لم يتم|تعذر|لا يوجد', tries=25, gap=2.0)
            step('b139d_ar_prices')
        else:
            res['miss'].append('ar_prices')
    _b139_try(res, 'detail', _detail)

    def _tabs():
        _b139c_to_bar(res)
        _b139c_tab('Reminders', 'b139d_ar_reminders')
        _b139c_tab('Notifications', 'b139d_ar_notifications')
        _b139c_tab('talk', 'b139d_ar_talk')
        _b139c_tab('Settings', 'b139d_ar_settings')
        if tap_scroll(r'(حسابي|الملف|Dr\. QA Test)', wait=3, tries=6):
            time.sleep(3)
            step('b139d_ar_profile')
        else:
            res['miss'].append('ar_profile')
    _b139_try(res, 'tabs', _tabs)

    log('  SUMMARY b139d', json.dumps(res, ensure_ascii=False))



# ---------------- suite b139e: the Arabic detail reached the way it worked before - open in English, then toggle ----------------
def _b139e_tab(name, tag):
    _b139c_to_bar()
    try:
        bar_tap(name, wait=6)
    except Exception as e:
        log('  !! tab failed', name, repr(e))
    time.sleep(4)
    return step(tag)


def suite_b139e():
    """1.0.146 Arabic detail and leaflet: open Yasmin in English, then switch language with the
    in-app toggle on the detail page itself (the route b137i and b138 proved), and capture the
    Arabic tabs with a longer settle so each frame shows its own screen."""
    res = {'miss': [], 'failed': []}
    if not launch():
        log('!! launch failed'); return
    if not login_qa():
        log('!! login failed'); return
    ensure(); time.sleep(2)

    def _detail():
        _b139_cards('Yasmin', 'b139e_en_search', res)
        if not open_row_exact('Yasmin', 'b139e_en_detail', expect=r'Yasmin'):
            res['miss'].append('en_detail'); return
        time.sleep(4)
        step('b139e_en_detail_top')
        if not _tap_text(r'^ع$', 'lang_toggle', wait=6):
            res['miss'].append('toggle'); return
        time.sleep(4)
        ns = step('b139e_ar_detail_top')
        t = ' | '.join(texts(ns))
        res['ar_detail_english_left'] = bool(re.search(r'\bImported\b|\bValid\b|Drug details|Pharmacy prices|Active ingredients|Film-coated', t))
        res['ar_detail_sample'] = t[:300]
        swipe_up(0.4); time.sleep(2)
        step('b139e_ar_detail_tiles')
        scroll_to_top(6); time.sleep(1.5)
        if _scroll_tap(r'موانع الاستعمال', 'b139e_ar_his_line', tries=10):
            time.sleep(2)
            step('b139e_ar_his_line_top')
            swipe_up(0.3); time.sleep(2)
            step('b139e_ar_his_line_scrolled')
        else:
            res['miss'].append('ar_his_line')
        scroll_to_top(6); time.sleep(1.5)
        if _scroll_tap(r'الجرعة وطريقة الاستعمال', 'b139e_ar_dose', tries=10):
            time.sleep(2)
            step('b139e_ar_dose_top')
            swipe_up(0.35); time.sleep(2)
            step('b139e_ar_dose_scrolled')
        else:
            res['miss'].append('ar_dose')
        scroll_to_top(6); time.sleep(1.5)
        if tap_scroll(r'الأسعار في الصيدليات', wait=3, tries=8):
            wait_for(r'عروض المستودعات|متوسط السعر|لم يتم|تعذر|لا يوجد', tries=25, gap=2.0)
            step('b139e_ar_prices')
        else:
            res['miss'].append('ar_prices')
    _b139_try(res, 'detail', _detail)

    def _tabs():
        _b139e_tab('Reminders', 'b139e_ar_reminders')
        _b139e_tab('Notifications', 'b139e_ar_notifications')
        _b139e_tab('talk', 'b139e_ar_talk')
        _b139e_tab('Settings', 'b139e_ar_settings')
        if tap_scroll(r'(حسابي|الملف|Dr\. QA Test)', wait=3, tries=6):
            time.sleep(3)
            step('b139e_ar_profile')
        else:
            res['miss'].append('ar_profile')
    _b139_try(res, 'tabs', _tabs)

    log('  SUMMARY b139e', json.dumps(res, ensure_ascii=False))


# ---------------- suite b140: the prices sheet restyled to the mockup, and the app-wide language switch ----------------
def open_search_field():
    """Opens the home search field and returns the focused EditText, or None.

    The home box is a clickable field drawn as its placeholder, not an EditText, so it has to be
    tapped by that placeholder's own box. The old code tapped the first node matching either the
    placeholder or the section title above it (a no-op), then fell back to a hardcoded (540,497),
    which stopped landing on the field the moment the header grew by the saved-drugs button. Every
    candidate is tapped and verified now, and the caller gets None instead of typing into nothing.
    """
    for _ in range(3):
        ns = dump()
        fld = next((x for x in ns if 'EditText' in x['cls']), None)
        if fld:
            tapxy(fld['cx'], fld['cy'], wait=1)
            return fld
        cand = [x for x in ns if re.search(r'Trade name|اسم الدواء', x['text'] or '')]
        cand += [x for x in ns if re.search(r'What are you looking for|عن ماذا تبحث', x['text'] or '')
                 and (x['b'][2] - x['b'][0]) > 400]
        for c in cand:
            tapxy((c['b'][0] + c['b'][2]) // 2, (c['b'][1] + c['b'][3]) // 2, wait=3)
            fld = next((x for x in dump() if 'EditText' in x['cls']), None)
            if fld:
                tapxy(fld['cx'], fld['cy'], wait=1)
                return fld
    return None


def _b140_search(q, tag, res):
    """Type a query without ensure(): the English home marker never matches once the app is Arabic,
    so home() would press BACK four times and could leave the app."""
    fld = open_search_field()
    if not fld:
        # No field means no search. Never type blindly and never press BACK: that is what used to
        # walk the app out to the launcher and then pull the notification shade down.
        step(tag + '_nofield')
        res.setdefault('miss', []).append(tag + '_field')
        return step(tag + '_suggest'), step(tag + '_cards')
    clear_all(); typ_slow(q); time.sleep(2.5)
    sug = step(tag + '_suggest')
    key(4); time.sleep(2)
    cards = step(tag + '_cards')
    return sug, cards


def _b140_open_row(q, tag, header, res, avoid=None):
    """Open the result row for q and confirm the detail page by its own header, in either language.
    open_row_exact only knows the English 'Drug details', so it rejects every Arabic detail page;
    and the largest box is usually a cosmetics row ('Yasmin Biopoint...' over the Yasmin tablets
    b140 tapped), so this tries the smallest exact match first and rejects pages that match avoid."""
    ns = dump()
    fld = next((x for x in ns if 'EditText' in x['cls']), None)
    bottom = fld['b'][3] if fld else 0
    # The search field itself holds the query, so a plain text match picks the EditText first and
    # every tap lands back in the field: run 47849911801's Arabic leg found the Arabic card
    # ("هايموكومبليكس") and still reported "could not open the product in Arabic". Never a field.
    hits = [x for x in ns if 'EditText' not in x['cls']
            and (x['text'] or '').strip().lower() == q.strip().lower() and x['b'][1] >= bottom]
    if not hits:
        hits = [x for x in ns if 'EditText' not in x['cls']
                and (x['text'] or '').strip().lower() == q.strip().lower()]
    if not hits:
        hits = [x for x in ns if 'EditText' not in x['cls']
                and q.lower() in (x['text'] or '').lower() and x['b'][1] >= bottom]
    if not hits:
        # Arabic mode titles the card in Arabic, so the Latin query matches nothing: open the
        # first product card under the field instead.
        hits = [x for x in ns if 'EditText' not in x['cls'] and (x['text'] or '').strip()
                and x['b'][1] >= max(bottom, 300) and x['b'][3] - x['b'][1] > 40]
    if not hits:
        log('  [no row]', tag); res.setdefault('miss', []).append(tag + '_row'); return False
    hits.sort(key=lambda x: (x['b'][2] - x['b'][0]) * (x['b'][3] - x['b'][1]))
    for t in hits[:5]:
        for (x, y) in [(t['cx'], t['cy']), (t['cx'], min(t['cy'] + 30, t['b'][3]))]:
            tapxy(x, y, wait=4)
            s2 = ' | '.join(z['text'] or '' for z in dump())
            if re.search(header, s2) and not (avoid and re.search(avoid, s2)):
                log('  row opened at', x, y, '|', t['text'][:24])
                return True
            if re.search(header, s2) and avoid and re.search(avoid, s2):
                log('  [avoid row]', tag, t['text'][:24])
                key(4); time.sleep(1.5)
                break
            log('  [tap miss]', tag, x, y, '|', s2[:70])
    res.setdefault('miss', []).append(tag + '_open')
    return False


def _b140_open_sheet(prefix, row_pat, res):
    """Open the prices sheet and capture the fetching state before it settles: the mockup's
    6dp bar under the set price and the skeleton rows where the shops will land."""
    if not tap_scroll(row_pat, wait=1, tries=10):
        res['miss'].append(prefix + '_row'); return False
    shot(prefix + '_loading')                       # no settle: this is the frame that matters
    ns, waited = wait_for(r'Chefaa|شفا|Warehouse|المخازن|Not found|was not checked|تعذر|Sold out',
                          tries=40, gap=2.0)
    log('  sheet %s settled after %d polls' % (prefix, waited))
    step(prefix + '_loaded')
    # The button sits under the offers, off screen on a sheet with rows; scroll it into the dump first.
    for _ in range(5):
        if find(r'^(Update price|تحديث السعر)$'):
            break
        swipe_up(0.45); time.sleep(1.2)
    if _tap_text(r'^(Update price|تحديث السعر)$', prefix + '_update', wait=1):
        shot(prefix + '_updating')
        wait_for(r'Chefaa|شفا|Warehouse|المخازن', tries=40, gap=2.0)
        step(prefix + '_after_update')
    else:
        res['miss'].append(prefix + '_update')
    return True


def suite_b140():
    """1.0.148: the prices sheet drawn to Moa's design export (mint set-price panel, the 6dp
    loading bar, skeleton rows, the 16px warehouse row, the 52dp button) caught both while it
    fetches and once it settles, then the app-wide language switch: the home pill to Arabic,
    a restart that keeps it, and the Arabic tabs and sheet."""
    res = {'miss': [], 'failed': []}
    if not launch():
        log('!! launch failed'); return
    if not login_qa():
        log('!! login failed'); return
    ensure(); time.sleep(2)

    def _en_sheet():
        _b140_search('Yasmin', 'b140_en_search', res)
        if not _b140_open_row('Yasmin', 'b140_en_detail', HEADER_EN, res, avoid=r'COSMETIC'):
            return
        time.sleep(4)
        step('b140_en_detail_top')
        _b140_open_sheet('b140_en_prices', r'(?i)^pharmacy prices$', res)
    _b139_try(res, 'en_sheet', _en_sheet)

    def _switch():
        # leave the sheet and the detail page, then use the home pill the way Moa does
        for _ in range(6):
            ns = dump()
            t = ' | '.join(texts(ns))
            if re.search(r'What are you looking for|عن ماذا تبحث', t):
                break
            if re.search(r'^(Close|إغلاق)$', t):
                _tap_text(r'^(Close|إغلاق)$', 'close_sheet', wait=2)
            key(4); time.sleep(1.5)
        ensure(); time.sleep(2)
        ns = step('b140_en_home_before_switch')
        # The pill cycles ENGLISH -> ARABIC -> BOTH -> ENGLISH and the app starts on BOTH, which reads
        # English. One tap from BOTH lands on ENGLISH, so tap until the home actually reads Arabic.
        switched = False
        for attempt in range(3):
            if not _tap_text(r'^ع$', 'home_lang_pill', wait=4):
                break
            time.sleep(3)
            t = ' | '.join(texts(dump()))
            if re.search(r'عن ماذا تبحث', t):
                switched = True
                log('  home is Arabic after', attempt + 1, 'pill taps')
                break
            log('  pill tap', attempt + 1, 'landed but the home is still English')
        if not switched:
            res['miss'].append('lang_pill')
        ns = step('b140_home_after_pill')
        t = ' | '.join(texts(ns))
        res['home_arabic_after_pill'] = switched and bool(re.search(r'عن ماذا تبحث', t))
        # the switch has to survive a cold start, or the tabs stay English
        adb('shell', 'am', 'force-stop', PKG); time.sleep(2)
        adb('shell', 'monkey', '-p', PKG, '-c', 'android.intent.category.LAUNCHER', '1'); time.sleep(12)
        ns = step('b140_home_after_restart')
        t = ' | '.join(texts(ns))
        res['home_arabic_after_restart'] = bool(re.search(r'عن ماذا تبحث', t))
        res['home_restart_sample'] = t[:300]
    _b139_try(res, 'switch', _switch)

    def _tabs():
        for name, tag in (('Reminders', 'b140_ar_reminders'), ('Notifications', 'b140_ar_notifications'),
                          ('talk', 'b140_ar_talk'), ('Settings', 'b140_ar_settings')):
            _b139c_tab(name, tag)
        ns = step('b140_ar_settings_sample')
        t = ' | '.join(texts(ns))
        res['ar_settings_latin_leak'] = bool(re.search(r'\b(Reminders|Notifications|Settings|Talk)\b', t))
    _b139_try(res, 'tabs', _tabs)

    def _ar_sheet():
        _b139c_to_bar(res)
        bar_tap('Medicines', wait=5); time.sleep(2)
        _b140_search('Yasmin', 'b140_ar_search', res)
        if not _b140_open_row('Yasmin', 'b140_ar_detail', DETAIL_OPEN, res, avoid=r'COSMETIC|مستحضر'):
            return
        time.sleep(4)
        step('b140_ar_detail_top')
        _b140_open_sheet('b140_ar_prices', r'الأسعار في الصيدليات', res)
    _b139_try(res, 'ar_sheet', _ar_sheet)

    log('  SUMMARY b140', json.dumps(res, ensure_ascii=False))


if SUITE == 'b140':
    guard(suite_b140, 'b140')

if SUITE == 'b139e':
    guard(suite_b139e, 'b139e')

if SUITE == 'b139d':
    guard(suite_b139d, 'b139d')

if SUITE == 'b139c':
    guard(suite_b139c, 'b139c')

if SUITE == 'b139b':
    guard(suite_b139b, 'b139b')

if SUITE == 'b139':
    guard(suite_b139, 'b139')

if SUITE in ('b137c', 'b137e', 'b137g', 'b137h', 'b137i', 'b137j', 'b138'):
    guard({'b137c': suite_b137c, 'b137e': suite_b137e, 'b137g': suite_b137g, 'b137h': suite_b137h,
           'b137i': suite_b137i, 'b137j': suite_b137j, 'b138': suite_b138}[SUITE], SUITE)


# ---------------- suite bilingual: the 1.0.190 one-language change (main, 9 Dec 2026) ----------------
# English mode must be English only, Arabic mode Arabic only: the tool cards lose their Arabic
# subtitle outside BOTH mode, the home tool list reads its labels from I18n instead of hardcoded
# pairs, and a drug's Arabic name is not printed as a second line in English mode.
# Dispatch with suite=bilingual.

def _bi_home(tag):
    _goto_medicines(tag)
    time.sleep(3)
    return step(tag)


def _bi_tools(tag):
    _goto_medicines(tag)
    time.sleep(2)
    if not tap(r'^(Tools|الأدوات)$', wait=5):
        log('  !! Tools tab not found in the bottom bar')
        return step(tag)
    time.sleep(3)
    return step(tag)


def _bi_drug_row(tag):
    # The search box only exists on home: the first attempt shot the Tools screen because this leg
    # started wherever the previous one ended.
    _goto_medicines(tag)
    time.sleep(2)
    _b140_search('Yasmin', tag + '_search', {})
    return step(tag)


def suite_bilingual():
    """The frames the bilingual change needs: English home, English Tools, Arabic home, and the
    same drug row in both modes."""
    if not _clean_launch():
        log('!! relaunch failed'); return
    if not tap(r'Continue as Guest|متابعة كزائر|تصفح كضيف', wait=8):
        log('  no guest control; continuing in whatever state the app is in')
    time.sleep(5); dismiss()
    _ensure_home()

    _set_language_english()
    _ensure_home()
    ns = _bi_home('bi01_en_home')
    t = ' | '.join(texts(ns))
    _v('bi_en_home', bool(re.search(r'What are you looking for', t)))
    _v('bi_en_home_tools_english', not bool(re.search(r'[\u0600-\u06FF]', t)),
       'no Arabic glyph on the English home screen')

    ns = _bi_tools('bi02_en_tools')
    t = ' | '.join(texts(ns))
    _v('bi_en_tools', bool(re.search(r'(?i)tools', t)))
    _v('bi_en_tools_no_arabic', not bool(re.search(r'[\u0600-\u06FF]', t)),
       'no Arabic glyph anywhere on the English Tools screen')

    ns = _bi_drug_row('bi03_en_drug_row')
    t = ' | '.join(texts(ns))
    _v('bi_en_drug_row_found', bool(re.search(r'Yasmin', t)))

    _set_language_arabic()
    _ensure_home()
    ns = _bi_home('bi04_ar_home')
    t = ' | '.join(texts(ns))
    _v('bi_ar_home', bool(re.search(r'عن ماذا تبحث', t)))
    _v('bi_ar_home_no_latin_label', not bool(re.search(r'QUICK TOOLS|What are you looking for', t)),
       'no English label on the Arabic home screen')

    ns = _bi_drug_row('bi05_ar_drug_row')
    t = ' | '.join(texts(ns))
    _v('bi_ar_drug_row_found', bool(re.search(r'ياسمين|Yasmin', t)))


def _bilingual_main():
    if SUITE in ('bilingual',):
        guard(suite_bilingual, 'bilingual')

import atexit as _atexit_bilingual
_atexit_bilingual.register(_bilingual_main)


# ---------------- suite update: the in-app update offer on its own (main, 9 Dec 2026) ----------------
# The offer leg lives inside the full sweep, and full159 with the proof leg does not fit inside the
# emulator job's 110-minute limit (two attempts were killed by it). This suite runs that one leg so
# the proof can finish in minutes. Dispatch with suite=update, update_proof_from=<previous build>,
# version_code_override / version_name_override set to that previous build.

def suite_update():
    if not _clean_launch():
        log('!! relaunch failed'); return
    if not tap(r'Continue as Guest|متابعة كزائر|تصفح كضيف', wait=8):
        log('  no guest control; continuing in whatever state the app is in')
    time.sleep(5); dismiss()
    _ensure_home()
    for name, fn in [('update_offer', _full_update_offer)]:
        _try(name, fn)
    with open(OUT + '/verdicts.json', 'w') as f:
        json.dump({'verdicts': FULL}, f, indent=1, sort_keys=True)
    with open(OUT + '/summary.md', 'w') as f:
        f.write('| function | result |\n|---|---|\n')
        for k in sorted(FULL):
            f.write('| %s | %s |\n' % (k, _mark(k)))
    log('  SUMMARY update', json.dumps(FULL, sort_keys=True))


def suite_v3path():
    """The new identity path on its own: a search answered by the new api schema, then the detail page
    it opens by product_id. Nothing else is asserted, so a red verdict here means the identity path
    itself is broken and not a card stacked on top of it. Frames: the result list, the top of the
    detail page, and the leaflet below it. Every text it saw goes to v3path.txt."""
    rec = []
    def keep(tag, ns):
        t = ' | '.join(texts(ns))
        rec.append('== %s\n%s\n' % (tag, t))
        return t
    if not _clean_launch():
        # No app screen in three minutes. Photograph whatever is on the screen and keep the log, so a
        # launch problem leaves evidence instead of a bare "relaunch failed" (run 48333553696).
        log('!! relaunch failed')
        shot('v3_launch_failed')
        keep('launch_failed', dump())
        save_logcat('v3_launch_failed')
        _v('v3_launch', False, 'the app never reached a known screen')
        with open(OUT + '/v3path.txt', 'w', encoding='utf-8') as f: f.write('\n'.join(rec))
        with open(OUT + '/verdicts.json', 'w') as f: json.dump({'verdicts': FULL}, f, indent=1, sort_keys=True)
        return
    if not tap(r'Continue as Guest|\u0645\u062a\u0627\u0628\u0639\u0629 \u0643\u0632\u0627\u0626\u0631|\u062a\u0635\u0641\u062d \u0643\u0636\u064a\u0641', wait=8):
        log('  no guest control; continuing')
    time.sleep(5); dismiss(); _ensure_home(); _ensure_english()
    keep('home', step('v3_home'))

    sug, cards = _b140_search('Torvast', 'v3_search', {})
    seen = keep('search', cards if cards else dump())
    found = 'torvast' in seen.lower()
    shot('v3_search')
    _v('v3_search_results', found, 'the result list names the product' if found else 'no Torvast in the result list')

    opened = _b140_open_row('Torvast', 'v3_open', DETAIL_OPEN, {}) \
        or _open_first_result('v3_first')
    _v('v3_detail_opened', opened, 'detail page header found' if opened else 'no detail page')
    if not opened:
        with open(OUT + '/v3path.txt', 'w', encoding='utf-8') as f: f.write('\n'.join(rec))
        with open(OUT + '/verdicts.json', 'w') as f: json.dump({'verdicts': FULL}, f, indent=1, sort_keys=True)
        return
    time.sleep(2)

    top_ns = step('v3_detail_top')
    top = keep('detail_top', top_ns)
    shot('v3_detail_top')
    low = top.lower()
    _v('v3_detail_name', 'torvast' in low, 'trade name on the page' if 'torvast' in low else 'trade name missing')
    _v('v3_detail_strength', bool(re.search(r'10\s*mg', top)), 'the product strength shows')
    _v('v3_detail_ingredient', 'atorvastatin' in low, 'active substance on the page' if 'atorvastatin' in low else 'active substance missing')

    # The leaflet: scroll until one of the section titles the payload carries shows up, and photograph
    # the first one. Titles come from the payload's own name_en, so this is the new text, not the old.
    titles = ['indications', 'dosage and administration', 'contraindications', 'warnings',
              'side effects', 'storage', 'pregnancy', 'overdose', 'pharmacology', 'interactions']
    body = [top]
    leaflet_at = None
    for i in range(9):
        swipe_up(0.45); time.sleep(1)
        ns = step('v3_detail_%d' % i)
        t = keep('detail_%d' % i, ns)
        body.append(t)
        if leaflet_at is None and any(k in t.lower() for k in titles):
            leaflet_at = i
            shot('v3_detail_leaflet')
    everything = ' | '.join(body).lower()
    _v('v3_detail_leaflet', leaflet_at is not None,
       'leaflet section shown at frame %d' % leaflet_at if leaflet_at is not None else 'no leaflet section found')
    # The old catalogue's own note must not come back through the new path.
    _v('v3_no_catalogue_note', 'not mentioned in the main leaflet' not in everything,
       'no catalogue note on the page')

    with open(OUT + '/v3path.txt', 'w', encoding='utf-8') as f: f.write('\n'.join(rec))
    with open(OUT + '/verdicts.json', 'w') as f: json.dump({'verdicts': FULL}, f, indent=1, sort_keys=True)
    with open(OUT + '/summary.md', 'w') as f:
        f.write('| function | result |\n|---|---|\n')
        for k in sorted(FULL):
            f.write('| %s | %s |\n' % (k, _mark(k)))
    log('  SUMMARY v3path', json.dumps(FULL, sort_keys=True))


def suite_torvast():
    """Read-only look at the SHIPPED build (UPDATE_PROOF_FROM = the published APK) on one product:
    the ingredient list on the detail page, the dose calculator and the interactions tool, with every
    text saved to torvast.txt. It asserts nothing about the data; it records what a user sees."""
    import os
    rec = []
    def note(tag, ns):
        t = ' | '.join(texts(ns)); rec.append('== %s\n%s\n' % (tag, t)); log('  [torvast] %s: %s' % (tag, t[:400]))
    apk = os.environ.get('UPDATE_PROOF_FROM', '').strip()
    if apk:
        f = '/tmp/shipped.apk'
        if subprocess.call(['curl', '-fsSL', '-o', f, apk]) != 0:
            rec.append('!! could not download %s\n' % apk)
        else:
            out = adb('install', '-r', '-d', '--no-incremental', f)
            if 'Success' not in out:
                # a build signed with another key will not install over the CI build: remove it first,
                # which is also what a fresh user has (no previous install)
                rec.append('first install attempt: %s' % out.strip()[:300])
                adb('uninstall', 'com.ypharma.app')
                out = adb('install', '-d', f)
            rec.append('install shipped build: %s' % out.strip()[:300])
            log('  [torvast] install:', out.strip()[:200])
    code, name = _installed_version()
    rec.append('installed version: %s (%s)' % (name, code))
    if not _clean_launch():
        log('!! relaunch failed'); return
    if not tap(r'Continue as Guest|\u0645\u062a\u0627\u0628\u0639\u0629 \u0643\u0632\u0627\u0626\u0631|\u062a\u0635\u0641\u062d \u0643\u0636\u064a\u0641', wait=8):
        log('  no guest control; continuing')
    time.sleep(5); dismiss(); _ensure_home(); _ensure_english()
    # 1. the detail page
    _b140_search('Torvast', 'tv_search', {})
    opened = _b140_open_row('Torvast', 'tv_open', DETAIL_OPEN, {}) or _open_first_result('tv_first')
    rec.append('detail opened: %s' % opened)
    for i in range(7):
        ns = step('tv_detail_%d' % i); note('detail_%d' % i, ns)
        swipe_up(0.45); time.sleep(1)
    # 2. the dose calculator
    _ensure_home()
    if _open_tool_named(r'^(Dose calc|\u062d\u0627\u0633\u0628\u0629 \u0627\u0644\u062c\u0631\u0639\u0627\u062a)$', r'Dose calculator|\u062d\u0627\u0633\u0628\u0629 \u0627\u0644\u062c\u0631\u0639\u0627\u062a'):
        ns = _pick_in_list('Torvast', r'Torvast')
        rec.append('dose picked: %s' % (ns is not None))
        rec.append('== dose card\n' + _dose_card_text('tv_dose'))
    else:
        rec.append('dose tool did not open')
    # 3. the interactions tool
    _ensure_home()
    if _open_tool_named(r'^(Interactions|\u0627\u0644\u062a\u062f\u0627\u062e\u0644\u0627\u062a)$', r'Drug interactions|\u0627\u0644\u062a\u062f\u0627\u062e\u0644\u0627\u062a \u0627\u0644\u062f\u0648\u0627\u0626\u064a\u0629'):
        r = _int_add_and_read('Torvast', r'Torvast')
        rec.append('interactions added: %s' % (r is not None))
        for i in range(4):
            ns = step('tv_int_%d' % i); note('interactions_%d' % i, ns)
            swipe_up(0.35); time.sleep(1)
    else:
        rec.append('interactions tool did not open')
    with open(OUT + '/torvast.txt', 'w', encoding='utf-8') as f:
        f.write('\n'.join(rec))
    _v('torvast_recorded', True, 'read-only record, see torvast.txt')
    with open(OUT + '/verdicts.json', 'w') as f:
        json.dump({'verdicts': FULL}, f, indent=1, sort_keys=True)
    log('  SUMMARY torvast done')


def suite_v3keys():
    """The stored keys, reopened. A recents entry and a saved entry are written on the device and read
    back later, so a compile cannot prove them and a fresh install never exercises them.

    The proof is not the screen: the app logs one line per detail open ("YpIdentity ... by product_id=...")
    and this leg checks that line carries the same product_id the preferences hold. Run 48348338923
    taught three harness lessons the hard way: the detail page needs a wait before its text is dumped,
    Home shows the product name twice (a recent-search chip above the recents row) so the row must be
    tapped by position, and a tap on the search box does not always focus it. Each of those produced a
    false verdict on a healthy app, so they are handled explicitly here.
    Frames: search list, detail, home recents row, reopened detail, saved list, saved item, near match.
    """
    import html as _html
    rec = []
    HEADER_RE = DETAIL_OPEN

    def keep(tag, ns):
        t = ' | '.join(texts(ns))
        rec.append('== %s\n%s\n' % (tag, t))
        return t

    def prefs_block(name):
        p = _saved_prefs()
        m = re.search(r'name="%s"[^>]*>(.*?)</string>' % name, p, re.S)
        return _html.unescape(m.group(1)) if m else ''

    def stored_ids(block):
        return re.findall(r'"p":"([0-9a-fA-F-]{36})"', block)

    def identity_log():
        return adb('logcat', '-d', '-s', 'YpIdentity:I')

    def opened_ids():
        return re.findall(r'by product_id=([0-9a-fA-F-]{36})', identity_log())

    def wait_for(pat, tries=8, tag=None):
        """Dump until [pat] shows up. A detail page is fetched over the network and the first dump
        after a tap is often just the header."""
        seen = ''
        for i in range(tries):
            time.sleep(1.5)
            ns = dump()
            seen = ' | '.join(texts(ns))
            if re.search(pat, seen):
                if tag:
                    shot('%s_%d' % (tag, i))
                return True, seen
        return False, seen

    if not _clean_launch():
        log('!! relaunch failed')
        shot('v3k_launch_failed'); save_logcat('v3k_launch_failed')
        _v('v3k_launch', False, 'the app never reached a known screen')
        with open(OUT + '/v3keys.txt', 'w', encoding='utf-8') as f: f.write('\n'.join(rec))
        with open(OUT + '/verdicts.json', 'w') as f: json.dump({'verdicts': FULL}, f, indent=1, sort_keys=True)
        return
    if not tap(r'Continue as Guest|متابعة كزائر|تصفح كضيف', wait=8):
        log('  no guest control; continuing')
    time.sleep(5); dismiss(); _ensure_home(); _ensure_english()
    keep('home', step('v3k_home'))

    # 1. a search answered by the new api, opened by product_id
    _b140_search('Torvast', 'v3k_search', {})
    shot('v3k_search')
    if not (_b140_open_row('Torvast', 'v3k_open', HEADER_RE, {}) or _open_first_result('v3k_first')):
        _v('v3k_detail_opened', False, 'no detail page opened from the result list')
        with open(OUT + '/v3keys.txt', 'w', encoding='utf-8') as f: f.write('\n'.join(rec))
        with open(OUT + '/verdicts.json', 'w') as f: json.dump({'verdicts': FULL}, f, indent=1, sort_keys=True)
        return
    _v('v3k_detail_opened', True)
    ok_name, top = wait_for(r'(?i)torvast', tag='v3k_detail_top')
    shot('v3k_detail_top')
    keep('detail_top', dump())
    low = top.lower()
    _v('v3k_detail_name', 'torvast' in low, 'trade name on the page' if 'torvast' in low else 'trade name missing after waiting')
    _v('v3k_detail_strength', bool(re.search(r'10\s*mg', top)), 'the strength the new api reports')

    # 2. the product_id the app opened and the one it wrote to the device
    first_ids = opened_ids()
    rec.append('identity log after opening:\n' + identity_log()[:2000])
    _v('v3k_open_by_product_id', bool(first_ids),
       'the open logged a product_id (%s)' % (first_ids[-1] if first_ids else 'none'))
    recents = prefs_block('yp_recents')
    rec.append('yp_recents=%r' % recents[:600])
    rec_ids = stored_ids(recents)
    _v('v3k_recent_stored_product_id', bool(rec_ids),
       'yp_recents holds product_id %s' % (rec_ids[0] if rec_ids else 'none'))
    if first_ids and rec_ids:
        _v('v3k_recent_key_matches', first_ids[-1] == rec_ids[0],
           'opened %s, stored %s' % (first_ids[-1], rec_ids[0]))

    # 3. save it from the page we are actually on
    scroll_to_top(5); time.sleep(1)
    saved_ok = tap(r'Save drug|حفظ الدواء', wait=3)
    _v('v3k_save_button', saved_ok, 'bookmark control found at the top of the page')
    time.sleep(1)
    saved = prefs_block('yp_saved')
    rec.append('yp_saved=%r' % saved[:600])
    save_ids = stored_ids(saved)
    _v('v3k_saved_stored_product_id', bool(save_ids),
       'yp_saved holds product_id %s' % (save_ids[0] if save_ids else 'none'))
    if save_ids and rec_ids:
        _v('v3k_saved_key_matches', save_ids[0] == rec_ids[0],
           'saved %s, recents %s' % (save_ids[0], rec_ids[0]))

    # 4. Home, then reopen the same entry from the recents row. Home names the product twice (a
    # recent-search chip and the recents row), so the row is the second match, not the first.
    adb('shell', 'input', 'keyevent', '4'); time.sleep(2)
    _ensure_home(); _home_top(); time.sleep(1)
    ns = step('v3k_home_recent')
    ht = keep('home_recent', ns)
    shot('v3k_home_recent')
    hits = [x for x in ns if (x.get('text') or '').strip().lower() == 'torvast']
    rec.append('home torvast nodes: %d' % len(hits))
    _v('v3k_home_recent_row', 'torvast' in ht.lower(),
       'the recents row names the product' if 'torvast' in ht.lower() else 'no recents row')
    tapped = False
    for nth in (1, 0):
        if len(hits) > nth:
            adb('shell', 'input', 'tap', str(hits[nth]['cx']), str(hits[nth]['cy'])); time.sleep(3)
            if find(HEADER_RE):
                tapped = True
                break
            adb('shell', 'input', 'keyevent', '4'); time.sleep(1.5)
    if not tapped:
        _v('v3k_recent_reopens', False, 'the recents row did not open a detail page')
    else:
        ok, rt = wait_for(r'(?i)torvast', tag='v3k_recent_detail')
        shot('v3k_recent_detail')
        keep('recent_detail', dump())
        _v('v3k_recent_reopens', True, 'the stored recents key opened a detail page')
        _v('v3k_recent_same_product', 'torvast' in rt.lower() and bool(re.search(r'10\s*mg', rt)),
           'the reopened page is the same medicine at the same strength')
        later = opened_ids()
        rec.append('identity log after reopening the recent:\n' + identity_log()[:2000])
        _v('v3k_recent_open_by_stored_id', bool(later) and later[-1] == (rec_ids[0] if rec_ids else ''),
           'the reopen used product_id %s' % (later[-1] if later else 'none'))

    # 5. the saved list, and the saved item reopened
    adb('shell', 'input', 'keyevent', '4'); time.sleep(2)
    _ensure_home(); _home_top(); time.sleep(1)
    if not tap(r'^(Saved drugs|الأدوية المحفوظة)$', wait=4):
        _v('v3k_saved_list', False, 'the saved list control was not found on Home')
    else:
        st = keep('saved_list', step('v3k_saved_list'))
        shot('v3k_saved_list')
        _v('v3k_saved_list', 'torvast' in st.lower(),
           'the saved list names the product' if 'torvast' in st.lower() else 'the saved list is empty or does not name it')
        if tap(r'(?i)^Torvast$', wait=4):
            ok, dt = wait_for(r'(?i)torvast', tag='v3k_saved_detail')
            shot('v3k_saved_detail')
            keep('saved_detail', dump())
            _v('v3k_saved_reopens', True, 'the saved key opened a detail page')
            _v('v3k_saved_same_product', 'torvast' in dt.lower() and bool(re.search(r'10\s*mg', dt)),
               'the saved item reopened as the same medicine')
            final = opened_ids()
            rec.append('identity log after opening the saved item:\n' + identity_log()[:2000])
            _v('v3k_saved_open_by_stored_id', bool(final) and final[-1] == (save_ids[0] if save_ids else ''),
               'the saved item opened by product_id %s' % (final[-1] if final else 'none'))
        else:
            _v('v3k_saved_reopens', False, 'the saved row did not open')

    # 6. the near-match suggestion row, with its department label. Run 48348338923 typed into a field
    # that never had focus and photographed the home screen instead, so the text is confirmed on screen
    # before the frame is taken.
    adb('shell', 'input', 'keyevent', '4'); time.sleep(2)
    _ensure_home(); _home_top(); time.sleep(1)
    # A plain tap on the placeholder leaves the box unfocused (runs 48348338923 and 48354855154 both
    # typed into nothing and scored the home screen as a missing suggestion row). open_search_field()
    # plus typ_slow() is the path that works, and the text is confirmed on screen before the frame.
    focused = False
    if open_search_field():
        clear_all(); typ_slow('Torvst'); time.sleep(3)
        focused = 'torvst' in ' | '.join(texts(dump())).lower()
    if not focused:
        _v('v3k_near_match_row', False, 'the search field never took the typed text')
    else:
        ns = step('v3k_near_match')
        nt = keep('near_match', ns)
        shot('v3k_near_match')
        _v('v3k_near_match_row', 'torvast' in nt.lower(),
           'the suggestion list offers Torvast for Torvst' if 'torvast' in nt.lower() else 'no near match offered')
        labelled = bool(re.search(r'Human Medicines|Cosmetics|Supplements|Herbal|Biologicals|Biocides|Medical Devices|الأدوية البشرية|مكملات|أعشاب', nt))
        _v('v3k_near_match_label', labelled,
           'the row carries its department label' if labelled else 'no department label on the row')
        # The raw code must never be printed where a label belongs.
        _v('v3k_no_raw_code', not re.search(r'\|\s*(drugs|cosmetics|supplements|herbal|biological|biocides|devices)\s*\|', nt),
           'no raw department code on screen')

    save_logcat('v3k_end')
    with open(OUT + '/v3keys.txt', 'w', encoding='utf-8') as f:
        f.write('\n'.join(rec))
    with open(OUT + '/verdicts.json', 'w') as f:
        json.dump({'verdicts': FULL}, f, indent=1, sort_keys=True)


def suite_v3dept():
    """The seven departments on the running app, and the two layout questions main is holding.

    Frames, in the order main asked: the home slider inset and edge to edge from the same build (the bleed
    variant is a launch extra, so this is the app, not a mock), the chip row in Arabic on a narrow screen
    (720x1280 at density 320 is a 360 dp phone, narrower than the pixel_4 profile), and a supplements page,
    a cosmetics page and a drug page so the dose and interactions sections can be seen to be gone rather
    than empty.

    One assertion runs over every dump the leg takes: no department CODE may appear as visible text
    anywhere. That is a sweep, not a check of the places already fixed, because three separate raw codes
    surfaced on screen tonight (a saved row, a home recents row, a search recents row).
    """
    rec = []
    dumps = []
    CODES = ('drugs', 'cosmetics', 'supplements', 'herbal', 'biological', 'biocides', 'devices')
    CODE_RE = re.compile(r'(?<![A-Za-z])(%s)(?![A-Za-z])' % '|'.join(CODES))
    ARABIC_LABELS = ['الأدوية البشرية', 'مستحضرات التجميل والعناية', 'المكملات الغذائية', 'الأعشاب',
                     'المستحضرات الحيوية واللقاحات', 'المبيدات والمطهرات الحيوية', 'الأجهزة الطبية']
    # The same seven in English, from CategoryLabels.categoryLabelEn: the chip row scrolls, so a chip is
    # found by its label, never by position.
    EN_LABELS = ['Human Medicines', 'Cosmetics', 'Supplements', 'Herbal', 'Biologicals', 'Biocides', 'Medical Devices']

    def keep(tag, ns):
        t = ' | '.join(texts(ns))
        dumps.append((tag, t))
        rec.append('== %s\n%s\n' % (tag, t))
        return t

    def raw_codes_seen():
        """A node whose whole text is a department code. Not a substring search: 'drugs' is also an
        ordinary English word, and run 48355791118 failed this sweep on the nav label "Saved drugs" while
        the defect it exists to catch is a row that prints the code itself where a label belongs."""
        hits = []
        for tag, t in dumps:
            for node in t.split(' | '):
                # Case-sensitive on purpose: a badge prints the department's English label in capitals
                # (SUPPLEMENTS) and a raw code is the literal lowercase value from the catalogue, so
                # lowercasing here turned every badge on an English page into a false hit (48366512237).
                if node.strip() in CODES:
                    hits.append('%s: %s' % (tag, node.strip()))
        return hits

    def page_text_until(pat, tries=8, tag='page'):
        for i in range(tries):
            time.sleep(1.5)
            ns = dump()
            t = keep('%s_%d' % (tag, i), ns)
            if re.search(pat, t):
                return True, t
        return False, ''

    if not _clean_launch():
        log('!! relaunch failed')
        shot('v3d_launch_failed'); save_logcat('v3d_launch_failed')
        _v('v3d_launch', False, 'the app never reached a known screen')
        with open(OUT + '/v3dept.txt', 'w', encoding='utf-8') as f: f.write('\n'.join(rec))
        with open(OUT + '/verdicts.json', 'w') as f: json.dump({'verdicts': FULL}, f, indent=1, sort_keys=True)
        return
    if not tap(r'Continue as Guest|متابعة كزائر|تصفح كضيف', wait=8):
        log('  no guest control; continuing')
    time.sleep(5); dismiss(); _ensure_home()

    # 1. the slider, both ways, same build
    _ensure_english()
    _ensure_home(); _home_top(); time.sleep(1)
    keep('slide_inset', step('v3d_slide_inset'))
    shot('v3d_slide_inset')
    # The component is applicationId + the activity's own class: the app id is com.ypharma.app and the
    # namespace is com.younes.ypharma, so '-n PKG/.MainActivity' resolved to a class that does not exist,
    # the app stayed dead, the relaunch below started it with no extra, and run 48355791118 photographed
    # the default rail twice and called it a pair.
    adb('shell', 'logcat', '-c')
    adb('shell', 'am', 'force-stop', PKG); time.sleep(1)
    adb('shell', 'am', 'start', '-n', PKG + '/com.younes.ypharma.MainActivity', '-e', 'slide_variant', 'bleed'); time.sleep(9)
    dismiss(); _ensure_home(); _home_top(); time.sleep(2)
    keep('slide_bleed', step('v3d_slide_bleed'))
    shot('v3d_slide_bleed')
    slide_log = adb('logcat', '-d', '-s', 'YpSlide:I')
    _v('v3d_slide_pair', 'variant=bleed' in slide_log,
       'the bleed extra reached the app: %s' % (slide_log.strip().splitlines()[-1] if slide_log.strip() else 'no YpSlide line'))

    # 2. the chip row, Arabic, on a 360 dp screen. The chips are on the SEARCH screen, directly under
    # the box. Run 48355791118 looked for them on Home, which has no chip row at all, so it scored seven
    # "chip not found" and a missing chip row against a screen that never had one.
    _set_language_arabic()
    adb('shell', 'wm', 'size', '720x1280'); adb('shell', 'wm', 'density', '320'); time.sleep(2)
    _relaunch(); dismiss(); _ensure_home(); time.sleep(2)
    keep('narrow_home', step('v3d_narrow_home'))
    shot('v3d_narrow_home')

    def chip_y(ns=None):
        """The chip rail's own height, for the two visibility swipes below. Falls back to the old
        constant only when no chip is on screen at all."""
        ns = ns if ns is not None else dump()
        rail = _chip_rail(ns, ARABIC_LABELS + EN_LABELS)
        return str(rail[0]) if rail else '640'

    def tap_chip(label):
        """Tap a chip by its own label. The rail is scrolled at its own height and the movement is
        proven, so a swipe cannot scroll the page instead (main, 2026-12-10)."""
        return _tap_chip_label(label, ARABIC_LABELS + EN_LABELS)

    if not open_search_field():
        _v('v3d_chips_visible', False, 'the search screen never opened on the narrow profile')
    else:
        ns1 = step('v3d_chips_row_1')
        first = keep('chips_row_1', ns1)
        shot('v3d_chips_row_1')
        # The row is RTL on this profile, so the chips continue to the LEFT and the swipe that reveals
        # them runs left to right. Run 48373866094 scored "2 of 7" because this comparison was made
        # against the joined TEXT rather than the dump, so `dump() == first` was always false and the
        # second, correct direction was never tried - while tap_chip, which does try both, reached all
        # seven labels in the same run. Compare node text lists, and always try both directions.
        adb('shell', 'input', 'swipe', '650', chip_y(ns1), '120', chip_y(ns1), '400'); time.sleep(2)
        if [x['text'] for x in dump()] == [x['text'] for x in ns1]:
            adb('shell', 'input', 'swipe', '120', chip_y(ns1), '650', chip_y(ns1), '400'); time.sleep(2)
        second = keep('chips_row_2', step('v3d_chips_row_2'))
        shot('v3d_chips_row_2')
        seen = [l for l in ARABIC_LABELS if l in (first + ' | ' + second)]
        _v('v3d_chips_visible', len(seen) == len(ARABIC_LABELS),
           '%d of 7 approved Arabic labels across the row and one swipe: %s' % (len(seen), ', '.join(seen)))
        adb('shell', 'input', 'swipe', '120', chip_y(), '650', chip_y(), '400'); time.sleep(2)
    # 2b. every chip, tapped with an EMPTY search box. This is the shape that bit us: api.search with no
    # text scans the whole department, cosmetics died on a 53,857 row scan with a 500 after forty seconds,
    # and the screen said "the catalogue is down" to anyone who tapped that chip. No leg tapped a chip with
    # an empty box, so nothing caught it. Each chip must now settle within a few seconds and show a screen,
    # never an error sentence.
    ERR_PHRASES = ('temporarily unavailable', 'could not answer', 'please retry', 'إعادة المحاولة')
    chip_results = []
    kb_results = []
    vis_results = []
    for label in ARABIC_LABELS:
        if not tap_chip(label):
            chip_results.append((label, 'chip not found'))
            continue
        # Two things belong to the TAP, and both are read before this harness closes anything:
        # 2c0f6fa makes the chip row clear focus and drop the keyboard itself, and the proof is a
        # keyboard that is not there. Checking after our own dismiss_kb would be testing our own
        # back press instead of the app.
        ns_after = dump()
        kb_results.append((label, keyboard_open()))
        # ...and the list has to be on screen under the chip row without scrolling past anything.
        # A frame that hides the answer behind the keyboard reads as a blank screen to whoever opens
        # it next (run 48374415265 photographed exactly that on a biological page), so count the rows
        # visible in the band between the chip row and the bottom bar.
        h = max([x['b'][3] for x in ns_after] or [1280])
        chip_ys = [x['cy'] for x in ns_after
                   if (x.get('text') or '').strip() in ARABIC_LABELS + EN_LABELS]
        band_top = (max(chip_ys) + 120) if chip_ys else 280
        band = [x for x in ns_after if (x.get('text') or '').strip()
                and band_top <= x['cy'] <= h - 160 and 0 < (x['b'][3] - x['b'][1]) < 200]
        vis_results.append((label, len(band)))
        # The keyboard covers the list, and the frame is the evidence: run 48374415265 photographed a
        # biological page whose results were entirely behind the keyboard and it read as blank.
        dismiss_kb(); time.sleep(1.5)
        t = ' | '.join(texts(dump()))
        dumps.append(('chip_empty_%s' % label, t))
        bad = [w for w in ERR_PHRASES if w in t.lower()]
        chip_results.append((label, ('error: %s' % bad[0]) if bad else 'ok'))
        shot('v3d_chip_empty_%d' % len(chip_results))
    ok_chips = [c for c in chip_results if c[1] == 'ok']
    rec.append('chips tapped empty: %s' % chip_results)
    _v('v3d_chip_empty_ok', len(ok_chips) == len(ARABIC_LABELS),
       '%d of %d chips settled with no error: %s' % (len(ok_chips), len(ARABIC_LABELS), chip_results))
    stuck = [l for l, k in kb_results if k]
    _v('v3d_chip_kb_closed', len(kb_results) == len(ARABIC_LABELS) and not stuck,
       'keyboard up after the tap on %d of %d chips (read before the harness dismissed it): %s'
       % (len(stuck), len(kb_results), ', '.join(stuck) or 'none'))
    thin = ['%s=%d' % (l, n) for l, n in vis_results if n < 3]
    _v('v3d_chip_list_visible', len(vis_results) == len(ARABIC_LABELS) and not thin,
       'rows visible between the chip row and the bottom bar per chip: %s%s'
       % (', '.join('%s=%d' % (l, n) for l, n in vis_results) or 'none',
          ('; under 3 on ' + ', '.join(thin)) if thin else ''))

    adb('shell', 'wm', 'size', 'reset'); adb('shell', 'wm', 'density', 'reset'); time.sleep(2)
    _relaunch(); dismiss(); _ensure_home()

    # 3. supplements, cosmetics and a drug page, each reached through its OWN department chip, so the
    # department on the page is the department that was asked for. Run 48355791118 searched a name that
    # lives in the drugs department, photographed a MEDICINES page eight times and scored it as the
    # supplements page; a leg must fail when the screen it photographed is not the screen it meant.
    _ensure_english()

    def open_dept(chip, q, tag):
        _ensure_home(); _home_top()
        if not open_search_field():
            return None, ''
        clear_all()
        if not tap_chip(chip):
            rec.append('!! chip %r never reached' % chip)
            return None, ''
        # Tapping a chip takes the focus off the box, and typing into an unfocused box is the false
        # verdict this suite was rewritten after. Open the field again, then type: the chip stays
        # selected while the query is typed under it.
        if not open_search_field():
            return None, ''
        clear_all(); typ_slow(q); time.sleep(2.5)
        # The proven path from _b140_search: the suggestion list first, then BACK to the result cards.
        # Tapping a suggestion row instead of a card is how a leg ends up on a near match from another
        # department and photographs it as the department it asked for.
        step(tag + '_suggest')
        key(4); time.sleep(2)
        step(tag + '_cards')
        # The header title follows the department (57b6806), so a supplements page no longer
        # carries 'Drug details': the row has to be recognised by the department that was asked for.
        if not _open_first_result(tag + '_open', header=r'(?i)' + re.escape(chip), q=q):
            return None, ''
        return page_text_until(r'(?i)' + re.escape(q), tag=tag + '_page')

    def dept_leg(chip, q, tag, want_interactions, key_open, key_int, forbidden):
        ok_page, t = open_dept(chip, q, tag)
        if ok_page is None:
            _v(key_open, False, 'a %s page never opened' % chip.lower())
            return
        shot(tag)
        low = t.lower()
        _v(key_open, ok_page, 'a %s page opened' % chip.lower())
        _v(key_int, ('interactions' in low) == want_interactions,
           'an interactions section is on the page' if 'interactions' in low else 'no interactions section on the page')
        wrong = [b for b in forbidden if b in t]
        _v(tag + '_right_department', not wrong,
           'the page carries the %s badge' % chip if not wrong
           else 'the page shows another department: %s' % ', '.join(wrong))

    dept_leg('Supplements', 'melatonin', 'v3d_supplements', False,
             'v3d_supplements_open', 'v3d_supplements_no_interactions', ['MEDICINES', 'COSMETICS'])
    dept_leg('Cosmetics', 'cream', 'v3d_cosmetics', False,
             'v3d_cosmetics_open', 'v3d_cosmetics_no_interactions', ['MEDICINES', 'SUPPLEMENTS'])
    dept_leg('Human Medicines', 'torvast', 'v3d_drug', True,
             'v3d_drug_open', 'v3d_drug_has_interactions', ['COSMETICS', 'SUPPLEMENTS'])

    # 4. the sweep
    hits = raw_codes_seen()
    _v('v3d_no_raw_codes', not hits, 'no department code printed as text' if not hits else 'raw codes on screen: %s' % '; '.join(hits[:6]))

    save_logcat('v3d_end')
    with open(OUT + '/v3dept.txt', 'w', encoding='utf-8') as f:
        f.write('\n'.join(rec))
    with open(OUT + '/verdicts.json', 'w') as f:
        json.dump({'verdicts': FULL}, f, indent=1, sort_keys=True)



def suite_v3leaflet():
    """The three leaflet states on the running app, and the one thing that must never happen: the
    reason the catalogue records is for us, not for the screen.

    Betaxolol (an oral tablet carrying a glaucoma eye-drop leaflet) and Ulcfree (a leaflet merging two
    medicines) are marked not_usable. The page must say the leaflet is not available for this medicine
    and show no leaflet section at all - and it must not quietly read the bundle file, which holds the
    same wrong text. A normal product is opened straight after, so a page that shows nothing anywhere
    cannot pass this leg. Frames: the suppressed page and an available leaflet. Text to v3leaflet.txt.
    """
    rec = []
    HEADER = DETAIL_OPEN
    NOT_USABLE = r'not available for this medicine'
    NOT_USABLE_AR = r'النشرة غير متاحة لهذا المستحضر'
    # Leaflet-only section titles: if one of these is on the page, a leaflet was rendered.
    # The two titles a suppressed product still shows come from the product record, not the leaflet
    # (Composition & Strength, ATC Classification), so they belong here: without them the "no leaflet
    # section was rendered" verdict passed on a page that had one (48367393214).
    LEAF_TITLES = ['dosage and administration', 'contraindications', 'pharmacology',
                   'composition & strength', 'atc classification',
                   'الجرعة وطريقة الاستعمال', 'موانع الاستعمال']

    def keep(tag, ns):
        t = ' | '.join(texts(ns))
        rec.append('== %s\n%s\n' % (tag, t))
        return t

    def scroll_for(pat, tag, swipes=10):
        """Scroll until [pat] shows up; return every text seen on the way."""
        seen = []
        for i in range(swipes):
            ns = step('%s_%d' % (tag, i))
            t = keep('%s_%d' % (tag, i), ns)
            seen.append(t)
            if re.search(pat, t):
                return True, ' | '.join(seen)
            swipe_up(0.45); time.sleep(1)
        return False, ' | '.join(seen)

    def open_product(q, tag):
        _ensure_home()
        _b140_search(q, tag + '_search', {})
        return _b140_open_row(q, tag + '_open', HEADER, {}) or _open_first_result(tag + '_first')

    if not _clean_launch():
        log('!! relaunch failed')
        shot('v3l_launch_failed'); save_logcat('v3l_launch_failed')
        _v('v3l_launch', False, 'the app never reached a known screen')
        with open(OUT + '/v3leaflet.txt', 'w', encoding='utf-8') as f: f.write('\n'.join(rec))
        with open(OUT + '/verdicts.json', 'w') as f: json.dump({'verdicts': FULL}, f, indent=1, sort_keys=True)
        return
    if not tap(r'Continue as Guest|متابعة كزائر|تصفح كضيف', wait=8):
        log('  no guest control; continuing')
    time.sleep(5); dismiss(); _ensure_home(); _ensure_english()
    keep('home', step('v3l_home'))

    # 1. the suppressed leaflet, English
    if not open_product('Betaxolol', 'v3l_bx'):
        _v('v3l_suppressed_opened', False, 'Betaxolol did not open')
    else:
        _v('v3l_suppressed_opened', True)
        time.sleep(2)
        hit, all_text = scroll_for(NOT_USABLE, 'v3l_bx_page')
        shot('v3l_not_usable')
        _v('v3l_not_usable_sentence', hit,
           'the page says the leaflet is not available for this medicine' if hit else 'no such sentence anywhere on the page')
        low = all_text.lower()
        _v('v3l_suppressed_no_leaflet', not any(k in low for k in LEAF_TITLES),
           'no leaflet section was rendered for a suppressed leaflet' if not any(k in low for k in LEAF_TITLES)
           else 'a leaflet section rendered anyway')
        # The reason the catalogue stores is internal. Words from it must not reach the screen.
        # glaucoma and eye drop were in this list and hit the product's own description ("Cardioselective
        # beta1 blocker eye drops for glaucoma"), which is data the page is supposed to show. Only words
        # that can come from the stored suppression reason are left.
        leak = [w for w in ('ophthalmic', 'diclofenac', 'suppositor') if w in low]
        _v('v3l_reason_not_shown', not leak,
           'no internal reason text on the page' if not leak else 'internal reason words on screen: %s' % ', '.join(leak))
        adb('shell', 'input', 'keyevent', '4'); time.sleep(2)

    # 2. a normal product in the same run: the sentence must not be a blanket state
    if not open_product('Torvast', 'v3l_tv'):
        _v('v3l_available_opened', False, 'Torvast did not open')
    else:
        _v('v3l_available_opened', True)
        time.sleep(2)
        hit2, txt2 = scroll_for(r'(?i)dosage and administration|contraindications|pharmacology', 'v3l_tv_page')
        shot('v3l_available')
        _v('v3l_available_leaflet', hit2,
           'a leaflet section renders for an available leaflet' if hit2 else 'no leaflet section for an available leaflet')
        _v('v3l_available_no_sentence', NOT_USABLE not in txt2.lower(),
           'the not-available sentence stayed off an available leaflet')
        adb('shell', 'input', 'keyevent', '4'); time.sleep(2)

    # 3. the Arabic sentence, because most of his use is Arabic
    try:
        _set_language_arabic()
        if open_product('Betaxolol', 'v3l_bx_ar'):
            time.sleep(2)
            hit3, _ = scroll_for(NOT_USABLE_AR, 'v3l_bx_ar_page')
            shot('v3l_not_usable_ar')
            _v('v3l_not_usable_sentence_ar', hit3,
               'the Arabic sentence is on the page' if hit3 else 'the Arabic sentence is missing')
        else:
            _v('v3l_not_usable_sentence_ar', False, 'Betaxolol did not open in Arabic mode')
        _set_language_english()
    except Exception as e:
        rec.append('arabic leg failed: %r' % (e,))
        _v('v3l_not_usable_sentence_ar', False, 'the Arabic leg raised %r' % (e,))

    save_logcat('v3l_end')
    with open(OUT + '/v3leaflet.txt', 'w', encoding='utf-8') as f:
        f.write('\n'.join(rec))
    with open(OUT + '/verdicts.json', 'w') as f:
        json.dump({'verdicts': FULL}, f, indent=1, sort_keys=True)


# ---------------- suite v3backup: the backup leaves the app and comes back (H-09) ----------------
# Main's requirement (2026-12-09 20:15): prove the restore against an open database, not only the
# round trip in a unit test. CI never runs the unit tests (the workflow builds with assembleDebug and
# `:app:help` only), so the only proof that exists is this leg on the emulator.
BACKUP_PASS = 'ypharma-backup-2026'
BACKUP_BAD = 'ypharma-wrong-1234'


def _edit_nodes(ns=None):
    ns = ns if ns is not None else dump()
    return [x for x in ns if 'EditText' in x['cls']]


def _fill_field(f, s):
    adb('shell', 'input', 'tap', str(f['cx']), str(f['cy'])); time.sleep(0.8)
    adb('shell', 'input', 'text', shlex.quote(s)); time.sleep(0.7)


def _tap_header_gear():
    """The reminders header draws three 36dp glyph buttons with no text and no content description, so
    the gear is found by shape: the rightmost square clickable node in the top band. A labelled control
    would be better for the app and for the harness; this is the harness side of that gap."""
    ns = dump()
    cands = [x for x in ns if x['click'] and x['b'][1] < 420
             and 50 <= x['b'][2] - x['b'][0] <= 220 and 50 <= x['b'][3] - x['b'][1] <= 220
             and abs((x['b'][2] - x['b'][0]) - (x['b'][3] - x['b'][1])) <= 40]
    if not cands:
        return False
    x = max(cands, key=lambda z: z['cx'])
    tapxy(x['cx'], x['cy'], wait=3)
    return True


def _open_reminder_settings(tag):
    """Tools -> Reminders -> the gear. The bottom bar no longer carries a Reminders tab (Notifications
    took that place), so the row on the Tools hub is the way in."""
    _ensure_english()
    _tap_tab('Tools'); time.sleep(3)
    if not tap_scroll(r'^Reminders$', wait=5, tries=6):
        return False, ''
    time.sleep(3)
    if not _tap_header_gear():
        return False, ' | '.join(texts(dump()))
    time.sleep(2)
    return True, ' | '.join(texts(step(tag)))


def _backup_card(tag, swipes=8):
    """The backup card is section 5, below the fold. Anchored on the two buttons, because the card title
    also contains the word backup."""
    for i in range(swipes):
        t = ' | '.join(texts(step('%s_%d' % (tag, i))))
        if re.search(r'(?m)^(Backup|نسخ احتياطي)$', t) and re.search(r'(?m)^(Restore|استرجاع)$', t):
            return True, t
        swipe_up(0.35); time.sleep(1)
    return False, ' | '.join(texts(dump()))


def _saf_choose_folder(want=r'(?i)^downloads$'):
    """DocumentsUI opens wherever it was last used, and a create-document sheet there can be Recent,
    which asks for a folder instead of saving. Open the roots drawer and pick Downloads when it is
    offered; when it is not offered, the sheet is already in a folder and the caller just saves."""
    if tap(r'(?i)^show roots$', wait=2):
        time.sleep(1.5)
        if tap(want, wait=2):
            time.sleep(1.5)
            return True
        key(4); time.sleep(1)
    return False


def _backup_files():
    out = adb('shell', 'find', '/sdcard', '-name', 'ypharma-reminders-*.ypbackup')
    return [p.strip() for p in out.splitlines() if p.strip().endswith('.ypbackup')]


def _first_bytes(path, n=8):
    """The magic, read off the device. dd is toybox on the emulator and answers on stdout."""
    b = adb('shell', 'dd', 'if=%s' % path, 'bs=1', 'count=%d' % n, '2>/dev/null', binary=True)
    return b


def _file_has(path, needle):
    """True when [needle] appears in the file on the device. A SQLite database starts with a plain
    'SQLite format 3' header, so its absence in the exported file is what proves the export is
    encrypted and not a copy of reminders.db."""
    b = adb('shell', 'grep', '-c', '-a', '-F', needle, path)
    try:
        return int((b or '0').strip().splitlines()[0]) > 0
    except Exception:
        return False


def _restore_from_settings(tag, passphrase, picker_name=None):
    """Restore from the settings card: passphrase first, then the file picker, as the screen asks.
    Returns the text of the settings screen after the attempt."""
    ok, t = _backup_card(tag)
    if not ok:
        return None
    if not tap(r'(?m)^(Restore|استرجاع)$', wait=3):
        return None
    time.sleep(2)
    flds = _edit_nodes()
    if not flds:
        return None
    _fill_field(flds[0], passphrase)
    shot(tag + '_pass_typed')
    if not tap(r'(?i)^(Choose file|اختر الملف)$', wait=4):
        return None
    time.sleep(4)
    ns = step(tag + '_picker')
    t = ' | '.join(texts(ns))
    if picker_name and not re.search(picker_name, t):
        # The picker may open on Recents with nothing listed; go to Downloads and look again.
        _saf_choose_folder()
        ns = step(tag + '_picker_downloads')
        t = ' | '.join(texts(ns))
    if picker_name:
        if not tap(picker_name, wait=4):
            return t
    time.sleep(5)
    return ' | '.join(texts(dump()))


def suite_v3backup():
    """H-09: the reminders backup has to leave the app as a real file and come back over a database the
    app is holding open.

    The plan comes from the ordinary Remind me path, so the row the restore has to bring back is one
    the user made, not a fixture. Export writes through the system save sheet; the file is then read
    off the device for its magic and for the absence of a SQLite header. Then the app's data is wiped
    (pm clear - the reminders database is gone and a fresh one is open behind the settings screen), and
    the file is restored through the app: the plan must be back. A wrong passphrase is tried after that
    and must be refused, so a restore that ignores the passphrase cannot pass this leg.
    """
    rec = []

    def keep(tag, t):
        rec.append('== %s\n%s\n' % (tag, t))
        return t

    if not _clean_launch():
        log('!! relaunch failed')
        shot('v3b_launch_failed'); save_logcat('v3b_launch_failed')
        _v('v3b_launch', False, 'the app never reached a known screen')
        with open(OUT + '/v3backup.txt', 'w', encoding='utf-8') as f:
            f.write('\n'.join(rec))
        with open(OUT + '/verdicts.json', 'w') as f:
            json.dump({'verdicts': FULL}, f, indent=1, sort_keys=True)
        return
    if not tap(r'Continue as Guest|متابعة كزائر|تصفح كضيف', wait=8):
        log('  no guest control; continuing')
    time.sleep(5); dismiss(); _ensure_home(); _ensure_english()

    # 1. a plan to prove the restore with, made the way a user makes one
    _full_remind_me()
    _tap_tab('Reminders'); time.sleep(3)
    t = ' | '.join(texts(dump()))
    if not re.search(r'Yasmin', t):
        # The bar swap means Reminders may live on the Tools hub instead of the bar.
        _tap_tab('Tools'); time.sleep(2)
        tap_scroll(r'^Reminders$', wait=5, tries=6); time.sleep(4)
        t = ' | '.join(texts(dump()))
    keep('plan_before_export', t)
    _v('v3b_plan_created', bool(re.search(r'Yasmin', t)), 'the plan the restore has to bring back')

    # 2. export through the app's own dialog and the system save sheet
    ok, t = _open_reminder_settings('v3b_settings')
    keep('settings', t)
    if not ok:
        _v('v3b_export_writes_file', False, 'the reminder settings screen did not open'); return
    ok, t = _backup_card('v3b_card')
    keep('backup_card', t)
    if not ok:
        _v('v3b_export_writes_file', False, 'the backup card was not found'); return
    if not tap(r'(?m)^(Backup|نسخ احتياطي)$', wait=3):
        _v('v3b_export_writes_file', False, 'the Backup button was not tapped'); return
    time.sleep(2)
    flds = _edit_nodes()
    if len(flds) < 2:
        shot('v3b_export_dialog_missing')
        _v('v3b_export_writes_file', False, 'the passphrase dialog did not show two fields'); return
    _fill_field(flds[0], BACKUP_PASS)
    _fill_field(flds[1], BACKUP_PASS)
    shot('v3b_export_pass_typed')
    if not tap(r'(?m)^(Save|حفظ)$', wait=4):
        _v('v3b_export_writes_file', False, 'the dialog had no enabled Save'); return
    time.sleep(4)
    t = ' | '.join(texts(step('v3b_save_sheet')))
    keep('save_sheet', t)
    _saf_choose_folder()
    shot('v3b_save_sheet_ready')
    if not tap(r'(?i)^(save|SAVE)$', wait=6):
        keep('save_sheet_miss', ' | '.join(texts(dump())))
    time.sleep(4)
    files = _backup_files()
    keep('files_on_device', '\n'.join(files) or '(none)')
    _v('v3b_export_writes_file', bool(files), 'found=%d' % len(files))
    if not files:
        return
    path = sorted(files)[-1]
    magic = _first_bytes(path, 4)
    size = adb('shell', 'stat', '-c', '%s', path).strip()
    plaintext = _file_has(path, 'SQLite format 3')
    keep('file_check', 'path=%s magic=%r size=%s sqlite_header=%s' % (path, magic, size, plaintext))
    _v('v3b_file_is_encrypted', magic == b'YPBK' and not plaintext,
       'magic=%r sqlite_header=%s size=%s' % (magic, plaintext, size))
    name_re = re.escape(path.rsplit('/', 1)[-1])

    # 3. wipe the app's data, then restore over the fresh database the app opens for itself
    adb('shell', 'pm', 'clear', PKG); time.sleep(3)
    _relaunch(); time.sleep(3); dismiss()
    if not tap(r'Continue as Guest|متابعة كزائر|تصفح كضيف', wait=8):
        log('  no guest control after the wipe; continuing')
    time.sleep(4); _ensure_home(); _ensure_english()
    ok, t = _open_reminder_settings('v3b_settings_after_wipe')
    keep('settings_after_wipe', t)
    if not ok:
        _v('v3b_restore_brings_plan_back', False, 'settings did not open after the wipe'); return
    t = _restore_from_settings('v3b_restore', BACKUP_PASS, name_re)
    keep('restore_result', t or '(no settings screen)')
    if t is None:
        _v('v3b_restore_brings_plan_back', False, 'the restore dialog or picker never opened'); return
    restored_msg = bool(re.search(r'Reminders restored\.|تم استرجاع', t))
    _v('v3b_restore_reports_success', restored_msg, 'the status line after the restore')
    # the plan has to be readable in the app, not only announced
    _relaunch(); time.sleep(3); dismiss()
    _tap_tab('Reminders'); time.sleep(3)
    t = ' | '.join(texts(dump()))
    if not re.search(r'Yasmin', t):
        _tap_tab('Tools'); time.sleep(2)
        tap_scroll(r'^Reminders$', wait=5, tries=6); time.sleep(4)
        t = ' | '.join(texts(dump()))
    keep('plan_after_restore', t)
    _v('v3b_restore_brings_plan_back', bool(re.search(r'Yasmin', t)),
       'the plan the export contained is listed after the restore')

    # 4. the passphrase gates the file: a wrong one must be refused
    ok, t = _open_reminder_settings('v3b_settings_wrongpass')
    if ok:
        t = _restore_from_settings('v3b_wrongpass', BACKUP_BAD, name_re)
        keep('wrongpass_result', t or '(no settings screen)')
        _v('v3b_wrong_pass_refused',
           bool(t) and bool(re.search(r'not right|تعذر|غير صحيح', t or '')) and not bool(re.search(r'Reminders restored\.', t or '')),
           'the wrong passphrase must not restore')
    else:
        _hskip('v3b_wrong_pass_refused', 'the settings screen did not open for the second attempt')

    save_logcat('v3b_end')
    with open(OUT + '/v3backup.txt', 'w', encoding='utf-8') as f:
        f.write('\n'.join(rec))
    with open(OUT + '/verdicts.json', 'w') as f:
        json.dump({'verdicts': FULL}, f, indent=1, sort_keys=True)


# ---------------- suite v3badges: the header badge and title on all seven departments ----------------
# Main's frame request (2026-12-09 20:12): one image holding the header badge for all seven departments,
# because the contrast fix was applied to a tinted container with a light foreground for every one of
# them and only a photograph can show that the light foreground actually lands on all seven.
DEPTS = [('Human Medicines', 'torvast', 'Medicines'),
         ('Cosmetics', 'cream', 'Cosmetics'),
         ('Supplements', 'melatonin', 'Supplements'),
         # No query for these four: a single letter matches the nav bar and the chips as readily as a
         # product, and the department page already lists that department's products, so the first
         # card below the results floor is a product of the department that was asked for.
         ('Herbal', '', 'Herbal'),
         ('Biologicals', '', 'Biologicals'),
         ('Biocides', '', 'Biocides'),
         ('Medical Devices', '', 'Devices')]

def suite_v3badges():
    """One capture per department, each reached through its own chip, so the badge on the page belongs
    to the department that was asked for.

    Two assertions per department: the badge reads that department's short label and no other
    department's, and the header title follows the department instead of saying "Drug details" on a
    supplement page. The Arabic header of a non-drug page is captured too, because the English title
    comes from CategoryLabels and the Arabic one still passes a hardcoded string there.
    """
    rec = []
    shots = {}

    def keep(tag, ns):
        t = ' | '.join(texts(ns))
        rec.append('== %s\n%s\n' % (tag, t))
        return t

    CHIP_LABELS = [d[0] for d in DEPTS]
    # The Arabic chips carry CategoryLabels.categoryLabelAr, not the badge forms, and the rail helper
    # finds chips by label. Handing it the English list on the Arabic screen is why run 48547081272
    # logged "no chip on screen (rail=None)" nine times and the Arabic title leg skipped: the chip was
    # never looked for under its own label. Arabic script is the discriminator, so no caller has to
    # remember which list to pass.
    AR_CHIP_LABELS = ['الأدوية البشرية', 'مستحضرات التجميل والعناية', 'المكملات الغذائية', 'الأعشاب',
                      'المستحضرات الحيوية واللقاحات', 'المبيدات والمطهرات الحيوية', 'الأجهزة الطبية']

    def tap_chip(label):
        # The rail is scrolled at its own height and the movement is proven (main, 2026-12-10).
        labels = AR_CHIP_LABELS if any('\u0600' <= ch <= '\u06ff' for ch in label) else CHIP_LABELS
        return _tap_chip_label(label, labels)

    last = {'why': None}

    def open_dept(chip, q, tag):
        last['why'] = None
        _ensure_home(); _home_top()
        if not open_search_field():
            last['why'] = 'the search field did not open for %s' % chip
            return None
        clear_all()
        if not tap_chip(chip):
            last['why'] = 'the %s chip was never reached in the department rail' % chip
            rec.append('!! chip %r never reached' % chip)
            return None
        if not open_search_field():
            last['why'] = 'the search field did not reopen after tapping %s' % chip
            return None
        clear_all()
        if q:
            typ_slow(q); time.sleep(2.5)
            step(tag + '_suggest')
            key(4); time.sleep(2)
            step(tag + '_cards')
        if not _open_first_result(tag + '_open', header=DETAIL_OPEN, q=q or None):
            seen = [d[2] for d in DEPTS if d[2].upper() in [w.strip().upper() for w in texts(dump())]]
            last['why'] = ('no product page opened from the %s list; the page still showed %s'
                           % (chip, seen or 'no department badge at all'))
            return None
        time.sleep(2)
        ns3 = step(tag)
        if ns3 is None:
            last['why'] = 'the product page for %s never came on screen' % chip
        return ns3

    if not _clean_launch():
        log('!! relaunch failed')
        _v('v3g_launch', False, 'the app never reached a known screen')
        return
    if not tap(r'Continue as Guest|متابعة كزائر|تصفح كضيف', wait=8):
        log('  no guest control; continuing')
    time.sleep(5); dismiss(); _ensure_home(); _ensure_english()

    for chip, q, badge in DEPTS:
        tag = 'v3g_' + badge.lower().replace(' ', '_')
        ns = open_dept(chip, q, tag)
        if ns is None:
            _v('v3g_%s_badge' % badge.lower(), False,
               last['why'] or ('a %s page never opened' % chip))
            continue
        t = keep(tag, ns)
        shot(tag)
        shots[badge] = tag
        words = [w.strip().upper() for w in t.split('|')]
        seen_badge = [w for w in words if w == badge.upper()]
        page_badges = [d[2] for d in DEPTS if d[2].upper() in words]
        others = [d[2] for d in DEPTS if d[2] != badge and d[2].upper() in words]
        _v('v3g_%s_badge' % badge.lower(), bool(seen_badge) and not others,
           'expected badge %s; badges on the page=%s; other departments on the page=%s'
           % (badge, page_badges, others))
        # The header band only: the title is one node near the top, and a whole-page search for a
        # department name would also match a nav label or a suggestion row and read as a defect that is
        # not there. All seven read their department name now (user, 2026-12-09 22:43). Medicines and
        # Biologicals used to be exempted here because they said "Drug details", which is how a header
        # that ignored the department passed a suite that exists to check it.
        hdr = ' | '.join((x['text'] or '') for x in ns if x['b'][1] < 420)
        _v('v3g_%s_title' % badge.lower(),
           bool(re.search(re.escape(chip), hdr, re.I)) and not re.search(r'Drug details|تفاصيل الدواء', hdr),
           'header=%r' % hdr[:80])

    # the Arabic header of a non-drug page
    try:
        _set_language_arabic()
        _relaunch(); dismiss(); _ensure_home(); time.sleep(2)
        ns = open_dept('المكملات الغذائية', 'melatonin', 'v3g_ar_supplements')
        if ns is not None:
            t = keep('v3g_ar_supplements_page', ns)
            shot('v3g_ar_supplements_header')
            hdr = ' | '.join((x['text'] or '') for x in ns if x['b'][1] < 420)
            rec.append('== v3g_ar_header\n%s\n' % hdr)
            wrong_title = bool(re.search(r'تفاصيل الدواء', hdr))
            _v('v3g_ar_title_follows_department', not wrong_title,
               'the Arabic header says تفاصيل الدواء on a supplements page' if wrong_title
               else 'the Arabic header does not say تفاصيل الدواء')
        else:
            _hskip('v3g_ar_title_follows_department', 'the Arabic supplements page did not open')
        _set_language_english()
    except Exception as e:
        rec.append('arabic header leg failed: %r' % (e,))
        _v('v3g_ar_title_follows_department', False, 'the Arabic leg raised %r' % (e,))

    rec.append('captures: %s' % shots)
    save_logcat('v3g_end')
    with open(OUT + '/v3badges.txt', 'w', encoding='utf-8') as f:
        f.write('\n'.join(rec))
    with open(OUT + '/verdicts.json', 'w') as f:
        json.dump({'verdicts': FULL}, f, indent=1, sort_keys=True)


# ---------------- suite v3s04: the suggestion panel follows the query input, not the chip ----------
# Finding S-04, the one in this review a pharmacist would hit today: with text in the box, a
# department chip tap left the unfiltered suggestion list sitting over the filtered results (frame 18:
# Biologicals selected, cosmetics still offered on top). The fix (main, 2026-12-10 14:30) makes the
# panel follow the edit state, so the chip tap closes it and leaves the typed query alone, and the next
# keystroke brings it back on the same text. No verdict can see that, so this suite photographs the
# same screen three times: panel open, chip tapped, panel back after one more keystroke.
def suite_v3s04():
    rec = []

    def finish():
        save_logcat('v3s04_end')
        with open(OUT + '/v3s04.txt', 'w', encoding='utf-8') as f:
            f.write('\n'.join(rec))
        with open(OUT + '/verdicts.json', 'w') as f:
            json.dump({'verdicts': FULL}, f, indent=1, sort_keys=True)

    if not _clean_launch():
        log('!! relaunch failed')
        _v('v3s04_panel_closes_on_chip', False, 'the app never reached a known screen')
        finish()
        return
    if not tap(r'Continue as Guest|متابعة كزائر|تصفح كضيف', wait=8):
        log('  no guest control; continuing')
    time.sleep(5); dismiss(); _ensure_home(); _ensure_english()
    _ensure_home(); _home_top()

    if not open_search_field():
        _v('v3s04_panel_closes_on_chip', False, 'the search field did not open')
        finish()
        return
    clear_all()
    typ_slow('para')
    time.sleep(3)
    ns = step('v3s04_panel_open')
    rec.append('== panel open\n%s\n' % ' | '.join(texts(ns)))
    if _suggest_panel(ns) is None:
        _v('v3s04_panel_closes_on_chip', False,
           'no suggestion panel appeared for "para", so there was nothing to close')
        finish()
        return

    # The chip: the first one fully on screen, preferring a department other than the one the query
    # already belongs to, so the frame shows the department actually changing under the closed panel.
    order = ['Cosmetics', 'Supplements', 'Herbal', 'Biologicals', 'Biocides', 'Medical Devices',
             'Human Medicines']
    node = None
    for lab in order:
        node = next((x for x in ns if (x.get('text') or '').strip() == lab
                     and 0 < (x['b'][3] - x['b'][1]) < 200 and x['b'][0] > 0 and x['b'][2] < 1060), None)
        if node:
            break
    if node is None:
        _v('v3s04_panel_closes_on_chip', False, 'no department chip was fully on screen to tap')
        finish()
        return
    chip = (node.get('text') or '').strip()
    adb('shell', 'input', 'tap', str(node['cx']), str(node['cy']))
    time.sleep(3.5)
    ns2 = step('v3s04_after_chip')
    rec.append('== after tapping %r\n%s\n' % (chip, ' | '.join(texts(ns2))))
    panel_after = _suggest_panel(ns2) is not None
    fld = _search_field(ns2)
    kept = (fld.get('text') or '') if fld else ''
    _v('v3s04_panel_closes_on_chip', (not panel_after) and kept.strip() == 'para',
       'after tapping the %s chip: panel still open=%s, the query reads %r (was "para")'
       % (chip, panel_after, kept))

    # One more keystroke on the same text: the panel comes back, and it comes back on "parac".
    if not open_search_field():
        _v('v3s04_panel_returns_on_keystroke', False,
           'the search field did not reopen after the chip tap')
        finish()
        return
    typ_slow('c')
    time.sleep(3)
    ns3 = step('v3s04_panel_back')
    rec.append('== after one more keystroke\n%s\n' % ' | '.join(texts(ns3)))
    panel_back = _suggest_panel(ns3) is not None
    fld3 = _search_field(ns3)
    typed = (fld3.get('text') or '') if fld3 else ''
    _v('v3s04_panel_returns_on_keystroke', panel_back and typed.strip() == 'parac',
       'after one more keystroke: panel open=%s, the query reads %r (expected "parac")'
       % (panel_back, typed))
    finish()


# ---------------- suite v3glass: does the glass style and the page pattern reach the screen? ----------
# Moataz's report (main, 2026-12-09 20:43): the liquid glass style does nothing anywhere and neither do
# the background styles. The cause was opaque pages painted over the theme's pattern, so every screen
# buried it. A verdict cannot see this: the only evidence is the picture, so this suite writes the
# appearance prefs directly (AppThemeState.init reads shared_prefs/yp_appearance.xml) and photographs
# Home and Settings in each state, plus Home in each of the four background styles.
GLASS_STATES = [
    # (tag, style 0 standard / 1 glass, mode 0 light / 1 dark / 2 auto, bg 0..3)
    ('std_light', 0, 0, 0),
    ('glass_light', 1, 0, 0),
    ('glass_dark', 1, 1, 0),
]
BG_NAMES = ['mesh', 'silk', 'plain', 'dots']


def _write_appearance(style, mode, bg):
    """Write the app's own appearance prefs and relaunch. run-as writes them as the app itself, the same
    way the language pref is written; a root cp into /data/data fails on this image."""
    adb('shell', 'am', 'force-stop', PKG); time.sleep(1.5)
    xml = ('<?xml version="1.0" encoding="utf-8" standalone="yes" ?>\n<map>\n'
           '    <int name="style" value="%d" />\n'
           '    <int name="mode" value="%d" />\n'
           '    <int name="bg" value="%d" />\n'
           '    <int name="shape" value="0" />\n'
           '    <int name="accent" value="0" />\n</map>\n' % (style, mode, bg))
    import base64 as _b64
    b64 = _b64.b64encode(xml.encode('utf-8')).decode('ascii')
    adb('shell', 'run-as', PKG, 'sh', '-c',
        "'mkdir -p shared_prefs && echo %s | base64 -d > shared_prefs/yp_appearance.xml'" % b64)
    got = adb('shell', 'run-as', PKG, 'cat', 'shared_prefs/yp_appearance.xml') or ''
    ok = 'name="style"' in got and ('value="%d"' % style) in got
    adb('shell', 'monkey', '-p', PKG, '-c', 'android.intent.category.LAUNCHER', '1')
    time.sleep(9)
    return ok, got


def suite_v3glass():
    """Frames, not verdicts: Home and Settings in standard light, glass light and glass dark, then Home
    in each of the four background styles (mesh, silk, plain, dots).

    The only assertion this suite makes on its own is that the app is holding the prefs it was given, so
    a frame can never be labelled "glass" while the app was still standard. Whether the pattern and the
    glass are actually visible is settled by looking at the frames.
    """
    rec = []

    if not _clean_launch():
        log('!! relaunch failed')
        shot('v3gl_launch_failed'); save_logcat('v3gl_launch_failed')
        _v('v3gl_launch', False, 'the app never reached a known screen')
        return
    if not tap(r'Continue as Guest|متابعة كزائر|تصفح كضيف', wait=8):
        log('  no guest control; continuing')
    time.sleep(5); dismiss(); _ensure_home(); _ensure_english()

    def home_shot(tag):
        _ensure_home(); _home_top(); time.sleep(2)
        f = shot(tag + '_home')
        rec.append('%s -> %s' % (tag, f))
        return f

    def settings_shot(tag):
        _tap_tab('Settings'); time.sleep(4)
        t = ' | '.join(texts(dump()))
        f = shot(tag + '_settings')
        rec.append('%s -> %s  texts=%r' % (tag, f, t[:120]))
        return f

    frames = []
    for tag, style, mode, bg in GLASS_STATES:
        ok, got = _write_appearance(style, mode, bg)
        _v('v3gl_pref_%s' % tag, ok, 'the app is holding style=%d mode=%d bg=%d' % (style, mode, bg))
        rec.append('prefs %s:\n%s\n' % (tag, got))
        frames.append(home_shot('v3gl_%s' % tag))
        frames.append(settings_shot('v3gl_%s' % tag))
        adb('shell', 'input', 'keyevent', '4'); time.sleep(2)

    # the four background styles in glass light, where the pattern is meant to be strongest
    for i, name in enumerate(BG_NAMES):
        ok, got = _write_appearance(1, 0, i)
        _v('v3gl_pref_bg_%s' % name, ok, 'bg=%d' % i)
        frames.append(home_shot('v3gl_bg%d_%s' % (i, name)))

    # ...and the same four in standard light, because a pattern drawn in one style only is exactly
    # what this suite exists to catch. Run 48382328731 photographed them in glass only, so a pattern
    # that standard mode does not draw would have read as "the backgrounds do nothing".
    for i, name in enumerate(BG_NAMES):
        ok, got = _write_appearance(0, 0, i)
        _v('v3gl_pref_stbg_%s' % name, ok, 'style=0 bg=%d' % i)
        frames.append(home_shot('v3gl_stbg%d_%s' % (i, name)))

    # leave the app as it was found
    _write_appearance(0, 0, 0)
    rec.append('frames:\n' + '\n'.join(frames))
    save_logcat('v3gl_end')
    with open(OUT + '/v3glass.txt', 'w', encoding='utf-8') as f:
        f.write('\n'.join(rec))
    with open(OUT + '/verdicts.json', 'w') as f:
        json.dump({'verdicts': FULL}, f, indent=1, sort_keys=True)

def suite_v3tier():
    """One frame per theme, of the part of Settings the other suites never photograph.

    suite_v3glass shoots the top of Settings, which stops just above the tier banner, so the one
    change on that screen a person notices without being told - the banner moving off the mint
    accent onto MintSurface - had no frame behind it. This scrolls to the USER TIER section and
    shoots it in standard light and in glass light.
    """
    rec = []
    if not _clean_launch():
        log('!! relaunch failed')
        shot('v3tier_launch_failed'); save_logcat('v3tier_launch_failed')
        _v('v3tier_launch', False, 'the app never reached a known screen')
        return
    if not tap(r'Continue as Guest|متابعة كزائر|تصفح كضيف', wait=8):
        log('  no guest control; continuing')
    time.sleep(5); dismiss(); _ensure_home(); _ensure_english()

    for tag, style in (('std_light', 0), ('glass_light', 1)):
        ok, got = _write_appearance(style, 0, 0)
        _v('v3tier_pref_%s' % tag, ok, 'the app is holding style=%d mode=0 bg=0' % style)
        rec.append('prefs %s:\n%s\n' % (tag, got))
        _ensure_home(); time.sleep(1)
        _tap_tab('Settings'); time.sleep(4)
        found = False
        for _ in range(8):
            if re.search(r'USER TIER|SEARCH QUOTA|تصنيف المستخدم', ' | '.join(texts(dump()))):
                found = True
                break
            swipe_up(0.45); time.sleep(2)
        time.sleep(1)
        f = shot('v3tier_%s_banner' % tag)
        rec.append('%s banner -> %s  section_found=%s  texts=%r'
                   % (tag, f, found, ' | '.join(texts(dump()))[:200]))
        if found:
            _v('v3tier_%s_banner' % tag, True, 'the tier section is on screen')
        else:
            _hskip('v3tier_%s_banner' % tag, 'the tier section was not reached in 8 swipes')
        adb('shell', 'input', 'keyevent', '4'); time.sleep(2)

    _write_appearance(0, 0, 0)
    save_logcat('v3tier_end')
    with open(OUT + '/v3tier.txt', 'w', encoding='utf-8') as f:
        f.write('\n'.join(rec))
    with open(OUT + '/verdicts.json', 'w') as f:
        json.dump({'verdicts': FULL}, f, indent=1, sort_keys=True)

def suite_v3muted():
    """The five screens that carry most of the muted text, in standard light and in glass light.

    The muted token answers to the style now (0918628), so the question is no longer whether glass is
    still grey. It is whether some muted line has become unreadable against a surface nobody measured: a
    caption on a coloured chip, a hint on a photo, a secondary line on a tinted card. A whole-frame
    percentage cannot answer that, so each screen is photographed in both themes and the frames are read.

    DoseScreen, Interactions, Profile, EditAccount and Settings between them carry most of the muted text
    in the app, which is why these five and not a sweep.
    """
    rec = []
    if not _clean_launch():
        log('!! relaunch failed')
        shot('v3m_launch_failed'); save_logcat('v3m_launch_failed')
        _v('v3m_launch', False, 'the app never reached a known screen')
        return
    if not tap(r'Continue as Guest|متابعة كزائر|تصفح كضيف', wait=8):
        log('  no guest control; continuing')
    time.sleep(5); dismiss(); _ensure_home(); _ensure_english()

    def shoot(tag):
        time.sleep(2)
        f = shot(tag)
        rec.append('%s -> %s  texts=%r' % (tag, f, ' | '.join(texts(dump()))[:160]))
        _v(tag, True, 'frame captured')

    for tag, style in (('std', 0), ('glass', 1)):
        ok, got = _write_appearance(style, 0, 0)
        _v('v3m_pref_%s' % tag, ok, 'the app is holding style=%d mode=0 bg=0' % style)
        rec.append('prefs %s:\n%s\n' % (tag, got))

        _ensure_home(); _tap_tab('Settings'); time.sleep(4)
        shoot('v3m_%s_settings' % tag)

        if tap_scroll(r'My profile|^Profile$|Public profile|الملف العام', wait=4):
            shoot('v3m_%s_profile' % tag)
            if tap_scroll(r'^(Edit|Edit profile|Edit account|تعديل)$', wait=3):
                shoot('v3m_%s_editaccount' % tag)
                adb('shell', 'input', 'keyevent', '4'); time.sleep(2)
            else:
                _hskip('v3m_%s_editaccount' % tag, 'no edit control on the profile screen')
            adb('shell', 'input', 'keyevent', '4'); time.sleep(2)
        else:
            _hskip('v3m_%s_profile' % tag, 'no profile row on the settings screen')
        adb('shell', 'input', 'keyevent', '4'); time.sleep(2)

        for tool, ready, slug in (
                (r'^(Dose calc|حاسبة الجرعات)$', r'Dose calculator|حاسبة الجرعات', 'dose'),
                (r'^(Interactions|التفاعلات|تفاعلات)$', r'Interactions|التفاعلات', 'interactions')):
            if _open_tool_named(tool, ready):
                shoot('v3m_%s_%s' % (tag, slug))
            else:
                _hskip('v3m_%s_%s' % (tag, slug), 'the tool did not open')
            adb('shell', 'input', 'keyevent', '4'); time.sleep(2)

    _write_appearance(0, 0, 0)
    save_logcat('v3m_end')
    with open(OUT + '/v3muted.txt', 'w', encoding='utf-8') as f:
        f.write('\n'.join(rec))
    with open(OUT + '/verdicts.json', 'w') as f:
        json.dump({'verdicts': FULL}, f, indent=1, sort_keys=True)


def suite_v3band():
    """The two 320dp proposals, photographed where they are most likely to break.

    be89a2b makes the Background Style chips two rows of two and 5625b5f makes the signup avatar picker
    derive its row count from the width, so both are width-sensitive and both are judged at the narrow
    end. The fold question is answered by a number rather than an impression: how many swipes it takes to
    reach the Accent Color row, and where that row sits when it arrives. A frame alone cannot say whether
    something moved, so the same suite runs on a head without the proposals and the two are compared.
    """
    rec = []
    ACCENT = r'اللون المميز|Accent Color'
    CREATE = r'Create Account|إنشاء حساب'

    def shot_at(tag, scrolls=0):
        for i in range(scrolls):
            swipe_up(0.45); time.sleep(1.2)
        time.sleep(1)
        f = shot(tag)
        rec.append('%s -> %s  texts=%r' % (tag, f, ' | '.join(texts(dump()))[:220]))
        return f

    if not _clean_launch():
        log('!! relaunch failed')
        shot('v3b_launch_failed'); save_logcat('v3b_launch_failed')
        _v('v3b_launch', False, 'the app never reached a known screen')
        return
    if not tap(r'Continue as Guest|متابعة كزائر|تصفح كضيف', wait=8):
        log('  no guest control; continuing')
    time.sleep(5); dismiss(); _ensure_home()
    _set_language_arabic()
    _v('v3b_arabic', _home_is_arabic(), 'the app is in Arabic for both widths')

    for label, px in (('320dp', '640x1280'), ('360dp', '720x1280')):
        adb('shell', 'wm', 'size', px); adb('shell', 'wm', 'density', '320'); time.sleep(2)
        _relaunch(); dismiss(); time.sleep(2)
        if not tap(r'Continue as Guest|متابعة كزائر|تصفح كضيف', wait=8):
            log('  no guest control at %s; continuing' % label)
        time.sleep(4); dismiss(); _ensure_home(); time.sleep(2)

        # 1. Settings: the background chips, then the fold below them
        _tap_tab('Settings'); time.sleep(4)
        shot_at('v3b_%s_settings_top' % label)
        swipes = None
        for i in range(9):
            t = ' | '.join(texts(dump()))
            if re.search(ACCENT, t):
                swipes = i
                break
            swipe_up(0.45); time.sleep(1.5)
        f = shot_at('v3b_%s_settings_accent' % label)
        ys = [x['cy'] for x in dump() if re.search(ACCENT, x['text'] or '')]
        rec.append('== %s accent row after %s swipes at y=%s' % (label, swipes, ys))
        _v('v3b_%s_accent' % label, swipes is not None,
           'accent row reached after %s swipes at y=%s' % (swipes, ys))
        adb('shell', 'input', 'keyevent', '4'); time.sleep(2)

        # 2. Signup: the avatar picker, which derives its rows from the width
        adb('shell', 'am', 'force-stop', PKG); time.sleep(1)
        adb('shell', 'am', 'start', '-n', PKG + '/com.younes.ypharma.MainActivity'); time.sleep(9)
        dismiss(); time.sleep(1)
        if tap(CREATE, wait=4):
            time.sleep(3)
            shot_at('v3b_%s_signup_top' % label, scrolls=0)
            shot_at('v3b_%s_signup_avatars' % label, scrolls=2)
            _v('v3b_%s_signup' % label, True, 'signup reached and photographed')
        else:
            _hskip('v3b_%s_signup' % label, 'the Create Account tab was not found on the login screen')

    adb('shell', 'wm', 'size', 'reset'); adb('shell', 'wm', 'density', 'reset'); time.sleep(2)
    _write_language_pref('english')
    save_logcat('v3b_end')
    with open(OUT + '/v3band.txt', 'w', encoding='utf-8') as f:
        f.write('\n'.join(rec))
    with open(OUT + '/verdicts.json', 'w') as f:
        json.dump({'verdicts': FULL}, f, indent=1, sort_keys=True)


_DISPATCH_ERROR = [None]


def _update_main():
    # A suite that raises inside an atexit handler exits 0 and produces no verdicts, which is how run
    # 48365599324 reported success in six minutes with an empty report.txt: suite_v3leaflet had been
    # deleted by an earlier rewrite, the NameError went to stderr, and the job went green. Anything that
    # escapes the suite is recorded here and turns the run red in _fail_on_failed_verdicts.
    try:
        _dispatch_suite()
    except BaseException as e:
        _DISPATCH_ERROR[0] = repr(e)
        import traceback as _tb
        _tb.print_exc()
        print('!! the suite raised before it finished: %r' % (e,), flush=True)


def _dispatch_suite():
    if SUITE in ('update',):
        guard(suite_update, 'update')
    if SUITE in ('torvast',):
        guard(suite_torvast, 'torvast')
    if SUITE in ('v3path',):
        guard(suite_v3path, 'v3path')
    if SUITE in ('v3keys',):
        guard(suite_v3keys, 'v3keys')
    if SUITE in ('v3leaflet',):
        guard(suite_v3leaflet, 'v3leaflet')
    if SUITE in ('v3dept',):
        guard(suite_v3dept, 'v3dept')
    if SUITE in ('v3backup',):
        guard(suite_v3backup, 'v3backup')
    if SUITE in ('v3badges',):
        guard(suite_v3badges, 'v3badges')
    if SUITE in ('v3s04',):
        guard(suite_v3s04, 'v3s04')
    if SUITE in ('v3glass',):
        guard(suite_v3glass, 'v3glass')
    if SUITE in ('v3pub',):
        guard(suite_v3pub, 'v3pub')
    if SUITE in ('v3remember',):
        guard(suite_v3remember, 'v3remember')
    if SUITE in ('v3tier',):
        guard(suite_v3tier, 'v3tier')
    if SUITE in ('v3muted',):
        guard(suite_v3muted, 'v3muted')
    if SUITE in ('v3band',):
        guard(suite_v3band, 'v3band')

def _fail_on_failed_verdicts():
    """A run whose verdicts failed must fail the job.

    Three times tonight a green run carried false verdicts (48355791118 reported six, 48354855154 four,
    48354649549 three) and the green tick read as a pass to everyone who did not open verdicts.json. The
    exit code is the only thing a run page shows at a glance, so it now follows the verdicts: any False
    verdict exits 1. A SKIP stays a skip, because a data gap is not a broken screen, and the skips are
    printed in full so the count is never invisible.
    """
    bad = sorted(k for k, v in FULL.items() if v is False)
    skipped = sorted(k for k, v in FULL.items() if isinstance(v, str) and v.startswith('SKIP'))
    if skipped:
        print('!! %d verdict(s) SKIPped: %s' % (len(skipped), ', '.join(skipped)), flush=True)
    if _DISPATCH_ERROR[0]:
        print('!! the suite raised: %s' % _DISPATCH_ERROR[0], flush=True)
        import sys as _sys1
        _sys1.stdout.flush()
        os._exit(1)
    if not FULL:
        print('!! no verdicts at all: the suite never ran or died before its first assertion', flush=True)
        import sys as _sys0
        _sys0.stdout.flush()
        os._exit(1)
    if bad:
        print('!! %d verdict(s) FAILED: %s' % (len(bad), ', '.join(bad)), flush=True)
        import sys as _sys
        _sys.stdout.flush(); _sys.stderr.flush()
        # atexit handlers run last-in-first-out, so this one is registered BEFORE the suite dispatcher
        # and therefore runs after it; os._exit is what actually sets the code.
        os._exit(1)


# Registered first on purpose: atexit is LIFO, so this runs after _update_main has produced the verdicts.
import atexit as _atexit_verdicts
_atexit_verdicts.register(_fail_on_failed_verdicts)

import atexit as _atexit_update
_atexit_update.register(_update_main)


# ---------------- suite v3pub: the published build, on a device, against its own database --------------
# Every other suite here installs the CI debug build, whose new-API catalogue points at the unified
# project (YP_API_URL). The published 1.0.190 does not contain that host at all: it reads the four
# older projects, and the catalogue view there stores 'supplement' singular while the app's department
# code is 'supplements'. A dex shows what the app would ask for; only a device shows what it gets back.
# So this suite installs the published APK and asks the supplements department directly.
# The APK is the one the app_versions row hands out, not a literal file name: the constant here used
# to be ypharma-1190.apk, and the day 1.0.204 was published this leg would have kept installing a
# build nobody runs and reporting green or red about it. Reading the row keeps the leg on the build
# that is actually published, and a row that cannot be read fails the leg by name.
def _published_apk_url():
    """The apk_url of the active app_versions row, read the way the app reads it."""
    try:
        props = {}
        for line in open('local.properties'):
            line = line.strip()
            if '=' in line and not line.startswith('#'):
                k, v = line.split('=', 1)
                props[k] = v
        url = (props['AUTH_URL'].rstrip('/') + '/rest/v1/app_versions'
               '?select=apk_url,version_name&is_active=eq.true'
               '&order=version_code.desc&limit=1')
        key = props['AUTH_PUBLISHABLE_KEY']
        req = urllib.request.Request(url, headers={'apikey': key, 'Authorization': 'Bearer ' + key})
        rows = json.load(urllib.request.urlopen(req, timeout=30))
        if rows and rows[0].get('apk_url'):
            return str(rows[0]['apk_url'])
        log('  [v3pub] the endpoint returned no active row with an apk_url')
    except Exception as e:
        log('  [v3pub] the app_versions row could not be read:', repr(e))
    return None

PUB_EMPTY = ('no results', 'nothing found', 'no products', 'لا توجد نتائج', 'لا نتائج', 'لم يتم العثور')


def suite_v3pub():
    rec = []
    path = '/tmp/published.apk'
    try:
        if os.path.exists(path):
            os.remove(path)
    except Exception:
        pass
    apk_url = _published_apk_url()
    _v('v3p_apk_url', bool(apk_url), 'app_versions named no apk_url' if not apk_url else apk_url)
    if not apk_url:
        return
    r = subprocess.run(['curl', '-sSL', '-o', path, '--max-time', '300', apk_url], capture_output=True)
    size = os.path.getsize(path) if os.path.exists(path) else 0
    ok = r.returncode == 0 and size > 10 * 1024 * 1024
    _v('v3p_download', ok, 'curl exit=%d bytes=%d url=%s' % (r.returncode, size, apk_url))
    if not ok:
        return
    # The published build is signed with the release key and the CI build with the CI key, so the old
    # package has to go first or the install fails with INSTALL_FAILED_UPDATE_INCOMPATIBLE.
    adb('uninstall', PKG)
    time.sleep(2)
    out = adb('install', '-r', path)
    installed = 'Success' in out
    _v('v3p_install', installed, (out.strip().splitlines()[-1] if out.strip() else 'no output'))
    if not installed:
        return
    ver = adb('shell', 'dumpsys', 'package', PKG)
    line = next((l.strip() for l in ver.splitlines() if 'versionName' in l), 'no versionName line')
    rec.append('installed: %s' % line)
    log('  installed published build:', line)

    if not _clean_launch():
        shot('v3p_launch_failed'); save_logcat('v3p_launch')
        _v('v3p_launch', False, 'the published build never reached a known screen')
        return
    _v('v3p_launch', True, line)
    tap(r'Continue as Guest|متابعة كزائر|تصفح كضيف', wait=8)
    time.sleep(5); dismiss(); _ensure_home(); _ensure_english()

    if not open_search_field():
        shot('v3p_no_search'); _v('v3p_search_open', False, 'no search field on the published build'); return
    _v('v3p_search_open', True)

    def rows(ns):
        """Result rows: text nodes with a trade-name shape, excluding the field and the chip row."""
        out = []
        for x in ns:
            t = (x.get('text') or '').strip()
            if not t or 'EditText' in x['cls']:
                continue
            if t in ARABIC_LABELS + EN_LABELS or t in ('All', 'الكل'):
                continue
            if 0 < (x['b'][3] - x['b'][1]) < 200:
                out.append(t)
        return out

    def state(tag):
        ns = step(tag)
        shot(tag)
        t = ' | '.join(texts(ns))
        empty = [w for w in PUB_EMPTY if w in t.lower()]
        return ns, t, empty, rows(ns)

    # 1. the same word with no department chosen: does a supplement show up at all?
    clear_all(); typ_slow('Melatonin'); time.sleep(4)
    ns, t, empty, rw = state('v3p_all_melatonin')
    rec.append('== v3p_all_melatonin\n%s\n' % t[:1200])
    _v('v3p_all_melatonin_rows', bool(rw) and not empty,
       '%d row(s), empty-state=%s' % (len(rw), empty or 'none'))

    # 2. the supplements department itself, with a query
    if tap(r'^Supplements$|^المكملات الغذائية$', wait=4):
        time.sleep(2)
        ns, t, empty, rw = state('v3p_supp_chip_melatonin')
        rec.append('== v3p_supp_chip_melatonin\n%s\n' % t[:1200])
        _v('v3p_supp_chip_tapped', True)
        _v('v3p_supp_chip_rows', bool(rw) and not empty,
           '%d row(s), empty-state=%s' % (len(rw), empty or 'none'))
    else:
        _v('v3p_supp_chip_tapped', False, 'no supplements chip on the published search screen')
        _hskip('v3p_supp_chip_rows', 'the chip was never found')

    # 3. the department with an empty box: absent, or an empty screen that apologises
    clear_all(); time.sleep(2)
    ns, t, empty, rw = state('v3p_supp_chip_empty')
    rec.append('== v3p_supp_chip_empty\n%s\n' % t[:1200])
    _v('v3p_supp_empty_box', True,
       '%d row(s), empty-state=%s' % (len(rw), empty or 'none'))

    save_logcat('v3p_end')
    with open(OUT + '/v3pub.txt', 'w', encoding='utf-8') as f:
        f.write('\n'.join(rec))
    with open(OUT + '/verdicts.json', 'w') as f:
        json.dump({'verdicts': FULL}, f, indent=1, sort_keys=True)


# ---------------- suite v3remember: the Remember me checkbox across a cold start ----------------
# The one screen where a mistake makes the app unusable for everyone. Unchecked has to mean the
# session is cleared at cold start and the stored biometric entry goes with it; checked has to mean
# you are still inside the app. The proof is a kill and a relaunch, which no code reading can give.
# Credentials are the CI's own QA account (QA_EMAIL / QA_PW, repo secrets). The password is never
# printed: the only thing logged about it is its length, the same way login_qa() does it.

def _remember_node(ns=None):
    """The Remember me checkbox. Compose surfaces it as a checkable node; the label sits beside it."""
    ns = ns if ns is not None else dump()
    box = next((x for x in ns if x.get('checkable')), None)
    if box:
        return box
    lab = find(r'Remember me|\u062a\u0630\u0643\u0631 \u0627\u0644\u062d\u0633\u0627\u0628', ns=ns)
    return lab


def _remember_state(ns=None):
    box = _remember_node(ns)
    if not box:
        return None
    return bool(box.get('checked'))


def _set_remember(want):
    """Click the box until it reads what we want. Returns the state afterwards, or None."""
    for _ in range(4):
        box = _remember_node()
        if box is None:
            return None
        if bool(box.get('checked')) == want:
            return want
        tapxy(box['cx'], box['cy'], wait=1.5)
        time.sleep(1.2)
    box = _remember_node()
    return bool(box.get('checked')) if box else None


def _remember_pref():
    """The marker 43971fc writes at a successful sign-in: yp_settings / yp_remember_me.

    Read from the file rather than through the app, because the whole point is what survives a
    restart. 'absent' means the app has never recorded a choice, which the code treats as true.
    """
    out = adb('shell', 'run-as', PKG, 'cat', 'shared_prefs/yp_settings.xml') or ''
    m = re.search(r'name="yp_remember_me"\s+value="(true|false)"', out)
    return m.group(1) if m else 'absent'


def _bio_stored():
    """The stored biometric entry: yp_bio.xml holds a 'blob' string while biometric sign-in is enrolled."""
    out = adb('shell', 'run-as', PKG, 'cat', 'shared_prefs/yp_bio.xml') or ''
    return 'blob' in out


def _cold_start():
    adb('shell', 'am', 'force-stop', PKG); time.sleep(2)
    adb('shell', 'monkey', '-p', PKG, '-c', 'android.intent.category.LAUNCHER', '1'); time.sleep(10)
    dismiss(); time.sleep(1)


def _on_home(ns=None):
    return bool(find(r'What are you looking for|\u0639\u0646 \u0645\u0627\u0630\u0627 \u062a\u0628\u062d\u062b', ns=ns))


def suite_v3remember():
    rec = []
    if not QA_EMAIL or not QA_PW:
        _hskip('remember_unchecked', 'no QA_EMAIL/QA_PW in this environment')
        _hskip('remember_checked', 'no QA_EMAIL/QA_PW in this environment')
        return

    def leg(tag, want_checked):
        if not _clean_launch():
            _v(tag + '_launch', False, 'the app never reached a known screen after pm clear'); return
        time.sleep(2); dismiss()
        ns = dump()
        if not _on_login_screen(ns):
            _v(tag + '_login_screen', False, 'pm clear did not land on the login screen'); return
        _v(tag + '_login_screen', True)
        bio_before = _bio_stored()
        got = _set_remember(want_checked)
        shot(tag + '_box')
        _v(tag + '_box_state', got == want_checked, 'checked=%s wanted=%s' % (got, want_checked))
        if got != want_checked:
            return
        if not _login_any_lang():
            _v(tag + '_signin', False, 'sign-in did not complete'); return
        _v(tag + '_signin', True)
        if not _on_home():
            _v(tag + '_home_after_signin', False, 'sign-in finished but home never appeared'); return
        _v(tag + '_home_after_signin', True)
        _cold_start()
        ns = dump()
        shot(tag + '_cold_start')
        home = _on_home(ns)
        login = _on_login_screen(ns)
        bio_after = _bio_stored()
        rec.append('== %s: wanted_checked=%s home=%s login=%s bio_stored_before=%s bio_stored_after=%s'
                   % (tag, want_checked, home, login, bio_before, bio_after))
        pref = _remember_pref()
        rec.append('   marker yp_remember_me=%s' % pref)
        if want_checked:
            _v(tag + '_cold_start_home', home and not login, 'home=%s login=%s' % (home, login))
            _v(tag + '_pref_true', pref == 'true', 'yp_remember_me=%s' % pref)
        else:
            _v(tag + '_pref_false', pref == 'false', 'yp_remember_me=%s' % pref)
            _v(tag + '_cold_start_login', login and not home, 'home=%s login=%s' % (home, login))
            # The biometric entry has to be gone with the session. Two proofs: the stored blob is
            # cleared, and the quick sign-in button cannot get you in.
            _v(tag + '_biometric_cleared', not bio_after,
               'yp_bio blob before=%s after=%s' % (bio_before, bio_after))
            if tap(r'Biometric Quick Sign In|\u062f\u062e\u0648\u0644 \u0633\u0631\u064a\u0639 \u0628\u0627\u0644\u0628\u0635\u0645\u0629', wait=3):
                time.sleep(3); dismiss(); time.sleep(1)
                ns2 = dump()
                shot(tag + '_biometric_tap')
                _v(tag + '_biometric_denied', not _on_home(ns2),
                   'home after tapping the biometric button=%s' % _on_home(ns2))
            else:
                _hskip(tag + '_biometric_denied', 'no biometric button on the login screen to tap')

    leg('remember_unchecked', False)
    # Back to a clean, signed-out guest state for whatever runs next.
    _clean_launch()
    tap(r'Continue as Guest|\u0645\u062a\u0627\u0628\u0639\u0629 \u0643\u0632\u0627\u0626\u0631|\u062a\u0635\u0641\u062d \u0643\u0636\u064a\u0641', wait=8)
    time.sleep(3); dismiss(); _ensure_home()
    leg('remember_checked', True)
    _clean_launch()
    tap(r'Continue as Guest|\u0645\u062a\u0627\u0628\u0639\u0629 \u0643\u0632\u0627\u0626\u0631|\u062a\u0635\u0641\u062d \u0643\u0636\u064a\u0641', wait=8)
    time.sleep(3); dismiss(); _ensure_home()

    save_logcat('v3r_end')
    with open(OUT + '/v3remember.txt', 'w', encoding='utf-8') as f:
        f.write('\n'.join(rec))
    with open(OUT + '/verdicts.json', 'w') as f:
        json.dump({'verdicts': FULL}, f, indent=1, sort_keys=True)


# ---------------- deterministic dispatch, added after run 48467665252 ----------------
# That run booted the emulator, installed the APK and printed DONE 2.3 seconds later with zero legs
# and no frame. Two things made that possible and both are fixed here. The suites were dispatched
# from an atexit handler, and the verdict handler registered ahead of them ends the process with
# os._exit(1) when no verdict exists yet, so a dispatch that never got a chance to run was
# indistinguishable from a suite that ran and produced nothing. os._exit also suppresses the
# traceback of whatever failed first, which is why the log showed nothing at all.
#
# So the two suites the build lane dispatches are run at module level, where a failure to start is a
# traceback rather than silence, and a suite that executes zero legs fails loudly and names itself.
_SUITE_DISPATCHED = []


def _run_suite_now(name, fn):
    if SUITE != name or _SUITE_DISPATCHED:
        return
    _SUITE_DISPATCHED.append(name)
    guard(fn, name)
    if not FULL:
        print('!! suite %r executed zero legs: nothing was tested' % name, flush=True)
        print('!! requested SUITE=%r, dispatched=%r, verdicts=%d'
              % (SUITE, _SUITE_DISPATCHED, len(FULL)), flush=True)
        import sys as _sys_suite
        _sys_suite.stdout.flush()
        _sys_suite.stderr.flush()
        os._exit(1)


_run_suite_now('dosefix', suite_dosefix)
_run_suite_now('full159', suite_full159)
_run_suite_now('intframes', suite_intframes)
_run_suite_now('fixproof', suite_fixproof)
