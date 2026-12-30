# Which signing key each published pack is on

Read this before publishing a pack, and update it in the same commit as any publish that changes
the key. It exists because the key state has had to be rediscovered twice: the packs moved from
2026a/2026b to 2026c on 25 Dec 2026, and nothing in the repo said so.

## Current state (verified from the CDN, 25 Dec 2026, ~15:00 EET)

| Part | Published version | `key_id` in the manifest |
|---|---|---|
| medicines | 2026122504 | `pharmadex-db-2026c` |
| search | 2026122503 | `pharmadex-db-2026c` |
| images | 2026123001 | `pharmadex-db-2026b` |
| doses | 2026122501 | `pharmadex-db-2026c` |

Verify with a cache-buster: `https://cdn.pharmadex.workers.dev/<part>.version.txt?v=<version>`.
A bare URL can return a stale edge copy - on 25 Dec the bare `medicines.version.txt` still served
2026122014 signed with `pharmadex-db-2026a`. The app always appends `?v=<version>` for this reason.

## 30 Dec 2026 - images rebuilt and signed with 2026b

The images pack was rebuilt (45,814 photos, 200,612,424 bytes) and published as 2026123001 signed
with `pharmadex-db-2026b`, not the part's own 2026c, because the 2026c private key is not on the
publishing machine and every installed build pins 2026b: a pack signed with the key the build pins
verifies without relying on the fallback path. The same commit's build notes record two other facts
about this pack: 391 products got a photograph that matches their trade name and strength where the
old pack had none, and the 800 photos whose product code the catalogue does not carry were removed
on the owner's instruction (30 Dec 2026, «شيلهم») - no screen could ever have shown them, and
`ci/check_image_refs.py` refuses an images build while they are present. No block index was
published for 2026123001, so that update is a full download; publishing a matching index waits on
R2 S3 credentials for this machine.

## What each build trusts

`DeviceDb.pinnedManifestKeys()` lists them, newest first:

- `pharmadex-db-2026c` - the current key (`SEARCH_MANIFEST_KEY_ID`), the one the search and images
  parts are pinned to, and the key every pack is signed with today.
- `pharmadex-db-2026b` - the medicines key, and the one the medicines and search packs are signed
  with again since 26 Dec 2026. Its passphrase lives in the user's vault and the key itself is
  encrypted in his Drive, so getting it onto a machine is a two-step written down below.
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
- 26 Dec 2026: the 2026b key was restored and both packs were re-signed with it. The two steps,
  written down so this is never called lost again:
  1. `tools vault write-file --name "pharmadex catalogue signing key pharmadex-db-2026b passphrase (encrypted copy)" --key password --return-channel app_chat`
     copies the passphrase into a mode-0600 file in the sandbox and prints its path. The vault
     re-checks the item's sandbox permission on every call, so it works only while the user allows
     sandbox use for that item.
  2. `openssl enc -d -aes-256-cbc -pbkdf2 -iter 200000 -in pharmadex-db-2026b.private.pem.enc -out /workspace/keys/pharmadex-db-2026b.private.pem -pass file:<path>`
     then check the public half against `DeviceDb.MANIFEST_PUBLIC_KEY_B64` before signing anything,
     and shred the passphrase file in the same command that decrypts.
  The decrypted key is not committed and never leaves the machine; only the encrypted copy is in
  Drive.

## `ci/build_pack.py` defaults

`PARTS` in `ci/build_pack.py` lists each part's *original* key (medicines 2026b, search and
images 2026c, doses 2026a). The 26 Dec publishes of medicines and search both passed
`--key-id pharmadex-db-2026b` explicitly, and the script prints which key it used. The defaults are left as they are on purpose: they record the
key each part was first signed with, and changing them would hide a publish that forgot the flag.
