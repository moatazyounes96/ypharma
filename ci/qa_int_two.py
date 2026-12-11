#!/usr/bin/env python3
"""Add TWO medicines to the interactions screen and read the screen after each add.

The suite's interaction legs add one medicine each, so "Selected medicines (1)" there is the correct
state and says nothing about whether a second add works. Main asked the question directly on
2026-12-11: if the harness added two and the screen showed one, the second add is broken; if it added
one, that is not the defect. This leg answers it from the screen itself: after each add it records the
count the screen prints, the chips it shows, and whether a pair between the two medicines appears.

It adds nothing of its own to how a tap or a dump works: every step is ci/qa.py's own.
"""
import os
import re
import sys
import time

os.environ['SUITE'] = ''          # importing qa must not run the suite (see ci/qa_bulk.py)
HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
import qa  # noqa: E402

# Two products with recorded ingredients. INT_PAIR lets the same leg check a pair the dataset is
# known to hold: "Warfarin|Amiodarone" must render a pair, "Imigran|Warfarin" is expected to render
# none. The default keeps the leg that answered whether a second add works.
PAIR = tuple((os.environ.get('INT_PAIR') or 'Imigran|Warfarin').split('|'))[:2]


def read_screen(tag):
    ns = qa.step(tag)
    t = ' | '.join(qa.texts(ns))
    m = re.search(r'Selected medicines \((\d+)\)|الأدوية المختارة \((\d+)\)', t)
    count = int(m.group(1) or m.group(2)) if m else None
    return ns, t, count


def main():
    qa._relaunch()
    qa._ensure_english()
    if not qa._open_tool_named(r'^(Interactions|التداخلات)$', r'Drug interactions|التداخلات الدوائية'):
        qa._v('int_two_open', False, 'the Interactions tool did not open')
        return 1
    _, t0, c0 = read_screen('f_int_two_start')
    qa._v('int_two_start_empty', c0 in (0, None) and 'No medicines added' in t0, t0[:200])

    after = {}
    for i, q in enumerate(PAIR, 1):
        ok = qa._int_add(q) is not None
        qa.dismiss_kb()
        time.sleep(2)
        ns, t, c = read_screen('f_int_two_after_%d_%s' % (i, q.lower()))
        after[q] = (ok, c, t)
        qa.log('  after adding %r: add_ok=%s count=%r' % (q, ok, c))
    # The second add is the whole point: the count must be 2 and both names must be on the screen.
    _, t2, c2 = read_screen('f_int_two_final')
    both = all(re.search(q, t2, re.I) for q in PAIR)
    qa._v('int_two_second_add', c2 == 2 and both, 'count=%r both_names=%s :: %s' % (c2, both, t2[:260]))
    # And then: does the screen say anything about the two of them together?
    cross = bool(re.search(r'interaction between|interact', t2, re.I)) and bool(
        re.search(r'Recorded interactions|No interaction', t2, re.I))
    qa._v('int_two_cross_result', cross, t2[:260])
    return 0


if __name__ == '__main__':
    sys.exit(main())
