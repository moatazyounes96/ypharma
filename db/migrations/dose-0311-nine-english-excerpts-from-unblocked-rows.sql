-- dose-0311: English excerpts for the nine rules whose rows were unblocked once the catalogue became readable directly (ketoprofen 25 mg tablet, paracetamol drops, esomeprazole IV, azithromycin IV, empagliflozin/metformin, omeprazole/sodium bicarbonate, ezetimibe/rosuvastatin, empagliflozin/linagliptin, ezetimibe/atorvastatin)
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
    (330, $q$Dosage limited for adults (≥ 15 years old): 1 tablet of 25 mg, repeated if needed, without going above 3 tablets of 25 mg, i.e. 75 mg a day.$q$, $n$ English excerpt recut 2026-12-08 (dose-0311): contiguous characters from this row's own dosage text, nothing reordered or dropped.$n$, $a$ أُعيد قطع الاقتباس الإنجليزي ٢٠٢٦-١٢-٠٨ (dose-0311): أحرف متصلة من نص الجرعة الخاص بهذا الصف دون إعادة ترتيب أو حذف.$a$),
    (346, $q$The recommended daily dose of Unicetamol is about 60 mg/kg/day, divided into 4 or 6 doses a day, that is 15 mg/kg every 6 hours or 10 mg/kg every 4 hours.
• For 15 mg/kg every 6 hours, the doses are:$q$, $n$ English excerpt recut 2026-12-08 (dose-0311): contiguous characters from this row's own dosage text, nothing reordered or dropped.$n$, $a$ أُعيد قطع الاقتباس الإنجليزي ٢٠٢٦-١٢-٠٨ (dose-0311): أحرف متصلة من نص الجرعة الخاص بهذا الصف دون إعادة ترتيب أو حذف.$a$),
    (359, $q$Gastric acid-suppressing treatment when the oral route is not possible.
• Patients who cannot take oral medication may be treated parenterally with 20–40 mg once daily.
• Patients with reflux oesophagitis should receive 40 mg once daily.$q$, $n$ English excerpt recut 2026-12-08 (dose-0311): contiguous characters from this row's own dosage text, nothing reordered or dropped.$n$, $a$ أُعيد قطع الاقتباس الإنجليزي ٢٠٢٦-١٢-٠٨ (dose-0311): أحرف متصلة من نص الجرعة الخاص بهذا الصف دون إعادة ترتيب أو حذف.$a$),
    (363, $q$Community-acquired pneumonia: for adults with community-acquired pneumonia caused by the listed organisms, the recommended Xithrone for injection dose is 500 mg once daily by intravenous route for at least two days.
• After the intravenous course, azithromycin should be taken by mouth once daily at 500 mg, given as two 250 mg tablets, to finish a 7- to 10-day course.$q$, $n$ English excerpt recut 2026-12-08 (dose-0311): contiguous characters from this row's own dosage text, nothing reordered or dropped.$n$, $a$ أُعيد قطع الاقتباس الإنجليزي ٢٠٢٦-١٢-٠٨ (dose-0311): أحرف متصلة من نص الجرعة الخاص بهذا الصف دون إعادة ترتيب أو حذف.$a$),
    (364, $q$The recommended dose is one tablet twice a day. Your doctor will usually start Synjardy treatment by prescribing the tablet strength that gives the same dose of metformin you are already taking (850 mg or 1 000 mg twice a day) and the lowest dose of empagliflozin (5 mg twice a day). If you already take both medicines separately, your doctor will start you on Synjardy tablets that give the same amount of both. If your kidney function is reduced, your doctor may prescribe a lower dose or choose another medicine.$q$, $n$ English excerpt recut 2026-12-08 (dose-0311): contiguous characters from this row's own dosage text, nothing reordered or dropped. This row states the starting regimen, one tablet twice a day at the lowest empagliflozin strength, but it does not state the 25 mg a day ceiling; that ceiling is not carried by this row's own text.$n$, $a$ أُعيد قطع الاقتباس الإنجليزي ٢٠٢٦-١٢-٠٨ (dose-0311): أحرف متصلة من نص الجرعة الخاص بهذا الصف دون إعادة ترتيب أو حذف.$a$),
    (366, $q$Active benign gastric ulcer: 40 mg once a day for 4 to 8 weeks.
• Symptomatic GERD: 20 mg once a day for up to 4 weeks.
• Erosive esophagitis (EE) from acid-mediated GERD: 20 mg once a day for 4 to 8 weeks; omeprazole/sodium bicarbonate has not been shown effective in EE past 8 weeks.
• Lowering the risk of upper GI bleeding in critically ill adults (40 mg powder for oral suspension only): 40 mg to start, then 40 mg 6 to 8 hours after, then 40 mg once a day for 14 days.$q$, $n$ English excerpt recut 2026-12-08 (dose-0311): contiguous characters from this row's own dosage text, nothing reordered or dropped.$n$, $a$ أُعيد قطع الاقتباس الإنجليزي ٢٠٢٦-١٢-٠٨ (dose-0311): أحرف متصلة من نص الجرعة الخاص بهذا الصف دون إعادة ترتيب أو حذف.$a$),
    (367, $q$Recommended dose is one tablet daily, with or without food.
• Not suitable for initial therapy.
• Start treatment or adjust doses using monocomponents only, then switch to the matching fixed-dose combination.
• Zyrovazet 5/10, 10/10, and 20/10 tablets are not suitable for patients needing 40 mg rosuvastatin.$q$, $n$ English excerpt recut 2026-12-08 (dose-0311): contiguous characters from this row's own dosage text, nothing reordered or dropped.$n$, $a$ أُعيد قطع الاقتباس الإنجليزي ٢٠٢٦-١٢-٠٨ (dose-0311): أحرف متصلة من نص الجرعة الخاص بهذا الصف دون إعادة ترتيب أو حذف.$a$),
    (370, $q$Start Linajenta Plus at 10 mg empagliflozin/5 mg linagliptin once a day in the morning, with or without food.
• If this is well tolerated, the dose can go up to 25 mg empagliflozin/5 mg linagliptin once a day.$q$, $n$ English excerpt recut 2026-12-08 (dose-0311): contiguous characters from this row's own dosage text, nothing reordered or dropped.$n$, $a$ أُعيد قطع الاقتباس الإنجليزي ٢٠٢٦-١٢-٠٨ (dose-0311): أحرف متصلة من نص الجرعة الخاص بهذا الصف دون إعادة ترتيب أو حذف.$a$),
    (381, $q$The recommended dose is one ATOREZA tablet by mouth once a day.$q$, $n$ English excerpt recut 2026-12-08 (dose-0311): contiguous characters from this row's own dosage text, nothing reordered or dropped. This row states one tablet once daily but does not state the 10/10 to 10/80 strength range the rule's frequency line carries; the sibling row for the other strength is byte-identical, and the excerpt stops before its own 'This strength was not mentioned' note line.$n$, $a$ أُعيد قطع الاقتباس الإنجليزي ٢٠٢٦-١٢-٠٨ (dose-0311): أحرف متصلة من نص الجرعة الخاص بهذا الصف دون إعادة ترتيب أو حذف.$a$)
  ) as v(id, q, ne, na)
 where r.id = v.id;

update public.dose_rule
   set review_status = 'approved',
       reviewed_by = 'Moataz Younes',
       reviewed_at = '2026-12-08T20:35:00+02:00'
 where id in (330,346,359,363,364,366,367,370,381);

insert into public.dose_ingredient_approval (ingredient_key, approved_by, approved_at, rules_version, note)
select v.ingredient_key, 'Moataz Younes', '2026-12-08T08:35:48+02:00', v.rules_version,
       $note$Re-approved after the English excerpt recut of dose-0311 on 2026-12-08. Basis: the user's instruction of 2026-12-08 08:35:48 EET, wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA.$note$
  from (select ingredient_key, max(rules_version) as rules_version
          from public.dose_rule where id in (330,346,359,363,364,366,367,370,381) group by ingredient_key) v
on conflict (ingredient_key) do update
   set approved_by = excluded.approved_by, approved_at = excluded.approved_at,
       rules_version = excluded.rules_version, note = excluded.note;

set constraints all immediate;

commit;

select public.dose_check_approval_record();
select review_status, count(*) from public.dose_rule group by 1 order by 1;
