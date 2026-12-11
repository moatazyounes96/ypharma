#!/usr/bin/env python3
"""Bulk search sweep: every drug in ci/qa_drugs.tsv, one row of evidence each.

Wired into .github/workflows/emu-full.yml as SUITE=bulk. It reuses ci/qa.py's own primitives
(open_search_field, _b140_search, _b140_open_row, dump, shot, step, _v) so a tap, a dump and a
screenshot mean here exactly what they mean in the full suite. Nothing is re-implemented and
nothing is typed blind: every step is checked against a fresh UI dump before the next one runs.

For each drug it records: did the search surface the expected trade name; did the row open a
detail page (judged by the detail header in the dump, not by the tap returning); and which of the
expected company, dosage form and strength the detail page actually shows. Two screenshots per
drug: <tag>_list and <tag>_detail.

Output: out/bulk.tsv (one row per drug), out/bulk_summary.md (counts), out/bulk_<tag>_*.png, and
bulk_* verdicts in the job summary so the totals appear next to the suite's own table.
"""
import os
import re
import sys
import time

# Importing qa must not run its suite. qa.py dispatches the suite at module level when SUITE names one,
# and the workflow sets SUITE=full159 for the suite leg, so a leg that imported qa with setdefault()
# silently re-ran the whole suite first: that is why the 105-drug leg never reached its first drug and
# why the diag leg hit its timeout (run 48712522550, legs.txt: diag exit=124).
os.environ['SUITE'] = ''
HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
import qa  # noqa: E402  (its module-level dispatch is a no-op unless SUITE names a suite)

BUDGET_S = float(os.environ.get('BULK_BUDGET_MIN', '40')) * 60
T0 = time.time()


def norm(s):
    s = (s or '').replace('\u200f', '').replace('\u200e', '').lower()
    s = re.sub(r'[\u064b-\u0652]', '', s)
    s = re.sub(r'\s+', ' ', s)
    return s.strip()


def read_drugs():
    rows = []
    # BULK_DRUGS_FILE lets a short leg run the same flow over a named list: main, 2026-12-11, asked
    # for ten drugs the suite already exercises instead of another 105-drug attempt.
    # Run 48726300668 wrote no bulk.tsv at all: the workflow passes ci/qa_drugs10.tsv, joining it to
    # the ci/ directory looked for ci/ci/qa_drugs10.tsv and raised before the first log line. Take the
    # file by its name and let it sit next to this script.
    path = os.environ.get('BULK_DRUGS_FILE') or 'qa_drugs.tsv'
    if not os.path.isabs(path):
        path = os.path.join(HERE, os.path.basename(path))
    if not os.path.exists(path):
        qa.log('!! drugs file %r does not exist' % path)
        raise SystemExit('drugs file not found: ' + path)
    with open(path, encoding='utf-8') as f:
        for line in f:
            line = line.rstrip('\n')
            if not line or line.startswith('#'):
                continue
            p = line.split('\t')
            if len(p) < 5:
                continue
            rows.append({'q': p[0], 'q_ar': p[1], 'company': p[2], 'form': p[3],
                         'strength': p[4], 'row_no': p[5] if len(p) > 5 else ''})
    return rows


def screen_text(ns):
    return ' | '.join(qa.texts(ns))


def on_search(ns):
    return any('EditText' in x['cls'] for x in ns) or bool(
        re.search(r'What are you looking for|عن ماذا تبحث|Trade name|اسم الدواء', screen_text(ns)))


def back_to_search():
    """Stand on the search screen before the next drug, from wherever the last one stopped.

    Run 48715020400 lost all 105 drugs here: this used to press the BACK key up to five times, and
    from the app's home screen that exits the app, so the loop then read the launcher and every drug
    was recorded as "could not get back to the search screen" without a single search being typed.
    Now it reads the dump first (dump() also brings the app back when another window is in front),
    and when the app's own Back control is on screen it taps that. The BACK key is never pressed.
    """
    for _ in range(4):
        ns = qa.dump()
        if on_search(ns):
            return True
        back = [x for x in ns if (x['text'] or '').strip().lower() in ('back', 'رجوع')
                or (x['desc'] or '').strip().lower() in ('back', 'رجوع')]
        if not back:
            break
        qa.tapxy(back[0]['cx'], back[0]['cy'], wait=2)
    # Not on the search screen and no Back control to tap: get to home the way every other leg does
    # (it handles the guest wall and the launcher), then open the field from there. Run 48719637048
    # still lost all 105 drugs because this fell straight to open_search_field() on a screen that was
    # neither home nor search.
    if qa._ensure_home():
        return bool(qa.open_search_field())
    return False


