-- dose-0042: the oral ondansetron rule, and 7 of its 8 mg tablets switched on.
--
-- Zofran (catalogue row 1054) states the recommended oral dose as 8 mg one to two hours before chemotherapy or
-- radiotherapy, then 8 mg every 12 hours for at most five days. Danofran (row 70) states the same course. Rule 354
-- carries it; rule 217, the 0.15 mg/kg intravenous rule, is untouched.
--
-- Approval basis: his message of 2026-12-08 08:35:48 EET,
-- wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA ("اكتب واعتمد مباشرة").
--
-- Seven 8 mg tablets are switched on. The other fourteen solid rows are 4 mg and 10 mg tablets, which the Egyptian
-- labels do not dose at 8 mg, so they stay refused rather than being dosed against a strength the label does not state.

update public.dose_rule set review_status = 'approved' where id = 354;

update public.dose_product_map set rule_applies = true
where rule_key = 'ondansetron' and form_class = 'solid' and rule_applies = false and form_note is null
  and product_id in (
    71, 55824, 56091, 57231, 60625, 61078, 83306);

-- Verification: dose_approval_public reads ondansetron 2 and 2, and products calculating rises by 7.
