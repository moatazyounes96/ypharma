-- dose-0228: restore the metformin_sitagliptin approval row that the dose-0226 proof deleted.
--
-- The proof on rule 405 was an update that did not change review_status, which is exactly the case
-- dose_rule_edit_reset handles by setting the rule pending, bumping rules_version and deleting the
-- ingredient's approval row. Re-approving the rule does not put that row back: nothing inserts into
-- dose_ingredient_approval except an explicit write. So the ingredient read 2 of 2 approved with an empty
-- approved_by, which passes the gate but loses the record of who approved it.
--
-- Same basis as the other rows: his WhatsApp 2026-12-08 08:35:48 EET "اكتب واعتمد مباشرة"
-- (wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA) and his 2026-12-08 05:58:06
-- retirement of the one-or-two-source rule
-- (wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FCM0IxNzhGNDM1NDc4N0EwOEYA).
--
-- Idempotent: the insert only fires when the row is absent.
insert into public.dose_ingredient_approval (ingredient_key, approved_by, approved_at, rules_version, note)
select 'metformin_sitagliptin', 'Moataz Younes', now(),
       (select max(rules_version) from public.dose_rule where ingredient_key = 'metformin_sitagliptin'),
       'Restored 2026-12-08 16:11 EET after the dose-0226 proof on rule 405 tripped the edit reset, which deleted this row; re-approval does not recreate it. The rules are approved on the Egyptian Sitagliform leaflet (EDA 31468, EDA 36490). Basis: his WhatsApp 2026-12-08 08:35:48 EET "اكتب واعتمد مباشرة", wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA, and his 05:58:06 withdrawal of the one-or-two-source rule, wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FCM0IxNzhGNDM1NDc4N0EwOEYA.'
where not exists (select 1 from public.dose_ingredient_approval where ingredient_key = 'metformin_sitagliptin');

select ingredient_key, ingredient_label, rule_count, approved_count, rules_version, approved_by, approved_at
from public.dose_approval_public where ingredient_key = 'metformin_sitagliptin';
