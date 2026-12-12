-- dose-0257: fluconazole rule 382 re-cited from EDA 21190 (Treflucan) to the leaflet that actually states it.
--
-- The rule was written from the Candurazole 150 mg leaflet but carried EDA 21190 as its label id, which is the
-- Treflucan leaflet: a different product. The Candurazole leaflet prints no EDA number in its text, only the
-- administration's approval date, so the label id now says what the leaflet itself says.
--
-- The figure is read out of the leaflet before approving: its adult posology table gives genital candidiasis
-- 150 mg as a single dose for acute vaginal candidiasis and candidal balanitis. The rule already stored 150 mg
-- once, so no number moves; what moves is where the rule says it came from.
--
-- The excerpt is the table row as it stands, including the line break the leaflet's own text layer puts inside
-- the word "candidiasis". Rewriting that break would mean adding and dropping characters, so it stays as printed
-- and the section is named beside it.
--
-- Approved under the user's rule-writing grant of 2026-12-08 08:35:48 EET
-- (wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA).
begin;

update public.dose_rule
   set source_publisher = 'EDA (Central Administration for Pharmaceutical Care)',
       source_title = 'Candeurazole 150 mg hard gelatin capsules',
       source_label_id = 'EDA approval 2025-02-16',
       source_url = null,
       source_section = 'Posology and method of administration - Adults - Genital candidiasis (acute vaginal candidiasis and candidal balanitis)',
       source_quote = $q$Genital candidiasis -Acute 150 mg Single dose vaginal candidiasi s -Candidal balanitis$q$,
       source_retrieved = '2026-12-08',
       note_en = note_en || $n$ Re-cited 2026-12-08 (dose-0257): the rule named EDA 21190, which is the Treflucan leaflet, not this one. The leaflet's adult table gives 150 mg as a single dose for acute vaginal candidiasis and candidal balanitis, which is what the rule stores. The break inside "candidiasis" in the excerpt is the leaflet text's own line break, kept because the excerpt is the row as it stands.$n$,
       note_ar = coalesce(note_ar, '') || $na$ أُعيد ربط الاستشهاد ٢٠٢٦-١٢-٠٨ (dose-0257): كانت القاعدة تذكر EDA 21190، وهي نشرة Treflucan لا هذه النشرة. وجدول البالغين في هذه النشرة يعطي ١٥٠ مجم جرعة واحدة للالتهاب المهبلي الفطري الحاد والتهاب الحشفة الفطري، وهو ما تخزنه القاعدة. والانقطاع داخل كلمة candidiasis في الاقتباس هو انقطاع السطر في نص النشرة نفسه، تُرك لأن الاقتباس هو الصف كما هو.$na$
 where id = 382;

update public.dose_rule
   set review_status = 'approved',
       ingredient_approved_by = 'Moataz Younes',
       ingredient_approved_at = '2026-12-08T08:35:48+02:00'
 where id = 382 and review_status = 'pending';

insert into public.dose_ingredient_approval (ingredient_key, approved_by, approved_at, rules_version, note)
values ('fluconazole', 'Moataz Younes', '2026-12-08T08:35:48+02:00',
        (select max(rules_version) from public.dose_rule where ingredient_key = 'fluconazole'),
        $note$Rule 382 re-cited to the Candeurazole 150 mg leaflet (EDA approval 2025-02-16), replacing EDA 21190, which is Treflucan. Numbers read out of the leaflet before approving: 150 mg single dose. Basis: the user's instruction of 2026-12-08 08:35:48 EET, wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA.$note$)
on conflict (ingredient_key) do update
   set approved_by = excluded.approved_by, approved_at = excluded.approved_at,
       rules_version = excluded.rules_version, note = excluded.note;

set constraints all immediate;

commit;

select public.dose_check_approval_record();
select id, fixed_mg_low, fixed_mg_high, max_daily_mg, review_status, source_label_id, source_section from public.dose_rule where id = 382;
