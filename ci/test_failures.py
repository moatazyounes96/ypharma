#!/usr/bin/env python3
"""Print every failing test case with its own assertion message.

The messages used to be read out of the HTML pages, which the frame-rendering step had already
replaced by the time this ran (25 Dec 2026: "failure blocks printed: 0" while twenty-four cases
had failed). JUnit's XML is the run's own record, and the unit-test step copies it to
/tmp/keep-results before anything else touches the build directory.
"""
import glob
import xml.etree.ElementTree as ET

files = []
for pattern in ('/tmp/keep-results/**/*.xml', 'app/build/test-results/**/*.xml'):
    files = sorted(glob.glob(pattern, recursive=True))
    if files:
        break

if not files:
    print('no JUnit XML was kept for this run; see the gradle output below')
    raise SystemExit(0)

shown = 0
for f in files:
    try:
        root = ET.parse(f).getroot()
    except Exception as e:
        print('could not read %s: %s' % (f, e))
        continue
    suites = [root] if root.tag == 'testsuite' else list(root.iter('testsuite'))
    for suite in suites:
        for case in suite.iter('testcase'):
            for child in list(case):
                if child.tag not in ('failure', 'error'):
                    continue
                cls = (case.get('classname') or '').split('.')[-1]
                print('%s > %s' % (cls, case.get('name') or ''))
                msg = (child.get('message') or '').strip()
                if msg:
                    print('    message: ' + ' '.join(msg.split())[:400])
                body = [l.strip() for l in (child.text or '').splitlines() if l.strip()]
                for line in body[:6]:
                    print('    ' + line[:220])
                print('')
                shown += 1
print('failing test cases printed:', shown)
