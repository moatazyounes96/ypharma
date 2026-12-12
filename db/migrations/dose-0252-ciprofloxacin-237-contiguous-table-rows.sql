-- dose-0252: ciprofloxacin rule 237 (750 mg every 12 hours, the top of the label's 500-750mg rows).
--
-- The stored excerpt was stitched: it joined three separate rows with ellipses and put the plague row in the middle of a skin-to-respiratory sequence.
-- The excerpt becomes the label's own table rows as printed, in the order the table prints them, contiguous.
-- No clinical number changes: 750 mg every 12 hours is the upper end of the printed 500-750mg range, daily ceiling 1,500 mg.
--
-- Approved under the user's rule-writing grant of 2026-12-08 08:35:48 EET
-- (wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA).
begin;

update public.dose_rule
   set source_quote = 'Skin and Skin Structure 500-750mg every 12 hours 7 to 14 days Bone and Joint 500-750mg every 12 hours 4 to 8 weeks',
       note_en = note_en || ' Excerpt replaced 2026-12-08 (dose-0252) with the two table rows as printed, contiguous. The 750 mg is the top of their printed 500-750mg range, which is what this rule stores. Lower Respiratory Tract and Plague carry the same 500-750mg range further down the same table and are named here rather than quoted.'
 where id = 237;

update public.dose_rule
   set review_status = 'approved',
       ingredient_approved_by = 'Moataz Younes',
       ingredient_approved_at = '2026-12-08T08:35:48+02:00'
 where id = 237 and review_status = 'pending';

insert into public.dose_ingredient_approval (ingredient_key, approved_by, approved_at, rules_version, note)
values ('ciprofloxacin', 'Moataz Younes', '2026-12-08T08:35:48+02:00',
        (select max(rules_version) from public.dose_rule where ingredient_key = 'ciprofloxacin'),
        $$Approved by the user's own instruction: WhatsApp from his verified number +201010012564, 2026-12-08 08:35:48 EET, wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA ("اكتب واعتمد مباشرة"). Rule 237's excerpt replaced with the label's printed table rows, contiguous; numbers unchanged.$$)
on conflict (ingredient_key) do update
   set approved_by = excluded.approved_by, approved_at = excluded.approved_at,
       rules_version = excluded.rules_version, note = excluded.note;

set constraints all immediate;

commit;

select id, review_status, left(source_quote, 70) as q from public.dose_rule where id = 237;
select public.dose_check_approval_record();
