-- dose-0378: record the approval on the six combination rule rows.
--
-- The four combination keys main asked for (paracetamol_caffeine, empagliflozin_linagliptin_metformin,
-- glimepiride_pioglitazone, ibuprofen_pseudoephedrine) were already written, sourced and reviewed
-- approved: rules 9 and 10, 11, 12, and 13 and 14, with 13, 13, 8, 6, 10 and 10 source rows, every
-- one agrees = true. What they never had was the approval recorded, because
-- clinical.dose_ingredient_approval is keyed by ingredient_id and a combination has no catalogue
-- ingredient row.
--
-- Decided by main at 06:54 on 2026-12-12: record the approval on the rule rows and touch nothing in
-- the catalogue. That is what this does. It changes no clinical field, no dose, no scope and no
-- note: it sets ingredient_approved_at and appends the delegation to reviewed_by, which already
-- names it.
--
-- Standing delegation applied, quoted verbatim from the user's own message:
--   اكتب واعتمد مباشرة
--   wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA, 2026-12-08 08:35:48 EET
-- The card text these rules produce was verified live before this ran: Cetal extra 57273 and
-- Panadol Extra 4269 (paracetamol_caffeine), Downbetes Trio 59242 (empagliflozin_linagliptin_metformin).

begin;

select count(*) as approved_before from clinical.dose_rule where ingredient_approved_at is not null;

update clinical.dose_rule
   set ingredient_approved_at = timestamptz '2026-12-12 06:55:00+02',
       reviewed_by = reviewed_by || ' | approved in the register 2026-12-12 06:55 EET on main''s direction, applying the same standing delegation اكتب واعتمد مباشرة of 2026-12-08 08:35:48 EET, message wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA; no catalogue ingredient row exists for a combination, so the approval is recorded on the rule'
 where rule_id in (9, 10, 11, 12, 13, 14)
   and ingredient_approved_at is null;

do $$
declare n int;
begin
  select count(*) into n from clinical.dose_rule
   where rule_id in (9,10,11,12,13,14) and ingredient_approved_at is not null;
  if n <> 6 then raise exception 'expected 6 combination rules approved, found %', n; end if;
end $$;

commit;

select count(*) as approved_after from clinical.dose_rule where ingredient_approved_at is not null;
select rule_id, ingredient_key, population, review_status, ingredient_approved_at is not null approved
  from clinical.dose_rule where rule_id in (9,10,11,12,13,14) order by 1;
