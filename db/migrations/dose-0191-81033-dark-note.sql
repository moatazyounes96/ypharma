-- dose-0191: the reason row 81033 (dapagliflozin 5 mg with metformin 500 mg) stays dark, written on the
-- row so it is not relitigated. Main's decision, 2026-12-08 14:43 EET: "81033 stays dark too, so do not
-- bind it to 407 ... a 5/500 tablet is a different pack from the 5/850 and the 5/1000 the leaflet lists,
-- and 'the regimen does not depend on the metformin strength' is exactly the kind of reasoning that
-- sounds right and is not written down anywhere in the document."
update public.dose_product_map set rule_applies=false,
  form_note='Kept dark on purpose. Rule 407 was written from the Egyptian Dapaveldactin plus leaflet, which lists the 5 mg/850 mg and the 5 mg/1000 mg tablets only (EDA 32980, EDA 32981). This is a 5 mg/500 mg pack, which that document does not list, so the leaflet''s regimen is not applied to it: the argument that the regimen cannot depend on the metformin strength is not written down anywhere in the document. One dark product costs nothing; the exception costs the rule. Do not bind this row to 407 without a 5 mg/500 mg leaflet.'
 where product_id = 81033;
select product_id, rule_key, rule_applies, left(form_note,60) from public.dose_product_map where product_id=81033;
