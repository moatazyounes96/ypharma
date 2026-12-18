#!/usr/bin/env python3
"""A dose_rule_public form_filter the app cannot map must fail loudly, by name.

formAllowed() in ClinicalReference.kt returns false for a form_filter it does not
recognise, and only writes a Log.w. The symptom is silence: the rule exists in the
data, no rule matches the product, and the screen says there is no reviewed dosing
rule for a rule that does exist. Nobody reads logcat, so nothing ever looks wrong.

This guard asks the host which form_filter values actually exist, reads the values
the app actually maps out of the Kotlin source, and exits non-zero naming every
value in the difference that has no recorded decision behind it.

It reads the app rather than a list kept here on purpose: a list in this file would
be a list of the values someone remembered, which is the same failure one level up.
And it reads the host rather than a fixture for the same reason.

    CLINICAL_URL=... CLINICAL_ANON_KEY=... python3 ci/form_guard.py
"""
import json
import os
import re
import sys
import urllib.error
import urllib.request

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SOURCE = os.path.join(
    ROOT, 'app/src/main/java/com/younes/pharmadex/data/ClinicalReference.kt')

# Values present in the data that the app deliberately does not map, each with the decision
# that keeps it that way. A value here is documented; a value in neither place is the failure.
KNOWN_UNMAPPED = {
    'oral_capsule':
        'rule 408 ketoprofen: capsules only, 50 mg strength, stays unreachable by decision '
        '(docs/dose-calc-limitations.md item 26)',
}

# formAllowed has ten arms today. Fewer than this means the guard failed to read the source,
# not that the app got simpler.
MIN_MAPPED = 8


def fail(msg):
    print('!! FORM GUARD FAILED: ' + msg)
    sys.exit(1)


def app_mapped_values():
    try:
        src = open(SOURCE, encoding='utf-8').read()
    except OSError as e:
        fail('cannot read %s: %s. Nothing was checked.' % (SOURCE, e))
    m = re.search(
        r'(?:private |internal |public )?fun formAllowed\(formFilter: String, formClass: String\): Boolean = when \(formFilter\) \{(.*?)\n\s*else ->',
        src, re.S)
    if not m:
        fail('could not find formAllowed\'s when-block in %s. The guard cannot read the app, '
             'so it cannot pass; fix the guard, do not delete it.' % SOURCE)
    mapped = set(re.findall(r'"([a-z_]+)"\s*->', m.group(1)))
    if len(mapped) < MIN_MAPPED:
        fail('only %d form values were read out of formAllowed (%s). That is fewer than the %d '
             'the function has, so the parse is wrong, not the app.'
             % (len(mapped), ', '.join(sorted(mapped)) or 'none', MIN_MAPPED))
    return mapped


def host_counts(url, key):
    """{(form_filter, review_status): number of rules} straight from the host."""
    req = urllib.request.Request(
        url.rstrip('/') + '/rest/v1/dose_rule_public?select=form_filter,review_status&limit=20000',
        headers={'apikey': key, 'Authorization': 'Bearer ' + key,
                 'Accept': 'application/json', 'Accept-Profile': 'api'})
    try:
        with urllib.request.urlopen(req, timeout=30) as r:
            rows = json.load(r)
    except urllib.error.HTTPError as e:
        fail('dose_rule_public answered HTTP %s: %s. Nothing was checked. A 401 here means the '
             'key does not belong to this project: the api schema answers PD_API_KEY and rejects '
             'CLINICAL_ANON_KEY.'
             % (e.code, e.read().decode('utf8', 'replace')[:300]))
    except Exception as e:
        fail('could not reach dose_rule_public: %s. Nothing was checked.' % e)
    if not isinstance(rows, list):
        fail('dose_rule_public did not answer with a row set: %r' % (rows,))
    counts = {}
    for row in rows:
        k = (row.get('form_filter'), row.get('review_status'))
        counts[k] = counts.get(k, 0) + 1
    return counts


def main():
    url = os.environ.get('CLINICAL_URL', '').strip()
    # The api schema on the unified project answers PD_API_KEY and rejects CLINICAL_ANON_KEY with
    # 401 Invalid API key (measured 2026-12-10). Take the key the app itself uses, and say which one
    # was used, so a 401 can never be mistaken for a data problem.
    key, which = '', ''
    for name in ('PD_API_KEY', 'CLINICAL_ANON_KEY'):
        if os.environ.get(name, '').strip():
            key, which = os.environ[name].strip(), name
            break
    if not url or not key:
        fail('CLINICAL_URL and PD_API_KEY (or CLINICAL_ANON_KEY) are not set, so nothing was '
             'checked. A guard that passes when it cannot check is the false green it exists to '
             'prevent.')
    print('key        : %s' % which)

    mapped = app_mapped_values()
    counts = host_counts(url, key)
    values = sorted({v for (v, _s) in counts if v})
    unmapped = [v for v in values if v not in mapped]
    undecided = [v for v in unmapped if v not in KNOWN_UNMAPPED]

    print('app maps   : %s' % ', '.join(sorted(mapped)))
    print('in the data: %s' % ', '.join(values))
    for v in unmapped:
        n = sum(c for (f, _s), c in counts.items() if f == v)
        if v in KNOWN_UNMAPPED:
            print('  deliberate %-15s %4d rules  %s' % (v, n, KNOWN_UNMAPPED[v]))
        else:
            print('  UNMAPPED   %-15s %4d rules  no decision recorded' % (v, n))
    for v in sorted(KNOWN_UNMAPPED):
        if v not in values:
            print('  note: %s is listed as deliberately unmapped but no rule carries it any more'
                  % v)

    if undecided:
        n = sum(c for (f, _s), c in counts.items() if f in undecided)
        fail('the app does not map %s, and %d rule(s) carry it. Each of those rules exists and is '
             'invisible: no rule matches the product and the screen says there is no reviewed '
             'dosing rule. Map the value in ClinicalReference.formAllowed, or record the decision '
             'with its reason in KNOWN_UNMAPPED in this file.'
             % (', '.join(undecided), n))
    print('OK: every form_filter value in dose_rule_public is mapped by the app, or a recorded '
          'decision.')


if __name__ == '__main__':
    main()
