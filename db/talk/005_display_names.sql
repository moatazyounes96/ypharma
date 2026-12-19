-- Display names (Moa, Telegram 66569028): the account stores both names in auth.users.raw_user_meta_data
-- (name_ar, name_en); profiles.first_name only carries the English one, so an Arabic UI showed "د. Moataz Younes".
-- Add the Arabic name next to it, keep it filled from the auth metadata, cache it on posts and comments the same
-- way their English name is cached, and let the notification actor name follow the reader's language.
-- Additive only: three new nullable columns, three triggers, one backfill update. No row is deleted or overwritten.
-- The app picks which name to show from its own language; nothing here changes what an English UI displays.

alter table public.profiles add column if not exists first_name_ar text;
alter table public.talk_posts add column if not exists first_name_ar text;
alter table public.talk_comments add column if not exists first_name_ar text;

-- 1. backfill from the auth metadata that already holds both names
update public.profiles p
set first_name_ar = nullif(btrim(u.raw_user_meta_data->>'name_ar'), '')
from auth.users u
where u.id = p.id
  and p.first_name_ar is null
  and nullif(btrim(u.raw_user_meta_data->>'name_ar'), '') is not null;

-- 2. keep it filled for a new or renamed profile
create or replace function public.profiles_fill_name_ar() returns trigger language plpgsql security definer set search_path = '' as $fn$
begin
  if new.first_name_ar is null then
    select nullif(btrim(raw_user_meta_data->>'name_ar'), '') into new.first_name_ar from auth.users where id = new.id;
  end if;
  return new;
end $fn$;
revoke all on function public.profiles_fill_name_ar() from public, anon, authenticated;
drop trigger if exists profiles_fill_name_ar on public.profiles;
create trigger profiles_fill_name_ar before insert or update on public.profiles
for each row execute function public.profiles_fill_name_ar();

-- 3. posts and comments cache the author's name; cache the Arabic one the same way
create or replace function public.talk_fill_name_ar() returns trigger language plpgsql security definer set search_path = '' as $fn$
begin
  if new.first_name_ar is null and new.author_id ~* '^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$' then
    select first_name_ar into new.first_name_ar from public.profiles where id = new.author_id::uuid;
  end if;
  return new;
end $fn$;
revoke all on function public.talk_fill_name_ar() from public, anon, authenticated;
drop trigger if exists talk_post_fill_name_ar on public.talk_posts;
create trigger talk_post_fill_name_ar before insert on public.talk_posts
for each row execute function public.talk_fill_name_ar();
drop trigger if exists talk_comment_fill_name_ar on public.talk_comments;
create trigger talk_comment_fill_name_ar before insert on public.talk_comments
for each row execute function public.talk_fill_name_ar();

-- 4. rows that already exist get the Arabic name of their author
update public.talk_posts t set first_name_ar = p.first_name_ar from public.profiles p
where t.author_id ~* '^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$'
  and p.id = t.author_id::uuid and t.first_name_ar is null and p.first_name_ar is not null;
update public.talk_comments t set first_name_ar = p.first_name_ar from public.profiles p
where t.author_id ~* '^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$'
  and p.id = t.author_id::uuid and t.first_name_ar is null and p.first_name_ar is not null;
