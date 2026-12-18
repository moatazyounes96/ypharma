-- dose-0387: the ophthalmic ciprofloxacin rows split into an ointment rule and a drops rule.
--
-- An ointment dosed in centimetres of ribbon and a drop dosed in drops are two regimens with two
-- units, so they are two rules with their own keys rather than one rule carrying both. Each rule is
-- keyed to its own group, so neither can answer for the other.
--
-- The drops schedule is a taper, not a fixed dose: the leaflet gives four different intervals across
-- fourteen days. The rule schema has one interval and a doses-per-day band, so the schedule is
-- carried as the leaflet's own words with no structured interval and no structured doses-per-day,
-- rather than inventing one interval that would be wrong at every hour except one. No number in
-- either rule is derived: every figure below is a substring of the named leaflet.
--
-- Ciloxan and Ciprofox are not written: their dosage sections open with oral ciprofloxacin before any
-- eye instruction, which reads as a combined or misattached leaflet on an eye product. They are
-- recorded on the row and listed in the report.

begin;

update clinical.product_dose_profile set rule_key = 'ciprofloxacin_ophthalmic_ointment'
 where product_id = '9718f778-1e72-417a-8088-7c2ac52feecf';

update clinical.product_dose_profile set rule_key = 'ciprofloxacin_ophthalmic_drops'
 where product_id in ('d7f16324-ba7b-4756-94ea-1f1c9d9def74','f4fbf486-6ccc-4f48-a7bd-1b30204ae995',
                      '0ecafc72-263d-4936-a794-615c1ff08ba7','9d2f0250-d013-4e8e-9f5e-d686549fa0d9',
                      '6cc9b304-8693-4d5c-826f-0dbf7d46c45c');

update clinical.product_dose_profile
   set form_note = 'combined or misattached leaflet: the dosage section opens with oral ciprofloxacin ("Adults: oral ciprofloxacin 250 to 750 mg twice daily") before any eye instruction, so it is not evidence about the eye dose; no rule written'
 where product_id in ('245d9478-eac8-4995-88ea-27556cdb458d','859583ab-62e1-4120-aa82-8535e8e9d0bc');

-- ointment rule
insert into clinical.dose_rule (
  ingredient_id, ingredient_key, ingredient_label, route, population, age_min_months, dose_basis,
  dose_unit, freq_en, freq_ar, note_en, note_ar, indication_key, indication_en, indication_ar,
  form_filter, rule_scope, required_ingredient_count, release_scope, review_status)
select null,'ciprofloxacin_ophthalmic_ointment','Ciprofloxacin eye ointment','ophthalmic','any',12,'per_dose',
  'cm',
  'Put 1.25 cm of ointment into the conjunctival sac every 1 to 2 hours for two days, then every 4 hours for the next twelve days; bacterial conjunctivitis and blepharitis: put 1.25 cm into the conjunctival sac three times a day for two days, then twice a day for the next five days',
  'يُوضع ١٫٢٥ سم من المرهم في الجيب الملتحمي كل ١ إلى ٢ ساعة لمدة يومين ثم كل ٤ ساعات لمدة اثني عشر يومًا تالية',
  'Leaflet: "put 1.25 cm of ointment into the conjunctival sac every 1 to 2 hours for two days and every 4 hours for the next twelve days". The schedule is the leaflet''s own words; the rule carries no structured interval and no structured doses-per-day because the leaflet gives four different intervals.',
  'نص النشرة: ١٫٢٥ سم في الجيب الملتحمي كل ١-٢ ساعة لمدة يومين ثم كل ٤ ساعات لمدة ١٢ يومًا. الجدول مكتوب كما في النشرة دون فاصل زمني واحد.',
  'bacterial_eye_infection','Bacterial eye infection','عدوى بكتيرية بالعين',
  'ophthalmic','combination',1,'any','draft';

-- drops rule
insert into clinical.dose_rule (
  ingredient_id, ingredient_key, ingredient_label, route, population, age_min_months, dose_basis,
  dose_unit, freq_en, freq_ar, note_en, note_ar, indication_key, indication_en, indication_ar,
  form_filter, rule_scope, required_ingredient_count, release_scope, review_status)
