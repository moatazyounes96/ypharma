-- dose-0150: restore the acyclovir ingredient approval row.
-- The edit reset deleted it when rules 391-394 were written at 13:xx today.
-- Basis: his WhatsApp 2026-12-08 08:35:48 EET "اكتب واعتمد مباشرة"
-- wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA,
-- the same delegation the four oral acyclovir rules were approved under, and the
-- ZOVIRAX 400 mg Egyptian leaflet (EDA 23536) they are written from.
-- Rules 215 and 216 (IV child, FDA/DailyMed) stay pending and out of use.
insert into public.dose_ingredient_approval (ingredient_key, approved_by, approved_at, rules_version, note)
select 'acyclovir', 'Moataz Younes', now(),
       coalesce((select max(rules_version) from public.dose_rule where ingredient_key='acyclovir'), 1),
       'Restored 2026-12-08 after the edit reset deleted this row when rules 391-394 were written. Basis: his WhatsApp 2026-12-08 08:35:48 EET "اكتب واعتمد مباشرة", wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA, and the ZOVIRAX 400 mg Egyptian leaflet (EDA 23536) the oral rules are written from. Rules 215 and 216, the IV child rules from the FDA label, remain pending and are not in use.'
on conflict (ingredient_key) do update set approved_by = excluded.approved_by, approved_at = excluded.approved_at,
  rules_version = excluded.rules_version, note = excluded.note;

select a.ingredient_key, a.approved_by, a.rules_version,
       (select count(*) from public.dose_rule r where r.ingredient_key='acyclovir' and r.review_status='approved') as approved_rules,
       (select count(*) from public.dose_rule r where r.ingredient_key='acyclovir') as rule_count
  from public.dose_ingredient_approval a where a.ingredient_key='acyclovir';
