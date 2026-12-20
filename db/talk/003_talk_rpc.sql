create table if not exists public.talk_saves(user_id text not null, post_id text not null, primary key(user_id,post_id));
create table if not exists public.talk_drug_follows(user_id text not null, catalog text not null, drug_id text not null, created_epoch bigint not null, primary key(user_id,catalog,drug_id));
create table if not exists public.talk_revisions(post_id text not null, version int not null, body_json text not null, created_epoch bigint not null, primary key(post_id,version));
create table if not exists public.talk_idempotency(user_id text not null, command_key text not null, payload_hash text not null, result jsonb not null, primary key(user_id,command_key));
create table if not exists public.talk_quota(user_id text not null, day date not null, used int not null default 0, primary key(user_id,day));
alter table public.talk_saves enable row level security; alter table public.talk_drug_follows enable row level security; alter table public.talk_revisions enable row level security; alter table public.talk_idempotency enable row level security; alter table public.talk_quota enable row level security;

create or replace function public.talk_post_view(p public.talk_posts, u text) returns jsonb language sql stable security definer set search_path='' as $$
 select jsonb_build_object('public_author_id',null,'is_own',p.author_id=u,'id',p.id,'catalog',p.catalog,'drug_id',p.drug_id,'type',p.type,'title',p.title,'body',p.body,'language',p.language,
  'experience',case when p.experience_json is null then null else p.experience_json::jsonb end,'status',p.status,'version',p.version,'created_at',p.created_epoch,'first_name',p.first_name,'first_name_ar',p.first_name_ar,'role',p.role,'verified',p.verified<>0,
  'vote_score',coalesce((select sum(v.vote) from public.talk_votes v where v.target_type='post' and v.target_id=p.id),0),
  'my_vote',(select v.vote from public.talk_votes v where v.user_id=u and v.target_type='post' and v.target_id=p.id),
  'comment_count',(select count(*) from public.talk_comments c where c.post_id=p.id and c.status='published'),
  'saved',exists(select 1 from public.talk_saves s where s.user_id=u and s.post_id=p.id)) $$;

create or replace function public.talk_action(p_action text, p_payload jsonb default '{}'::jsonb, p_key text default null) returns jsonb language plpgsql security definer set search_path='' as $$
declare
 u text := auth.uid()::text; now_e bigint := extract(epoch from now())::bigint;
 pol public.talk_policy; prof public.profiles; verified boolean := false; res jsonb; r public.talk_posts; cm public.talk_comments;
 target text; sc text; did text; cur text; parts text[]; n int; more boolean; last_e bigint; last_id text; fp text;
 pid text; b text; ttype text; vt jsonb; v_day date; v_used int; h text; cat text; typ text; lang text; v_title text; v_body text; exp jsonb; k text; v_status text; items jsonb;
