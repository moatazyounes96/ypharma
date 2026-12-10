-- dose-0198: the two ketoprofen rows whose own catalogue text is intramuscular only, 79650 and 81633, get
-- form_class injection so they stop being carried as oral solids. Main, 2026-12-08 14:59 EET: "Write the two
-- injections, 79650 and 81633, with the before and after. That is the whole of today's map change."
-- They stay dark: no ketoprofen injection rule exists, so this write cannot move a number.
begin;
create temp table inj_before as
  select product_id, form_class, rule_applies, strength_mg_per_unit, concentration_mg_per_ml
    from public.dose_product_map where product_id in (79650,81633);
update public.dose_product_map set form_class='injection',
  form_note='Form corrected 2026-12-08 (dose-0198) from solid to injection: this row''s own catalogue text is intramuscular only. No ketoprofen injection rule exists, so the row stays dark.'
 where product_id in (79650,81633);
select b.product_id, b.form_class as form_before, m.form_class as form_after, b.rule_applies as on_before, m.rule_applies as on_after
  from inj_before b join public.dose_product_map m on m.product_id=b.product_id order by 1;
commit;
