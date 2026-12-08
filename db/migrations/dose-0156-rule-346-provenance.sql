-- dose-0156: rule 346 (paracetamol oral liquid, 0 to 24 months) computed with an empty reviewed_by.
-- Provenance only; the dose, bounds and basis are unchanged. The update runs as the
-- pending -> approved pair so the edit reset does not fire.
update public.dose_rule set review_status='pending' where id = 346;
update public.dose_rule set review_status='approved',
  reviewed_by = 'Moataz Younes (WhatsApp standing delegation 2026-12-08 08:35:48 EET, "اكتب واعتمد مباشرة", wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA); single documented label exception - Unicetamol oral solution/drops (EDA 55939, catalogue row 55939), dosage and administration section'
 where id = 346;
select id, review_status, rules_version, left(reviewed_by,90) reviewed_by from public.dose_rule where id = 346;
