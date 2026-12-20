-- dose-0162: ketoprofen. Record the Ketofan 200 mg SR leaflet's own sentence in 331, and retire
-- 332 and 333 as duplicates of the 150 mg and 100 mg packs that 396 and 331 already cover.
-- 331 (200 mg pack) now cites the same leaflet as 385, so main can decide which of the two survives.
-- The update to 331 trips the edit reset (its review_status does not change), so the ketoprofen
-- approval row is captured first and put back unchanged at the end of the script.
create temp table keep_kp as select * from public.dose_ingredient_approval where ingredient_key='ketoprofen';
update public.dose_rule set
  source_publisher = 'Egyptian leaflet - Ketofan 200 mg SR (EDA 23269, catalogue row 69)',
  source_title = 'Ketofan 200 SR',
  source_section = 'Dosage - usual total daily dose',
  source_quote = 'The usual total daily dose is 100 to 200 mg as a single dose to be taken with food.'
 where id = 331;
delete from public.dose_rule where id in (332, 333);
insert into public.dose_ingredient_approval select * from keep_kp
 on conflict (ingredient_key) do update set approved_by=excluded.approved_by, approved_at=excluded.approved_at,
   rules_version=excluded.rules_version, note=excluded.note;
select id, unit_strength_mg, review_status, source_section, left(source_quote,90) quote from public.dose_rule where ingredient_key='ketoprofen' order by id;
select ingredient_key, approved_by, rules_version from public.dose_ingredient_approval where ingredient_key='ketoprofen';
