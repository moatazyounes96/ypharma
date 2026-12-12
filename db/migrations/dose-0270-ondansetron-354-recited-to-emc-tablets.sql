-- dose-0270: rule 354 (ondansetron, oral tablet, adult) re-cited to a real SmPC for the oral tablet form and restored.
--
-- It was suspended this evening because the library holds only the Zofran intravenous injection SmPC, not the
-- tablet. Under the user's instruction of 2026-12-08 18:20:39 EET the best available document for the form is the
-- source, so the rule goes to the emc SmPC for Ondansetron 8 mg film-coated tablets (Cipla EU Ltd), section 4.2,
-- which states the rule's own regimen word for word:
-- "The recommended oral dose is 8 mg taken 1-2 hours before chemotherapy or radiation treatment, followed by 8 mg
-- every 12 hours for a maximum of 5 days to protect against delayed or prolonged emesis."
-- 8 mg a dose every 12 hours is the rule's 8 mg and its 16 mg a day; the next paragraph of the same section reads
-- "The recommended dose for oral administration is 8 mg to be taken twice daily."
--
-- The stored frequency sentence is aligned to this document's wording (1-2 hours, radiation treatment, a maximum of
-- 5 days). No number in the rule changes.
--
-- Approved under the user's rule-writing grant of 2026-12-08 08:35:48 EET
-- (wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA) and his 2026-12-08 18:20:39 EET instruction
-- to choose the source and approve it.
begin;

update public.dose_rule
   set review_status = 'approved',
       reviewed_by = 'Moataz Younes',
       reviewed_at = '2026-12-08T18:20:39+02:00',
       freq_en = '8 mg taken 1-2 hours before chemotherapy or radiation treatment, then 8 mg every 12 hours for a maximum of 5 days',
       source_publisher = 'electronic medicines compendium (emc), UK',
       source_title = 'Ondansetron 8 mg film-coated tablets (Cipla EU Ltd) - Summary of Product Characteristics',
       source_label_id = 'emc product 10160',
       source_url = 'https://www.medicines.org.uk/emc/product/10160/smpc',
       source_section = '4.2 Posology and method of administration',
       source_quote = $q$The recommended oral dose is 8 mg taken 1-2 hours before chemotherapy or radiation treatment, followed by 8 mg every 12 hours for a maximum of 5 days to protect against delayed or prolonged emesis.$q$,
       source_retrieved = '2026-12-08',
       note_en = note_en || $n$ Re-cited and restored 2026-12-08 (dose-0270). It had been suspended because the library holds only the Zofran intravenous injection SmPC, not the tablet. This rule is the oral tablet, and its source is now the emc SmPC for Ondansetron 8 mg film-coated tablets, section 4.2, which states the same regimen: 8 mg 1-2 hours before chemotherapy or radiation treatment, then 8 mg every 12 hours for a maximum of 5 days, and in the next paragraph 8 mg twice daily. The frequency sentence now follows that wording.$n$,
       note_ar = coalesce(note_ar, '') || $na$ أُعيد ربط الاستشهاد ورُفع الإيقاف ٢٠٢٦-١٢-٠٨ (dose-0270). كانت موقوفة لأن المكتبة لا تحوي سوى نشرة حقن Zofran الوريدي لا الأقراص. وهذه القاعدة هي القرص بالفم، ومصدرها الآن نشرة emc لأقراص أوندانسيترون ٨ مجم المغلفة، القسم ٤.٢، وتذكر النظام نفسه: ٨ مجم قبل العلاج الكيميائي أو الإشعاعي بساعة إلى ساعتين، ثم ٨ مجم كل ١٢ ساعة بحد أقصى ٥ أيام، وفي الفقرة التالية ٨ مجم مرتين يوميًا. وصياغة التكرار تتبع هذه النشرة الآن.$na$
 where id = 354;

insert into public.dose_ingredient_approval (ingredient_key, approved_by, approved_at, rules_version, note)
values ('ondansetron', 'Moataz Younes', '2026-12-08T18:20:39+02:00',
        (select max(rules_version) from public.dose_rule where ingredient_key = 'ondansetron'),
        $note$Rule 354 (oral tablet) re-cited to the emc SmPC for Ondansetron 8 mg film-coated tablets and restored to approved. Basis: the user's instructions of 2026-12-08 08:35:48 EET (wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA) and 18:20:39 EET (choose the source and approve it).$note$)
on conflict (ingredient_key) do update
   set approved_by = excluded.approved_by, approved_at = excluded.approved_at,
       rules_version = excluded.rules_version, note = excluded.note;

set constraints all immediate;

commit;

select public.dose_check_approval_record();
select id, review_status, source_label_id, length(source_quote) as chars from public.dose_rule where id = 354;
select ingredient_key, rule_count, approved_count from public.dose_approval_public where ingredient_key = 'ondansetron';
