-- dose-0388: the ibuprofen IV infusion rule, scoped to the product whose leaflet was read.
--
-- Exprofexir's leaflet gives the regimen in its own words: "Analgesia (pain): give 400mg to 800mg of
-- ibuprofen by IV infusion every 6 hours when needed", with "The total daily dose of ibuprofen must
-- not go above 3200 mg" and "The recommended maximum dose of Exprofexir, 800 mg every 6 hours, has
-- been studied only for up to 2 days".
--
-- Scoped to this product rather than to ibuprofen injection as a whole, because the other nine
-- injectable ibuprofen rows have not had their leaflets read yet and the scoping rule is that an
-- ingredient-level rule is only allowed where every product's leaflet agrees. The key can be widened
-- once those are read.

begin;

update clinical.product_dose_profile set rule_key = 'ibuprofen_injection_exprofexir'
 where product_id = 'ac1d864d-dc3c-4ca5-b1ed-7b5578d39ec7';

insert into clinical.dose_rule (
  ingredient_id, ingredient_key, ingredient_label, route, population, age_min_months, dose_basis,
  fixed_mg_low, fixed_mg_high, interval_hours, doses_per_day_min, doses_per_day_max,
  max_doses_per_day, max_single_mg, max_daily_mg, unit_strength_mg, dose_unit, freq_en, freq_ar,
  note_en, note_ar, indication_key, indication_en, indication_ar, form_filter, rule_scope,
  required_ingredient_count, release_scope, review_status)
select '3f03f1b3-19f0-4652-a4bc-ce630856a285','ibuprofen_injection_exprofexir','Ibuprofen IV infusion','injection','adult',216,'per_dose',
  400,800,6,1,4,4,800,3200,null,'mg',
  '400 to 800 mg by IV infusion every 6 hours when needed','٤٠٠ إلى ٨٠٠ مجم بالتسريب الوريدي كل ٦ ساعات عند الحاجة',
  'Leaflet: give 400 mg to 800 mg of ibuprofen by IV infusion every 6 hours when needed; the total daily dose must not go above 3200 mg; the 800 mg every 6 hours dose has been studied only for up to 2 days.',
  'نص النشرة: ٤٠٠ إلى ٨٠٠ مجم بالتسريب الوريدي كل ٦ ساعات عند الحاجة، والجرعة اليومية لا تزيد على ٣٢٠٠ مجم، وجرعة ٨٠٠ مجم كل ٦ ساعات دُرست لمدة يومين فقط.',
  'pain_fever','Pain and fever','الألم والحمى','injection','combination',1,'any','draft';

insert into clinical.dose_rule_source (rule_id, publisher, product_title, url, section, quote, dose_summary, agrees, recorded_by)
select r.rule_id, 'EDA leaflet (leaflet bundle)', 'Exprofexir',
  'https://pharmadex.kineticegypt.com/leaflets/leaflet-en-s014-005.json.gz', 'dosage',
  'Analgesia (pain): give 400mg to 800mg of ibuprofen by IV infusion every 6 hours when needed.',
  '400 to 800 mg IV every 6 hours, maximum 3200 mg a day', true,
  'dose-0388: quote cut from the leaflet text and asserted a substring'
from clinical.dose_rule r where r.ingredient_key='ibuprofen_injection_exprofexir';

do $$
declare n int;
begin
  select count(*) into n from clinical.dose_rule r
   where r.ingredient_key='ibuprofen_injection_exprofexir' and r.review_status='draft'
     and not exists (select 1 from clinical.dose_rule_source s where s.rule_id=r.rule_id and s.agrees);
  if n <> 0 then raise exception 'dose-0388: rule without an agreeing source'; end if;
  update clinical.dose_rule r
     set review_status='approved', reviewed_at=now(),
         reviewed_by='Moataz Younes — delegation "اكتب واعتمد مباشرة", wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA, 2026-12-08 08:35:48 EET',
         ingredient_approved_by='Moataz Younes — delegation "اكتب واعتمد مباشرة", wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA, 2026-12-08 08:35:48 EET',
         ingredient_approved_at=now()
   where r.ingredient_key='ibuprofen_injection_exprofexir' and r.review_status='draft';
end $$;

commit;
select rule_id, ingredient_key, fixed_mg_low, fixed_mg_high, max_daily_mg, review_status from clinical.dose_rule where ingredient_key='ibuprofen_injection_exprofexir';
