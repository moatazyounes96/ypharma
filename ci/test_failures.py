#!/usr/bin/env python3
"""Print the failure messages of the unit tests from the run's own HTML report."""
import glob
import html
import os
import re

pages = sorted(glob.glob('app/build/reports/tests/*/classes/*.html'), key=os.path.getmtime, reverse=True)
shown = 0
for page in pages:
    text = open(page, encoding='utf-8', errors='ignore').read()
    if 'failures' not in text and 'failed' not in text.lower():
        continue
    cls = os.path.basename(page).replace('.html', '')
    for block in re.findall(r'<pre>(.*?)</pre>', text, re.S):
        body = html.unescape(re.sub(r'<[^>]+>', '', block)).strip().splitlines()
        if not body:
            continue
        print(cls + ': ' + body[0][:300])
        for line in body[1:4]:
            if line.strip():
                print('    ' + line.strip()[:200])
        shown += 1
        if shown >= 40:
            break
    if shown >= 40:
        break
print('failure blocks printed:', shown)
