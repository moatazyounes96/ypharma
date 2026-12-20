-- dose-0345: two combination rules anchored to the strength their text already names, and one rule's wording changed so it
-- stops counting tablets.
--
-- Review of the 174 products served a fallback rule whose text counts tablets or capsules. Three fixes come out of it here.
--
-- Rules 9 and 10 (paracetamol with caffeine) say "one to two tablets ... paracetamol 500 mg to 1000 mg per dose" and "one
-- tablet per dose, which is paracetamol 500 mg". Their words already fix the tablet at paracetamol 500 mg, but the rules
-- carried no unit strength, so they would also have served a 1000 mg paracetamol tablet, where "one to two tablets" is
-- 1000 to 2000 mg per dose. Setting the unit strength to 500 binds them to the 500 mg tablets the leaflets describe
-- (Panadol Extra, Gescamoli Extra, Abimol Extra). All 16 products currently served are 500 mg paracetamol, so no card
-- changes hands; the cards move from the fallback path to the strength path.
--
-- Rule 227 (cefixime, adult) said "400 mg per day, as one dose or as half a tablet every 12 hours". Half a tablet is only
-- 200 mg on a 400 mg tablet; on a 200 mg tablet it is 100 mg, and on a suspension it means nothing. Its sources state
-- 400 mg daily (DailyMed cefixime; Hebixime row 2067; Flavicef). The wording now states the milligram instead of the
-- tablet: 400 mg per day, as one dose or as 200 mg every 12 hours. Same regimen, no unit assumption. The Arabic line is
-- changed the same way.
--
-- Approved under the user's rule-writing grant of 2026-12-08 08:35:48 EET
-- (wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA).
begin;

update clinical.dose_rule
   set unit_strength_mg = 500,
       note_en = note_en || ' Unit strength set to 500 mg on 2026-12-09 (dose-0345): the rule states a paracetamol 500 mg tablet ("one to two tablets ... paracetamol 500 mg to 1000 mg per dose"), so it is bound to 500 mg paracetamol combination tablets. Without an anchor it would also have served a 1000 mg paracetamol tablet, where one to two tablets is 1000 to 2000 mg per dose.'
 where rule_id = 9;

update clinical.dose_rule
   set unit_strength_mg = 500,
       note_en = note_en || ' Unit strength set to 500 mg on 2026-12-09 (dose-0345): the rule states one tablet of paracetamol 500 mg, so it is bound to 500 mg paracetamol combination tablets and cannot reach a stronger tablet.'
 where rule_id = 10;

update clinical.dose_rule
   set freq_en = '400 mg per day, as one dose or as 200 mg every 12 hours',
       freq_ar = '٤٠٠ مجم يوميًا، جرعة واحدة أو ٢٠٠ مجم كل ١٢ ساعة',
       note_en = note_en || ' Wording changed 2026-12-09 (dose-0345): the line said "half a tablet every 12 hours", which assumes a 400 mg tablet and reads as 100 mg on a 200 mg tablet and as nothing on a suspension. Its sources state 400 mg daily, so the line now states 200 mg every 12 hours. The regimen and every number in it are unchanged.'
 where rule_id = 227;

set constraints all immediate;

commit;

select rule_id, unit_strength_mg, fixed_mg_low, max_daily_mg, review_status from clinical.dose_rule where rule_id in (9,10,227) order by rule_id;
select rule_id, freq_en, freq_ar from clinical.dose_rule where rule_id = 227;