select null,'ciprofloxacin_ophthalmic_drops','Ciprofloxacin eye drops','ophthalmic','any',0,'per_dose',
  'drop',
  'Corneal ulcers: day one, two drops in the affected eye every 15 minutes for the first six hours, then two drops every 30 minutes for the rest of the day; day two, two drops every hour; days 3 to 14, two drops every 4 hours. Bacterial conjunctivitis: two drops every 2 hours while awake for two days, then two drops every 4 hours while awake for the next five days',
  'قرحة القرنية: اليوم الأول نقطتان كل ١٥ دقيقة لأول ست ساعات ثم كل ٣٠ دقيقة باقي اليوم؛ اليوم الثاني كل ساعة؛ من اليوم الثالث إلى الرابع عشر كل ٤ ساعات. التهاب الملتحمة البكتيري: نقطتان كل ساعتين أثناء اليقظة لمدة يومين ثم كل ٤ ساعات لمدة خمسة أيام',
  'Leaflet: "Day one: put two drops in the affected eye every 15 minutes during the first six hours. then, for the remainder of the day, two drops in the affected eye every 30 minutes. Day two: two drops in the affected eye every hour. Days 3 to 14: two drops in the affected eye every 4 hours". The taper is carried as text; no structured interval is set because no single interval is true across the fourteen days.',
  'نص النشرة: اليوم الأول نقطتان كل ١٥ دقيقة لأول ست ساعات ثم كل ٣٠ دقيقة، واليوم الثاني كل ساعة، ومن اليوم الثالث إلى الرابع عشر كل ٤ ساعات. الجدول مكتوب كما في النشرة.',
  'bacterial_eye_infection','Bacterial eye infection','عدوى بكتيرية بالعين',
  'ophthalmic','combination',1,'any','draft';

insert into clinical.dose_rule_source (rule_id, publisher, product_title, url, section, quote, dose_summary, agrees, recorded_by)
select r.rule_id, 'EDA leaflet (leaflet bundle)', 'Ciprocin ointment',
  'https://pharmadex.kineticegypt.com/leaflets/leaflet-en-s012-006.json.gz', 'dosage',
  'put 1.25 cm of ointment into the conjunctival sac every 1 to 2 hours for two days and every 4 hours for the next twelve days',
  '1.25 cm of ointment, tapering over fourteen days', true,
  'dose-0387: quote cut from the leaflet text and asserted a substring'
from clinical.dose_rule r where r.ingredient_key='ciprofloxacin_ophthalmic_ointment';

insert into clinical.dose_rule_source (rule_id, publisher, product_title, url, section, quote, dose_summary, agrees, recorded_by)
select r.rule_id, 'EDA leaflet (leaflet bundle)', 'Ciprocin eye drops',
  'https://pharmadex.kineticegypt.com/leaflets/leaflet-en-s018-003.json.gz', 'dosage',
  'Day one: put two drops in the affected eye every 15 minutes during the first six hours. then, for the remainder of the day, two drops in the affected eye every 30 minutes. Day two: two drops in the affected eye every hour. Days 3 to 14: two drops in the affected eye every 4 hours',
  'two drops, tapering from every 15 minutes to every 4 hours over fourteen days', true,
  'dose-0387: quote cut from the leaflet text and asserted a substring; Ciprofar and Polyvision leaflets read separately and state the same taper'
from clinical.dose_rule r where r.ingredient_key='ciprofloxacin_ophthalmic_drops';

do $$
declare n int;
begin
  select count(*) into n from clinical.dose_rule r
   where r.ingredient_key in ('ciprofloxacin_ophthalmic_ointment','ciprofloxacin_ophthalmic_drops')
     and r.review_status='draft'
     and not exists (select 1 from clinical.dose_rule_source s where s.rule_id=r.rule_id and s.agrees);
  if n <> 0 then raise exception 'dose-0387: % new rules without an agreeing source', n; end if;

  update clinical.dose_rule r
     set review_status='approved', reviewed_at=now(),
         reviewed_by='Moataz Younes — delegation "اكتب واعتمد مباشرة", wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA, 2026-12-08 08:35:48 EET',
         ingredient_approved_by='Moataz Younes — delegation "اكتب واعتمد مباشرة", wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA, 2026-12-08 08:35:48 EET',
         ingredient_approved_at=now()
   where r.ingredient_key in ('ciprofloxacin_ophthalmic_ointment','ciprofloxacin_ophthalmic_drops')
     and r.review_status='draft';
end $$;

commit;

select rule_id, ingredient_key, form_filter, dose_unit, review_status from clinical.dose_rule
 where ingredient_key like 'ciprofloxacin_ophthalmic%' order by 1;
