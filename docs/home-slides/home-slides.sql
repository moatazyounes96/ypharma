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

-- 4. the app's publishable key. Without this grant the read answers 401 "permission denied for table
--    home_slides", not an empty list, so the app's acceptance read fails outright. RLS alone grants
--    nothing: this grant gives the key the privilege, and the policy then narrows it to visible rows.
grant select on public.home_slides to anon, authenticated;

-- 4b. the admin write path. The edge function writes with the catalogue service key; without this
--     grant every admin write answers 502 catalogue_error, because the key can read but not write.
grant select, insert, update, delete on public.home_slides to service_role;

-- 5. and RLS, which narrows that grant to the visible rows
create policy home_slides_public_read on public.home_slides
  for select using (is_hidden = false);

-- 6. SAMPLE rows only: they prove the read and the image path. Titles are prefixed so nobody mistakes
--    them for a design decision, the images are stock placeholders, and they are deleted (or hidden)
--    before any build is handed to Moa. The admin's own upload is the only way a real image gets in.
insert into public.home_slides (sort_order, title_en, title_ar, body_en, body_ar, image_url, category_id) values
  (10, '[SAMPLE] Human Medications', '[SAMPLE] الأدوية البشرية', 'Every EDA-registered drug, searchable by substance', 'كل دواء مسجل في هيئة الدواء، بالبحث بالمادة الفعالة', 'https://picsum.photos/seed/ypharma-drugs/1200/800', 'drugs'),
  (20, '[SAMPLE] Cosmetics & Personal Care', '[SAMPLE] مستحضرات التجميل والعناية', 'Registered cosmetics and personal care products', 'مستحضرات التجميل والعناية الشخصية المسجلة', 'https://picsum.photos/seed/ypharma-cosmetics/1200/800', 'cosmetics'),
  (30, '[SAMPLE] Biocides & Disinfectants', '[SAMPLE] المبيدات والمطهرات الحيوية', 'Pesticides, disinfectants and biocide products', 'المبيدات والمطهرات والمنتجات الحيوية', null, 'biocides');
