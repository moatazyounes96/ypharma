"""Tests for the composition guards, built from the real strings that broke the extractor.

The decisive case is the cell that produced "Eau)" and "Water (Aqua)" as two ingredients: it must
now yield "Water" and nothing containing a bracket. The 147-name fixture file is the record of what
the old parse produced, so every name in it must be refused if it ever comes back through the guard.

Run: python3 -m unittest db.pipeline.test_composition_guard -v   (from the repo root)
"""

import os
import unittest

from db.pipeline.composition_guard import (
    MAX_NAME_CHARS,
    CompositionRefused,
    assert_rows_safe,
    parse_composition,
    split_cell,
)

FIXTURE = os.path.join(
    os.path.dirname(__file__), 'fixtures', 'fragment-names-2026-12-13.txt'
)


class SplitAtDepthZero(unittest.TestCase):
    def test_a_comma_inside_a_parenthetical_does_not_split(self):
        self.assertEqual(
            ['Water (Aqua, Eau)', 'Rubber Latex'],
            [t.strip() for t in split_cell('Water (Aqua, Eau), Rubber Latex')],
        )

    def test_a_comma_at_depth_zero_still_splits(self):
        self.assertEqual(3, len(split_cell('Aqua, Glycerin, Parfum')))


class TheCellThatBrokeIt(unittest.TestCase):
    """The one case that has to pass before anything else counts."""

    CELL = 'Water (Aqua, Eau), Rubber Latex, Parfum'

    def test_it_yields_water_and_no_fragment(self):
        names, dropped = parse_composition(self.CELL)
        self.assertEqual(['Water', 'Rubber Latex', 'Parfum'], names)
        self.assertEqual(0, dropped)

    def test_no_token_contains_a_parenthesis(self):
        names, _ = parse_composition(self.CELL)
        self.assertFalse([n for n in names if '(' in n or ')' in n], names)

    def test_the_fragment_the_old_parse_stored_is_not_produced(self):
        names, _ = parse_composition(self.CELL)
        self.assertNotIn('Eau)', names)
        self.assertNotIn('Water (Aqua)', names)


class UnbalancedBracketsAreRefused(unittest.TestCase):
    def test_a_cell_missing_its_close_is_refused(self):
        with self.assertRaises(CompositionRefused):
            parse_composition('Seawater (hypertonic, Aqua')

    def test_a_cell_with_a_stray_close_is_refused(self):
        with self.assertRaises(CompositionRefused):
            parse_composition('Aqua, Eau), Glycerin')

    def test_the_refusal_carries_the_cell(self):
        cell = 'Aqua, Eau), Glycerin'
        try:
            parse_composition(cell)
        except CompositionRefused as e:
            self.assertEqual(cell, e.cell)
        else:
            self.fail('a stray closing bracket must refuse the cell')


class WholeCellIsNotAName(unittest.TestCase):
    CELL = (
        'Aqua (Water) 2- Ceteareth-25 3- PEG-40 Hydrogenated Castor Oil 4- Glycerin '
        '5- Phenoxyethanol 6- Parfum 7- Limonene'
    )

    def test_a_cell_stored_as_one_token_is_refused(self):
        with self.assertRaises(CompositionRefused) as ctx:
            parse_composition(self.CELL)
        self.assertIn('whole composition cell', str(ctx.exception))

    def test_a_long_name_without_enumeration_is_refused_by_length(self):
        long_name = 'x' * (MAX_NAME_CHARS + 1)
        with self.assertRaises(CompositionRefused):
            parse_composition('Aqua, ' + long_name)


class RepeatedBlockIsDecided(unittest.TestCase):
    """Rule 4, written down rather than left to whichever branch runs first: first wins."""

    def test_the_first_occurrence_is_kept_and_the_repeat_counted(self):
        names, dropped = parse_composition('Aqua, Glycerin, aqua, GLYCERIN , Parfum')
        self.assertEqual(['Aqua', 'Glycerin', 'Parfum'], names)
        self.assertEqual(2, dropped)


class TheFixtureFileIsRefused(unittest.TestCase):
    """Every name the old parse produced must be refused if it comes back through the guard."""

    def test_every_fragment_name_in_the_fixture_is_refused_as_a_row(self):
        if not os.path.exists(FIXTURE):
            self.skipTest('fixture file not present')
        with open(FIXTURE, encoding='utf-8') as f:
            names = [l.rstrip('\n') for l in f if l.strip()]
        self.assertGreater(len(names), 100, 'the fixture is the record of 147 names')
        refused = 0
        for n in names:
            with self.assertRaises(CompositionRefused, msg='not refused: %r' % n):
                assert_rows_safe([{'product_id': 1, 'ingredient_en': n}])
            refused += 1
        self.assertEqual(len(names), refused)

    def test_a_clean_name_passes(self):
        self.assertTrue(assert_rows_safe([{'product_id': 1, 'ingredient_en': 'Amoxicillin'}]))


if __name__ == '__main__':
    unittest.main()


class TheExtractorAndItsDryRun(unittest.TestCase):
    """The write path: rows only from a clean parse, and a dry run that counts rather than samples."""

    def test_rows_carry_positions_from_one(self):
        from db.pipeline.composition_extract import extract_rows
        rows, dropped = extract_rows(7, 'Aqua, Glycerin, Parfum')
        self.assertEqual([1, 2, 3], [r['position'] for r in rows])
        self.assertEqual(['Aqua', 'Glycerin', 'Parfum'], [r['ingredient_en'] for r in rows])
        self.assertEqual(0, dropped)

    def test_a_refused_cell_produces_no_rows(self):
        from db.pipeline.composition_extract import extract_rows
        with self.assertRaises(CompositionRefused):
            extract_rows(7, 'Aqua, Eau), Glycerin')

    def test_the_dry_run_reports_counts_by_outcome(self):
        from db.pipeline.composition_extract import dry_run
        summary, detail = dry_run([
            (1, 'Aqua, Glycerin'),
            (2, 'Aqua, Eau), Glycerin'),
            (3, 'Aqua (Water) 2- Ceteareth-25 3- PEG-40 Hydrogenated Castor Oil 4- Glycerin 5- Parfum 6- Limonene 7- X'),
            (4, ''),
        ])
        self.assertEqual(1, summary['clean'])
        self.assertEqual(1, summary['unbalanced-bracket'])
        self.assertEqual(1, summary['whole-cell'])
        self.assertEqual(1, summary['empty'])
        self.assertEqual(4, summary['cells'])
