# `db/` — server-side SQL only

This directory holds SQL that is applied to the **server** database, not to the app.

| File | Purpose |
|------|---------|
| `anti_scraping_policies.sql` | Row-level-security and rate-limit policies that stop the public catalog endpoints from being bulk-scraped. |
| `anti_scraping_policies_v2.sql` | The current revision of the same policies. Apply this one; the v1 file is kept for history. |

## What is no longer here

The app used to ship a bundled offline catalog: a pair of compressed SQLite databases built by a
producer script in this directory and imported on the device. That whole path is retired — the
catalog is served online, and the only data the app keeps locally is the weekly names catalog
(`data/NameIndex.kt`), which backs name search and product picking in reminders and on the Talk
platform.

The producer script and the notes that described how to rebuild the offline pair were removed in
0.1.47. See `../CHANGES-v19-removal.md` for the full list of what went and what stayed.

## Applying the policies

Run the current revision against the server database with the service role, then verify that the
public anon key can read the catalog views but cannot page through them in bulk:

```bash
psql "$SUPABASE_DB_URL" -f db/anti_scraping_policies_v2.sql
```
