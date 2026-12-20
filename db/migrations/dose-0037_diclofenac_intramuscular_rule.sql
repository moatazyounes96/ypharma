-- dose-0037: the intramuscular diclofenac rule, and 22 ampoules switched on.
--
-- Potaflam (catalogue row 19) states one 75 mg ampoule once daily, twice daily in severe cases, by deep intragluteal
-- injection, a 150 mg a day maximum, not more than two days, and that it must not be given intravenously. Epifenac
-- (row 350) states the same 75 mg ampoule and 150 mg daily maximum. Rule 351 carries it; rule 238, the oral 50 mg three
-- times a day rule, is untouched.
--
-- Approval basis: his message of 2026-12-08 08:35:48 EET,
-- wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA ("اكتب واعتمد مباشرة").
--
-- The 22 ampoules switched on each have a registration row that works out to 25 mg/mL, the concentration of the 75 mg
-- in 3 ml ampoule. The other 22 stay refused: 12 record a strength with no volume (for example 75 mg/mL with an empty
-- per_amount), 8 record a different concentration, and 2 have no ingredient row at all. Those are repair-list lines.

update public.dose_rule set review_status = 'approved' where id = 351;

update public.dose_product_map set concentration_mg_per_ml = 25.0, rule_applies = true
where rule_key = 'diclofenac' and form_class = 'injection' and rule_applies = false and form_note is null
  and product_id in (
    19, 350, 1695, 1934, 1947, 1977, 2109, 2254, 2992, 3254,
    4477, 4707, 5326, 5431, 57584, 60036, 60804, 60855, 79020, 80981,
    81167, 81168);

-- Verification: dose_approval_public reads diclofenac 4 and 4, and products calculating rises by 22.
