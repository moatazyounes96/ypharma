-- dose-0286: dose_withheld_rule_ids only names rules when the dose is actually withheld.
--
-- Found while verifying dose-0285 against the app's own read path: product 256 (paracetamol 32 mg/mL
-- oral solution) reads dose_withheld = false and dose_withheld_reason = null, because rule 346 still
-- prints its dose - and yet dose_withheld_rule_ids says "329", the suspended rule for that form. A
-- column called dose_withheld_rule_ids that lists a rule for a card that is not withheld is a field
-- answering a question next to the real one, which is the fault this whole pass is about. It is now
-- null whenever the dose is not withheld, and unchanged whenever it is.
--
-- No rule content, no source and no approval is touched; only the view is replaced.
begin;

create or replace view public.dose_product_public as
 SELECT product_id,
    rule_key,
    ingredient_count,
    is_combo,
    rule_applies,
    route_class,
    form_class,
    strength_ratio,
    strength_mg_per_unit,
    concentration_mg_per_ml,
    form_note,
    CASE
      WHEN EXISTS (SELECT 1 FROM public.dose_rule r
                    WHERE r.ingredient_key = m.rule_key AND r.review_status <> 'suspended'::text
                      AND ((m.form_class = 'solid'::text AND (r.form_filter = ANY (ARRAY['oral_solid'::text, 'oral_any'::text])))
                        OR (m.form_class = 'liquid'::text AND (r.form_filter = ANY (ARRAY['oral_liquid'::text, 'oral_any'::text])))
                        OR m.form_class = r.form_filter)) THEN false
      WHEN EXISTS (SELECT 1 FROM public.dose_rule r
                    WHERE r.ingredient_key = m.rule_key AND r.review_status = 'suspended'::text
                      AND ((m.form_class = 'solid'::text AND (r.form_filter = ANY (ARRAY['oral_solid'::text, 'oral_any'::text])))
                        OR (m.form_class = 'liquid'::text AND (r.form_filter = ANY (ARRAY['oral_liquid'::text, 'oral_any'::text])))
                        OR m.form_class = r.form_filter)) THEN true
      ELSE false
    END AS dose_withheld,
    CASE
      WHEN EXISTS (SELECT 1 FROM public.dose_rule r
                    WHERE r.ingredient_key = m.rule_key AND r.review_status <> 'suspended'::text
                      AND ((m.form_class = 'solid'::text AND (r.form_filter = ANY (ARRAY['oral_solid'::text, 'oral_any'::text])))
                        OR (m.form_class = 'liquid'::text AND (r.form_filter = ANY (ARRAY['oral_liquid'::text, 'oral_any'::text])))
                        OR m.form_class = r.form_filter)) THEN NULL::text
      ELSE (SELECT string_agg(r.id::text, ','::text ORDER BY r.id)
       FROM public.dose_rule r
      WHERE r.ingredient_key = m.rule_key AND r.review_status = 'suspended'::text
        AND ((m.form_class = 'solid'::text AND (r.form_filter = ANY (ARRAY['oral_solid'::text, 'oral_any'::text])))
          OR (m.form_class = 'liquid'::text AND (r.form_filter = ANY (ARRAY['oral_liquid'::text, 'oral_any'::text])))
          OR m.form_class = r.form_filter))
    END AS dose_withheld_rule_ids,
    CASE
      WHEN EXISTS (SELECT 1 FROM public.dose_rule r
                    WHERE r.ingredient_key = m.rule_key AND r.review_status <> 'suspended'::text
                      AND ((m.form_class = 'solid'::text AND (r.form_filter = ANY (ARRAY['oral_solid'::text, 'oral_any'::text])))
                        OR (m.form_class = 'liquid'::text AND (r.form_filter = ANY (ARRAY['oral_liquid'::text, 'oral_any'::text])))
                        OR m.form_class = r.form_filter)) THEN NULL::text
      ELSE (SELECT CASE WHEN count(DISTINCT r.withheld_reason) > 1 THEN 'mixed'::text
                        ELSE min(r.withheld_reason) END
              FROM public.dose_rule r
             WHERE r.ingredient_key = m.rule_key AND r.review_status = 'suspended'::text
               AND ((m.form_class = 'solid'::text AND (r.form_filter = ANY (ARRAY['oral_solid'::text, 'oral_any'::text])))
                 OR (m.form_class = 'liquid'::text AND (r.form_filter = ANY (ARRAY['oral_liquid'::text, 'oral_any'::text])))
                 OR m.form_class = r.form_filter))
    END AS dose_withheld_reason
   FROM public.dose_product_map m;


set constraints all immediate;

commit;

select product_id, rule_key, dose_withheld, dose_withheld_reason, dose_withheld_rule_ids
  from public.dose_product_public
 where product_id in (256, 1874, 1278, 59052) order by product_id;

select dose_withheld_reason, count(*) as products, count(dose_withheld_rule_ids) as with_ids
  from public.dose_product_public where dose_withheld group by 1 order by 2 desc;

select count(*) as ids_on_a_card_that_prints
  from public.dose_product_public where not dose_withheld and dose_withheld_rule_ids is not null;