def shown(hay, needle):
    """True when needle appears in the screen text, ignoring spacing and case. Short needles are
    skipped by the caller, never matched loosely here."""
    h, n = norm(hay), norm(needle)
    if not n:
        return None
    return n in h


def area(n):
    b = n['b']
    return max(1, (b[2] - b[0]) * (b[3] - b[1]))


def open_row(name, tag):
    """Tap the row that carries this trade name and prove the drug page opened.

    ci/qa_diag_rowtap.py answered this on run 48714960095: the name node itself is not clickable, the
    clickable box that holds it is, and tapping the name's own centre lands in the field or the
    "Similar medicines" sheet. So the smallest clickable box that holds the name's centre is what gets
    tapped here. A miss keeps its frame and its screen text for the report.
    """
    ns = qa.dump()
    fld = next((x for x in ns if 'EditText' in x['cls']), None)
    floor = fld['b'][3] if fld else 0
    def matches(x):
        t = ((x['text'] or '').strip().lower())
        d = ((x['desc'] or '').strip().lower())
        want = name.strip().lower()
        return want == t or (want in t) or (want in d)
    names = [x for x in ns if 'EditText' not in x['cls'] and x['b'][1] >= floor and matches(x)]
    if not names:
        qa.shot(tag + '_norow')
        return False
    node = sorted(names, key=lambda z: z['b'][1])[0]
    holders = [x for x in ns if x['click'] and x['b'][0] <= node['cx'] <= x['b'][2]
               and x['b'][1] <= node['cy'] <= x['b'][3] and area(x) < 0.6 * 1080 * 2400]
    target = sorted(holders, key=area)[0] if holders else (node if node['click'] else None)
    if target is None:
        qa.shot(tag + '_norow')
        return False
    qa.tapxy(target['cx'], target['cy'], wait=4)
    time.sleep(2)
    t = ' | '.join(qa.texts(qa.dump()))
    if re.search(qa.DETAIL_OPEN, t, re.I):
        return True
    qa.log('  [row miss] %s %r :: %s' % (tag, name, t[:160]))
    qa.shot(tag + '_miss')
    return False


def one(d, i, rows):
    tag = 'bulk_%03d' % i
    q = d['q']
    rec = {'tag': tag, 'query': q, 'row_no': d['row_no'], 'search_hit': '',
           'detail_opened': '', 'name': '', 'company': '', 'form': '', 'strength': '',
           'note': ''}
    # Run 48736190299 measured Yasmin completely (hit, detail, name, company, form, strength all yes)
    # and then typed every later search into a screen with no field: it was still on the drug page.
    # back_to_search() is replaced by the route every other leg uses to get home, which handles the
    # guest wall, the launcher and a screen it does not recognise, and never presses BACK from home.
    qa._ensure_home()
    if not on_search(qa.dump()):
        rec['note'] = 'could not get back to the search screen'
        return rec
    res = {}
    qa._b140_search(q, tag, res)
    ns = qa.step(tag + '_list')
    t = screen_text(ns)
    rec['search_hit'] = 'yes' if shown(t, q) else 'no'
    ok = open_row(q, tag)
    time.sleep(2.5)
    ns = qa.step(tag + '_detail')
    t = screen_text(ns)
    if not ok or not re.search(qa.DETAIL_OPEN, t, re.I):
        # One retry, from the search screen, before calling it a defect: the row tap can land in
        # the suggestion panel that opens under the field.
        back_to_search()
        time.sleep(1.0)
        open_row(q, tag + '_retry')
        time.sleep(2.5)
        ns = qa.step(tag + '_detail_retry')
        t = screen_text(ns)
    rec['detail_opened'] = 'yes' if re.search(qa.DETAIL_OPEN, t, re.I) else 'no'
    if rec['detail_opened'] == 'yes':
        rec['name'] = 'yes' if shown(t, q) else 'no'
        # The catalogue writes the company as "Form / Manufacturer" and some rows carry only a
        # placeholder, so compare on the first two words of the expected name rather than the
        # whole string: a real miss still fails, a trailing "Ltd." or "&" does not.
        comp_key = ' '.join(norm(d['company']).split()[:2])
        rec['company'] = ('n/a' if len(comp_key) < 5 else
                          ('yes' if shown(t, comp_key) else 'no'))
        rec['form'] = 'n/a' if len(d['form']) < 4 else ('yes' if shown(t, d['form']) else 'no')
        rec['strength'] = 'n/a' if len(d['strength']) < 3 else ('yes' if shown(t, d['strength']) else 'no')
        if 'no' in (rec['company'], rec['form'], rec['strength']):
            # The header carries name and strength; the company sits further down. Two swipes is
            # enough to bring it into the dump, and the re-read is what the verdict is based on.
            for _ in range(3):
                qa.swipe_up(0.45)
            time.sleep(1.5)
            ns2 = qa.dump()
            t2 = screen_text(ns2)
            qa.shot(tag + '_detail_scrolled')
            for k in ('company', 'form', 'strength'):
                if rec[k] == 'no':
                    src = comp_key if k == 'company' else (d['form'] if k == 'form' else d['strength'])
                    if shown(t2, src):
                        rec[k] = 'yes_after_scroll'
    qa.log('  %s %r hit=%s detail=%s name=%s company=%s form=%s strength=%s'
           % (tag, q, rec['search_hit'], rec['detail_opened'], rec['name'],
              rec['company'], rec['form'], rec['strength']))
    return rec


