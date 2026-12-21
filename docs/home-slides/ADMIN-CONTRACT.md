# Home slider: the contract the admin screen is built against

Two moving parts, and they are deliberately separate:

- **Read.** The app reads one table, `public.home_slides`, in the **catalogue project**
  (`xxqtzwfiegbyzxysgnna`). That project stays anon-read only, and it is the same database the app
  already reads packages from, so the home screen keeps a single read source (the one moving to Neon).
- **Write.** The admin platform cannot write the catalogue project and must never hold a service key
  in a browser. It writes through a small edge function in **its own project**
  (`uzzjhfreypqxzswfkqgf`), the same pattern as the `send-user-push` function it already calls. The
  function holds the catalogue service key server-side; the panel authenticates with the token it
  already has.

Nothing else changes in the app when the admin adds a slide.

## 1. The table

`public.home_slides`, in the catalogue project:

| column | type | null | default | meaning |
|---|---|---|---|---|
| `id` | uuid | no | `gen_random_uuid()` | primary key, never shown |
| `sort_order` | integer | no | 0 | left-to-right order, lower first |
| `title_en` | text | no | | card title, English, not blank |
| `title_ar` | text | no | | card title, Arabic, not blank |
| `body_en` | text | yes | | one short line under the title |
| `body_ar` | text | yes | | the same line in Arabic |
| `image_url` | text | yes | | full `https://` URL to the picture |
| `category_id` | text | yes | | `drugs`, `cosmetics`, `biocides`, `biological`, or null for a card that opens nothing |
| `target` | text | yes | | what the card opens in the app: `feature:<name>` or `category:<slug>` |
| `link_url` | text | yes | | an external link the app opens in the browser on tap; `https://` only |
| `is_hidden` | boolean | no | false | the publish switch |
| `created_at` | timestamptz | no | `now()` | |
| `updated_at` | timestamptz | no | `now()` | the function sets it on every write |

Constraints (the table enforces these itself, so a bad admin write fails loudly instead of shipping):

- `home_slides_title_en_not_blank`, `home_slides_title_ar_not_blank`: `length(btrim(...)) > 0`.
- `home_slides_category_known`: `category_id is null or category_id in ('drugs','cosmetics','biocides','biological')`.
- `home_slides_image_https`: `image_url is null or image_url ~ '^https://'`. `http://` is refused
  because the app's network policy blocks it, so an `http://` slide would be a blank card.
- `home_slides_target_shape`: `target is null or target ~ '^(feature|category):[a-z0-9_]+$'`.
- `home_slides_link_https`: `link_url is null or link_url ~ '^https://'`. The app checks the value
  again before it opens anything, so a row that somehow holds a bad link opens nothing at all.

Index: `home_slides_visible_order_idx on (sort_order) where is_hidden = false` — the app's read path.

### Access

```sql
alter table public.home_slides enable row level security;                      -- already on
grant select on public.home_slides to anon, authenticated;                      -- the app's publishable key
grant select, insert, update, delete on public.home_slides to service_role;     -- the edge function's key
create policy home_slides_public_read on public.home_slides
  for select using (is_hidden = false);
```

Both grants are load-bearing and they fail differently. Without the `anon` grant the app's read is
`401 permission denied for table home_slides`; without the `service_role` grant the admin's write is
`502 catalogue_error`, because the service key can read the table but not write it. RLS then narrows
the anon grant to the visible rows.

The app's publishable key can therefore read **visible rows only**, and cannot insert, update or
delete anything. The service key, held only by the edge function, is the only writer.

## 2. The app's read (exactly this, nothing else)

```http
GET /rest/v1/home_slides?select=id,sort_order,title_en,title_ar,body_en,body_ar,image_url,category_id&is_hidden=eq.false&order=sort_order.asc&limit=20
apikey: <the app's publishable key>
```

Acceptance test for the write side: that request returns the visible cards in the admin's order, and
does not return hidden ones. Zero rows is a normal state — the app hides the whole section.

Rules the app relies on:

- **Two visible rows or the section is thin.** The app shows two cards at a time. One row is one card
  with nothing to slide to; zero rows hides the section (that is how you retire it, not an error).
- **`sort_order` is the only ordering.** Equal values fall back to insertion order; the function
  always writes distinct values.
- **Hide, do not delete**, for anything seasonal. Delete exists for mistakes.
- **The image is the admin's to host** (see §4). The app caches it on the phone, so replacing the file
  at the same URL can take a while to show. Publishing a new URL is the reliable way to change a
  picture.

## 3. The write path: edge function `home-slides-admin`

In the admin project `uzzjhfreypqxzswfkqgf`, next to `send-user-push`.

**Auth.** The same panel token the admin already sends to `send-user-push`, in the same header shape.
The function verifies it server-side against the secret it already holds and returns `401` without it.
No service key ever reaches the browser.

