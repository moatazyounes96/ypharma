-- dose-0174: main's decision (14:32 item 6). The oseltamivir child rules 218 to 226 are weight-band
-- suspension doses, so they move to form_filter oral_liquid and stop matching capsules. The capsule rows
-- carry no child rules. Each rule is edited as the pending -> approved pair; the oseltamivir approval row
-- is captured first because the reset deletes it on the pending step.
create temp table keep_osel as select * from public.dose_ingredient_approval where ingredient_key='oseltamivir';
update public.dose_rule set review_status='pending' where id between 218 and 226;
update public.dose_rule r set
  review_status='approved',
  form_filter='oral_liquid',
  reviewed_by = case when (select count(distinct publisher) from public.dose_rule_source s where s.rule_id=r.id) < 2
                     then coalesce(r.reviewed_by,'') || '; single documented label exception - Egyptian Tamiflu leaflet EDA-22122 (catalogue row 1187)'
                     else r.reviewed_by end
 where r.id between 218 and 226;
insert into public.dose_ingredient_approval select * from keep_osel
 on conflict (ingredient_key) do update set approved_by=excluded.approved_by, approved_at=excluded.approved_at,
   rules_version=excluded.rules_version, note=excluded.note;
select id, form_filter, population, fixed_mg_low, review_status from public.dose_rule where id between 218 and 226 order by id;
select ingredient_key, approved_by, rules_version from public.dose_ingredient_approval where ingredient_key='oseltamivir';
