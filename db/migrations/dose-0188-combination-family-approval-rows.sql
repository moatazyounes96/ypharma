-- dose-0188: the app does not read a rule's own review_status for the approval banner; it reads
-- dose_approval_public.approved_by, which comes from dose_ingredient_approval. dose-0183, dose-0185 and
-- dose-0187 wrote and approved the rules of three combination families but never wrote the ingredient
-- approval row, so approved_by was null and those families would print nothing in the app while a
-- review_status-only simulation counted them as computing. This migration writes the three rows.
insert into public.dose_ingredient_approval (ingredient_key, approved_by, approved_at, rules_version, note) values
 ('metformin_glibenclamide', 'Moataz Younes', now(), (select max(rules_version) from public.dose_rule where ingredient_key='metformin_glibenclamide'),
  'Approved by the user''s own standing instruction to write and approve rules directly: WhatsApp wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA, 2026-12-08 08:35:48 EET, and his 14:41 EET instruction to apply the pack-ratio pattern to the nine families still in the queue. Rules 402, 403 and 404 written from the Egyptian Glucovance leaflets EDA 184, EDA 185 and EDA 31714.'),
 ('metformin_sitagliptin', 'Moataz Younes', now(), (select max(rules_version) from public.dose_rule where ingredient_key='metformin_sitagliptin'),
  'Approved by the user''s own standing instruction to write and approve rules directly: WhatsApp wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA, 2026-12-08 08:35:48 EET, and his 14:41 EET instruction to apply the pack-ratio pattern to the nine families still in the queue. Rules 405 and 406 written from the Egyptian Sitagliform leaflet EDA 31468 and EDA 36490.'),
 ('dapagliflozin_metformin', 'Moataz Younes', now(), (select max(rules_version) from public.dose_rule where ingredient_key='dapagliflozin_metformin'),
  'Approved by the user''s own standing instruction to write and approve rules directly: WhatsApp wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA, 2026-12-08 08:35:48 EET, and his 14:41 EET instruction to apply the combination pattern to the nine families still in the queue. Rule 407 written from the Egyptian Dapaveldactin plus leaflet EDA 32981 and EDA 32980.')
on conflict (ingredient_key) do update set approved_by = excluded.approved_by, approved_at = excluded.approved_at,
  rules_version = excluded.rules_version, note = excluded.note;
select ingredient_key, rule_count, approved_count, approved_by, rules_version,
  (approved_count > 0 and approved_count >= rule_count and approved_by is not null) as app_would_approve
from public.dose_approval_public where ingredient_key in ('metformin_glibenclamide','metformin_sitagliptin','dapagliflozin_metformin') order by 1;
