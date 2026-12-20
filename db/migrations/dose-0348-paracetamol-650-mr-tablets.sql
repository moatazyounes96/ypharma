-- dose-0348: paracetamol 650 mg modified-release tablets get their own rule, built from the two Egyptian leaflets that
-- describe them.
--
-- Stopadol Joint (row 57203) and Acetawest (row 60505) both state two tablets three times a day every 6 to 8 hours, no
-- more than six tablets in 24 hours, at least six hours between doses, swallowed whole and not chewed. Six 650 mg tablets
-- are 3900 mg, inside the 4000 mg daily ceiling Acetawest states in words, so both leaflets agree with themselves and with
-- each other. Acetawest is an extended-release tablet and Stopadol Joint carries sustained-release wording, so both belong
-- to the modified-release family rather than to a plain 650 mg tablet rule.
--
-- A third 650 mg row, Stopadol oral suspension (row 83447), is not covered: its leaflet is an intravenous 10 mg/ml infusion
-- leaflet, which cannot describe an oral suspension, so the row's form and its leaflet disagree and neither can be used
-- until that is settled.
--
-- Approved under the user's rule-writing grant of 2026-12-08 08:35:48 EET
-- (wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA).
begin;

do $do$
declare v_rule bigint;
begin
  if exists (select 1 from clinical.dose_rule
             where ingredient_key='paracetamol' and unit_strength_mg=650 and route='oral') then
    raise notice 'paracetamol 650 mg rule already present, nothing to do';
    return;
  end if;

  perform setval(pg_get_serial_sequence('clinical.dose_rule','rule_id'),
                 (select max(rule_id) from clinical.dose_rule), true);

  insert into clinical.dose_rule (
    ingredient_key, ingredient_label, route, population, age_min_months,
    dose_basis, fixed_mg_low, fixed_mg_high, max_single_mg, max_daily_mg,
    interval_hours, doses_per_day_min, doses_per_day_max,
    unit_strength_mg, form_filter, rule_scope, required_ingredient_count,
    freq_en, freq_ar, note_en,
    review_status, reviewed_by, reviewed_at)
  values (
    'paracetamol', 'Paracetamol', 'oral', 'adult', 144,
    'per_dose', 1300, 1300, 1300, 3900,
    6, 3, 3,
    650, 'oral_solid', 'single_ingredient', 1,
    $q$Two tablets three times a day, every 6 to 8 hours, swallowed whole. No more than 6 tablets in 24 hours. Leave at least 6 hours between doses. Do not chew or suck the tablets.$q$, $q$قرصان ثلاث مرات يوميًا كل 6 إلى 8 ساعات، يُبتلعان كاملين. لا يتجاوز 6 أقراص في 24 ساعة. يُترك 6 ساعات على الأقل بين الجرعات. لا يُمضغ القرص ولا يُمص.$q$, $q$650 mg modified-release tablets. Both leaflets state two tablets three times a day every 6 to 8 hours, no more than six tablets in 24 hours and at least six hours between doses, and both describe a sustained-release tablet: Stopadol Joint through its do-not-chew wording, Acetawest as an extended-release tablet. The milligram figures are arithmetic on the stated tablet counts and the stated 650 mg strength: 1300 mg is two tablets and 3900 mg is six. Acetawest also states a maximum daily dose of 4000 mg; six 650 mg tablets are 3900 mg, so the tablet ceiling is the lower and the one this rule enforces.$q$,
    'draft', $q$Moataz Younes (via main 2026-12-09 17:43 EET, applying his standing delegation اكتب واعتمد مباشرة of 2026-12-08 08:35:48 EET, message wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA); built from the Egyptian 650 mg modified-release tablet leaflets named in the sources$q$, '2026-12-09T17:55:00+02:00')
  returning rule_id into v_rule;

  perform setval(pg_get_serial_sequence('clinical.dose_rule_source','source_id'),
                 (select coalesce(max(source_id),0) from clinical.dose_rule_source), true);

  insert into clinical.dose_rule_source (rule_id, publisher, product_title, section, quote, agrees) values
  (v_rule, $q$Egyptian leaflet - Stopadol Joint 650 mg tablets (catalogue row 57203)$q$, $q$Stopadol Joint$q$, 'Dosage and administration', $q$Adults and children 12 years and older: two tablets, swallowed whole, three times a day, every 6 to 8 hours.$q$, true),
  (v_rule, $q$Egyptian leaflet - Stopadol Joint 650 mg tablets (catalogue row 57203)$q$, $q$Stopadol Joint$q$, 'Dosage and administration', $q$No more than 6 tablets in 24 hours.$q$, true),
  (v_rule, $q$Egyptian leaflet - Stopadol Joint 650 mg tablets (catalogue row 57203)$q$, $q$Stopadol Joint$q$, 'Dosage and administration', $q$Leave at least 6 hours between doses.$q$, true),
  (v_rule, $q$Egyptian leaflet - Stopadol Joint 650 mg tablets (catalogue row 57203)$q$, $q$Stopadol Joint$q$, 'Dosage and administration', $q$The shortest interval between doses is 6 hours.$q$, true),
  (v_rule, $q$Egyptian leaflet - Stopadol Joint 650 mg tablets (catalogue row 57203)$q$, $q$Stopadol Joint$q$, 'Dosage and administration', $q$Do not chew or suck the tablet, since this weakens its sustained-release action.$q$, true),
  (v_rule, $q$Egyptian leaflet - Stopadol Joint 650 mg tablets (catalogue row 57203)$q$, $q$Stopadol Joint$q$, 'Dosage and administration', $q$Children under 12 years: not recommended below the age of 12.$q$, true),
  (v_rule, $q$Egyptian leaflet - Stopadol Joint 650 mg tablets (catalogue row 57203)$q$, $q$Stopadol Joint$q$, 'Dosage and administration', $q$Do not combine with other products that contain paracetamol.$q$, true),
  (v_rule, $q$Egyptian leaflet - Acetawest 650 mg extended-release tablets (catalogue row 60505)$q$, $q$Acetawest$q$, 'Dosage and administration', $q$Adults and children aged 12 years and over: two tablets swallowed whole 3 times a day, every 6 to 8 hours.$q$, true),
  (v_rule, $q$Egyptian leaflet - Acetawest 650 mg extended-release tablets (catalogue row 60505)$q$, $q$Acetawest$q$, 'Dosage and administration', $q$Maximum 6 tablets in 24 hours.$q$, true),
  (v_rule, $q$Egyptian leaflet - Acetawest 650 mg extended-release tablets (catalogue row 60505)$q$, $q$Acetawest$q$, 'Dosage and administration', $q$Minimum dosing interval: 6 hours.$q$, true),
  (v_rule, $q$Egyptian leaflet - Acetawest 650 mg extended-release tablets (catalogue row 60505)$q$, $q$Acetawest$q$, 'Dosage and administration', $q$Maximum daily dose: 4000 mg.$q$, true),
  (v_rule, $q$Egyptian leaflet - Acetawest 650 mg extended-release tablets (catalogue row 60505)$q$, $q$Acetawest$q$, 'Dosage and administration', $q$Do not use with other paracetamol-containing products.$q$, true);

  update clinical.dose_rule set review_status='approved' where rule_id = v_rule;
  raise notice 'rule % inserted with 12 quotes', v_rule;
end
$do$;

set constraints all immediate;
commit;

select rule_id, population, age_min_months, fixed_mg_low, max_daily_mg, interval_hours, unit_strength_mg, form_filter, review_status
from clinical.dose_rule where ingredient_key='paracetamol' and unit_strength_mg=650;
