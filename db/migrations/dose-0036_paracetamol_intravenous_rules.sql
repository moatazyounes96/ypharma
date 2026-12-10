-- dose-0036: intravenous paracetamol rules from the Egyptian infusion labels, and 34 infusion products switched on.
--
-- Injectmol (catalogue row 4713) and Targecetal (row 54623) state the same weight-band table for paracetamol 10 mg/ml
-- solution for infusion: 5 mg/kg for 10 kg or less with a 30 mg/kg a day ceiling, 15 mg/kg for over 10 to 33 kg with
-- 60 mg/kg a day up to 2 g, 15 mg/kg for over 33 to 50 kg with 60 mg/kg a day up to 3 g, and 1 g for over 50 kg with a
-- 4 g ceiling, or 3 g where liver toxicity risk factors are present. At least 4 hours between doses, no more than 4
-- doses in 24 hours, and 6 hours or more in severe renal impairment. Rules 347 to 350 carry those four bands, each with
-- both leaflets as sources.
--
-- Approval basis: his message of 2026-12-08 08:35:48 EET,
-- wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA ("اكتب واعتمد مباشرة").
--
-- The 34 products switched on below each have a registration row that works out to 10 mg/mL of paracetamol, which is
-- the concentration both labels state. The remaining 13 infusion rows are refused because their registration rows
-- disagree with 10 mg/mL or carry no numeric strength; they belong on the repair list.

update public.dose_rule set review_status = 'approved' where id in (347, 348, 349, 350);

update public.dose_product_map set concentration_mg_per_ml = 10.0, rule_applies = true
where rule_key = 'paracetamol' and form_class = 'injection' and rule_applies = false and form_note is null
  and product_id in (
    761, 788, 4064, 4357, 4472, 4491, 4713, 5999, 6264, 54623,
    56374, 56510, 56511, 56529, 56566, 57318, 58018, 58612, 58758, 59562,
    59899, 60093, 60144, 60189, 60257, 60300, 79403, 79567, 81204, 81529,
    82327, 82328, 82459, 83378);

-- Verification: dose_approval_public reads paracetamol fully approved, and products calculating rises by 34.
