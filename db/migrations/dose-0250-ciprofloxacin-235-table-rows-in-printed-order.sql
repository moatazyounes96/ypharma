-- dose-0250: ciprofloxacin rule 235 (250 mg every 12 hours, uncomplicated urinary tract infection and cystitis).
--
-- The stored excerpt was stitched: it printed the cystitis row before the urinary tract row, which is the reverse of the label's table order, so the two rows could not be read as one quotation.
-- The excerpt becomes the label's own table rows as printed, in the order the table prints them, contiguous.
-- No clinical number changes: 250 mg every 12 hours, daily ceiling 500 mg.
--
-- Approved under the user's rule-writing grant of 2026-12-08 08:35:48 EET
-- (wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA).
begin;

update public.dose_rule
   set source_quote = 'Urinary Tract 250-500mg every 12 hours 7 to 14 days Acute Uncomplicated Cystitis 250mg every 12 hours 3 days',
       note_en = note_en || ' Excerpt replaced 2026-12-08 (dose-0250) with the two table rows as printed, in table order: urinary tract first, cystitis second. It had them the other way round.'
 where id = 235;

update public.dose_rule
   set review_status = 'approved',
       ingredient_approved_by = 'Moataz Younes',
       ingredient_approved_at = '2026-12-08T08:35:48+02:00'
 where id = 235 and review_status = 'pending';

insert into public.dose_ingredient_approval (ingredient_key, approved_by, approved_at, rules_version, note)
values ('ciprofloxacin', 'Moataz Younes', '2026-12-08T08:35:48+02:00',
        (select max(rules_version) from public.dose_rule where ingredient_key = 'ciprofloxacin'),
        $$Approved by the user's own instruction: WhatsApp from his verified number +201010012564, 2026-12-08 08:35:48 EET, wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA ("اكتب واعتمد مباشرة"). Rule 235's excerpt replaced with the label's printed table rows, contiguous; numbers unchanged.$$)
on conflict (ingredient_key) do update
   set approved_by = excluded.approved_by, approved_at = excluded.approved_at,
       rules_version = excluded.rules_version, note = excluded.note;

set constraints all immediate;

commit;

select id, review_status, left(source_quote, 70) as q from public.dose_rule where id = 235;
select public.dose_check_approval_record();
