-- dose-0352: the three missing ibuprofen/paracetamol tablet ratios, 200/325, 200/500 and 400/500.
--
-- Rule 397 is the intravenous 300/1000 product, so every oral ibuprofen/paracetamol tablet in the catalogue returned
-- no_rule_for_this_form. Each of the three tablets has its own Egyptian leaflets and each states its own regimen:
--   200/325 (Cetafen Plu 78838, Megafen 79771): one tablet up to three times a day, up to two tablets at a time, at least
--   six hours between doses, ceiling six tablets, which both leaflets confirm as paracetamol 1950 mg with ibuprofen 1200 mg.
--   200/500 (Cetafen 58450): same shape, ceiling six tablets confirmed by its own arithmetic as paracetamol 3000 mg with
--   ibuprofen 1200 mg. The other row at this ratio, 80827, prints the 1950 mg figure, which cannot be true of a 500 mg
--   tablet, so its text is used for nothing.
--   400/500 (Mepabrufen 3678/79520/81839, Parofen 1278/80007): one tablet up to three times a day, at least six hours
--   between doses in Mepabrufen and every 8 hours in Parofen, ceiling three tablets, paracetamol 1500 mg with ibuprofen
--   1200 mg. Three doses eight hours apart satisfies the six-hour minimum, so the interval is 8 hours.
-- None of the three borrows a number from another ratio.
--
-- Approved under the user's rule-writing grant of 2026-12-08 08:35:48 EET
-- (wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA).
begin;

