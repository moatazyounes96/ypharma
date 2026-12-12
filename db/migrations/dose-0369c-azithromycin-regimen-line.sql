-- dose-0369c: azithromycin, the regimen line without tablet counting.
--
-- Applying 0369b cost four cards, not the one predicted. One is the intended withhold (60517, patient-information leaflet with no
-- dose figures). The other three are 1797 Azrolid, 77843 Kraze and 5186 Azatribact: each has exactly one active ingredient row and
-- no strength in its dose profile, and they had been carded by the child weight-based rules, whose regimen line does not count
-- tablets. The adult rule said "one 500 mg tablet or two 250 mg tablets a day", and a regimen line that counts tablets is treated by
-- the card function as needing a known pack strength, so those three fell dark for a formatting reason rather than a clinical one.
--
-- The fix keeps the clinical content and moves the tablet counts out of the regimen line: the dose is stated in milligrams, which is
-- true for every pack, and the counts for both pack sizes live in the note.
begin;

update clinical.dose_rule
   set freq_en = '1.5 g in total: 500 mg once daily for 3 days, or 500 mg on day 1 then 250 mg once daily on days 2 to 5.',
       note_en = note_en || ' The tablet counts for the two pack sizes are in this note rather than in the regimen line: one 500 mg tablet or two 250 mg tablets a day for the 3-day course, and one 500 mg tablet on day 1 then one 250 mg tablet a day on days 2 to 5. A regimen line that counts tablets is treated as needing a known pack strength, and three products in this family carry no strength, so counting tablets in the line would leave them dark for a formatting reason rather than a clinical one.',
       reviewed_by = 'Moataz Younes (via main 2026-12-09 23:02 EET, applying his standing delegation اكتب واعتمد مباشرة of 2026-12-08 08:35:48 EET, message wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA)',
       reviewed_at = now(), updated_at = now()
 where rule_id = 466
   and freq_en like '%tablet%';

commit;

select rule_id, left(freq_en,90) freq, (freq_en ~* '(tablet|capsule|caplet)') counts_units, review_status
  from clinical.dose_rule where rule_id=466;
