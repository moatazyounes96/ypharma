#!/usr/bin/env python3
"""Add two medicines for each pair the build lane measured, and read the screen after each add.

The build lane ran api.interactions_for_products directly and got a pair back for each of these, so
the screen has to render the same thing. If it says "no interaction is recorded" for a pair the
function returns as major, the two-medicine path is broken and 1.0.255 should not ship.

Each pair starts from a relaunched app and an empty selection, so one pair's leftovers cannot make
the next one look better or worse. Every tap and every dump is ci/qa.py's own.
"""
import os
import re
import sys
import time

os.environ['SUITE'] = ''
HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
import qa  # noqa: E402

# (tag, first medicine, second medicine, what the function returned for the pair)
PAIRS = [
    ('coumadin_ronecard', 'Coumadin', 'Ronecard', 'major'),
    ('ketolac_coumadin', 'Ketolac', 'Coumadin', 'major'),
    ('metronidazole_mebendazole', 'Metronidazole - DGP', 'Mebendazole', 'moderate'),
]
SEVERITY = re.compile(r'\b(major|moderate|minor|mild|contraindicated)\b', re.I)
NOPAIR = re.compile(r'[Nn]o interaction is recorded between the medicines in your list')


def read(tag):
    ns = qa.step(tag)
    t = ' | '.join(qa.texts(ns))
    m = re.search(r'Selected medicines \((\d+)\)', t)
    return t, (int(m.group(1)) if m else None)


def one(tag, a, b, expected):
    qa._relaunch()
    qa._ensure_english()
    if not qa._open_tool_named(r'^(Interactions|التداخلات)$', r'Drug interactions|التداخلات الدوائية'):
        qa._v('int_pair_' + tag + '_open', False, 'the Interactions tool did not open')
        return
    added = []
    for q in (a, b):
        ok = qa._int_add(q) is not None
        qa.dismiss_kb()
        time.sleep(2)
        t, c = read('f_int_pair_%s_after_%s' % (tag, re.sub(r'\W+', '', q.lower())[:12]))
        added.append(ok)
        qa.log('  %s: after adding %r add_ok=%s count=%r' % (tag, q, ok, c))
    t, c = read('f_int_pair_%s_final' % tag)
    both = all(re.search(re.escape(x.split(' - ')[0]), t, re.I) for x in (a, b))
    got_sev = SEVERITY.search(t)
    rendered = not NOPAIR.search(t)
    ok = bool(all(added)) and c == 2 and both and rendered and bool(got_sev)
    qa._v('int_pair_' + tag, ok,
          'added=%s count=%r both=%s no_pair_line=%s severity=%r expected=%s :: %s'
          % (added, c, both, not rendered, got_sev.group(1) if got_sev else None, expected, t[:300]))


def main():
    for tag, a, b, expected in PAIRS:
        try:
            one(tag, a, b, expected)
        except Exception as e:                     # one pair must never end the leg
            qa._v('int_pair_' + tag, False, 'raised %r' % (e,))
    return 0


if __name__ == '__main__':
    sys.exit(main())
