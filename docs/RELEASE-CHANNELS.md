# Release channels: what publishes and what does not

One release channel exists, and it is the only one an app reads.

## The release channel

- File: `releases/pharmadex-<version_name>.apk` in the R2 bucket, served as
  `https://cdn.pharmadex.workers.dev/releases/pharmadex-<version_name>.apk`.
- Written only by the `Publish the signed APK to R2` step in `android.yml`, which runs only when
  `ci/build-request.txt` says `publish=true`.
- What makes a phone see it: one active row in Supabase `app_versions` and the matching head of
  `versions.json`. The app's updater reads those two and nothing else.

## `releases/qa/` is not a channel

`releases/qa/pharmadex-<version_name>-<sha8>.apk` is a copy of an unpublished build, put there by
the `QA copy of the signed APK to R2 (never a release)` step so the owner can install a build on a
phone before anything is published (26 Dec 2026).

- No app reads this path. Nothing in the app, in `versions.json` or in `app_versions` refers to it.
- It must never be referenced by `app_versions` or `versions.json`, and no updater code may look at
  it. If a build is meant to reach users, it goes through the release path above and its version row.
- A file under `releases/qa/` can be overwritten or deleted at any time; it carries no promise of
  availability and no version history.
- Deleting one is safe and touches no release: remove the object from the bucket, nothing else.
