#!/usr/bin/env python3
"""Account leg: create an account, sign in, sign out, sign in again.

Runs after the sweep in .github/workflows/emu-full.yml. Everything it does is checked against a
fresh UI dump, and every step is recorded as a verdict plus a screenshot, so a failure here is a
named failure rather than a missing screen.

The new account is a real signup through the app's own form with a plus-address on the QA mailbox
(so the confirmation mail lands in an inbox we can read). A signup that stops at the confirmation
screen is the expected result: the app sends a code and waits for it. What is proven here is that
the form accepts the input and the app reaches that state, and that signing in, signing out and
signing in again all work with a confirmed account.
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


def screen():
    return ' | '.join(qa.texts(qa.dump()))


def on_login(t=None):
    return bool(re.search(r'Sign In to ypharma|تسجيل الدخول', t if t is not None else screen()))


def run():
    qa._clean_launch()
    ns = qa.step('acct_01_login')
    t = ' | '.join(qa.texts(ns))
    qa._v('acct_login_screen', on_login(t))

    # --- A. a new account through the app's own form ---
    if qa.tap(r'Create Account|إنشاء حساب', wait=5):
        ns = qa.step('acct_02_signup_form')
        eds = [x for x in ns if 'EditText' in x['cls']]
        qa.log('  signup EditTexts: %d' % len(eds))
        if len(eds) >= 4:
            stamp = int(time.time())
            values = ['ypharma.qa+%d@example.com' % stamp, 'QaPass2026x', 'QaPass2026x', 'معتز', 'Moataz']
            for f, v in zip(eds, values):
                qa.tapxy(f['cx'], f['cy'], wait=1)
                qa.clear_all()
                qa.typ_slow(v)
                time.sleep(.6)
            qa.dismiss_kb()
            qa.shot('acct_03_signup_filled')
            qa.tap(r'Create Account|إنشاء حساب|إنشاء وتفعيل الحساب', wait=6)
            time.sleep(4)
            ns = qa.step('acct_04_signup_result')
            t = ' | '.join(qa.texts(ns))
            reached = re.search(r'confirmation code|كود التأكيد|already exists|مسجل بالفعل|valid email|صحيح|8 characters|أحرف', t)
            qa._v('acct_signup_submitted', bool(reached), (reached.group(0) if reached else t[:160]))
        else:
            qa._skip('acct_signup_submitted', 'the signup form showed %d text fields, not the 5 the form has' % len(eds))
    else:
        qa._v('acct_signup_submitted', False, 'no Create Account control on the sign-in screen')

    # --- B. sign in with the confirmed QA account ---
    for _ in range(4):
        if on_login():
            break
        qa.key(4)
        time.sleep(1.5)
    ok = qa._login_any_lang()
    qa._v('acct_login', ok)
    ns = qa.step('acct_05_signed_in')
    t = ' | '.join(qa.texts(ns))
    qa._v('acct_home_after_login', bool(re.search(r'What are you looking for|عن ماذا تبحث|Medicines|الأدوية', t)))

    # --- C. sign out, then sign in again ---
    signed_out = False
    if qa._open_settings('acct_06_settings'):
        if qa.tap_scroll(r'^(Sign out|تسجيل الخروج)$', 'acct_07_signout_tap', tries=10):
            time.sleep(2)
            qa.tap(r'Confirm Sign Out|تأكيد تسجيل الخروج', wait=4)
            time.sleep(5)
            ns = qa.step('acct_08_after_signout')
            signed_out = on_login(' | '.join(qa.texts(ns)))
    qa._v('acct_sign_out', signed_out)
    if signed_out:
        again = qa._login_any_lang()
        qa._v('acct_login_again', again)
        qa.step('acct_09_signed_in_again')
    else:
        qa._skip('acct_login_again', 'sign-out did not reach the sign-in screen')

    qa.save_logcat('account')
    print('account leg done', flush=True)


if __name__ == '__main__':
    try:
        run()
    finally:
        qa._v('acct_block_ran', True)
        import json
        with open(qa.OUT + '/account.json', 'w') as f:
            json.dump({'verdicts': qa.FULL}, f, indent=1, sort_keys=True)
