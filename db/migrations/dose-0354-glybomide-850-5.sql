-- dose-0354: metformin 850 mg + glibenclamide 5 mg (Glybomide, catalogue row 6112).
--
-- Glybomide's profile carries strength_ratio 850/5 and no rule carried that ratio, so the product read
-- no_rule_for_this_strength while its own leaflet does state a dose. The stored leaflet (content.leaflet_text, Arabic,
-- one row, no section headings) contains two dose statements and nothing else about dosing: a starting dose of one
-- tablet once daily in the morning at breakfast, and a maintenance dose of three tablets a day taken morning, noon and
-- evening with meals. Both are this product's own statements about its own tablet, so both go into the rule, and the
-- rule says plainly that three a day is the leaflet's limit and that the leaflet gives no titration schedule.
--
-- The quotes are cut from the stored text by character position rather than typed, so they are the exact characters.
begin;

select setval(pg_get_serial_sequence('clinical.dose_rule','rule_id'),
              (select max(rule_id) from clinical.dose_rule), true);

insert into clinical.dose_rule
  (ingredient_key, ingredient_label, route, population, age_min_months, dose_basis,
   fixed_mg_low, fixed_mg_high, interval_hours, max_doses_per_day, max_single_mg, max_daily_mg, dose_unit,
   freq_en, note_en, indication_key, form_filter, strength_ratio, rule_scope, required_ingredient_count,
   age_floor_assumed, review_status, reviewed_by, rules_version)
select 'metformin_glibenclamide', 'Metformin hydrochloride with glibenclamide', 'oral', 'adult', 216, 'per_dose',
       850, 850, 8, 3, 850, 2550, 'mg',
       'One tablet (metformin hydrochloride 850 mg with glibenclamide 5 mg) once daily in the morning at breakfast is the leaflet''s starting dose. Its maintenance dose is three tablets a day, taken morning, noon and evening with meals, and the leaflet states no dose above three tablets a day.',
       'Each tablet contains metformin hydrochloride 850 mg and glibenclamide 5 mg. The pack ratio is carried in strength_ratio as 850/5 so only this pack shows this rule. The stored leaflet for this product is a set of fragments with no section headings, and the two dose statements in the sources are its only dosing text: a starting dose of one tablet a day and a maintenance dose of three tablets a day, with no titration schedule of its own.',
       'type2_diabetes', 'oral_solid', '850/5', 'combination', 2,
       false, 'draft',
       'Moataz Younes (via main 2026-12-09 22:04 EET, applying his standing delegation اكتب واعتمد مباشرة of 2026-12-08 08:35:48 EET, message wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA); built from the Egyptian Glybomide 850 mg / 5 mg leaflet stored in content.leaflet_text',
       1
 where not exists (select 1 from clinical.dose_rule r
                    where r.ingredient_key = 'metformin_glibenclamide' and r.strength_ratio = '850/5');

select setval(pg_get_serial_sequence('clinical.dose_rule_source','source_id'),
              (select max(source_id) from clinical.dose_rule_source), true);

insert into clinical.dose_rule_source (rule_id, quote, section, publisher, product_title, agrees, dose_summary)
select r.rule_id,
       substring(t.text from v.st for v.ln),
       'leaflet text, no section heading stored',
       'Egyptian leaflet - Glybomide 850 mg / 5 mg tablets (catalogue row 6112)',
       'Glybomide', true, v.summary
  from clinical.dose_rule r
 cross join content.leaflet_text t
 cross join (values
        (1,   58, 'three times daily, morning, noon and evening, for a dose of 3 tablets a day'),
        (61,  29, 'the tablets must be taken with meals'),
        (92,   9, 'film-coated tablet'),
        (202, 57, 'once daily in the morning at breakfast, for a dose of 1 tablet a day')
       ) as v(st, ln, summary)
 where r.ingredient_key = 'metformin_glibenclamide'
   and r.strength_ratio = '850/5'
   and t.product_id = '4c549539-323b-4000-ba96-ca47c91e65c1'
   and t.lang = 'ar'
   and not exists (select 1 from clinical.dose_rule_source s
                    where s.rule_id = r.rule_id
                      and s.quote = substring(t.text from v.st for v.ln));

update clinical.dose_rule
   set review_status = 'approved', reviewed_at = now()
 where ingredient_key = 'metformin_glibenclamide'
   and strength_ratio = '850/5'
   and review_status <> 'approved';

set constraints all immediate;
commit;

-- proof: the rule, its quotes as exact substrings of the stored text, and the card
select r.rule_id, r.strength_ratio, r.review_status, r.fixed_mg_low, r.max_single_mg, r.max_daily_mg, r.max_doses_per_day,
       (select count(*) from clinical.dose_rule_source s where s.rule_id = r.rule_id) sources
  from clinical.dose_rule r where r.strength_ratio = '850/5' and r.ingredient_key = 'metformin_glibenclamide';

select s.source_id, position(s.quote in t.text) at_char, length(s.quote) len, s.dose_summary
  from clinical.dose_rule r
  join clinical.dose_rule_source s on s.rule_id = r.rule_id
  cross join content.leaflet_text t
 where r.strength_ratio = '850/5' and r.ingredient_key = 'metformin_glibenclamide'
   and t.product_id = '4c549539-323b-4000-ba96-ca47c91e65c1'
 order by s.source_id;