def main():
    rows = read_drugs()
    qa.log('== bulk sweep: %d drugs' % len(rows))
    # Run 48732958753 lost all ten drugs at this exact line: the clean launch plus the guest tap left
    # the app on a screen with neither the search field nor a Back control, and every drug was
    # recorded as "could not get back to the search screen" before a search was typed. The leg starts
    # the way run 48729555402 did, which searched Yasmin and Nebilet Plus correctly: read the screen,
    # and let back_to_search() do the work.
    out = []
    done = 0
    for i, d in enumerate(rows, 1):
        if time.time() - T0 > BUDGET_S:
            qa.log('!! budget reached after %d drugs; the rest are recorded as not_run' % done)
            for rest in rows[i - 1:]:
                out.append({'tag': 'bulk_%03d' % rows.index(rest), 'query': rest['q'],
                            'row_no': rest['row_no'], 'search_hit': 'not_run', 'detail_opened': 'not_run',
                            'name': '', 'company': '', 'form': '', 'strength': '', 'note': 'budget'})
            break
        try:
            out.append(one(d, i, rows))
        except Exception as e:  # a single drug must never end the sweep
            qa.log('!! %s raised %r' % (d['q'], e))
            out.append({'tag': 'bulk_%03d' % i, 'query': d['q'], 'row_no': d['row_no'],
                        'search_hit': 'error', 'detail_opened': 'error', 'name': '', 'company': '',
                        'form': '', 'strength': '', 'note': repr(e)[:160]})
        done += 1
    cols = ['tag', 'query', 'row_no', 'search_hit', 'detail_opened', 'name', 'company', 'form', 'strength', 'note']
    with open(qa.OUT + '/bulk.tsv', 'w', encoding='utf-8') as f:
        f.write('\t'.join(cols) + '\n')
        for r in out:
            f.write('\t'.join(str(r[c]) for c in cols) + '\n')

    def count(col, val):
        return sum(1 for r in out if r[col] == val)

    ran = [r for r in out if r['search_hit'] not in ('not_run',)]
    summary = ['# Bulk search sweep', '',
               'drugs in list: %d' % len(out),
               'ran: %d' % len(ran),
               'search found the expected name: %d/%d' % (count('search_hit', 'yes'), len(ran)),
               'detail page opened: %d/%d' % (count('detail_opened', 'yes'), len(ran)),
               'name on the detail page: %d' % count('name', 'yes'),
               'company shown: %d yes / %d no / %d n/a' % (count('company', 'yes'), count('company', 'no'), count('company', 'n/a')),
               'dosage form shown: %d yes / %d no / %d n/a' % (count('form', 'yes'), count('form', 'no'), count('form', 'n/a')),
               'strength shown: %d yes / %d no / %d n/a' % (count('strength', 'yes'), count('strength', 'no'), count('strength', 'n/a')),
               '']
    bad = [r for r in ran if r['search_hit'] != 'yes' or r['detail_opened'] != 'yes']
    summary.append('drugs that did not open a matching detail page (%d):' % len(bad))
    for r in bad[:40]:
        summary.append('  %s  %s  hit=%s detail=%s  %s' % (r['tag'], r['query'], r['search_hit'], r['detail_opened'], r['note']))
    with open(qa.OUT + '/bulk_summary.md', 'w', encoding='utf-8') as f:
        f.write('\n'.join(summary) + '\n')
    qa._v('bulk_search_hit', count('search_hit', 'yes') == len(ran), '%d/%d' % (count('search_hit', 'yes'), len(ran)))
    qa._v('bulk_detail_opened', count('detail_opened', 'yes') == len(ran), '%d/%d' % (count('detail_opened', 'yes'), len(ran)))
    qa.save_logcat('bulk')
    print('\n'.join(summary), flush=True)


if __name__ == '__main__':
    main()
