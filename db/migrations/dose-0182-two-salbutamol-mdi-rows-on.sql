-- dose-0182: main's word at 14:38. 55617 and 55652 are the same 100 microgram salbutamol metered-dose
-- inhaler as 4003, 70884 and 82934, which are on. They were dark only because an earlier pass wrote a
-- "nebuliser solution" note and left the strength null. Strength 0.1 and the note cleared.
update public.dose_product_map set strength_mg_per_unit = 0.1, rule_applies = true, form_note = null
 where product_id in (55617,55652);
select product_id, rule_applies, strength_mg_per_unit, coalesce(form_note,'(none)') note from public.dose_product_map where product_id in (4003,55617,55652,70884,82934) order by 1;