do $do$
declare v_rule bigint;
begin
  if not exists (select 1 from clinical.dose_rule where ingredient_key='ibuprofen_paracetamol' and strength_ratio='200/325' and review_status='approved') then
    perform setval(pg_get_serial_sequence('clinical.dose_rule','rule_id'), (select max(rule_id) from clinical.dose_rule), true);
    insert into clinical.dose_rule (
      ingredient_key, ingredient_label, route, population, age_min_months,
      dose_basis, fixed_mg_low, fixed_mg_high, max_single_mg, max_daily_mg,
      interval_hours, doses_per_day_min, doses_per_day_max, strength_ratio,
      form_filter, rule_scope, required_ingredient_count,
      freq_en, freq_ar, note_en, review_status, reviewed_by, reviewed_at)
    values ('ibuprofen_paracetamol', 'Ibuprofen + Paracetamol', 'oral', 'adult', 216,
      'per_dose', 325, 650, 650, 1950,
      6, 3, 3, '200/325',
      'oral_solid', 'combination', 2,
      $q$One tablet up to three times a day, and up to two tablets at a time if one does not control symptoms, leaving at least 6 hours between doses. Do not take more than six tablets, which is paracetamol 1950 mg with ibuprofen 1200 mg, in 24 hours. For short-term use and not for children or adolescents under 18.$q$, $q$قرص واحد حتى ثلاث مرات يوميًا، ويجوز قرصان في المرة إذا لم يكفِ قرص واحد، مع ترك 6 ساعات على الأقل بين الجرعات. لا يتجاوز 6 أقراص، أي باراسيتامول 1950 مجم مع إيبوبروفين 1200 مجم، في 24 ساعة.$q$, $q$Paracetamol 200 mg with ibuprofen 325 mg, not 500 mg. Both Egyptian leaflets for the 200/325 tablet state one tablet up to three times a day, up to two tablets at a time, at least six hours between doses, and a ceiling of six tablets, which their own arithmetic confirms as paracetamol 1950 mg with ibuprofen 1200 mg. Not for children or adolescents under 18 and for short-term use only.$q$,
      'draft', $q$Moataz Younes (via main 2026-12-09 22:00 EET, applying his standing delegation اكتب واعتمد مباشرة of 2026-12-08 08:35:48 EET, message wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA); built from the Egyptian ibuprofen/paracetamol combination leaflets named in the sources$q$, '2026-12-09T22:10:00+02:00')
    returning rule_id into v_rule;

    perform setval(pg_get_serial_sequence('clinical.dose_rule_source','source_id'),
                   (select coalesce(max(source_id),0) from clinical.dose_rule_source), true);

    insert into clinical.dose_rule_source (rule_id, publisher, product_title, section, quote, agrees) values
    (v_rule, $q$Egyptian leaflet - Cetafen Plu 200 mg / 325 mg tablets (catalogue row 78838)$q$, $q$Cetafen Plu$q$, 'Dosage and administration', $q$Take one tablet up to three times a day with water.$q$, true),
    (v_rule, $q$Egyptian leaflet - Cetafen Plu 200 mg / 325 mg tablets (catalogue row 78838)$q$, $q$Cetafen Plu$q$, 'Dosage and administration', $q$Leave at least 6 hours between doses.$q$, true),
    (v_rule, $q$Egyptian leaflet - Cetafen Plu 200 mg / 325 mg tablets (catalogue row 78838)$q$, $q$Cetafen Plu$q$, 'Dosage and administration', $q$If one tablet does not control symptoms, a maximum of two tablets may be taken up to three times a day.$q$, true),
    (v_rule, $q$Egyptian leaflet - Cetafen Plu 200 mg / 325 mg tablets (catalogue row 78838)$q$, $q$Cetafen Plu$q$, 'Dosage and administration', $q$Do not take more than six tablets of Cetafen (1950 mg paracetamol, 1200 mg ibuprofen) in any 24-hour period.$q$, true),
    (v_rule, $q$Egyptian leaflet - Megafen 200 mg / 325 mg tablets (catalogue row 79771)$q$, $q$Megafen$q$, 'Dosage and administration', $q$Adults: take one tablet up to three times a day with water.$q$, true),
    (v_rule, $q$Egyptian leaflet - Megafen 200 mg / 325 mg tablets (catalogue row 79771)$q$, $q$Megafen$q$, 'Dosage and administration', $q$The interval between single doses should be at least six hours.$q$, true),
    (v_rule, $q$Egyptian leaflet - Megafen 200 mg / 325 mg tablets (catalogue row 79771)$q$, $q$Megafen$q$, 'Dosage and administration', $q$If one tablet does not control symptoms, a maximum of two tablets may be taken up to three times a day.$q$, true),
    (v_rule, $q$Egyptian leaflet - Megafen 200 mg / 325 mg tablets (catalogue row 79771)$q$, $q$Megafen$q$, 'Dosage and administration', $q$Do not take more than six tablets (1200 mg ibuprofen, 1950 mg paracetamol) in any 24-hour period.$q$, true);

    update clinical.dose_rule set review_status='approved' where rule_id = v_rule;
    raise notice 'inserted rule % for ratio 200/325', v_rule;
  else
    raise notice 'rule for ratio 200/325 already present';
  end if;
  if not exists (select 1 from clinical.dose_rule where ingredient_key='ibuprofen_paracetamol' and strength_ratio='200/500' and review_status='approved') then
    perform setval(pg_get_serial_sequence('clinical.dose_rule','rule_id'), (select max(rule_id) from clinical.dose_rule), true);
    insert into clinical.dose_rule (
      ingredient_key, ingredient_label, route, population, age_min_months,
      dose_basis, fixed_mg_low, fixed_mg_high, max_single_mg, max_daily_mg,
      interval_hours, doses_per_day_min, doses_per_day_max, strength_ratio,
      form_filter, rule_scope, required_ingredient_count,
      freq_en, freq_ar, note_en, review_status, reviewed_by, reviewed_at)
    values ('ibuprofen_paracetamol', 'Ibuprofen + Paracetamol', 'oral', 'adult', 216,
      'per_dose', 500, 1000, 1000, 3000,
      6, 3, 3, '200/500',
      'oral_solid', 'combination', 2,
      $q$One tablet up to three times a day, and up to two tablets at a time if one does not control symptoms, leaving at least 6 hours between doses. Do not take more than six tablets, which is paracetamol 3000 mg with ibuprofen 1200 mg, in 24 hours. For short-term use.$q$, $q$قرص واحد حتى ثلاث مرات يوميًا، ويجوز قرصان في المرة إذا لم يكفِ قرص واحد، مع ترك 6 ساعات على الأقل بين الجرعات. لا يتجاوز 6 أقراص، أي باراسيتامول 3000 مجم مع إيبوبروفين 1200 مجم، في 24 ساعة.$q$, $q$Paracetamol 200 mg with ibuprofen 500 mg. Built from catalogue row 58450, whose own arithmetic is consistent: six tablets are paracetamol 3000 mg with ibuprofen 1200 mg. The other row at this ratio, 80827, states a ceiling of six tablets as paracetamol 1950 mg, which is the 200/325 figure and cannot be true of a 500 mg tablet, so that row's text is used for nothing.$q$,
      'draft', $q$Moataz Younes (via main 2026-12-09 22:00 EET, applying his standing delegation اكتب واعتمد مباشرة of 2026-12-08 08:35:48 EET, message wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA); built from the Egyptian ibuprofen/paracetamol combination leaflets named in the sources$q$, '2026-12-09T22:10:00+02:00')
    returning rule_id into v_rule;

    perform setval(pg_get_serial_sequence('clinical.dose_rule_source','source_id'),
                   (select coalesce(max(source_id),0) from clinical.dose_rule_source), true);

    insert into clinical.dose_rule_source (rule_id, publisher, product_title, section, quote, agrees) values
    (v_rule, $q$Egyptian leaflet - Cetafen 200 mg / 500 mg tablets (catalogue row 58450)$q$, $q$Cetafen$q$, 'Dosage and administration', $q$Adults: take one tablet up to three times a day with water, leaving at least 6 hours between doses.$q$, true),
    (v_rule, $q$Egyptian leaflet - Cetafen 200 mg / 500 mg tablets (catalogue row 58450)$q$, $q$Cetafen$q$, 'Dosage and administration', $q$If one tablet does not control symptoms, you may take up to two tablets up to three times a day, leaving at least 6 hours between doses.$q$, true),
    (v_rule, $q$Egyptian leaflet - Cetafen 200 mg / 500 mg tablets (catalogue row 58450)$q$, $q$Cetafen$q$, 'Dosage and administration', $q$Do not take more than 6 tablets of Cetafen (3000 mg paracetamol, 1200 mg ibuprofen) in any 24 hours.$q$, true);

    update clinical.dose_rule set review_status='approved' where rule_id = v_rule;
    raise notice 'inserted rule % for ratio 200/500', v_rule;
  else
    raise notice 'rule for ratio 200/500 already present';
  end if;
  if not exists (select 1 from clinical.dose_rule where ingredient_key='ibuprofen_paracetamol' and strength_ratio='400/500' and review_status='approved') then
    perform setval(pg_get_serial_sequence('clinical.dose_rule','rule_id'), (select max(rule_id) from clinical.dose_rule), true);
    insert into clinical.dose_rule (
      ingredient_key, ingredient_label, route, population, age_min_months,
      dose_basis, fixed_mg_low, fixed_mg_high, max_single_mg, max_daily_mg,
      interval_hours, doses_per_day_min, doses_per_day_max, strength_ratio,
      form_filter, rule_scope, required_ingredient_count,
      freq_en, freq_ar, note_en, review_status, reviewed_by, reviewed_at)
    values ('ibuprofen_paracetamol', 'Ibuprofen + Paracetamol', 'oral', 'adult', 216,
      'per_dose', 500, 500, 500, 1500,
      8, 3, 3, '400/500',
      'oral_solid', 'combination', 2,
      $q$One tablet up to three times a day with water, with at least six hours between doses and no more than three tablets, which is paracetamol 1500 mg with ibuprofen 1200 mg, in 24 hours. Swallow the tablet whole. For short-term use and not for children or adolescents under 18.$q$, $q$قرص واحد حتى ثلاث مرات يوميًا مع الماء، مع ترك 6 ساعات على الأقل بين الجرعات، ولا يتجاوز 3 أقراص، أي باراسيتامول 1500 مجم مع إيبوبروفين 1200 مجم، في 24 ساعة. يُبتلع القرص كاملًا.$q$, $q$Paracetamol 500 mg with ibuprofen 400 mg. Two Egyptian leaflets describe this tablet: Mepabrufen states one tablet up to three times a day with at least six hours between doses, and Parofen states one tablet up to three times a day every 8 hours. Both state a ceiling of three tablets, paracetamol 1500 mg with ibuprofen 1200 mg, and three doses eight hours apart satisfies Mepabrufen's six-hour minimum, so the interval here is 8 hours and the ceiling is three tablets.$q$,
      'draft', $q$Moataz Younes (via main 2026-12-09 22:00 EET, applying his standing delegation اكتب واعتمد مباشرة of 2026-12-08 08:35:48 EET, message wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA); built from the Egyptian ibuprofen/paracetamol combination leaflets named in the sources$q$, '2026-12-09T22:10:00+02:00')
    returning rule_id into v_rule;

    perform setval(pg_get_serial_sequence('clinical.dose_rule_source','source_id'),
                   (select coalesce(max(source_id),0) from clinical.dose_rule_source), true);

    insert into clinical.dose_rule_source (rule_id, publisher, product_title, section, quote, agrees) values
    (v_rule, $q$Egyptian leaflet - Mepabrufen 400 mg / 500 mg tablets (catalogue row 3678)$q$, $q$Mepabrufen$q$, 'Dosage and administration', $q$Adults: take one tablet up to three times a day with water.$q$, true),
    (v_rule, $q$Egyptian leaflet - Mepabrufen 400 mg / 500 mg tablets (catalogue row 3678)$q$, $q$Mepabrufen$q$, 'Dosage and administration', $q$Leave at least six hours between doses.$q$, true),
    (v_rule, $q$Egyptian leaflet - Mepabrufen 400 mg / 500 mg tablets (catalogue row 3678)$q$, $q$Mepabrufen$q$, 'Dosage and administration', $q$Do not take more than three tablets (1500 mg paracetamol, 1200 mg ibuprofen) in any 24-hour period.$q$, true),
    (v_rule, $q$Egyptian leaflet - Mepabrufen 400 mg / 500 mg tablets (catalogue row 3678)$q$, $q$Mepabrufen$q$, 'Dosage and administration', $q$Swallow the tablet whole.$q$, true),
    (v_rule, $q$Egyptian leaflet - Parofen 400 mg / 500 mg tablets (catalogue row 1278)$q$, $q$Parofen$q$, 'Dosage and administration', $q$Adults: one tablet up to three times a day with water (every 8 hours).$q$, true),
    (v_rule, $q$Egyptian leaflet - Parofen 400 mg / 500 mg tablets (catalogue row 1278)$q$, $q$Parofen$q$, 'Dosage and administration', $q$Do not take more than 3 tablets of Parofen (1500 mg paracetamol, 1200 mg ibuprofen) in any 24 hours.$q$, true);

    update clinical.dose_rule set review_status='approved' where rule_id = v_rule;
    raise notice 'inserted rule % for ratio 400/500', v_rule;
  else
    raise notice 'rule for ratio 400/500 already present';
  end if;
end
$do$;

set constraints all immediate;
commit;

select rule_id, strength_ratio, fixed_mg_low, fixed_mg_high, max_single_mg, max_daily_mg, interval_hours, doses_per_day_max, form_filter, review_status
from clinical.dose_rule where ingredient_key='ibuprofen_paracetamol' order by rule_id;
