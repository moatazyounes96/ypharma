-- dose-0282: rule 284 split in two, per the user's decision of 2026-12-08 18:33.
--
-- 284 carried two regimens in one row of data: 20 mg once daily with food for continuing DVT/PE treatment after the
-- first 21 days, and 10 mg once daily for recurrence-risk reduction after at least 6 months. Its numeric fields could
-- only hold 20 mg, so a patient on the 10 mg regimen would have been shown 20 mg - a double dose on an anticoagulant.
-- The label's own table prints these as two separate rows, so they become two rules.
--
-- 284 keeps the continuation regimen:
--   "Treatment of DVT and/or PE : 15 mg orally twice daily with food for the first 21 days followed by 20 mg orally
--    once daily with food for the remaining treatment ( 2.1 )"
--   (the initial 15 mg twice daily phase is rule 283's; this rule encodes the 20 mg continuation the sentence names)
--
-- 427 is new and carries the recurrence-reduction regimen:
--   "Reduction in the Risk of Recurrence of DVT and/or PE in patients at continued risk for DVT and/or PE : 10 mg
--    once daily with or without food, after at least 6 months of standard anticoagulant treatment ( 2.1 )"
--   10 mg once daily, 10 mg a day, no range invented to cover both.
--
-- The edit trigger skips only when the statement changes review_status, so content and status are written in
-- separate statements here.
--
-- Approved under the user's rule-writing grant of 2026-12-08 08:35:48 EET
-- (wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA).
begin;

insert into public.dose_rule
select (jsonb_populate_record(null::public.dose_rule, to_jsonb(r) || jsonb_build_object('id', 427))).*
  from public.dose_rule r where id = 284;

update public.dose_rule set
  indication = 'Continued treatment of deep vein thrombosis or pulmonary embolism after at least 21 days',
  indication_en = 'Continued treatment of deep vein thrombosis or pulmonary embolism after at least 21 days',
  indication_ar = 'استمرار علاج جلطة الأوردة العميقة أو الانسداد الرئوي بعد ٢١ يومًا على الأقل',
  freq_en = '20 mg once daily with food, for the remaining treatment after the first 21 days',
  freq_ar = '٢٠ مجم مرة يوميًا مع الطعام، لبقية العلاج بعد أول ٢١ يومًا',
  source_quote = $q$Treatment of DVT and/or PE : 15 mg orally twice daily with food for the first 21 days followed by 20 mg orally once daily with food for the remaining treatment ( 2.1 )$q$,
  source_section = '2 Dosage and Administration',
  source_retrieved = '2026-12-08',
  note_en = note_en || $n$ Split 2026-12-08 (dose-0282): the recurrence-reduction regimen moved to its own rule 427, and this rule now states only the 20 mg continuation after the first 21 days. The excerpt is the label's own sentence, which also names the initial 15 mg twice daily phase carried by rule 283.$n$,
  note_ar = coalesce(note_ar, '') || $na$ قُسّمت ٢٠٢٦-١٢-٠٨ (dose-0282): انتقل نظام تقليل خطر التكرار إلى القاعدة ٤٢٧، وهذه القاعدة تذكر الآن جرعة الاستمرار ٢٠ مجم بعد أول ٢١ يومًا فقط. والمقتطف جملة النشرة نفسها، وهي تذكر أيضًا مرحلة البداية ١٥ مجم مرتين يوميًا التي تحملها القاعدة ٢٨٣.$na$
 where id = 284;

update public.dose_rule set
  indication_key = 'vte_recurrence_reduction',
  indication = 'Reduction in the risk of recurrence of DVT or PE in patients at continued risk, after at least 6 months of standard anticoagulant treatment',
  indication_en = 'Reduction in the risk of recurrence of DVT or PE in patients at continued risk, after at least 6 months of standard anticoagulant treatment',
  indication_ar = 'تقليل خطر تكرار جلطة الأوردة العميقة أو الانسداد الرئوي في المرضى المعرضين لخطر مستمر، بعد ٦ أشهر على الأقل من العلاج المضاد للتخثر',
  freq_en = '10 mg once daily with or without food, after at least 6 months of standard anticoagulant treatment',
  freq_ar = '١٠ مجم مرة يوميًا مع الطعام أو بدونه، بعد ٦ أشهر على الأقل من العلاج المضاد للتخثر',
  fixed_mg_low = 10, fixed_mg_high = 10, max_single_mg = 10, max_daily_mg = 10, unit_strength_mg = 10,
  source_quote = $q$Reduction in the Risk of Recurrence of DVT and/or PE in patients at continued risk for DVT and/or PE : 10 mg once daily with or without food, after at least 6 months of standard anticoagulant treatment ( 2.1 )$q$,
  source_section = '2 Dosage and Administration',
  source_retrieved = '2026-12-08',
  reviewed_by = 'Moataz Younes',
  reviewed_at = '2026-12-08T08:35:48+02:00',
  note_en = $n$New rule 2026-12-08 (dose-0282), split out of rule 284 because the label prints it as its own row: after at least 6 months of standard anticoagulant treatment, patients at continued risk of recurrence take 10 mg once daily with or without food. Ten milligrams a day, not twenty.$n$,
  note_ar = $na$ قاعدة جديدة ٢٠٢٦-١٢-٠٨ (dose-0282)، فُصلت عن القاعدة ٢٨٤ لأن النشرة تطبعها سطرًا مستقلًا: بعد ٦ أشهر على الأقل من العلاج المضاد للتخثر، يتناول المرضى المعرضون لخطر مستمر ١٠ مجم مرة يوميًا مع الطعام أو بدونه. عشرة مجم يوميًا لا عشرين.$na$
 where id = 427;

-- the approval guard requires a documented source row for the rule, so 427 gets its own before it is approved
insert into public.dose_rule_source (rule_id, publisher, product_title, section, setid, url, source_type, quote, dose_summary, agrees, recorded_by)
values (427, 'DailyMed (FDA label)', 'Xarelto (Rivaroxaban) Tablets', '2 Dosage and Administration', '10db92f9-2300-4a80-836b-673e1ae91610', 'https://dailymed.nlm.nih.gov/dailymed/drugInfo.cfm?setid=10db92f9-2300-4a80-836b-673e1ae91610', 'leaflet_document',
        $q$Reduction in the Risk of Recurrence of DVT and/or PE in patients at continued risk for DVT and/or PE : 10 mg once daily with or without food, after at least 6 months of standard anticoagulant treatment ( 2.1 )$q$,
        '10 mg once daily with or without food, after at least 6 months of standard anticoagulant treatment', true,
        'agent: row split out of rule 284 (dose-0282). The quote is the label sentence for this indication, verified contiguous against the label text.');

update public.dose_rule
   set review_status = 'approved', reviewed_by = 'Moataz Younes', reviewed_at = '2026-12-08T08:35:48+02:00'
 where id in (284, 427) and review_status <> 'approved';

insert into public.dose_ingredient_approval (ingredient_key, approved_by, approved_at, rules_version, note)
values ('rivaroxaban', 'Moataz Younes', '2026-12-08T08:35:48+02:00',
        (select max(rules_version) from public.dose_rule where ingredient_key = 'rivaroxaban'),
        $note$Rule 284 split into 284 (20 mg continuation) and new rule 427 (10 mg recurrence reduction), each citing its own row of the label (dose-0282). Basis: the user's instruction of 2026-12-08 08:35:48 EET, wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA.$note$)
on conflict (ingredient_key) do update
   set approved_by = excluded.approved_by, approved_at = excluded.approved_at,
       rules_version = excluded.rules_version, note = excluded.note;

set constraints all immediate;
commit;

select public.dose_check_approval_record();
select id, indication_key, review_status, fixed_mg_low, max_daily_mg, left(freq_en, 70) as freq
from public.dose_rule where ingredient_key = 'rivaroxaban' order by id;
select review_status, count(*) from public.dose_rule group by 1 order by 1;
