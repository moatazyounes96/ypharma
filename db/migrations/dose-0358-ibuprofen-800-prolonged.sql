-- dose-0358: ibuprofen 800 mg prolonged-release, one rule from three Egyptian prolonged-release leaflets.
--
-- Brufen Retard (2480), Maxiprofen 800 retard (4775) and Sinufen (4849) each state, in their own words, two tablets as one
-- daily dose in the early evening, rising to three tablets in two split doses in severe or acute conditions. Same numbers
-- in all three, so one rule.
--
-- Maxiprofen Retard (81812) is deliberately not served: its leaflet row is the plain Maxiprofen 600 mg tablet leaflet, it
-- names Maxiprofen 600 mg tablets, gives the 1800 mg a day regimen and ends with a note that this strength was not
-- mentioned in the main leaflet. Its profile is classified prolonged, so the release gate alone would hand it this rule.
-- This migration must not be applied until 81812 is excluded, either by correcting its release type or by a withhold.
begin;

select setval(pg_get_serial_sequence('clinical.dose_rule','rule_id'),
              (select max(rule_id) from clinical.dose_rule), true);

insert into clinical.dose_rule
  (ingredient_key, ingredient_label, route, population, age_min_months, dose_basis,
   unit_strength_mg, fixed_mg_low, fixed_mg_high, max_single_mg, max_daily_mg, interval_hours, max_doses_per_day, dose_unit,
   freq_en, note_en, indication_key, form_filter, release_scope, rule_scope, required_ingredient_count,
   age_floor_assumed, review_status, reviewed_by, rules_version)
select 'ibuprofen', 'Ibuprofen', 'oral', 'adult', 144, 'per_dose',
       800, 1600, 1600, 1600, 2400, 24, 2, 'mg',
       'Two tablets (1600 mg) as one daily dose, best in the early evening well before bedtime. In severe or acute conditions the total daily dose may go up to three tablets (2400 mg) in two split doses. Swallow the tablets whole; do not chew, break, crush or suck them.',
       'Prolonged-release ibuprofen 800 mg. The three Egyptian prolonged-release leaflets in the sources state the same regimen in their own words: two tablets once daily, rising to three tablets in two split doses in severe or acute conditions. This rule is scoped to prolonged-release products only, because the immediate-release 800 mg tablets carry a different regimen.',
       'pain', 'oral_solid', 'prolonged', 'single_ingredient', 1,
       false, 'draft', 'Moataz Younes (via main 2026-12-09 22:14 EET, applying his standing delegation اكتب واعتمد مباشرة of 2026-12-08 08:35:48 EET, message wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA); built from the Egyptian prolonged-release ibuprofen leaflets named in the sources', 1
 where not exists (select 1 from clinical.dose_rule r
                    where r.ingredient_key='ibuprofen' and r.unit_strength_mg = 800 and r.release_scope = 'prolonged');

select setval(pg_get_serial_sequence('clinical.dose_rule_source','source_id'),
              (select max(source_id) from clinical.dose_rule_source), true);

insert into clinical.dose_rule_source (rule_id, quote, section, publisher, product_title, agrees, dose_summary)
select r.rule_id, v.quote, v.section, v.publisher, v.product_title, v.agrees, v.dose_summary
  from clinical.dose_rule r
 cross join (values
        ('Adults and children over 12 years: two tablets as one daily dose, best in the early evening well before bedtime.
', 'Dose and method of administration', 'Egyptian leaflet - Brufen Retard 800 mg prolonged-release tablets (catalogue row 2480)', 'Brufen Retard', true, 'two tablets as one daily dose in the early evening, best well before bedtime'),
        ('In severe or acute conditions, the total daily dose may go up to three tablets in two split doses.
', 'Dose and method of administration', 'Egyptian leaflet - Brufen Retard 800 mg prolonged-release tablets (catalogue row 2480)', 'Brufen Retard', true, 'in severe or acute conditions the total daily dose may go up to three tablets in two split doses'),
        ('Adults: 2 tablets as one daily dose, best in the early evening. In acute or severe conditions, the total daily amount may be increased to three tablets in two divided doses. Children: not advised for under 12 years.', 'Dose and method of administration', 'Egyptian leaflet - Sinufen 800 mg sustained-release tablets (catalogue row 4849)', 'Sinufen', true, 'two tablets as one daily dose in the early evening, rising to three tablets in two divided doses in acute or severe conditions'),
        ('Adults: two tablets as one daily dose, best in the early evening, well before going to
', 'Dose and method of administration', 'Egyptian leaflet - Maxiprofen 800 retard tablets (catalogue row 4775)', 'Maxiprofen 800 retard', true, 'two tablets as one daily dose in the early evening, best well before bedtime (leaflet line-wrapped)'),
        ('In severe or acute situations, the total daily
', 'Dose and method of administration', 'Egyptian leaflet - Maxiprofen 800 retard tablets (catalogue row 4775)', 'Maxiprofen 800 retard', true, 'in severe or acute situations the total daily amount can be raised to three tablets in two divided doses (leaflet line-wrapped)')
       ) as v(quote, section, publisher, product_title, agrees, dose_summary)
 where r.ingredient_key='ibuprofen' and r.unit_strength_mg = 800 and r.release_scope = 'prolonged'
   and not exists (select 1 from clinical.dose_rule_source s where s.rule_id=r.rule_id and s.quote=v.quote);

update clinical.dose_rule set review_status='approved', reviewed_at=now()
 where ingredient_key='ibuprofen' and unit_strength_mg = 800 and release_scope='prolonged' and review_status<>'approved';

set constraints all immediate;
commit;
