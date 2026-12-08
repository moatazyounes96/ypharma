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
  )
);

-- 2. the app's read path is exactly this: visible rows, admin order
create index if not exists home_slides_visible_order_idx
  on public.home_slides (sort_order) where is_hidden = false;

-- 3. row level security: anyone may read the visible slides, only the service role may write
alter table public.home_slides enable row level security;

create policy home_slides_public_read on public.home_slides
  for select using (is_hidden = false);
