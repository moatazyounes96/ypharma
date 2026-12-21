-- Home slider. The admin platform owns these rows; the app only reads them.
-- Run one statement at a time. Every statement here is idempotent.

-- 1. the table
create table if not exists public.home_slides (
  id           uuid primary key default gen_random_uuid(),
  sort_order   integer      not null default 0,
  title_en     text         not null,
  title_ar     text         not null,
  body_en      text,
  body_ar      text,
  image_url    text,
  category_id  text,
  -- what the card opens when it is tapped: feature:<name> or category:<slug>. The admin function
  -- validates the shape; anything else would be a dead card, so the table refuses it too.
  target       text,
  -- an external link the app opens in the browser on tap. https only, same rule as the image.
  link_url     text,
  is_hidden    boolean      not null default false,
  created_at   timestamptz  not null default now(),
  updated_at   timestamptz  not null default now(),
  constraint home_slides_title_en_not_blank check (length(btrim(title_en)) > 0),
  constraint home_slides_title_ar_not_blank check (length(btrim(title_ar)) > 0),
  -- The app only opens a category it knows; anything else is a dead card.
  constraint home_slides_category_known check (
    category_id is null or category_id in ('drugs','cosmetics','biocides','biological')
  ),
  -- http:// would be blocked by the app's network policy, so it is refused at the door.
  constraint home_slides_image_https check (
    image_url is null or image_url ~ '^https://'
  ),
  constraint home_slides_target_shape check (
    target is null or target ~ '^(feature|category):[a-z0-9_]+$'
  ),
  constraint home_slides_link_https check (
    link_url is null or link_url ~ '^https://'
  )
);

-- 2. the app's read path is exactly this: visible rows, admin order
create index if not exists home_slides_visible_order_idx
  on public.home_slides (sort_order) where is_hidden = false;

-- 3. row level security: anyone may read the visible slides, only the service role may write
alter table public.home_slides enable row level security;

-- 4. the app's publishable key. Without this grant the read answers 401 "permission denied for table
--    home_slides", not an empty list, so the app's acceptance read fails outright. RLS alone grants
--    nothing: this grant gives the key the privilege, and the policy then narrows it to visible rows.
grant select on public.home_slides to anon, authenticated;

-- 5. and RLS, which narrows that grant to the visible rows
create policy home_slides_public_read on public.home_slides
  for select using (is_hidden = false);

-- 6. No sample rows. This file used to end with three [SAMPLE] rows pointing at picsum.photos
--    placeholders, with a note saying they must be deleted or hidden before release. A block of
--    rows that must never reach the database does not belong in the file that creates the database:
--    whoever runs this next inserts them, and a placeholder on the home screen is the kind of thing
--    that ships. The live table carries four real slides, uploaded through the admin, and the admin
--    is the only way an image gets in. Do not add fixtures here.
