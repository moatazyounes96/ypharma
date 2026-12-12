-- dose-0237: say plainly, on rule 228, that its band is the general severe-infection range, on main's order
-- of 16:23 that the difference between 203 and 228 be visible on the card rather than discovered.
--
-- 203 otitis_media (75 to 100 mg/kg/day) and 228 severe_infection (50 to 100) stay as two rules: main kept
-- both because the otitis band is the specific one. What changes is one sentence of 228's note, which the
-- card renders (DoseScreen line 720 reads noteEn). The band itself, the interval, the maximum and the
-- sources are untouched.
--
-- This is clinical content, so it costs cephalexin its approval and the approval is given again in the same
-- transaction under his standing instruction of 2026-12-08 08:35:48 EET ("اكتب واعتمد مباشرة",
-- wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA). The status transition happens in the
-- same statement as the text, so the edit-reset trigger stands down and the approval row is never deleted;
-- the row is then rewritten with the new time, version and provenance.
begin;

update public.dose_rule
   set note_en = 'The label raises the pediatric daily range for severe infections; it is a separate rule so the ordinary range is not silently widened. This is the general range for a severe infection: where a specific infection has its own entry, such as otitis media, that entry states its own higher band.',
       review_status = 'pending'
 where id = 228 and review_status = 'approved';

update public.dose_rule
   set review_status = 'approved',
       reviewed_by = 'Moataz Younes (WhatsApp 2026-12-08 08:35:48 EET, wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA); note clarified 2026-12-08 16:24 EET on main''s order that the general range be legible beside the otitis band, band unchanged',
       reviewed_at = now()
 where id = 228 and review_status = 'pending';

update public.dose_ingredient_approval
   set approved_by = 'Moataz Younes',
       approved_at = now(),
       rules_version = (select rules_version from public.dose_rule where id = 228),
       note = note || ' | Re-approved 2026-12-08 16:24 EET after a wording change to rule 228 note_en only: the band 50 to 100 mg/kg per day, the 6-hour interval, the maximum of 4 doses and both sources are unchanged, and the note now says the band is the general severe-infection range. Basis: his 2026-12-08 08:35:48 instruction to write and approve directly (wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA).'
 where ingredient_key = 'cephalexin';

commit;

select id, indication_key, review_status, rules_version, source_docs_at_approval, left(note_en, 120) as note
  from public.dose_rule where id in (203, 228) order by id;
select ingredient_key, rule_count, approved_count, rules_version, approved_at from public.dose_approval_public where ingredient_key = 'cephalexin';
select public.dose_check_approval_record();
