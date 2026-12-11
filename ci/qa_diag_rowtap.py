#!/usr/bin/env python3
"""Diagnose one question with evidence: does a search result row open the drug page?

Main, 2026-12-11 04:35: do not judge from a repeated tap. Read the dump, find the node that is
actually clickable, tap the centre of that node, and read the dump again. If the page still does not
open, keep the dump and the frame as evidence and name the node. Then try a second route to the same
drug page, so a broken row and a broken page are told apart.

Writes out/rowtap.txt (every attempt, coordinates, node text), out/rowtap_*.xml (the raw dumps) and
frames out/*_diag_*.png.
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
import qa  # noqa: E402

LOG = []
QUERY = 'Yasmin'
DETAIL = re.compile(qa.DETAIL_OPEN, re.I)


def note(line):
    qa.log('  ' + line)
    LOG.append(line)
    try:
        with open(qa.OUT + '/rowtap.txt', 'w', encoding='utf-8') as f:
            f.write('\n'.join(LOG) + '\n')
    except Exception:
        pass


def raw_dump(tag):
    qa.adb('shell', 'uiautomator', 'dump', '/sdcard/d.xml')
    x = qa.adb('exec-out', 'cat', '/sdcard/d.xml')
    try:
        with open('%s/rowtap_%s.xml' % (qa.OUT, tag), 'w', encoding='utf-8', errors='replace') as f:
            f.write(x)
    except Exception as e:
        note('could not write the dump for %s: %r' % (tag, e))
    return x


def area(n):
    b = n['b']
    return max(1, (b[2] - b[0]) * (b[3] - b[1]))


def enclosing(ns, node):
    """Every clickable node whose box holds this node's centre, smallest first."""
    cx, cy = node['cx'], node['cy']
    hits = [x for x in ns if x['click'] and x['b'][0] <= cx <= x['b'][2] and x['b'][1] <= cy <= x['b'][3]]
    return sorted(hits, key=area)


def opened(ns):
    return bool(DETAIL.search(' | '.join(qa.texts(ns))))


def attempt(label, target, expect_open=True):
    """Tap one node, then say what the dump shows. Returns True when a drug page is on screen."""
    note('tap %s: text=%r desc=%r cls=%s clickable=%s bounds=%s centre=(%d,%d) area=%d'
         % (label, target['text'], target['desc'], target['cls'], target['click'], target['b'],
            target['cx'], target['cy'], area(target)))
    qa.tapxy(target['cx'], target['cy'], wait=2.5)
    time.sleep(1.5)
    ns = qa.dump()
    raw_dump(label.replace(' ', '_'))
    qa.shot('diag_' + label.replace(' ', '_'))
    t = ' | '.join(qa.texts(ns))
    ok = opened(ns)
    note('   after %s: drug page=%s  screen=%r' % (label, ok, t[:220]))
    return ok


def run():
    qa._clean_launch()
    qa.tap(r'Continue as Guest|\u0645\u062a\u0627\u0628\u0639\u0629 \u0643\u0632\u0627\u0626\u0631', wait=8)
    time.sleep(3)
    qa.dismiss()
    qa._ensure_home()

    qa._b140_search(QUERY, 'diag_search', {})
    time.sleep(2.5)
    ns = qa.dump()
    raw_dump('01_results')
    qa.shot('diag_01_results')
    note('results screen: %r' % (' | '.join(qa.texts(ns)))[:400])

    names = [x for x in ns if QUERY.lower() in ((x['text'] or '') + ' ' + (x['desc'] or '')).lower()]
    note('%d nodes mention %r' % (len(names), QUERY))
    for x in names:
        note('   candidate text=%r cls=%s clickable=%s bounds=%s' % (x['text'], x['cls'], x['click'], x['b']))

    # Step 1: the clickable box that holds the name, smallest first. A row whose own node is not
    # clickable puts the click on its parent, so that is what gets tapped.
    result = False
    for i, node in enumerate(names):
        for j, parent in enumerate(enclosing(ns, node)):
            if area(parent) > 0.6 * 1080 * 2400:   # the whole page is not the row
                continue
            note('node %d is held by clickable box %d (area %d)' % (i, j, area(parent)))
            if attempt('parent_%d_%d' % (i, j), parent):
                result = True
                break
        if result:
            break
        if node['click']:
            if attempt('self_%d' % i, node):
                result = True
                break
        else:
            note('node %d is not clickable and no smaller clickable box holds it' % i)

    note('RESULT search row opens the drug page: %s' % result)

    # Step 2: a second route to a drug page, so a broken row is told apart from a broken page.
    if not result:
        qa.key(4)
        time.sleep(1.5)
        qa._ensure_home()
        # The Similar medicines sheet is reachable from a card and lists real products.
        qa._b140_search(QUERY, 'diag_search2', {})
        time.sleep(2)
        if qa.tap(r'Similar medicines|\u0623\u062f\u0648\u064a\u0629 \u0645\u0645\u0627\u062b\u0644\u0629', wait=3):
            time.sleep(2)
            ns2 = qa.dump()
            raw_dump('02_similar_sheet')
            qa.shot('diag_02_similar_sheet')
            note('similar sheet: %r' % (' | '.join(qa.texts(ns2)))[:300])
            rows = [x for x in ns2 if x['click'] and 100 < area(x) < 0.5 * 1080 * 2400]
            if rows:
                attempt('similar_row', rows[0])
        else:
            note('no Similar medicines control on the results screen')

    with open(qa.OUT + '/rowtap.txt', 'w', encoding='utf-8') as f:
        f.write('\n'.join(LOG) + '\n')
    qa.save_logcat('rowtap')
    print('rowtap diagnosis done', flush=True)


if __name__ == '__main__':
    try:
        run()
    except Exception as e:
        import traceback
        LOG.append('EXCEPTION %r' % (e,))
        LOG.append(traceback.format_exc())
        try:
            with open(qa.OUT + '/rowtap.txt', 'w', encoding='utf-8') as f:
                f.write('\n'.join(LOG) + '\n')
        except Exception:
            pass
        raise
