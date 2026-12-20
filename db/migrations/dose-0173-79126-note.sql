-- dose-0173: main's item 5. 79126's map strength read 600 mg, a parse artifact; its own ingredient row
-- states montelukast 10.4 mg, which is the value dose-0169 filled. The note records that so the next
-- reader does not put the 600 back.
update public.dose_product_map set
  form_note = 'Strength corrected 2026-12-08 (dose-0169, note added dose-0173): the ingredient row states montelukast 10.4 mg; the map value of 600 mg was a parse artifact from the composition string and must not be restored. 10.4 mg binds the 10 mg adult montelukast rule on the 1 mg strength tolerance.'
 where product_id = 79126;
select product_id, strength_mg_per_unit, rule_applies, left(form_note,80) from public.dose_product_map where product_id=79126;
