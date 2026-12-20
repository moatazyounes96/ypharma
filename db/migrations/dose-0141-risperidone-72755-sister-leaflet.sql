-- dose-0141: 72755, risperidone 1 mg/mL oral liquid, switched on under the approved risperidone liquid
-- rule 388 using a same-molecule leaflet of a different brand for the pack facts only.
--
-- Why a sister leaflet: the folder holds no leaflet for this product, and its own catalogue text
-- ("For schizophrenia, the usual starting dose is 2 mg daily, with a usual dose of 4 to 6 mg") names
-- no brand and no concentration. The pack facts come from EDA-24568, Psychodal 1 mg/ml Oral Solution:
-- section 2 "Each ml of solution contains 1mg of risperidone", section 3 "Oral solution". Molecule,
-- strength and form match the row exactly: risperidone, 1 mg/mL, oral solution.
-- No regimen is taken from that leaflet; the dose remains rule 388's.
--
-- The concentration was already stored on the row (1 mg/mL), so nothing is written to
-- product_ingredients here; only the note and the switch-on.

update public.dose_product_map
   set rule_applies = true,
       form_note = 'Concentration 1 mg/mL taken from a same-molecule leaflet of a different brand, EDA-24568 Psychodal 1 mg/ml Oral Solution ("Each ml of solution contains 1mg of risperidone"); this product''s own document was not available. Pack facts only - the dose comes from rule 388.'
 where product_id = 72755;

select product_id, rule_key, rule_applies, form_class, concentration_mg_per_ml from public.dose_product_map where product_id = 72755;