**Catalogue credentials.** Server-side only: `CATALOGUE_URL=https://xxqtzwfiegbyzxysgnna.supabase.co`
and `CATALOGUE_SERVICE_KEY` as function secrets. The function talks to the catalogue REST API
(`/rest/v1/home_slides`) with `apikey` + `Authorization: Bearer` set to the service key, and sends
`Prefer: return=representation` so every write answers with the row it wrote.

**One endpoint, `POST` with a JSON body.** `action` selects the operation:

| action | body | returns |
|---|---|---|
| `list` | `{}` | `{ "ok": true, "slides": [ …all rows including hidden… ] }` |
| `create` | `{ title_en, title_ar, body_en?, body_ar?, image_url?, category_id?, is_hidden? }` | `{ "ok": true, "slide": {…} }` — `sort_order` is set to `max(sort_order) + 10` |
| `update` | `{ id, title_en?, title_ar?, body_en?, body_ar?, image_url?, category_id? }` | `{ "ok": true, "slide": {…} }` |
| `reorder` | `{ ids: [uuid, …] }` — the whole visible order, top to bottom | `{ "ok": true, "slides": [ …in the new order… ] }` |
| `publish` | `{ id, is_hidden: true\|false }` | `{ "ok": true, "slide": {…} }` |
| `delete` | `{ id }` | `{ "ok": true, "deleted": "<id>" }` |

Notes the implementation must honour:

- **`reorder` is atomic in effect**: it writes `sort_order = 10, 20, 30, …` for the ids in the order
  given, in one batch PATCH per row but with the new values computed up front, so the app never reads
  a half-applied order (it reads once per launch, so a torn order is possible but rare; computing the
  numbers first removes it).
- **`update` always sets `updated_at = now()`.**
- **Unknown `category_id` is refused** before the database sees it (`400`, `{"ok":false,"error":"unknown_category"}`),
  even though the table constraint would also catch it.
- **Errors**: `401 unauthorized` (bad/missing panel token), `400 bad_request` (missing field, unknown
  action, malformed uuid), `404 not_found` (no row with that id), `409 conflict` (database constraint
  refused the write; the body carries the constraint name), `502 catalogue_error` (the catalogue
  answered with an error).
- **Never delete-and-recreate a row to reorder.** The ids are the admin's identity for the card.

## 4. Where images live

**The catalogue project has no storage buckets** (checked: `GET /storage/v1/bucket` with the app's key
returns `[]`), so images do **not** go there. They go in the admin project's own public-read bucket:

- Bucket: `home-slides` in `uzzjhfreypqxzswfkqgf`, **public read**.
- Path convention: `home-slides/<slug>-<shortid>.jpg` (or `.png`/`.webp`).
- The row stores the full public URL:
  `https://uzzjhfreypqxzswfkqgf.supabase.co/storage/v1/object/public/home-slides/<file>`.
- Upload from the admin server with the service key, or from the panel through the function; either
  way the browser only ever handles the resulting public URL.
- Suggested size: 1200×800 or wider, JPEG/WebP, under 300 KB. The card crops to a 2:1.3 box with a
  dark gradient over the bottom third, so keep the subject out of the bottom-left corner.

## 5. Sample rows are marked, and they never ship

The three rows in `home-slides.sql` (and the three in the live table today) are **sample data**: both
titles on every row are prefixed `[SAMPLE] `, in English and in Arabic, so nothing can mistake them for
a design decision in either language, and their images are
placeholder stock photos, not artwork for this app. A medical app showing random stock photography on
its home screen is worse than showing no image at all.

- The samples exist to prove the image path loads and the rail lays out. Nothing more.
- **Before any build is handed to Moa, the sample rows are deleted** (or hidden) and the admin's own
  cards replace them. A build that still shows `[SAMPLE]` cards is not ready to be handed over.
- **The admin screen's upload is the only way a real slide image gets in.** The function refuses an
  `image_url` that is not under the admin project's own public storage prefix
  (`https://uzzjhfreypqxzswfkqgf.supabase.co/storage/v1/object/public/home-slides/`), so a stock photo,
  a hotlink or a competitor's asset cannot become a card by pasting a URL. The database constraint only
  enforces `https://`; the function enforces the host.

## 6. What the app does with a card

- Tap opens `category_id`'s category; a card with no `category_id` is not tappable in effect (nothing
  happens), so do not publish one unless it is decorative.
- Text: `title_en`/`title_ar` on top (two lines max), `body_en`/`body_ar` under it (two lines max),
  over the image with a scrim. No image, or a failed image, falls back to the plain card.
- Arabic is used when the app is in Arabic and `title_ar` is not blank; otherwise the English string.
  A card with a blank Arabic title shows the English title to Arabic users, so fill both.
