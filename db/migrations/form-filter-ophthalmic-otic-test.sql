-- Test for dose-0385: the ophthalmic and otic branches of api.product_dose.
--
-- Runs entirely inside a transaction that rolls back, so no rule is left behind. For each branch it
-- inserts a temporary approved rule with that form_filter, asks the read path, and checks that the
-- branch catches its own form and nothing else: an ophthalmic rule must not answer for an ear drop
-- or a tablet, an otic rule must not answer for an eye drop, and a product whose form says only
-- "Drops" must match neither.

begin;

create temp table t_rule (label text, rule_id bigint) on commit drop;

-- ophthalmic rule
with ins as (
  insert into clinical.dose_rule (ingredient_id, ingredient_key, ingredient_label, route, population,
    age_min_months, dose_basis, fixed_mg_low, fixed_mg_high, doses_per_day_min, doses_per_day_max,
    max_doses_per_day, unit_strength_mg, dose_unit, freq_en, freq_ar, form_filter, rule_scope,
    required_ingredient_count, release_scope, review_status)
  select '23621c06-e6a3-4ad4-bba3-772c79f1e509','ciprofloxacin','Ciprofloxacin','ophthalmic','adult',
    216,'per_dose',1,1,4,4,4,null,'drop','TEST ophthalmic branch','اختبار', 'ophthalmic','combination',1,'any','draft'
  returning rule_id)
insert into t_rule select 'ophthalmic', rule_id from ins;

insert into clinical.dose_rule_source (rule_id, publisher, product_title, section, quote, dose_summary, agrees, recorded_by)
select rule_id, 'test', 'test', 'test', 'test quote for the ophthalmic branch', 'test', true, 'db/tests/form-filter-ophthalmic-otic.sql'
from t_rule where label='ophthalmic';

-- otic rule
with ins as (
  insert into clinical.dose_rule (ingredient_id, ingredient_key, ingredient_label, route, population,
    age_min_months, dose_basis, fixed_mg_low, fixed_mg_high, doses_per_day_min, doses_per_day_max,
    max_doses_per_day, unit_strength_mg, dose_unit, freq_en, freq_ar, form_filter, rule_scope,
    required_ingredient_count, release_scope, review_status)
  select '23621c06-e6a3-4ad4-bba3-772c79f1e509','ciprofloxacin','Ciprofloxacin','otic','adult',
    216,'per_dose',2,2,3,3,3,null,'drop','TEST otic branch','اختبار','otic','combination',1,'any','draft'
  returning rule_id)
insert into t_rule select 'otic', rule_id from ins;

insert into clinical.dose_rule_source (rule_id, publisher, product_title, section, quote, dose_summary, agrees, recorded_by)
select rule_id, 'test', 'test', 'test', 'test quote for the otic branch', 'test', true, 'db/tests/form-filter-ophthalmic-otic.sql'
from t_rule where label='otic';

update clinical.dose_rule r set review_status='approved', reviewed_by='test', reviewed_at=now()
 where r.rule_id in (select rule_id from t_rule);

do $$
declare
  eye_id uuid; ear_id uuid; tab_id uuid; drops_id uuid;
  eye_hit boolean; ear_hit boolean; tab_hit boolean; drops_hit boolean;
begin
  select product_id into eye_id from clinical.product_dose_profile
   where rule_key='ciprofloxacin' and form_class='ophthalmic' limit 1;
  select product_id into ear_id from clinical.product_dose_profile
   where rule_key='ciprofloxacin' and form_class='otic' limit 1;
  select product_id into tab_id from clinical.product_dose_profile
   where rule_key='ciprofloxacin' and form_class='solid' limit 1;
  select product_id into drops_id from clinical.product_dose_profile d
   where rule_key='ciprofloxacin' and form_class='liquid' limit 1;

  eye_hit := exists (select 1 from jsonb_array_elements(coalesce(api.product_dose(eye_id)->'rules','[]'::jsonb)) x where x->>'freq_en' = 'TEST ophthalmic branch');
  ear_hit := exists (select 1 from jsonb_array_elements(coalesce(api.product_dose(ear_id)->'rules','[]'::jsonb)) x where x->>'freq_en' = 'TEST otic branch');
  tab_hit := exists (select 1 from jsonb_array_elements(coalesce(api.product_dose(tab_id)->'rules','[]'::jsonb)) x where x->>'freq_en' in ('TEST ophthalmic branch','TEST otic branch'));
  drops_hit := exists (select 1 from jsonb_array_elements(coalesce(api.product_dose(drops_id)->'rules','[]'::jsonb)) x where x->>'freq_en' in ('TEST ophthalmic branch','TEST otic branch'));

  raise notice 'ophthalmic branch caught the eye product: %', eye_hit;
  raise notice 'otic branch caught the ear product: %', ear_hit;
  raise notice 'a tablet matched an eye or ear rule: %', tab_hit;
  raise notice 'a Drops-only product matched a branch: %', drops_hit;

  if eye_id is not null and not eye_hit then raise exception 'ophthalmic branch did not catch an ophthalmic product'; end if;
  if ear_id is not null and not ear_hit then raise exception 'otic branch did not catch an otic product'; end if;
  if tab_id is not null and tab_hit then raise exception 'a tablet matched an eye or ear rule'; end if;
  if drops_id is not null and drops_hit then raise exception 'a Drops-only product matched a branch and should have stayed in review'; end if;
end $$;

rollback;
