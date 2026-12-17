#!/usr/bin/env python3
"""Refuse to upload a pack whose signed manifest does not describe the file beside it."""
import hashlib, json, os, sys
m = json.load(open(sys.argv[1]))
sealed = sys.argv[2]
data = open(sealed, 'rb').read()
sha = hashlib.sha256(data).hexdigest()
assert 'sig' in m, "manifest has no signature"
assert m['bytes'] == len(data), (m['bytes'], len(data))
assert m['sha256'] == sha, (m['sha256'], sha)
assert m['file'] == os.path.basename(sealed), (m['file'], sealed)
print('manifest agrees:', m['part'], m['version'], len(data), sha[:16])
