-- dose-0079: turn 78565 Aripiprex off, and correct rule 307's unit strength so a 20 mg tablet can match it.
--
-- Approval basis, both actions: his WhatsApp message from his verified number +201010012564,
-- 2026-12-08 08:35:48 EET, wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA ("اكتب واعتمد مباشرة").
--
-- 1) 78565 Aripiprex, 9.75 mg, form solid, route oral, was switched on. The only 9.75 mg Aripiprex leaflet in the
--    folder (EDA-29586) is the 1.3 ml long-acting injection, so the oral aripiprazole rules would have landed on a
--    depot: the number would look right and the route would be wrong. Refused now, with the reason on the row.
--    Which pack catalogue row 78565 actually is stays open for the catalogue side.
update public.dose_product_map
   set rule_applies = false,
       form_note = '9.75 mg is the 1.3 ml long-acting injection, not an oral tablet; refused until the catalogue side settles the pack'
 where product_id = 78565 and rule_applies = true;

-- 2) Rule 307 states 20 mg once daily for maintenance but carried unit_strength_mg 40, so no 20 mg pantoprazole
--    tablet could ever match it. The dose itself is unchanged; only the unit strength is corrected, which is a rule
--    column and therefore costs the ingredient its approval: rule 307 goes back to pending and the pantoprazole
--    approval row is re-recorded below with the message above and the earlier basis still named. rules_version was
--    moved to 3 by the table's own trigger; no migration writes that column.
update public.dose_rule set unit_strength_mg = 20
 where id = 307 and unit_strength_mg = 40;

update public.dose_rule set review_status = 'approved'
 where id = 307 and review_status = 'pending';

insert into public.dose_ingredient_approval (ingredient_key, approved_by, approved_at, rules_version, note)
values ('pantoprazole', 'Moataz Younes', '2026-12-08T06:35:48+00:00', 3,
 'Adult-only. Approval re-recorded on 2026-12-08 because a rule column changed: rule 307 carried unit_strength_mg 40 against its own 20 mg maintenance dose, so no 20 mg pantoprazole tablet could match it; the unit strength is now 20 and the dose itself is unchanged (20 mg once daily for maintenance, 40 mg the ceiling on relapse). Written and approved in one pass under the user''s own instruction: WhatsApp from his verified number +201010012564, 2026-12-08 08:35:48 EET, wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA ("اكتب واعتمد مباشرة"). The earlier approval basis for the rules themselves stands: 2026-12-08 05:58:06 EET, wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FCM0IxNzhGNDM1NDc4N0EwOEYA. Sources for 307 are unchanged (DailyMed label; Egyptian leaflets for catalogue rows 2356 and 5554).');
