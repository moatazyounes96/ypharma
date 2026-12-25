#!/usr/bin/env python3
"""Print every failing test case with its own message, from the report this run wrote.

Two things went wrong before (25 Dec 2026): the pages were read from app/build/reports after the
frame-rendering step had replaced them with a single-class report, and the JUnit XML that was
assumed to exist never did - this project's test task writes only the HTML report. The unit-test
step now copies app/build/reports/tests to /tmp/keep-reports before anything else runs, and this
reader starts there.
"""
import glob
import html
import os
import re

pages = []
for pattern in ('/tmp/keep-reports/**/classes/*.html', 'app/build/reports/tests/**/classes/*.html'):
    pages = sorted(glob.glob(pattern, recursive=True))
    if pages:
        break

if not pages:
    print('no report pages were kept for this run; see the gradle output below')
    raise SystemExit(0)

shown = 0
for page in pages:
    text = open(page, encoding='utf-8', errors='ignore').read()
    blocks = re.findall(r'<pre>(.*?)</pre>', text, re.S)
    if not blocks:
        continue
    cls = os.path.basename(page).replace('.html', '')
    for block in blocks:
        body = html.unescape(re.sub(r'<[^>]+>', '', block)).strip().splitlines()
        body = [l.rstrip() for l in body if l.strip()]
        if not body:
            continue
        print(cls + ': ' + body[0][:400])
        for line in body[1:8]:
            print('    ' + line.strip()[:240])
        print('')
        shown += 1
        if shown >= 60:
            break
    if shown >= 60:
        break
print('failure blocks printed:', shown)
