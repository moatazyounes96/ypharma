"""Composition extraction guards.

A composition cell is a sentence about a product, not a list of names. The extractor that fed
product_ingredients split on every comma, including the ones inside a parenthetical, and the damage
is still in the table: 147 ingredient names with an unbalanced bracket (184 product rows named
"Eau)"), 82 names that are an entire cell stored verbatim at 81 to 1,047 characters, and three rows
that kept the opening bracket and lost the close.

These guards are the durable half. The data can be repaired row by row, but a repair without a guard
regenerates on the next re-parse, so every script that turns a cell into rows goes through
parse_composition() and every row it returns goes through assert_rows_safe() before it is written.

Four rules, in the order they matter:

1. Split only at parenthesis depth 0. A comma inside brackets is part of a synonym list, not a
   separator.
2. A synonym parenthetical belongs to the name before it: "Water (Aqua, Eau)" yields "Water". The
   parenthetical is an alias list, never a token of its own, so nothing is stored from inside it.
3. A token with an unbalanced bracket is refused and the whole cell is recorded. An unbalanced
   bracket is proof that the split went wrong, so the cell is not stored at all - storing the
   readable half is how "Water (Aqua)" and "Eau)" both ended up as ingredients.
4. A repeated block is kept once. The first occurrence wins, later exact repeats (case and
   whitespace insensitive) are dropped, and the count of dropped repeats is returned so a caller can
   log it. The alternative - keeping both - puts the same ingredient twice on one product's row with
   two positions, which reads as two ingredients.

A fifth rule comes from the same bug rather than from the split: a token that is a whole cell is not
a name. A name is short and does not carry a numbered list; a token over MAX_NAME_CHARS, or one
containing a " 2- " / " 3) " style enumeration, is refused as a cell and recorded.
"""

import re

# A real ingredient name is short. The longest genuine ones in the catalogue are in the 60s
# ("pyridoxine hydrochloride" and similar salts); 80 leaves room without admitting a cell, the
# shortest of which is 81 characters.
MAX_NAME_CHARS = 80

# A numbered list inside a token means the token is a composition cell, not a name.
_ENUMERATION = re.compile(r'\s\d{1,2}\s*[-.)]\s')


class CompositionRefused(Exception):
    """Raised when a cell cannot be parsed into names without guessing.

    The message names the cell so the caller can record it. The rule this class exists for: a cell
    that cannot be parsed is stored nowhere, never half-parsed.
    """

    def __init__(self, cell, reason):
        self.cell = cell
        self.reason = reason
        super().__init__('%s: %r' % (reason, cell[:120]))


def _balanced(token):
    depth = 0
    for ch in token:
        if ch == '(':
            depth += 1
        elif ch == ')':
            depth -= 1
            if depth < 0:
                return False
    return depth == 0


def _strip_synonym_parenthetical(token):
    """Rule 2: "Water (Aqua, Eau)" -> "Water". Trailing balanced brackets only."""
    t = token.strip()
    while t.endswith(')'):
        depth = 0
        start = -1
        for i in range(len(t) - 1, -1, -1):
            if t[i] == ')':
                depth += 1
            elif t[i] == '(':
                depth -= 1
                if depth == 0:
                    start = i
                    break
        if start <= 0:
            break
        t = t[:start].strip()
    # An inner parenthetical that is not trailing is left alone only if it is balanced; rule 3 has
    # already refused anything unbalanced, and a balanced inner one is part of the name.
    return t


def _is_whole_cell(token):
    """Rule 5: a token that is a whole composition cell is not a name."""
    t = token.strip()
    if len(t) > MAX_NAME_CHARS:
        return True
    if _ENUMERATION.search(t):
        return True
    return False


def split_cell(cell):
    """Rule 1: split on commas at depth 0 only. Returns raw tokens, unstripped of aliases."""
    tokens = []
    depth = 0
    current = []
    for ch in cell:
        if ch == '(':
            depth += 1
            current.append(ch)
        elif ch == ')':
            depth -= 1
            current.append(ch)
        elif ch == ',' and depth == 0:
            tokens.append(''.join(current))
            current = []
        else:
            current.append(ch)
    tokens.append(''.join(current))
    return tokens


def parse_composition(cell):
    """A composition cell to a list of ingredient names, or CompositionRefused.

    Returns (names, dropped_repeats). Raises CompositionRefused with the cell and the reason when the
    cell cannot be parsed without guessing, which covers an unbalanced bracket anywhere in it, an
    empty cell, and a token that is itself a whole cell.
    """
    if cell is None or not str(cell).strip():
        raise CompositionRefused(cell, 'empty composition cell')

    raw = split_cell(str(cell))

    # Rule 3 first, over the whole cell: one unbalanced token means the split is untrustworthy, so
    # nothing from this cell is usable.
    for tok in raw:
        if not _balanced(tok):
            raise CompositionRefused(cell, 'unbalanced bracket')

    names = []
    for tok in raw:
        name = _strip_synonym_parenthetical(tok)
        name = ' '.join(name.split())
        if not name:
            continue
        if not _balanced(name):
            raise CompositionRefused(cell, 'unbalanced bracket after alias removal')
        if _is_whole_cell(name):
            raise CompositionRefused(cell, 'token is a whole composition cell')
        names.append(name)

    if not names:
        raise CompositionRefused(cell, 'no names in cell')

    # Rule 4: first occurrence wins; later exact repeats are dropped and counted.
    seen = {}
    kept = []
    dropped = 0
    for n in names:
        key = n.casefold()
        if key in seen:
            dropped += 1
            continue
        seen[key] = True
        kept.append(n)

    return kept, dropped


def assert_rows_safe(rows):
    """Refuse to write any row whose name could not have come from a clean parse.

    Every writer of product_ingredients calls this before safe_insert(). It is deliberately blunt:
    a name with a bracket in it, a name longer than MAX_NAME_CHARS, or a name with an enumeration in
    it is not a name, whatever produced it.
    """
    bad = []
    for r in rows:
        name = (r.get('ingredient_en') or '').strip()
        if not name:
            bad.append((r.get('product_id'), name, 'empty name'))
        elif '(' in name or ')' in name:
            bad.append((r.get('product_id'), name, 'name carries a bracket'))
        elif _is_whole_cell(name):
            bad.append((r.get('product_id'), name, 'name is a whole cell or longer than a name'))
    if bad:
        raise CompositionRefused(
            bad[0][1],
            'refused %d row(s): a composition cell or a fragment is not an ingredient name - %s'
            % (len(bad), bad[:5]))
    return True
