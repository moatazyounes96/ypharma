-- Talk/ratings tables migrated from MySQL (kineticegypt_ypcom_test). Additive. Old author ids kept as plain text, no FK to auth.users.
create table if not exists public.talk_posts(
 id text primary key, author_id text not null, catalog text not null, drug_id text not null, type text not null,
 title text not null, body text not null, language text not null, experience_json text, status text not null,
 version int not null default 1, created_epoch bigint not null, updated_epoch bigint not null,
 first_name text not null, role text not null, verified smallint not null, moderation_reason text,
 search_title text not null, search_body text not null, approval_counted smallint not null default 0);
create index if not exists talk_posts_feed on public.talk_posts(status,created_epoch desc,id);
create index if not exists talk_posts_drug on public.talk_posts(catalog,drug_id,status,created_epoch desc);
create table if not exists public.talk_comments(
 id text primary key, post_id text not null, author_id text not null, body text not null, status text not null,
 version int not null default 1, created_epoch bigint not null, first_name text not null, role text not null,
 verified smallint not null, moderation_reason text);
create index if not exists talk_comments_post on public.talk_comments(post_id,status,created_epoch,id);
create table if not exists public.talk_votes(user_id text not null, target_id text not null, target_type text not null, vote smallint not null, primary key(user_id,target_id,target_type));
create table if not exists public.talk_reports(id text primary key, user_id text not null, target_type text not null, target_id text not null, reason text not null, note text not null, created_epoch bigint not null, unique(user_id,target_type,target_id));
create table if not exists public.talk_information_ratings(user_id text not null, drug_id text not null, information_revision text not null, rating smallint not null check(rating between 1 and 5), updated_at timestamptz not null default now(), primary key(user_id,drug_id,information_revision));
create table if not exists public.talk_information_rating_comments(user_id text not null, drug_id text not null, information_revision text not null, body text not null, status text not null default 'pending' check(status in('pending','published','rejected')), created_at timestamptz not null default now(), updated_at timestamptz not null default now(), primary key(user_id,drug_id,information_revision));
create table if not exists public.talk_source_votes(user_id text not null, source_key text not null, vote smallint not null, updated_at timestamptz not null default now(), primary key(user_id,source_key));
create table if not exists public.talk_policy(id smallint primary key, enabled smallint not null, first_approved_posts int not null, edit_seconds int not null, daily_posts int not null, timezone text not null);
create table if not exists public.talk_admin_notification_plans(id text primary key, version int not null, state text not null, content_json text not null, audience_json text not null, created_by text not null, updated_by text not null, created_epoch bigint not null, updated_epoch bigint not null);
create table if not exists public.talk_admin_notification_audit(id text primary key, actor_id text not null, plan_id text, action text not null, version int, detail_json text not null, created_epoch bigint not null);
create table if not exists public.talk_rating_revisions(drug_id text not null, information_revision text not null, accepting_ratings smallint not null default 0, primary key(drug_id,information_revision));
alter table public.talk_posts enable row level security; alter table public.talk_comments enable row level security; alter table public.talk_votes enable row level security;
alter table public.talk_reports enable row level security; alter table public.talk_information_ratings enable row level security; alter table public.talk_information_rating_comments enable row level security;
alter table public.talk_source_votes enable row level security; alter table public.talk_policy enable row level security; alter table public.talk_admin_notification_plans enable row level security;
alter table public.talk_admin_notification_audit enable row level security; alter table public.talk_rating_revisions enable row level security;
