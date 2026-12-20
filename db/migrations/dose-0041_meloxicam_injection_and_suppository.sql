-- dose-0041: meloxicam gets its injection and suppository rules, and 14 of its products come alive.
--
-- Mobitil (catalogue row 51) states one 15 mg injection once a day; Meloxicam 15 mg/2 ml (row 1161) states an ampoule
-- of 15 mg once daily by deep intramuscular injection. Rule 352 carries the intramuscular dose, 15 mg once daily.
--
-- The 15 mg rectal suppository is stated by row 1755 and by Mexicam (row 79811), both giving 15 mg a day with a
-- reduction to 7.5 mg where a lower dose is needed and a 15 mg daily maximum. Rule 353 carries it. Note that the two
-- suppository texts are word for word identical, so they may be one label under two registrations; that is recorded
-- here rather than smoothed over.
--
-- The map correction: these products were classified as solids because the catalogue strength text reads like a
-- tablet. Their own registration rows say the form is an ampoule or a suppository, so the form class is corrected to
-- injection or rectal and the flag set. No strength was changed.
--
-- Approval basis: his message of 2026-12-08 08:35:48 EET,
-- wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA ("اكتب واعتمد مباشرة").

update public.dose_rule set review_status = 'approved' where id in (352, 353);

update public.dose_product_map set form_class = 'injection', rule_applies = true
where rule_key = 'meloxicam' and rule_applies = false and product_id in (
    51, 1161, 1696, 2751, 5873, 81830, 81913, 81914);

update public.dose_product_map set form_class = 'rectal', rule_applies = true
where rule_key = 'meloxicam' and rule_applies = false and product_id in (
    1701, 1755, 4613, 68968, 79811, 81818);

-- Verification: dose_approval_public reads meloxicam 4 and 4, and products calculating rises by 14.
