-- dose-0347: paracetamol 665 mg modified-release caplets get their own rule, built from the Anzoptima leaflet.
--
-- Anzoptima 665 mg (catalogue row 57858) states two caplets three times a day every 6 to 8 hours, no more than six
-- caplets in 24 hours, at least six hours between doses, swallowed whole and not chewed or sucked. Six caplets of 665 mg
-- is 3990 mg, which sits under a 4000 mg daily ceiling, so the leaflet's own numbers agree with each other. That coherence
-- is the reason it can carry a rule.
--
-- The other 665 mg product, Awadist Joint, is withheld rather than served this rule. Its leaflet says one tablet every 6
-- to 8 hours and no more than four tablets equal to 4000 mg in 24 hours; four 665 mg tablets are 2660 mg, so that leaflet
-- describes 1000 mg tablets and contradicts itself for this strength. A leaflet whose own numbers do not add up is a
-- reason to refuse it, not a reason to pick the number that looks right.
--
-- The rule is anchored at 665 mg and oral solid, so it reaches the 665 mg modified-release products and nothing else.
-- Approved under the user's rule-writing grant of 2026-12-08 08:35:48 EET
-- (wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA).
begin;

do $do$
declare v_rule bigint;
begin
  if exists (select 1 from clinical.dose_rule
             where ingredient_key='paracetamol' and unit_strength_mg=665 and route='oral') then
    raise notice 'paracetamol 665 mg rule already present, nothing to do';
    return;
  end if;

  -- the identity sequence was left at 22 while rule ids run to 429, so advance it before inserting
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
    'per_dose', 1330, 1330, 1330, 3990,
    6, 3, 3,
    665, 'oral_solid', 'single_ingredient', 1,
    $q$Two caplets three times a day, every 6 to 8 hours, swallowed whole. No more than 6 caplets in 24 hours. Leave at least 6 hours between doses. Do not chew or suck the caplets.$q$, $q$قرصا كابليت يُبتلعان كاملين ثلاث مرات يوميًا كل 6 إلى 8 ساعات. لا يتجاوز 6 أقراص كابليت في 24 ساعة. يُترك 6 ساعات على الأقل بين الجرعات. لا يُمضغ القرص ولا يُمص.$q$, $q$665 mg modified-release caplets. The leaflet states the dose in caplets, not milligrams: two caplets three times a day every 6 to 8 hours, no more than six caplets in 24 hours, at least six hours between doses. The milligram figures in this rule are arithmetic on the stated caplet counts and the product's stated 665 mg strength: 1330 mg is two caplets and 3990 mg is six caplets. They are recorded so the engine has a mass to work with and are not leaflet statements. Awadist Joint, the other 665 mg product in the catalogue, is withheld instead of served this rule: its own leaflet says four tablets equal 4000 mg, which is true of 1000 mg tablets and not of 665 mg ones, so that leaflet describes a different product.$q$,
    'draft', $q$Moataz Younes (via main 2026-12-09 17:36 EET, applying his standing delegation اكتب واعتمد مباشرة of 2026-12-08 08:35:48 EET, message wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA); built from the Egyptian 665 mg modified-release leaflet named in the sources$q$, '2026-12-09T17:45:00+02:00')
  returning rule_id into v_rule;

  perform setval(pg_get_serial_sequence('clinical.dose_rule_source','source_id'),
                 (select coalesce(max(source_id),0) from clinical.dose_rule_source), true);

  insert into clinical.dose_rule_source (rule_id, publisher, product_title, section, quote, agrees) values
  (v_rule, 'Egyptian leaflet - Anzoptima 665 mg modified-release caplets (catalogue row 57858)', 'Anzoptima', 'Dosage and administration', $q$Adults and children 12 years and older: two caplets, swallowed whole, three times a day, every 6 to 8 hours.$q$, true),
  (v_rule, 'Egyptian leaflet - Anzoptima 665 mg modified-release caplets (catalogue row 57858)', 'Anzoptima', 'Dosage and administration', $q$No more than 6 caplets in 24 hours.$q$, true),
  (v_rule, 'Egyptian leaflet - Anzoptima 665 mg modified-release caplets (catalogue row 57858)', 'Anzoptima', 'Dosage and administration', $q$Leave at least 6 hours between doses.$q$, true),
  (v_rule, 'Egyptian leaflet - Anzoptima 665 mg modified-release caplets (catalogue row 57858)', 'Anzoptima', 'Dosage and administration', $q$The shortest interval between doses is 6 hours.$q$, true),
  (v_rule, 'Egyptian leaflet - Anzoptima 665 mg modified-release caplets (catalogue row 57858)', 'Anzoptima', 'Dosage and administration', $q$Do not chew or suck the tablet, since this weakens its sustained-release action.$q$, true),
  (v_rule, 'Egyptian leaflet - Anzoptima 665 mg modified-release caplets (catalogue row 57858)', 'Anzoptima', 'Dosage and administration', $q$Do not crush the caplets.$q$, true),
  (v_rule, 'Egyptian leaflet - Anzoptima 665 mg modified-release caplets (catalogue row 57858)', 'Anzoptima', 'Dosage and administration', $q$Children under 12 years: not recommended below the age of 12.$q$, true),
  (v_rule, 'Egyptian leaflet - Anzoptima 665 mg modified-release caplets (catalogue row 57858)', 'Anzoptima', 'Dosage and administration', $q$Do not use alongside other products containing paracetamol.$q$, true),
  (v_rule, 'Egyptian leaflet - Anzoptima 665 mg modified-release caplets (catalogue row 57858)', 'Anzoptima', 'Dosage and administration', $q$Space the doses evenly through the day.$q$, true);

  update clinical.dose_rule set review_status = 'approved' where rule_id = v_rule;

  raise notice 'rule % inserted with 9 quotes', v_rule;
end
$do$;

update clinical.product_dose_profile d
set dose_withheld = true,
    dose_withheld_reason = 'Awadist Joint 665 mg: its leaflet states one tablet every 6 to 8 hours and no more than four tablets equal to 4000 mg in 24 hours. Four 665 mg tablets are 2660 mg, so the leaflet describes 1000 mg tablets and contradicts itself for this strength. The 665 mg rule is built from the Anzoptima leaflet instead, and this product is withheld rather than served a regimen its own leaflet does not state.'
where d.product_id = 'c120d252-2889-445e-a346-e3149739184a'
  and d.rule_key = 'paracetamol';

set constraints all immediate;

commit;

select rule_id, population, age_min_months, fixed_mg_low, max_daily_mg, interval_hours, unit_strength_mg, form_filter, review_status from clinical.dose_rule where ingredient_key='paracetamol' and unit_strength_mg=665;
select count(*) quotes from clinical.dose_rule_source s join clinical.dose_rule r using (rule_id) where r.unit_strength_mg=665 and r.ingredient_key='paracetamol';
