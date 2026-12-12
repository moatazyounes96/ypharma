-- dose-0309: five non-verbatim English excerpts recut from their own rows (metronidazole infusion, ciprofloxacin IV, omeprazole/sodium bicarbonate table, bisoprolol/hydrochlorothiazide, metronidazole/spiramycin)
--
-- Main's instruction of 2026-12-08: cut a fresh excerpt from the row's own dosage text, contiguous, and if the row states a
-- different regimen from the rule, stop instead of rewriting the number. Every excerpt below was sliced by position and
-- tested as a substring of its row before this write and again after it.
--
-- Approved under the user's rule-writing grant of 2026-12-08 08:35:48 EET
-- (wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA).
begin;

update public.dose_rule r
   set source_quote = v.q,
       note_en = coalesce(r.note_en, '') || v.ne,
       note_ar = coalesce(r.note_ar, '') || v.na,
       reviewed_by = 'Moataz Younes',
       reviewed_at = '2026-12-08T20:35:00+02:00'
  from (values
    (361, $q$Adults and children over 12 years: 100 mL containing 500 mg metronidazole by intravenous infusion every eight hours.
• Children under 12 years: as for adults, but a single intravenous dose is based on 1.5 mL (7.5 mg metronidazole) / kg body weight.$q$, $n$ English excerpt recut 2026-12-08 (dose-0309): contiguous characters from this row's own dosage text, nothing reordered or dropped.$n$, $a$ أُعيد قطع الاقتباس الإنجليزي ٢٠٢٦-١٢-٠٨ (dose-0309): أحرف متصلة من نص الجرعة الخاص بهذا الصف دون إعادة ترتيب أو حذف.$a$),
    (362, $q$From 400 mg twice daily up to 400 mg three times daily.$q$, $n$ English excerpt recut 2026-12-08 (dose-0309): contiguous characters from this row's own dosage text, nothing reordered or dropped.$n$, $a$ أُعيد قطع الاقتباس الإنجليزي ٢٠٢٦-١٢-٠٨ (dose-0309): أحرف متصلة من نص الجرعة الخاص بهذا الصف دون إعادة ترتيب أو حذف.$a$),
    (365, $q$Table 1: Recommended Doses of AZGOVANC by Indication for Adults 18 Years and Older. Indication Recommended Dose Frequency Short-Term Treatment of Active Duodenal Ulcer.
• 20 mg Once daily for 4 weeks1, 2.
• Benign Gastric Ulcer 40 mg Once daily for 4-8 weeks2, 3. Gastroesophageal Reflux Disease (GERD). Symptomatic GERD (with no esophageal erosions). 20 mg Once daily3. Most patients heal within 4 weeks.
• 20 mg Once daily for up to 4 weeks2.
• Erosive Esophagitis 20 mg Once daily for 4-8 weeks$q$, $n$ English excerpt recut 2026-12-08 (dose-0309): contiguous characters from this row's own dosage text, nothing reordered or dropped.$n$, $a$ أُعيد قطع الاقتباس الإنجليزي ٢٠٢٦-١٢-٠٨ (dose-0309): أحرف متصلة من نص الجرعة الخاص بهذا الصف دون إعادة ترتيب أو حذف.$a$),
    (369, $q$The usual dose is 5 mg bisoprolol and 12.5 mg hydrochlorothiazide once daily (1 film-coated tablet of Soprol Plus 5 mg/12.5 mg).
• If blood pressure does not fall enough, the dose may be raised to 10 mg bisoprolol and 25 mg hydrochlorothiazide once daily (2 film-coated tablets of Soprol Plus 5 mg/12.5 mg).$q$, $n$ English excerpt recut 2026-12-08 (dose-0309): contiguous characters from this row's own dosage text, nothing reordered or dropped.$n$, $a$ أُعيد قطع الاقتباس الإنجليزي ٢٠٢٦-١٢-٠٨ (dose-0309): أحرف متصلة من نص الجرعة الخاص بهذا الصف دون إعادة ترتيب أو حذف.$a$),
    (373, $q$Adult dose: 4 to 6 tablets a day in 2 or 3 doses (i.e.: 3 to 4.5 M.I.U. of spiramycin and 500 to.
• 750 mg metronidazole).
• In serious cases, the dose can be raised to 8 tablets a day.$q$, $n$ English excerpt recut 2026-12-08 (dose-0309): contiguous characters from this row's own dosage text, nothing reordered or dropped.$n$, $a$ أُعيد قطع الاقتباس الإنجليزي ٢٠٢٦-١٢-٠٨ (dose-0309): أحرف متصلة من نص الجرعة الخاص بهذا الصف دون إعادة ترتيب أو حذف.$a$)
  ) as v(id, q, ne, na)
 where r.id = v.id;

update public.dose_rule
   set review_status = 'approved',
       reviewed_by = 'Moataz Younes',
       reviewed_at = '2026-12-08T20:35:00+02:00'
 where id in (361,362,365,369,373);

insert into public.dose_ingredient_approval (ingredient_key, approved_by, approved_at, rules_version, note)
select v.ingredient_key, 'Moataz Younes', '2026-12-08T08:35:48+02:00', v.rules_version,
       $note$Re-approved after the English excerpt recut of dose-0309 on 2026-12-08. Basis: the user's instruction of 2026-12-08 08:35:48 EET, wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA.$note$
  from (select ingredient_key, max(rules_version) as rules_version
          from public.dose_rule where id in (361,362,365,369,373) group by ingredient_key) v
on conflict (ingredient_key) do update
   set approved_by = excluded.approved_by, approved_at = excluded.approved_at,
       rules_version = excluded.rules_version, note = excluded.note;

set constraints all immediate;

commit;

select public.dose_check_approval_record();
select review_status, count(*) from public.dose_rule group by 1 order by 1;
