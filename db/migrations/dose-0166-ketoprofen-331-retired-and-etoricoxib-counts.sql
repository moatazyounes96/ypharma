-- dose-0166: main's 14:30 decision. (1) Ketoprofen: 385 survives for the 200 mg pack, 331 is retired,
-- so 332, 333 and now 331 are gone; 396 (150 mg) and 385 (200 mg) are the ketoprofen rules.
-- (2) The sixteen etoricoxib products carry one ingredient row naming one molecule each, but
-- ingredient_count is stale at 2-5. Recompute it from the rows so they leave check 14a.
create temp table keep_kp2 as select * from public.dose_ingredient_approval where ingredient_key='ketoprofen';
delete from public.dose_rule where id = 331;
insert into public.dose_ingredient_approval select * from keep_kp2
 on conflict (ingredient_key) do update set approved_by=excluded.approved_by, approved_at=excluded.approved_at,
   rules_version=excluded.rules_version, note=excluded.note;

update public.dose_product_map m
   set ingredient_count = (select count(*) from public.product_ingredients i where i.product_id = m.product_id)
 where m.product_id in (55336,56191,56336,56659,56752,56808,57849,58076,58098,58877,59044,59168,59287,59922,59980,60956)
   and m.ingredient_count <> (select count(*) from public.product_ingredients i where i.product_id = m.product_id);

select id, unit_strength_mg, review_status from public.dose_rule where ingredient_key='ketoprofen' order by id;
select ingredient_key, approved_by, rules_version from public.dose_ingredient_approval where ingredient_key='ketoprofen';
select count(*) as etoricoxib_rows_now_one from public.dose_product_map where product_id in (55336,56191,56336,56659,56752,56808,57849,58076,58098,58877,59044,59168,59287,59922,59980,60956) and ingredient_count=1;
select count(*) as remaining_14a from public.dose_product_map where (is_combo and ingredient_count = 1) or (not is_combo and ingredient_count > 1);
