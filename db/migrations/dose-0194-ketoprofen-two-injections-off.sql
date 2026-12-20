-- dose-0194: rows 79650 and 81633 are intramuscular ketoprofen injections that the map carries as solid, so
-- the moment rule 409 existed at 100 mg they bound it and would have printed an oral once-a-day tablet dose
-- for an injection. Main, 14:47 EET: "79650 and 81633 are a form correction rather than a dose one, so leave
-- them dark and I am sending the form fix to the build side." Switched off; the form correction is theirs.
update public.dose_product_map set rule_applies=false,
  form_note='Switched off 2026-12-08 (dose-0194). This row''s own catalogue text is intramuscular only (row 81633: "Route: intramuscular only"; row 79650: "Strictly intramuscular: inject ... into the outer part of the upper outer quadrant of the buttock"), so it is an injection carried in the map as a solid and must not print an oral ketoprofen rule. The form correction is with the build side; it stays dark until then.'
 where product_id in (79650,81633);
select product_id, strength_mg_per_unit, rule_applies from public.dose_product_map where product_id in (79650,81633);
