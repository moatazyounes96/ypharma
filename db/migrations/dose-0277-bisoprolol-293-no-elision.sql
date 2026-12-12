-- dose-0277: rule 293's excerpt restored to the label's contiguous sentence.
--
-- The stored excerpt dropped the label's parenthetical and put a literal "..." in its place. It now reads as printed:
-- "The usual starting dose is 5 mg once daily. In some patients, 2.5 mg may be an appropriate starting dose ( see
-- Bronchospastic Disease in WARNINGS ). If the antihypertensive effect of 5 mg is inadequate, the dose may be
-- increased to 10 mg and then, if necessary, to 20 mg once daily."
-- No number changed: 5 mg start, 2.5 mg alternative, up to 20 mg once daily.
--
-- Approved under the user's rule-writing grant of 2026-12-08 08:35:48 EET
-- (wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA).
begin;
update public.dose_rule
   set source_quote = $q$The usual starting dose is 5 mg once daily. In some patients, 2.5 mg may be an appropriate starting dose ( see Bronchospastic Disease in WARNINGS ). If the antihypertensive effect of 5 mg is inadequate, the dose may be increased to 10 mg and then, if necessary, to 20 mg once daily.$q$,
       note_en = note_en || $n$ Excerpt restored 2026-12-08 (dose-0277): the old copy dropped the label's parenthetical about bronchospastic disease and put a literal "..." in its place. It now reads as printed. No number changed.$n$,
       note_ar = coalesce(note_ar, '') || $na$ أُعيد المقتطف ٢٠٢٦-١٢-٠٨ (dose-0277): كانت النسخة القديمة تحذف عبارة النشرة عن المرض التشنجي الشعبي وتضع مكانها "...". وهو الآن كما طُبع. ولم يتغير أي رقم.$na$
 where id = 293;
insert into public.dose_ingredient_approval (ingredient_key, approved_by, approved_at, rules_version, note)
values ('bisoprolol', 'Moataz Younes', '2026-12-08T08:35:48+02:00',
        (select max(rules_version) from public.dose_rule where ingredient_key = 'bisoprolol'),
        $note$Rule 293 excerpt restored to the label's contiguous sentence. Basis: the user's instruction of 2026-12-08 08:35:48 EET, wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA.$note$)
on conflict (ingredient_key) do update
   set approved_by = excluded.approved_by, approved_at = excluded.approved_at, rules_version = excluded.rules_version, note = excluded.note;
set constraints all immediate;
commit;
select id, review_status, length(source_quote) as chars from public.dose_rule where id = 293;
