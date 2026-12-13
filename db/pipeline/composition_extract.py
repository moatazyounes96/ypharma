"""The extractor's write path, and the dry run that has to come before any write.

A composition cell becomes ingredient rows here and nowhere else. The split, the alias folding and
every refusal live in composition_guard; this module only turns a clean list of names into rows with
positions, and refuses to produce rows at all when the guard refuses the cell.

Two rules that exist because a re-parse is a rebuild:

* A refused cell produces no rows. It is reported with its reason and left in the table exactly as it
  was. Half-parsing a cell is how "Water (Aqua)" and "Eau)" both became ingredients.
* A dry run writes nothing and reports counts by outcome, not a sample. The outcome for a cell is one
  of: clean (a name list came out), unbalanced-bracket, whole-cell, empty, or no-names. A dry run whose
  headline is "looks good" is not a dry run.

Usage (dry run over an exported csv of product_id,composition):
    python3 -m db.pipeline.composition_extract --csv cells.csv
"""

import argparse
import csv
import sys

try:
    from . import composition_guard
except ImportError:  # run as a plain module from the repo root
    import composition_guard


OUTCOMES = ('clean', 'unbalanced-bracket', 'whole-cell', 'empty', 'no-names', 'other')


def extract_rows(product_id, cell, origin='composition_text_en'):
    """A cell to ingredient rows, or raise CompositionRefused.

    Rows are what a writer needs: product_id, position, ingredient_en, origin. Nothing is matched to
    an ingredient id here - that is the caller's job, and a name that matches nothing must be
    reported rather than stored under a made-up id.
    """
    names, dropped = composition_guard.parse_composition(cell)
    rows = [
        {'product_id': product_id, 'position': i + 1, 'ingredient_en': name, 'origin': origin}
        for i, name in enumerate(names)
    ]
    composition_guard.assert_rows_safe(rows)
    return rows, dropped


def classify(cell):
    """The dry run's outcome for one cell. Never raises."""
    try:
        names, dropped = composition_guard.parse_composition(cell)
    except composition_guard.CompositionRefused as e:
        reason = str(e.reason)
        if 'unbalanced' in reason:
            return 'unbalanced-bracket', 0, 0
        if 'whole composition cell' in reason:
            return 'whole-cell', 0, 0
        if 'empty' in reason:
            return 'empty', 0, 0
        if 'no names' in reason:
            return 'no-names', 0, 0
        return 'other', 0, 0
    return 'clean', len(names), dropped


def dry_run(rows):
    """rows: iterable of (product_id, cell). Returns a summary dict and the per-cell detail."""
    summary = {k: 0 for k in OUTCOMES}
    names_created = 0
    repeats_dropped = 0
    detail = []
    for product_id, cell in rows:
        outcome, n_names, dropped = classify(cell)
        summary[outcome] += 1
        names_created += n_names
        repeats_dropped += dropped
        detail.append((product_id, outcome, n_names, dropped, (cell or '')[:80]))
    summary['cells'] = len(detail)
    summary['names_created'] = names_created
    summary['repeats_dropped'] = repeats_dropped
    return summary, detail


def main(argv=None):
    ap = argparse.ArgumentParser(description='Dry-run the composition extractor over exported cells.')
    ap.add_argument('--csv', required=True, help='csv with columns product_id,composition')
    ap.add_argument('--show', type=int, default=0, help='print this many per-cell lines')
    args = ap.parse_args(argv)

    with open(args.csv, newline='', encoding='utf-8') as f:
        reader = csv.DictReader(f)
        rows = [(r['product_id'], r.get('composition') or '') for r in reader]

    summary, detail = dry_run(rows)
    print('cells: %d' % summary['cells'])
    for k in OUTCOMES:
        print('  %-18s %d' % (k, summary[k]))
    print('names that would be created: %d' % summary['names_created'])
    print('repeats that would be dropped: %d' % summary['repeats_dropped'])
    for d in detail[:args.show]:
        print('  %s %s names=%d dropped=%d %r' % d)
    return 0


if __name__ == '__main__':
    sys.exit(main())
