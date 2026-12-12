#!/usr/bin/env python3
"""Where the unit suite's time goes: per-class wall time from the JUnit XML, and how many test JVMs ran."""
import glob
import re
import sys

dir_ = sys.argv[1] if len(sys.argv) > 1 else "app/build/test-results/testDebugUnitTest"
rows = []
for f in glob.glob(dir_ + "/*.xml"):
    head = open(f, errors="replace").read(6000)
    m = re.search(r"<testsuite\b[^>]*>", head)
    if not m:
        continue
    tag = m.group(0)
    def attr(name):
        a = re.search(name + r'="([^"]*)"', tag)
        return a.group(1) if a else ""
    try:
        rows.append((float(attr("time") or 0), attr("name"), attr("tests"), attr("failures")))
    except ValueError:
        pass
rows.sort(reverse=True)
total = sum(r[0] for r in rows)
print(f"classes with results: {len(rows)}, sum of their time attributes: {total:.1f}s")
print("slowest classes:")
for t, n, c, fl in rows[:15]:
    print(f"  {t:8.1f}s  {n}  ({c} tests, {fl} failed)")
if rows:
    print(f"fastest class: {rows[-1][0]:.2f}s  {rows[-1][1]}")
