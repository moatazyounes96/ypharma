-- dose-0043: the intramuscular or intravenous dexamethasone rule, and 30 injection products switched on.
--
-- Dexamethasone sodium phosphate injection (catalogue row 866) states a usual starting dose of 0.4 to 16.6 mg a day;
-- Epidron (row 79206) states the same range with the volumes. Rule 355 carries it.
--
-- The Egyptian labels do not agree with each other on this range, and that is recorded in the rule note rather than
-- hidden: Jectacortin (row 4421) and Dexamethasone Sodium Phosphate Wadi El Neel (row 60353) give 0.5 to 24 mg, and
-- Badrmeson (rows 55629 and 78609) and Dexamethasone Phosphate Ed Pharma (row 60019) give 0.5 to 20 mg. The published
-- figure is the one two labels state identically.
--
-- Approval basis: his message of 2026-12-08 08:35:48 EET,
-- wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA ("اكتب واعتمد مباشرة").

update public.dose_rule set review_status = 'approved' where id = 355;

update public.dose_product_map set rule_applies = true
where rule_key = 'dexamethasone' and form_class = 'injection' and rule_applies = false and form_note is null
  and product_id in (
    766, 866, 1027, 2238, 3369, 3841, 4421, 6385, 55629, 56456, 56469, 56474,
    57886, 59532, 59773, 60019, 60353, 78609, 79054, 79059, 79206, 79357, 81017, 81018,
    81019, 81020, 81021, 81173, 81252, 81591);

-- Verification: dose_approval_public reads dexamethasone 3 and 3, and products calculating rises by 30.
