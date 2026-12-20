-- dose-0168: main approved the simulated montelukast fill (14:30, item 6): 255 -> 10 mg, 256 -> 5 mg,
-- 257 -> 4 mg, 258 -> 10 mg. Each rule is edited as the pending -> approved pair so the edit reset
-- cannot delete the montelukast approval row.
update public.dose_rule set review_status = 'pending' where id in (255,256,257,258);
update public.dose_rule set
  review_status = 'approved',
  unit_strength_mg = case id when 255 then 10 when 256 then 5 when 257 then 4 when 258 then 10 end
 where id in (255,256,257,258);
select id, ingredient_key, unit_strength_mg, review_status, rules_version from public.dose_rule where id in (255,256,257,258) order by id;
select ingredient_key, approved_by, rules_version from public.dose_ingredient_approval where ingredient_key='montelukast';