begin
 if u is null then raise exception 'AUTH_REQUIRED'; end if;
 select * into pol from public.talk_policy where id=1; if not found then raise exception 'POLICY_REQUIRED'; end if;
 if pol.enabled=0 then raise exception 'FEATURE_DISABLED'; end if;
 select * into prof from public.profiles where id=auth.uid(); if not found then raise exception 'AUTH_UNAVAILABLE'; end if;
 select exists(select 1 from public.professional_profiles where user_id=auth.uid() and verification_status='approved') into verified;
 perform pg_advisory_xact_lock(hashtext('talk:'||u));

 if p_action='feed' then
  sc:=p_payload->>'scope'; did:=coalesce(p_payload->>'drug_id',''); cur:=coalesce(p_payload->>'cursor','');
  if sc is null or sc not in ('all','drug','mine','saved','followed','combined') then raise exception 'INVALID_INPUT'; end if;
  fp:=md5(sc||'|'||did); last_e:=null;
  if cur<>'' then
   begin parts:=string_to_array(convert_from(decode(cur,'base64'),'UTF8'),'|'); exception when others then raise exception 'INVALID_INPUT'; end;
   if array_length(parts,1)<>3 or parts[3]<>fp then raise exception 'INVALID_INPUT'; end if;
   last_e:=parts[1]::bigint; last_id:=parts[2];
  end if;
  if sc='drug' and not exists(select 1 from public.talk_rating_revisions where drug_id=did) then raise exception 'INVALID_DRUG_REF'; end if;
  n:=0; more:=false; items:='[]'::jsonb;
  for r in select p.* from public.talk_posts p where
   (case when sc='mine' then p.author_id=u and p.status<>'deleted' else p.status='published' end)
   and (sc<>'saved' or exists(select 1 from public.talk_saves s where s.post_id=p.id and s.user_id=u))
   and (sc not in ('followed','combined') or exists(select 1 from public.talk_drug_follows f where f.user_id=u and f.catalog=p.catalog and f.drug_id=p.drug_id))
   and (sc<>'drug' or (p.catalog='newcatalog_drug' and p.drug_id=did))
   and (last_e is null or p.created_epoch<last_e or (p.created_epoch=last_e and p.id<last_id))
   order by p.created_epoch desc, p.id desc limit 21
  loop
   n:=n+1;
   if n>20 then more:=true; exit; end if;
   items:=items||jsonb_build_array(public.talk_post_view(r,u)); last_e:=r.created_epoch; last_id:=r.id;
  end loop;
  return jsonb_build_object('data',jsonb_build_object('items',items,'cursor',case when more then replace(encode(convert_to(last_e::text||'|'||last_id||'|'||fp,'UTF8'),'base64'),E'\n','') else null end));

 elsif p_action='post' then
  pid:=p_payload->>'id'; select * into r from public.talk_posts where id=pid;
  if not found or r.status='deleted' or (r.status<>'published' and r.author_id<>u) then raise exception 'NOT_FOUND'; end if;
  return jsonb_build_object('data',jsonb_build_object('post',public.talk_post_view(r,u),'comments',coalesce((select jsonb_agg(jsonb_build_object('id',c.id,'body',c.body,'created_epoch',c.created_epoch,'first_name',c.first_name,'first_name_ar',c.first_name_ar,'role',c.role,'verified',c.verified<>0,
   'vote_score',coalesce((select sum(v.vote) from public.talk_votes v where v.target_type='comment' and v.target_id=c.id),0),
   'my_vote',(select v.vote from public.talk_votes v where v.user_id=u and v.target_type='comment' and v.target_id=c.id)) order by c.created_epoch,c.id)
   from (select * from public.talk_comments where post_id=pid and status='published' order by created_epoch,id limit 50) c),'[]'::jsonb)));

 elsif p_action='create' then
  cat:=p_payload->>'catalog'; did:=p_payload->>'drug_id'; typ:=p_payload->>'type'; lang:=p_payload->>'language'; v_title:=p_payload->>'title'; v_body:=p_payload->>'body'; exp:=p_payload->'experience';
  if exists(select 1 from jsonb_object_keys(p_payload) kk where kk not in ('catalog','drug_id','type','title','body','language','experience')) then raise exception 'INVALID_INPUT'; end if;
  if cat is null or cat not in ('legacy_market','legacy_ingredient','newcatalog_drug') or did is null or did !~ '^[A-Za-z0-9_-]{1,128}$' then raise exception 'INVALID_DRUG_REF'; end if;
  if (cat='newcatalog_drug' and did !~ '^DR[0-9]+$') or (cat<>'newcatalog_drug' and did !~ '^[1-9][0-9]*$') then raise exception 'INVALID_DRUG_REF'; end if;
  if typ is null or typ not in ('opinion','experience') or lang is null or lang not in ('ar','en') then raise exception 'INVALID_INPUT'; end if;
  if v_title is null or v_body is null or btrim(v_title)='' or btrim(v_body)='' or char_length(v_title)>1000 or char_length(v_body)>10000 then raise exception 'INVALID_INPUT'; end if;
  if exp is not null then
   if typ<>'experience' or jsonb_typeof(exp)<>'object' then raise exception 'INVALID_INPUT'; end if;
   if exists(select 1 from jsonb_object_keys(exp) kk where kk not in ('indication','dose','duration','outcome','side_effects','patient_age_group','rating')) then raise exception 'INVALID_INPUT'; end if;
  end if;
  k:=p_key; if k is null or k !~ '^[A-Za-z0-9_-]{16,128}$' then raise exception 'INVALID_IDEMPOTENCY_KEY'; end if;
  h:=md5(cat||did||typ||v_title||v_body||lang||coalesce(exp::text,''));
  select result into res from public.talk_idempotency where user_id=u and command_key=k and payload_hash=h; if found then return jsonb_build_object('data',res); end if;
  if exists(select 1 from public.talk_idempotency where user_id=u and command_key=k) then raise exception 'IDEMPOTENCY_CONFLICT'; end if;
  if cat='newcatalog_drug' and not exists(select 1 from public.talk_rating_revisions where drug_id=did) then raise exception 'INVALID_DRUG_REF'; end if;
  v_day:=(now() at time zone pol.timezone)::date;
  insert into public.talk_quota(user_id,day,used) values(u,v_day,0) on conflict do nothing;
  update public.talk_quota q set used=q.used+1 where q.user_id=u and q.day=v_day and q.used<pol.daily_posts returning q.used into v_used;
  if v_used is null then raise exception 'QUOTA_REACHED'; end if;
  v_status:=case when (select count(*) from public.talk_posts where author_id=u and status='published')<pol.first_approved_posts then 'pending' else 'published' end;
  pid:=gen_random_uuid()::text;
  insert into public.talk_posts(id,author_id,catalog,drug_id,type,title,body,language,experience_json,status,created_epoch,updated_epoch,first_name,role,verified,search_title,search_body)
   values(pid,u,cat,did,typ,v_title,v_body,lang,exp::text,v_status,now_e,now_e,left(btrim(prof.first_name),64),prof.role,case when verified then 1 else 0 end,lower(v_title),lower(v_body));
  res:=jsonb_build_object('id',pid,'status',v_status,'version',1,'created_at',now_e);
  insert into public.talk_idempotency values(u,k,h,res);
  return jsonb_build_object('data',res);

 elsif p_action='vote' then
  ttype:=p_payload->>'target_type'; target:=p_payload->>'target_id'; vt:=p_payload->'vote';
  if ttype is null or ttype not in ('post','comment') or (vt is not null and jsonb_typeof(vt)<>'null' and vt not in ('1'::jsonb,'-1'::jsonb)) then raise exception 'INVALID_INPUT'; end if;
  if ttype='post' then
   select * into r from public.talk_posts where id=target; if not found or r.status<>'published' then raise exception 'NOT_FOUND'; end if;
  else
   select * into cm from public.talk_comments where id=target and status='published'; if not found then raise exception 'NOT_FOUND'; end if;
   select * into r from public.talk_posts where id=cm.post_id; if not found or r.status<>'published' then raise exception 'FORBIDDEN'; end if;
  end if;
  if vt is null or jsonb_typeof(vt)='null' then delete from public.talk_votes where user_id=u and target_type=ttype and target_id=target;
  else insert into public.talk_votes values(u,target,ttype,(vt#>>'{}')::smallint) on conflict (user_id,target_id,target_type) do update set vote=excluded.vote; end if;
  return jsonb_build_object('data',jsonb_build_object('score',coalesce((select sum(vote) from public.talk_votes where target_type=ttype and target_id=target),0),'my_vote',case when vt is null or jsonb_typeof(vt)='null' then null else vt end));

 elsif p_action='save' then
  pid:=p_payload->>'post_id'; select * into r from public.talk_posts where id=pid;
  if not found or r.status='deleted' or (r.status<>'published' and r.author_id<>u) then raise exception 'NOT_FOUND'; end if;
  if jsonb_typeof(p_payload->'saved')<>'boolean' then raise exception 'INVALID_INPUT'; end if;
  if (p_payload->>'saved')::boolean then insert into public.talk_saves values(u,pid) on conflict do nothing; else delete from public.talk_saves where user_id=u and post_id=pid; end if;
  return jsonb_build_object('data',jsonb_build_object('saved',(p_payload->>'saved')::boolean));

 elsif p_action='comment' then
  pid:=p_payload->>'post_id'; b:=p_payload->>'body'; k:=p_payload->>'key';
  select * into r from public.talk_posts where id=pid; if not found or r.status='deleted' or (r.status<>'published' and r.author_id<>u) then raise exception 'NOT_FOUND'; end if;
  if r.status<>'published' then raise exception 'FORBIDDEN'; end if;
  if b is null or btrim(b)='' or char_length(b)>8000 or k is null or k !~ '^[A-Za-z0-9_-]{16,120}$' then raise exception 'INVALID_INPUT'; end if;
  h:=md5(pid||b); k:='comment_'||k;
  select result into res from public.talk_idempotency where user_id=u and command_key=k and payload_hash=h; if found then return jsonb_build_object('data',res); end if;
  if exists(select 1 from public.talk_idempotency where user_id=u and command_key=k) then raise exception 'IDEMPOTENCY_CONFLICT'; end if;
  if (select count(*) from public.talk_comments where author_id=u and created_epoch>now_e-60)>=5 then raise exception 'QUOTA_REACHED'; end if;
  did:=gen_random_uuid()::text;
  insert into public.talk_comments(id,post_id,author_id,body,status,created_epoch,first_name,role,verified) values(did,pid,u,b,'published',now_e,left(btrim(prof.first_name),64),prof.role,case when verified then 1 else 0 end);
  res:=jsonb_build_object('id',did,'created_at',now_e); insert into public.talk_idempotency values(u,k,h,res);
  return jsonb_build_object('data',res);

 elsif p_action in ('report','report_content') then
  ttype:=case when p_action='report' then 'post' else p_payload->>'target_type' end; target:=case when p_action='report' then p_payload->>'post_id' else p_payload->>'target_id' end;
  if ttype is null or ttype not in ('post','comment') then raise exception 'INVALID_INPUT'; end if;
  if ttype='post' then select * into r from public.talk_posts where id=target; if not found or r.status='deleted' or (r.status<>'published' and r.author_id<>u) then raise exception 'NOT_FOUND'; end if;
  else select * into cm from public.talk_comments where id=target and status='published'; if not found then raise exception 'NOT_FOUND'; end if;
   select * into r from public.talk_posts where id=cm.post_id; if not found or r.status<>'published' then raise exception 'NOT_FOUND'; end if; end if;
  if (p_payload->>'reason') is null or (p_payload->>'reason') not in ('spam','abuse','misinformation','privacy','other') or (p_payload->>'note') is null or char_length(p_payload->>'note')>4000 then raise exception 'INVALID_INPUT'; end if;
  insert into public.talk_reports values(gen_random_uuid()::text,u,ttype,target,p_payload->>'reason',p_payload->>'note',now_e) on conflict do nothing;
  return jsonb_build_object('data',jsonb_build_object('reported',true));

 elsif p_action='delete_post' then
  pid:=p_payload->>'id'; select * into r from public.talk_posts where id=pid for update; if not found then raise exception 'NOT_FOUND'; end if;
  if r.author_id<>u then raise exception 'FORBIDDEN'; end if;
  if jsonb_typeof(p_payload->'expected_version')<>'number' then raise exception 'INVALID_INPUT'; end if;
  if r.version<>(p_payload->>'expected_version')::int then raise exception 'VERSION_CONFLICT'; end if;
  if r.status='deleted' then return jsonb_build_object('data',jsonb_build_object('id',pid,'deleted',true,'version',r.version)); end if;
  insert into public.talk_revisions values(pid,r.version,to_jsonb(r)::text,now_e) on conflict do nothing;
  update public.talk_posts set status='deleted',version=version+1,updated_epoch=now_e where id=pid;
  return jsonb_build_object('data',jsonb_build_object('id',pid,'deleted',true,'version',r.version+1));
 end if;
 raise exception 'INVALID_INPUT';
end $$;
revoke all on function public.talk_post_view(public.talk_posts,text) from public,anon,authenticated;
revoke all on function public.talk_action(text,jsonb,text) from public,anon;
grant execute on function public.talk_action(text,jsonb,text) to authenticated;
