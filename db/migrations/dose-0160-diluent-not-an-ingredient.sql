-- dose-0160: a known diluent in a vial does not count toward ingredient_count.
-- Same ruling that keeps 4496 and 79963 on with their lidocaine row: the row stays, the count
-- ignores it. Applies only to injection products that carry a lidocaine row alongside another active.
update public.dose_product_map m
   set ingredient_count = i.n, is_combo = (i.n > 1),
       form_note = coalesce(nullif(m.form_note,'') || ' | ', '') || 'Ingredient count recomputed 2026-12-08 excluding the lidocaine diluent row.'
  from (select p.product_id,
               count(*) filter (where p.ingredient_en not ilike '%lidocaine%')::int as n
          from public.product_ingredients p group by 1) i
 where i.product_id = m.product_id
   and m.route_class = 'injection'
   and i.n >= 1
   and exists (select 1 from public.product_ingredients q where q.product_id = m.product_id and q.ingredient_en ilike '%lidocaine%')
   and m.ingredient_count is distinct from i.n;
select count(*) as still_multi_ceftriaxone from public.dose_product_map where rule_key='ceftriaxone' and ingredient_count > 1;
select count(*) as still_14b_rows from public.dose_product_map m join public.dose_rule r on r.ingredient_key=m.rule_key where m.rule_applies and m.ingredient_count>1 and coalesce(r.required_ingredient_count,1)=1 and coalesce(r.rule_scope,'single')<>'combination' and r.review_status='approved';
select count(distinct m.product_id) as still_14b_products from public.dose_product_map m join public.dose_rule r on r.ingredient_key=m.rule_key where m.rule_applies and m.ingredient_count>1 and coalesce(r.required_ingredient_count,1)=1 and coalesce(r.rule_scope,'single')<>'combination' and r.review_status='approved';
