create or replace function public.talk_rating_summary(p_drug text, p_rev text) returns json language plpgsql stable security definer set search_path='' as $$
declare u text := auth.uid()::text; cnt int; avg numeric; mine int; cm json;
begin
 if p_drug !~ '^[A-Za-z0-9_-]{1,64}$' or p_rev !~ '^[a-f0-9]{64}$' then raise exception 'INVALID_INPUT'; end if;
 select count(*), round(avg(rating),2) into cnt, avg from public.talk_information_ratings where drug_id=p_drug and information_revision=p_rev;
 if u is not null then select rating into mine from public.talk_information_ratings where user_id=u and drug_id=p_drug and information_revision=p_rev; end if;
 select coalesce(json_agg(x order by x.created_at desc),'[]'::json) into cm from (
  select c.body, c.status, c.created_at, (c.user_id=u) as mine, coalesce(p.first_name,'') as first_name, r.rating
  from public.talk_information_rating_comments c
  join public.talk_information_ratings r on r.user_id=c.user_id and r.drug_id=c.drug_id and r.information_revision=c.information_revision
  left join public.profiles p on p.id::text=c.user_id
  where c.drug_id=p_drug and c.information_revision=p_rev and (c.status='published' or c.user_id=u) limit 50) x;
 return json_build_object('rating_count',cnt,'average_rating',avg,'my_rating',mine,'comments',cm);
end $$;
create or replace function public.talk_rate(p_drug text, p_rev text, p_rating int, p_comment text default null) returns json language plpgsql security definer set search_path='' as $$
declare u text := auth.uid()::text; c text;
begin
 if u is null then raise exception 'AUTH_REQUIRED'; end if;
 if p_drug !~ '^[A-Za-z0-9_-]{1,64}$' or p_rev !~ '^[a-f0-9]{64}$' then raise exception 'INVALID_INPUT'; end if;
 if p_rating is null or p_rating<1 or p_rating>5 then raise exception 'INVALID_RATING'; end if;
 c := nullif(btrim(coalesce(p_comment,'')),'');
 if c is not null and char_length(c)>4000 then raise exception 'INVALID_INPUT'; end if;
 perform 1 from public.talk_rating_revisions where drug_id=p_drug and information_revision=p_rev and accepting_ratings=1 for update;
 if not found then raise exception 'REVISION_CLOSED'; end if;
 insert into public.talk_information_ratings(user_id,drug_id,information_revision,rating) values(u,p_drug,p_rev,p_rating)
  on conflict (user_id,drug_id,information_revision) do update set rating=excluded.rating, updated_at=now();
 if c is not null then
  insert into public.talk_information_rating_comments(user_id,drug_id,information_revision,body) values(u,p_drug,p_rev,c)
  on conflict (user_id,drug_id,information_revision) do update set body=excluded.body, status='pending', updated_at=now();
 end if;
 return public.talk_rating_summary(p_drug,p_rev);
end $$;
revoke all on function public.talk_rate(text,text,int,text) from public,anon,authenticated;
revoke all on function public.talk_rating_summary(text,text) from public,anon,authenticated;
grant execute on function public.talk_rate(text,text,int,text) to authenticated;
grant execute on function public.talk_rating_summary(text,text) to anon, authenticated;
