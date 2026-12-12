#!/usr/bin/env python3
"""List the text arguments a screen draws that do not depend on the app's language.

Why this exists
---------------
The app carries its Arabic in hand-written `if (arabic) "..." else "..."` branches rather than in
string resources (1,014 branches against 66 `stringResource` calls at the time of writing). That
means an English-only string is not missing from a translation file: it is a text argument whose
expression never mentions the language, sitting in a screen that is otherwise Arabic.

Why a grep cannot answer it
---------------------------
Two simpler passes were tried and both were wrong in the same way. A line-window scan counted 120
candidates, then 105 after filtering, and spot-checking showed most were false: it matched a
`style = ...` argument, or the English half of an `if (ar) ... else ...` whose Arabic half sat on the
next line. A function-scope scan (a function that draws text and never mentions `ar`) returned zero,
because essentially every composable here already references `ar` somewhere. So the question has to
be asked per argument, of the expression itself.

What it does
------------
For each text-like argument (`Text(`, `BasicText(`, `contentDescription =`, `Toast.makeText(`,
`setText(`, `setTitle(`) it extracts the whole expression with balanced parentheses across lines,
and calls it language-dependent when the expression mentions `arabic`, a bare `ar`, `t(`,
`stringResource`, `AppSettings.localized`, `localizedFor`, or contains Arabic characters. Anything
else that is a string literal is reported as a gap.

The filter, stated so this can be re-run and compared
-----------------------------------------------------
Excluded from the report: a literal that is all-lowercase-with-underscores or hyphens (a key, an id
or a testTag), a literal of one to three capitals (a language tag), a literal containing `$`
(a format template rather than words), a literal with no run of three Latin letters, and a literal
that contains Arabic characters.

What it cannot see
------------------
- A value computed elsewhere and passed as a variable: `Text(label)`. The check does not follow the
  variable back to its source, so a gap assembled in a helper is invisible here.
- A `when` whose branches live in another function.
- Whether the argument is user-visible at all: a `contentDescription` that is deliberately English,
  or a literal that is only drawn in a debug build, is reported like any other.
- Compose's own defaults: a component that falls back to an English label internally.

So the count is a lower bound for the shapes above, and the list is a work list rather than a
verdict. Every entry needs a person to look at it.
"""
import os
import re
import sys

ROOTS = ['app/src/main/java']
CALLS = re.compile(r'\b(Text|BasicText|contentDescription\s*=|Toast\.makeText|setText|setTitle)\s*\(?')
DEPENDS = re.compile(r'arabic|\bar\b|\bt\(|stringResource|AppSettings\.localized|localizedFor')
ARABIC = re.compile(r'[\u0600-\u06FF]')
LITERAL = re.compile(r'"((?:[^"\\]|\\.)*)"')


def argument(src, start):
    """The first argument of the call that begins at or after `start`, balanced across lines."""
    i = src.find('(', start)
    if i < 0:
        return ''
    depth = 0
    out = []
    while i < len(src):
        c = src[i]
        if c == '(':
            depth += 1
            if depth == 1:
                i += 1
                continue
        elif c == ')':
            depth -= 1
            if depth == 0:
                break
        if depth >= 1:
            if c == ',' and depth == 1:
                break
            out.append(c)
        i += 1
    return ''.join(out)


def interesting(lit):
    if re.fullmatch(r'[a-z0-9_\-]+', lit):
        return False
    if re.fullmatch(r'[A-Z]{1,3}', lit):
        return False
    if '$' in lit:
        return False
    if not re.search(r'[A-Za-z]{3,}', lit):
        return False
    if ARABIC.search(lit):
        return False
    return True


def main():
    gaps = []
    for root in ROOTS:
        for dirpath, _, files in os.walk(root):
            for name in sorted(files):
                if not name.endswith('.kt'):
                    continue
                path = os.path.join(dirpath, name)
                src = open(path, encoding='utf-8').read()
                line_starts = [0]
                for line in src.split('\n'):
                    line_starts.append(line_starts[-1] + len(line) + 1)
                for m in CALLS.finditer(src):
                    expr = argument(src, m.end() - 1)
                    if not expr.strip():
                        continue
                    if DEPENDS.search(expr):
                        continue
                    lits = [l for l in LITERAL.findall(expr) if interesting(l)]
                    if not lits:
                        continue
                    line = src.count('\n', 0, m.start()) + 1
                    gaps.append((path.replace('app/src/main/java/com/younes/ypharma/', ''), line, lits[0]))
    print(f'{len(gaps)} text arguments with no language dependence\n')
    per_file = {}
    for path, line, lit in gaps:
        per_file.setdefault(path, []).append((line, lit))
    for path in sorted(per_file, key=lambda p: -len(per_file[p])):
        print(f'{len(per_file[path]):3d}  {path}')
        for line, lit in per_file[path][:4]:
            print(f'      {line}: {lit[:70]!r}')
    return 0


if __name__ == '__main__':
    sys.exit(main())
