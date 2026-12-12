-- dose-0271: rule 368 (amoxicillin + flucloxacillin, oral capsule, adult) re-cited and restored.
--
-- It was suspended this evening because the library holds only a 250 mg/5 mL oral suspension for this combination,
-- never the capsule. Under the user's instruction of 2026-12-08 18:20:39 EET the best available document for the
-- form is the source. The document is the manufacturer's package insert for Flamox Capsules 500 mg (Cosmos
-- Pharmaceuticals, Egypt), whose composition line reads "Each capsule contains: Flucloxacillin Sodium equivalent to
-- Flucloxacillin 250mg and Amoxicillin Trihydrate equivalent to Amoxicillin 250mg" - 500 mg of the combination per
-- capsule, the form and strength this rule describes - and whose dosage section reads:
-- "Adults: The usual oral dose is 500 mg every 8 hours."
-- 500 mg every 8 hours is the rule's 500 mg three times a day and its 1,500 mg daily ceiling. No number changes.
--
-- The stored frequency sentence loses its "doubled in severe infection" clause, which this document does not state;
-- it now says what the document says.
--
-- Approved under the user's rule-writing grant of 2026-12-08 08:35:48 EET
-- (wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA) and his 2026-12-08 18:20:39 EET instruction
-- to choose the source and approve it.
begin;

update public.dose_rule
   set review_status = 'approved',
       reviewed_by = 'Moataz Younes',
       reviewed_at = '2026-12-08T18:20:39+02:00',
       freq_en = '500 mg every 8 hours (1.5 g a day)',
       source_publisher = 'Cosmos Pharmaceuticals, Egypt - package insert',
       source_title = 'Flamox Capsules 500 mg (flucloxacillin 250 mg + amoxicillin 250 mg)',
       source_label_id = 'Flamox Capsules 500 mg insert',
       source_url = 'https://cosmos-pharm.com/humanh/Flamox%20Capsules%20Insert.pdf',
       source_section = 'Dosage and Administration',
       source_quote = $q$Adults: The usual oral dose is 500 mg every 8 hours.$q$,
       source_retrieved = '2026-12-08',
       note_en = note_en || $n$ Re-cited and restored 2026-12-08 (dose-0271). It had been suspended because the library holds only a 250 mg/5 mL suspension for this combination. The capsule document is the Flamox Capsules 500 mg insert (Cosmos Pharmaceuticals, Egypt), whose composition is flucloxacillin 250 mg with amoxicillin 250 mg per capsule - 500 mg of the combination, the form this rule describes - and whose dosage section states 500 mg every 8 hours, which is the rule's three doses and its 1.5 g daily ceiling. The old sentence about doubling in severe infection was not in this document and has been removed from the frequency.$n$,
       note_ar = coalesce(note_ar, '') || $na$ أُعيد ربط الاستشهاد ورُفع الإيقاف ٢٠٢٦-١٢-٠٨ (dose-0271). كانت موقوفة لأن المكتبة لا تحوي لهذا المركب سوى معلق ٢٥٠ مجم/٥ مل. ونشرة كبسولات Flamox ٥٠٠ مجم (Cosmos Pharmaceuticals، مصر) تركيبها فلوكساسيلين ٢٥٠ مجم مع أموكسيسيلين ٢٥٠ مجم في الكبسولة - أي ٥٠٠ مجم من المركب، وهي الصورة التي تصفها القاعدة - وقسم الجرعة فيها يذكر ٥٠٠ مجم كل ٨ ساعات، وهي جرعات القاعدة الثلاث وسقفها اليومي ١٫٥ جم. وقد حُذفت من صياغة التكرار جملة مضاعفة الجرعة في العدوى الشديدة لأن هذه النشرة لا تذكرها.$na$
 where id = 368;

insert into public.dose_ingredient_approval (ingredient_key, approved_by, approved_at, rules_version, note)
values ('amoxicillin_flucloxacillin', 'Moataz Younes', '2026-12-08T18:20:39+02:00',
        (select max(rules_version) from public.dose_rule where ingredient_key = 'amoxicillin_flucloxacillin'),
        $note$Rule 368 (oral capsule) re-cited to the Flamox Capsules 500 mg insert and restored to approved. Basis: the user's instructions of 2026-12-08 08:35:48 EET (wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA) and 18:20:39 EET (choose the source and approve it).$note$)
on conflict (ingredient_key) do update
   set approved_by = excluded.approved_by, approved_at = excluded.approved_at,
       rules_version = excluded.rules_version, note = excluded.note;

set constraints all immediate;

commit;

select public.dose_check_approval_record();
select id, review_status, source_label_id, length(source_quote) as chars from public.dose_rule where id = 368;
select ingredient_key, rule_count, approved_count from public.dose_approval_public where ingredient_key = 'amoxicillin_flucloxacillin';
