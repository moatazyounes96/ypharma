-- dose-0218: the last two rules whose frequency text names a pack, closing the class at eight.
--
-- Main's instruction 2026-12-08 15:21. Neither is a dosing defect, which is exactly why both would have
-- survived: they read as wording until a different presentation binds them.
--
-- Rule 384, ketoprofen: "50 to 100 mg (one 75 mg capsule) twice a day" contradicts itself - a reader
-- cannot tell whether the dose is a range or a single capsule. The range is the label's, so the
-- parenthetical goes and the range stays.
--
-- Rule 358, pantoprazole: "40 mg once daily by intravenous injection (one 40 mg vial), for up to 7 days"
-- agrees with the dose today and becomes a lie the first time a 20 mg vial binds it, on a form the unit
-- gate does not cover. The vial goes; the dose and the 7-day limit stay.
--
-- No number changes in either.
begin;

update public.dose_rule
   set freq_en = '50 to 100 mg twice a day; no more than 200 mg in 24 hours',
       review_status = 'pending'
 where id = 384;

update public.dose_rule
   set freq_en = '40 mg once daily by intravenous injection, for up to 7 days',
       review_status = 'pending'
 where id = 358;

update public.dose_rule set review_status='approved' where id in (384,358);

commit;

select id, ingredient_key, review_status, freq_en from public.dose_rule where id in (358,384);
select ingredient_key, rule_count, approved_count, approved_by is not null as has_approver from public.dose_approval_public where ingredient_key in ('ketoprofen','pantoprazole') order by 1;
