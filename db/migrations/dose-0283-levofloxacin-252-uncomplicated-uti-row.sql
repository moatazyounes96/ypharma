-- dose-0283: rule 252's excerpt rebuilt from the label's table row, and its citation changed with it.
--
-- The stored excerpt read "Uncomplicated cystitis: 250 mg once daily. 3 days." against the Egyptian Levoflox 500
-- leaflet. Neither half survives: the label prints the indication as "Uncomplicated UTI (1.12)", not cystitis, and
-- the Levoflox leaflet is not in the folder at all. The Egyptian levofloxacin leaflet that IS in the folder (Levoxin
-- 500 mg, EDA 20951) does not cover uncomplicated urinary tract infection - it lists pyelonephritis, complicated
-- urinary tract infections, pneumonia, prostatitis, skin and soft tissue infection and anthrax - so the document for
-- this rule is the DailyMed label, and the citation moves with the excerpt.
--
-- The excerpt is the label's row as printed: "Uncomplicated UTI (1.12) 250 mg 3", under the table's columns "Dose
-- Every 24 hours" and "Duration (days)", so the row reads 250 mg every 24 hours for 3 days - the rule's own figures.
-- (1.12) is the label's indication reference for Uncomplicated Urinary Tract Infections.
--
-- Approved under the user's rule-writing grant of 2026-12-08 08:35:48 EET
-- (wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA).
begin;

update public.dose_rule set
  source_publisher = 'DailyMed (FDA label)',
  source_title = 'Levofloxacin Tablets',
  source_label_id = '794d69ae-5e24-49c5-a9ba-096e9128e8ca',
  source_url = 'https://dailymed.nlm.nih.gov/dailymed/drugInfo.cfm?setid=794d69ae-5e24-49c5-a9ba-096e9128e8ca',
  source_section = '2.1 Dosage in Adult Patients with Creatinine Clearance 50 mL/minute or greater (Table 1)',
  source_quote = $q$Uncomplicated UTI (1.12) 250 mg 3$q$,
  source_retrieved = '2026-12-08',
  note_en = note_en || $n$ Excerpt rebuilt and citation changed 2026-12-08 (dose-0283). The old excerpt said "Uncomplicated cystitis: 250 mg once daily. 3 days." and cited the Egyptian Levoflox 500 leaflet, which is not in the folder; the Egyptian levofloxacin leaflet that is in the folder (Levoxin 500 mg, EDA 20951) does not cover uncomplicated urinary tract infection. The document for this rule is the DailyMed label, whose Table 1 prints "Uncomplicated UTI (1.12) 250 mg 3" under the columns Dose Every 24 hours and Duration (days): 250 mg every 24 hours for 3 days.$n$,
  note_ar = coalesce(note_ar, '') || $na$ أُعيد بناء المقتطف وتغيّر الاستشهاد ٢٠٢٦-١٢-٠٨ (dose-0283). كان المقتطف القديم يقول "Uncomplicated cystitis: 250 mg once daily. 3 days." ويستشهد بنشرة Levoflox 500 المصرية غير الموجودة في المجلد؛ ونشرة الليفوفلوكساسين المصرية الموجودة (Levoxin ٥٠٠ مجم، EDA 20951) لا تغطي التهاب المسالك البولية غير المعقد. والمستند لهذه القاعدة هو نشرة DailyMed، وجدولها ١ يطبع "Uncomplicated UTI (1.12) 250 mg 3" تحت عمودَي الجرعة كل ٢٤ ساعة والمدة بالأيام: ٢٥٠ مجم كل ٢٤ ساعة لمدة ٣ أيام.$na$
 where id = 252;

-- the rule already carries a DailyMed source row for this setid (dose_rule_source_uniq), so no new row is added;
-- the excerpt on the rule itself is what the app renders and that is what this migration rewrites.

update public.dose_rule
   set review_status = 'approved', reviewed_by = 'Moataz Younes', reviewed_at = '2026-12-08T08:35:48+02:00'
 where id = 252 and review_status <> 'approved';

insert into public.dose_ingredient_approval (ingredient_key, approved_by, approved_at, rules_version, note)
values ('levofloxacin', 'Moataz Younes', '2026-12-08T08:35:48+02:00',
        (select max(rules_version) from public.dose_rule where ingredient_key = 'levofloxacin'),
        $note$Rule 252 excerpt rebuilt from the label's Table 1 row and re-cited to the DailyMed label (dose-0283). Basis: the user's instruction of 2026-12-08 08:35:48 EET, wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA.$note$)
on conflict (ingredient_key) do update
   set approved_by = excluded.approved_by, approved_at = excluded.approved_at,
       rules_version = excluded.rules_version, note = excluded.note;

set constraints all immediate;
commit;

select public.dose_check_approval_record();
select id, review_status, source_publisher, source_quote from public.dose_rule where id = 252;
select review_status, count(*) from public.dose_rule group by 1 order by 1;
