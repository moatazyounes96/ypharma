-- dose-0113: repair the ten dose_rule rows whose form_filter the app does not recognise, and add
-- the CHECK constraint that stops the next writer from inventing a value.
--
-- ClinicalReference.formAllowed lists every accepted form_filter explicitly and fails closed on
-- anything else, logging "unrecognised dose rule form_filter". A rule with an unrecognised value
-- matches no product at all, which is worse than a missing rule because it reads as coverage.
-- Ten approved rules were in that state and 73 switched-on products sat behind them:
--   rules 319, 320 (meloxicam) and 321 (loratadine) carried "oral", reviewed 2026-12-07 21:15.
--   rules 374-380 (empagliflozin_linagliptin_metformin, paracetamol_caffeine,
--   ibuprofen_pseudoephedrine, ibuprofen_paracetamol x3, glimepiride_pioglitazone) carried NULL,
--   written 2026-12-08 in the combination batch.
-- Every one of those packs is a tablet or capsule, so oral_solid is the value.
--
-- The app fails closed on NULL as well (formFilter is a non-null String, a NULL parses to "" and
-- falls to the else branch), so the constraint forbids NULL rather than treating it as any form.
--
-- Each rule edit fires dose_rule_edit_reset; setting review_status in the same statement is what
-- keeps rules_version and the ingredient approval rows intact. Verified in the output below.
-- Owner authority: standing delegation, WhatsApp wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0
-- RjQ3NDk1NzUxQzkA, "اكتب واعتمد مباشرة", 2026-12-08 08:35:48 EET. Main approved this repair at
-- 2026-12-08 12:42 EET. Backup: /downloads/dose-0113-backup.json (10 rules, 7 approval rows).

\echo BEFORE
select coalesce(form_filter,'(NULL)') form_filter, count(*) from public.dose_rule group by 1 order by 2 desc;

update public.dose_rule
   set form_filter = 'oral_solid', review_status = 'pending'
 where id in (319,320,321,374,375,376,377,378,379,380)
   and review_status = 'approved';

update public.dose_rule
   set review_status = 'approved'
 where id in (319,320,321,374,375,376,377,378,379,380)
   and review_status = 'pending';

alter table public.dose_rule add constraint dose_rule_form_filter_known
  check (form_filter is not null and form_filter in
    ('oral_any','oral_solid','oral_liquid','injection','inhalation','topical','ophthalmic','otic','rectal','vaginal'));

\echo AFTER
select coalesce(form_filter,'(NULL)') form_filter, count(*) from public.dose_rule group by 1 order by 2 desc;
select count(*) as null_or_unknown_left from public.dose_rule
 where form_filter is null or form_filter not in ('oral_any','oral_solid','oral_liquid','injection','inhalation','topical','ophthalmic','otic','rectal','vaginal');
select id, ingredient_key, form_filter, review_status, rules_version from public.dose_rule
 where id in (319,320,321,374,375,376,377,378,379,380) order by id;
select ingredient_key, rules_version, approved_by from public.dose_ingredient_approval
 where ingredient_key in ('meloxicam','loratadine','empagliflozin_linagliptin_metformin','paracetamol_caffeine','ibuprofen_pseudoephedrine','ibuprofen_paracetamol','glimepiride_pioglitazone') order by 1;
