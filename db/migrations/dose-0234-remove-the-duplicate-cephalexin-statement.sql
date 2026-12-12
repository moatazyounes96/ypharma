-- dose-0234: remove rule 423 and keep its citation, on main's decision of 16:22.
--
-- 423 (cephalexin, bacterial_infection_severe, 50-100 mg/kg/day) restated a band that approved rule 228
-- already carries under severe_infection, same interval, same maximum. Two keys saying the same thing teach
-- a user that the chooser is noise, so the second key goes. The citation is the part worth keeping: the
-- Egyptian leaflet sentence moves onto 228, which until now rested on the US label alone. That also puts
-- 228 on the source his order prefers (Egyptian leaflet first, external second).
--
-- 228's source_docs_at_approval stays 1 on purpose: it records how many documents the approval rested on
-- at the time it was given. The leaflet row added here is corroboration recorded after the fact.
--
-- No rule's numbers, keys or status are touched. 203 (otitis_media, 75-100) and 228 (50-100) remain, and
-- they overlap; that is reported to main as a separate finding rather than repaired here.
begin;

insert into public.dose_rule_source (rule_id, publisher, product_title, setid, section, quote, agrees, source_type, recorded_by)
select 228, publisher, product_title, setid, section, quote, agrees, source_type, recorded_by
  from public.dose_rule_source
 where rule_id = 423 and setid = 'EDA-459'
   and not exists (select 1 from public.dose_rule_source where rule_id = 228 and setid = 'EDA-459');

delete from public.dose_rule where id = 423;

commit;

select id, indication_key, review_status, mg_per_kg_low, mg_per_kg_high from public.dose_rule where ingredient_key = 'cephalexin' order by id;
select rule_id, publisher, setid, left(quote, 60) as q from public.dose_rule_source where rule_id in (228, 203) order by rule_id, setid;
select ingredient_key, rule_count, approved_count from public.dose_approval_public where ingredient_key = 'cephalexin';
