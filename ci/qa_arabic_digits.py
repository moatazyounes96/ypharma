#!/usr/bin/env python3
"""The Arabic screen draws Arabic-Indic digits and Arabic unit words, everywhere.

Moa, 2026-12-11: the Arabic view mixed "18 kg" and "4.9 mL" with "٤٥٧ مجم/٥ مل" in the same card.
1.0.254 fixed it at render time (ui/screens2/ArNum.kt), so this leg is the guard against a regression:
it opens a real product page in Arabic and fails if any Latin digit sits beside an Arabic unit word,
if any Latin unit word carries a number, or if a percentage is drawn with the ASCII sign.
"""
import os
import re
import sys
import time

# Importing qa must not run its suite. qa.py dispatches the suite at module level when SUITE names one,
# and the workflow sets SUITE=full159 for the suite leg, so a leg that imported qa with setdefault()
# silently re-ran the whole suite first: that is why the 105-drug leg never reached its first drug and
# why the diag leg hit its timeout (run 48712522550, legs.txt: diag exit=124).
os.environ['SUITE'] = ''
HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
import qa  # noqa: E402

AR_DIGIT = re.compile(r'[\u0660-\u0669]')
LATIN_WITH_AR_UNIT = re.compile(r'[0-9]\s*(?:\u0645\u062c\u0645|\u0645\u0644|\u0643\u062c\u0645|\u062c\u0645|\u0645\u064a\u0643\u0631\u0648\u062c\u0631\u0627\u0645)')
LATIN_UNIT = re.compile(r'[0-9]\s*(?:mg|ml|kg|mcg|gm|g)\b', re.I)
ASCII_PERCENT = re.compile(r'[0-9]\s*%')


def screen():
    return ' | '.join(qa.texts(qa.dump()))


def run():
    qa._clean_launch()
    qa.tap(r'Continue as Guest|\u0645\u062a\u0627\u0628\u0639\u0629 \u0643\u0632\u0627\u0626\u0631', wait=8)
    time.sleep(3)
    qa.dismiss()
    qa._ensure_home()
    qa._set_language_arabic()

    # A liquid with a strength in mg per ml, opened in Arabic: the card and the leaflet both carry
    # numbers and units, so a mixed-digit regression shows up here.
    opened = False
    for query, row in (('Augmentin', '\u0627\u0648\u062c\u0645\u0646\u062a\u0646'), ('Yasmin', '\u064a\u0627\u0633\u0645\u064a\u0646'),
                       ('Panadol', '\u0628\u0627\u0646\u0627\u062f\u0648\u0644')):
        qa._b140_search(query, 'ardig_search', {})
        if qa._b140_open_row(row, 'ardig_detail', qa.DETAIL_OPEN, {}) or \
                qa._b140_open_row(query, 'ardig_detail', qa.DETAIL_OPEN, {}):
            opened = True
            break
    time.sleep(2.5)
    ns = qa.step('ardig_01_detail')
    qa.shot('ardig_02_detail')
    t = ' | '.join(qa.texts(ns))
    qa._v('ardig_detail_opened', opened)
    qa._v('ardig_has_arabic_digits', bool(AR_DIGIT.search(t)), 'Arabic-Indic digit found=%s' % bool(AR_DIGIT.search(t)))
    m1 = LATIN_WITH_AR_UNIT.search(t)
    qa._v('ardig_no_latin_digit_beside_arabic_unit', m1 is None, (m1.group(0) if m1 else ''))
    m2 = LATIN_UNIT.search(t)
    qa._v('ardig_no_latin_unit_with_number', m2 is None, (m2.group(0) if m2 else ''))
    m3 = ASCII_PERCENT.search(t)
    qa._v('ardig_no_ascii_percent', m3 is None, (m3.group(0) if m3 else ''))

    # The dose calculator draws the biggest numbers in the app, so it gets the same check.
    qa.key(4)
    time.sleep(1.5)
    qa._ensure_home()
    if qa.tap(r'^\u0623\u062f\u0648\u0627\u062a$|\u0627\u0644\u0623\u062f\u0648\u0627\u062a|Tools', wait=4):
        time.sleep(2)
        qa.tap(r'\u062d\u0627\u0633\u0628\u0629 \u0627\u0644\u062c\u0631\u0639\u0629|Dose calculator', wait=5)
        time.sleep(3)
        ns = qa.step('ardig_03_dose')
        qa.shot('ardig_04_dose')
        t = ' | '.join(qa.texts(ns))
        m = LATIN_UNIT.search(t) or LATIN_WITH_AR_UNIT.search(t)
        qa._v('ardig_dose_no_latin_units', m is None, (m.group(0) if m else ''))

    qa._set_language_english()
    qa.save_logcat('arabic_digits')
    print('arabic digits leg done', flush=True)


if __name__ == '__main__':
    try:
        run()
    finally:
        import json
        with open(qa.OUT + '/arabic_digits.json', 'w') as f:
            json.dump({'verdicts': qa.FULL}, f, indent=1, sort_keys=True)
