-- Likes and comments on a post now notify the post owner (Moa, Telegram 66526754).
-- Before this, nothing wrote to user_notifications on a like (talk_votes) or a comment
-- (talk_comments); the only writers were the admin panel and the version-update notifier.
-- Additive only: one helper function, two trigger functions, two triggers. No existing
-- function, table or row is modified.

create or replace function public.talk_notify_activity(p_post text, p_actor uuid, p_kind text, p_comment text default null)
returns void language plpgsql security definer set search_path = '' as $fn$
declare
  r record; actor_name text; ar boolean; t text; b text; snippet text; jid uuid;
begin
  select p.id, p.author_id, p.status, p.title into r from public.talk_posts p where p.id = p_post;
  if r.id is null or r.status <> 'published' then return; end if;
  if r.author_id::text = p_actor::text then return; end if;  -- no notification for your own like or comment
  if r.author_id !~* '^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$' then return; end if;
  select coalesce((select lang from public.profiles where id = r.author_id::uuid),'en') = 'ar' into ar;
  -- The actor is shown in the reader's language: the Arabic name when the owner reads Arabic, the English one otherwise.
  select case when ar then coalesce(nullif(btrim(first_name_ar),''), nullif(btrim(first_name),''), '')
              else coalesce(nullif(btrim(first_name),''), '') end into actor_name
  from public.profiles where id = p_actor;
  if actor_name = '' then actor_name := case when ar then 'مستخدم' else 'Someone' end; end if;

  if p_kind = 'like' then
    t := 'Talk';  -- Moa: the title is just Talk, both languages; the action goes in the body
    b := case when ar then actor_name || ' عمل لايك على البوست بتاعك' else actor_name || ' liked your post' end;
  elsif p_kind = 'comment' then
    snippet := left(btrim(coalesce(p_comment,'')), 120);
    t := 'Talk';
    b := case when ar then actor_name || ' علّق على البوست بتاعك: ' || snippet else actor_name || ' commented: ' || snippet end;
  else
    return;
  end if;

  insert into public.user_notifications(user_id, title, body, target_kind, target_id)
  values (r.author_id::uuid, t, left(b, 4000), 'post', r.id);

  -- Same push path the admin panel uses: one job row, then the push-notify edge function.
  declare
    svc_key text := nullif(btrim(coalesce(current_setting('app.settings.service_role_key', true), '')), '');
    req_headers jsonb;
  begin
    insert into public.notif_push_jobs(user_ids, title, body) values (array[r.author_id::uuid], t, left(b,4000)) returning id into jid;
    req_headers := jsonb_build_object('Content-Type', 'application/json');
    if svc_key is not null then
      req_headers := req_headers || jsonb_build_object('Authorization', 'Bearer ' || svc_key, 'apikey', svc_key);
      perform net.http_post(
        url := 'https://uzzjhfreypqxzswfkqgf.supabase.co/functions/v1/push-notify',
        headers := req_headers,
        body := jsonb_build_object('job_id', jid));
    end if;
  exception when others then
    raise warning 'talk_notify_activity push-notify failed for job %: %', jid, sqlerrm;
  end;
exception when others then null;   -- and a notification problem must never break the like or comment
end $fn$;

revoke all on function public.talk_notify_activity(text,uuid,text,text) from public, anon, authenticated;

create or replace function public.trg_talk_vote_notify() returns trigger language plpgsql security definer set search_path = '' as $fn$
begin
  if new.target_type = 'post' and new.vote = 1 and (tg_op = 'INSERT' or old.vote is distinct from 1) then
    if new.user_id ~* '^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$' then
      perform public.talk_notify_activity(new.target_id, new.user_id::uuid, 'like', null);
    end if;
  end if;
  return null;
end $fn$;

revoke all on function public.trg_talk_vote_notify() from public, anon, authenticated;

create or replace function public.trg_talk_comment_notify() returns trigger language plpgsql security definer set search_path = '' as $fn$
begin
  if new.status = 'published' then
    if new.author_id ~* '^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$' then
      perform public.talk_notify_activity(new.post_id, new.author_id::uuid, 'comment', new.body);
    end if;
  end if;
  return null;
end $fn$;

revoke all on function public.trg_talk_comment_notify() from public, anon, authenticated;

drop trigger if exists talk_vote_notify on public.talk_votes;
create trigger talk_vote_notify after insert or update of vote on public.talk_votes
for each row execute function public.trg_talk_vote_notify();

drop trigger if exists talk_comment_notify on public.talk_comments;
create trigger talk_comment_notify after insert on public.talk_comments
for each row execute function public.trg_talk_comment_notify();
