-- dose-0267: rule 371 (chlorpheniramine + paracetamol + pseudoephedrine, oral solid) re-cited and restored.
--
-- It was suspended this evening because the brand it named, Fever N Flu, has no leaflet in the library. Under the
-- user's instruction of 2026-12-08 18:20:39 EET the best available document for the form is the source, so the rule
-- goes to the Egyptian leaflet that describes the same caplet and states the same regimen:
-- EDA 27730, CETAL COLD AND FLU caplets - paracetamol 500 mg, pseudoephedrine hydrochloride 30 mg,
-- chlorpheniramine maleate 2 mg - "Adults and children 12 years and over: 2 caplets taken with water every 6 hours
-- as necessary, maximum 8 caplets within 24 hours."
--
-- Two caplets are the rule's own figures: 1,000 mg paracetamol with 4 mg chlorpheniramine and 60 mg pseudoephedrine,
-- and eight caplets a day are its 4,000 mg paracetamol ceiling. Nothing in the rule's numbers changes; the citation
-- and the excerpt do, and the suspension is lifted.
--
-- Approved under the user's rule-writing grant of 2026-12-08 08:35:48 EET
-- (wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA) and his 2026-12-08 18:20:39 EET instruction
-- to choose the source and approve it.
begin;

update public.dose_rule
   set review_status = 'approved',
       reviewed_by = 'Moataz Younes',
       reviewed_at = '2026-12-08T18:20:39+02:00',
       source_publisher = 'EDA (Central Administration for Pharmaceutical Care)',
       source_title = 'CETAL COLD AND FLU caplets (paracetamol 500 mg, pseudoephedrine hydrochloride 30 mg, chlorpheniramine maleate 2 mg)',
       source_label_id = 'EDA 27730',
       source_url = null,
       source_section = 'Dose and Method of administration',
       source_quote = $q$Adults and children 12 years and over: 2 caplets taken with water every 6 hours as necessary, maximum 8 caplets within 24 hours.$q$,
       source_retrieved = '2026-12-08',
       note_en = note_en || $n$ Re-cited and restored 2026-12-08 (dose-0267). It had been suspended because the Fever N Flu brand it named has no leaflet in the library. EDA 27730 is the same caplet the rule describes - paracetamol 500 mg, pseudoephedrine 30 mg, chlorpheniramine 2 mg - and states the regimen the rule stores: 2 caplets every 6 hours, maximum 8 in 24 hours, which is 1,000 mg paracetamol per dose and 4,000 mg a day.$n$,
       note_ar = coalesce(note_ar, '') || $na$ أُعيد ربط الاستشهاد ورُفع الإيقاف ٢٠٢٦-١٢-٠٨ (dose-0267). كانت موقوفة لأن العلامة Fever N Flu التي كانت تذكرها لا نشرة لها في المكتبة. ونشرة EDA 27730 هي نفس القرص الذي تصفه القاعدة - باراسيتامول ٥٠٠ مجم وسودوإيفيدرين ٣٠ مجم وكلورفينيرامين ٢ مجم - وتذكر النظام نفسه: قرصان كل ٦ ساعات بحد أقصى ٨ أقراص في ٢٤ ساعة، أي ١٠٠٠ مجم باراسيتامول للجرعة و٤٠٠٠ مجم يوميًا.$na$
 where id = 371;

insert into public.dose_ingredient_approval (ingredient_key, approved_by, approved_at, rules_version, note)
values ('chlorpheniramine_paracetamol_pseudoephedrine', 'Moataz Younes', '2026-12-08T18:20:39+02:00',
        (select max(rules_version) from public.dose_rule where ingredient_key = 'chlorpheniramine_paracetamol_pseudoephedrine'),
        $note$Rule 371 re-cited to EDA 27730 (CETAL COLD AND FLU caplets) and restored to approved; rule 372 remains suspended pending a document for the 650/4/60 tablet. Basis: the user's instructions of 2026-12-08 08:35:48 EET (wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA) and 18:20:39 EET (choose the source and approve it).$note$)
on conflict (ingredient_key) do update
   set approved_by = excluded.approved_by, approved_at = excluded.approved_at,
       rules_version = excluded.rules_version, note = excluded.note;

set constraints all immediate;

commit;

select public.dose_check_approval_record();
select id, review_status, source_label_id, length(source_quote) as chars from public.dose_rule where id = 371;
select ingredient_key, rule_count, approved_count from public.dose_approval_public where ingredient_key = 'chlorpheniramine_paracetamol_pseudoephedrine';
