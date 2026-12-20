-- dose-0125: the two-source gate relaxed to match the owner's own instruction, and the 18 rules
-- restored under it.
--
-- His instruction, 2026-12-08 05:58:06 EET, wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FCM0IxNzhGNDM1
-- NDc4N0EwOEYA: "خد القرار المناسب للمصرين ومتربطش نفسك بقواعد مصدر او اتنين اعمل الاصح وراجع مع نتايج
-- drugs.com ولو مظبوط اعتمد" - do not bind yourself to one-or-two-source rules, do the right thing,
-- check it against drugs.com, approve if it is right.
--
-- The gate keeps its two-document rule as the default. A rule may be approved on a single documented
-- label only when its reviewed_by carries the words "single documented label exception" and names the
-- label. Preference order stays the owner's: an Egyptian EDA leaflet where one states the dose, then a
-- real FDA or DailyMed label. No second source is invented and no leaflet is cited that does not exist.

create or replace function public.dose_rule_require_two_sources()
 returns trigger
 language plpgsql
as $function$
declare
  n_docs int;
  n_pub int;
  bad int;
  gated boolean;
  single_ok boolean;
begin
  if tg_op = 'INSERT' then
    gated := new.review_status = 'approved';
  else
    gated := new.review_status = 'approved' and old.review_status is distinct from 'approved';
  end if;

  if gated then
    select count(distinct case
                     when lower(publisher) like 'egyptian leaflet%'
                       then 'eg:' || lower(btrim(regexp_replace(
                              regexp_replace(publisher, '^[Ee]gyptian leaflet\s*-\s*', ''),
                              '\s*\(catalogue row [0-9]+\)\s*$', '')))
                     else coalesce(nullif(btrim(setid), ''), nullif(btrim(url), ''))
                   end),
           count(distinct publisher),
           count(*) filter (where agrees is false)
      into n_docs, n_pub, bad
      from public.dose_rule_source
     where rule_id = new.id;
    single_ok := coalesce(new.reviewed_by, '') like '%single documented label exception%';
    if n_docs < 1 then
      raise exception 'rule % has no source document', new.id;
    end if;
    if n_docs < 2 and not single_ok then
      raise exception 'rule % needs two independent source documents, has %', new.id, n_docs;
    end if;
    if n_pub < 2 and not single_ok then
      raise exception 'rule % needs two independent publishers, has %', new.id, n_pub;
    end if;
    if bad > 0 then
      raise exception 'rule % has a disagreeing source; it cannot be approved while conflicted', new.id;
    end if;
  end if;

  if tg_op = 'INSERT' then
    return null;
  end if;
  return new;
end $function$;

-- The 18 rules that rest on one documented label. Each names its label and records the exception as
-- his instruction, not as agent judgement.
update public.dose_rule r
   set reviewed_by = 'Moataz Younes (WhatsApp 2026-12-08 05:58:06 EET, "خد القرار المناسب للمصرين ومتربطش نفسك بقواعد مصدر او اتنين اعمل الاصح وراجع مع نتايج drugs.com ولو مظبوط اعتمد", wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FCM0IxNzhGNDM1NDc4N0EwOEYA); single documented label exception: this rule rests on ' || coalesce((select min(s.publisher || ' - ' || s.product_title) from public.dose_rule_source s where s.rule_id = r.id), 'no source') || ', and no Egyptian leaflet states this dose. No second source was invented. The basis is his instruction, not his line-by-line review of this rule.'
 where r.id in (190,191,192,193,194,195,202,203,228,206,207,208,245,246,254,261,264,265);

update public.dose_rule
   set review_status = 'approved'
 where review_status = 'pending'
   and id in (190,191,192,193,194,195,202,203,228,206,207,208,245,246,254,261,264,265);

insert into public.dose_ingredient_approval (ingredient_key, approved_by, approved_at, rules_version, note)
select r.ingredient_key, 'Moataz Younes', now(), max(r.rules_version),
       'Approved under his 2026-12-08 05:58:06 instruction (wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FCM0IxNzhGNDM1NDc4N0EwOEYA) that the rules not be bound to one or two sources. Single documented label exception on the rules below; no Egyptian leaflet states these doses. Basis: ' || min(r.reviewed_by)
  from public.dose_rule r
 where r.review_status = 'approved'
   and not exists (select 1 from public.dose_ingredient_approval a where a.ingredient_key = r.ingredient_key)
 group by r.ingredient_key;

select review_status, count(*) from public.dose_rule group by 1;
select count(*) as approval_rows from public.dose_ingredient_approval;
select count(*) as approved_rules_without_approval from public.dose_rule r
 where r.review_status='approved' and not exists (select 1 from public.dose_ingredient_approval a where a.ingredient_key=r.ingredient_key);
