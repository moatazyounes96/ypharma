# Which signing key each published pack is on

Read this before publishing a pack, and update it in the same commit as any publish that changes
the key. It exists because the key state has had to be rediscovered twice: the packs moved from
2026a/2026b to 2026c on 25 Dec 2026, and nothing in the repo said so.

## Current state (verified from the CDN, 25 Dec 2026, ~15:00 EET)

| Part | Published version | `key_id` in the manifest |
|---|---|---|
| medicines | 2026122504 | `pharmadex-db-2026c` |
| search | 2026122503 | `pharmadex-db-2026c` |
| images | 2026122504 | `pharmadex-db-2026c` |
| doses | 2026122501 | `pharmadex-db-2026c` |

Verify with a cache-buster: `https://cdn.pharmadex.workers.dev/<part>.version.txt?v=<version>`.
A bare URL can return a stale edge copy - on 25 Dec the bare `medicines.version.txt` still served
2026122014 signed with `pharmadex-db-2026a`. The app always appends `?v=<version>` for this reason.

## What each build trusts

`DeviceDb.pinnedManifestKeys()` lists them, newest first:

- `pharmadex-db-2026c` - the current key (`SEARCH_MANIFEST_KEY_ID`), the one the search and images
  parts are pinned to, and the key every pack is signed with today.
- `pharmadex-db-2026b` - the retired medicines key. Its passphrase is only in the user's vault and
  encrypted in his Drive, so it cannot be used from a shell.
- `pharmadex-db-2026a` - the oldest key, kept so older published packs still verify.

A pack whose `key_id` is not the pinned one is re-checked against every other pinned key, so a
2026c-signed medicines pack is accepted by a build that pins 2026b.

## Rotating a key

- **Builds before 1.0.90 pin only 2026b and 2026a.** They reject a 2026c-signed pack. That is why
  the 25 Dec publishes used 2026c only after 1.0.176 was out: he is the only user and he is on a
  build that accepts it. This must not become the habit.
- A build that meets a key newer than everything it pins now reports `Download.UpdateRequired` and
  tells him to update the app first, instead of failing verification with "this file is not ours"
  and offering a Retry that cannot work. See `PackKeyRotationTest`.
- When 2026b is usable again (his own hands on the passphrase, or a page fill), re-sign the
  medicines and search packs with 2026b and keep 2026c pinned as an extra key.

## `ci/build_pack.py` defaults

`PARTS` in `ci/build_pack.py` still lists each part's *original* key (medicines 2026b, search and
images 2026c, doses 2026a). Today's publishes passed `--key-id pharmadex-db-2026c` explicitly, and
the script prints which key it used. The defaults are left as they are on purpose: they record the
key each part was first signed with, and changing them would hide a publish that forgot the flag.
