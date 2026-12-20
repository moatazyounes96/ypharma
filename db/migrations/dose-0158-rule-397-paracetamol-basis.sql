-- dose-0158: rule 397's amount moves from the ibuprofen figure to the paracetamol figure.
-- The row's concentration is 10 mg/mL, which is the paracetamol figure, so a 1000 mg rule renders
-- the 100 mL vial exactly. The ibuprofen 300 mg (as sodium dihydrate 384.36 mg) stays named in the
-- rule text. The map concentration is NOT touched.
update public.dose_rule set review_status='pending' where id = 397;
update public.dose_rule set review_status='approved',
  fixed_mg_low = 1000, fixed_mg_high = 1000, max_single_mg = 1000, max_daily_mg = 4000, max_doses_per_day = 4,
  freq_en = 'One 100 mL vial (paracetamol 1000 mg with ibuprofen 300 mg, present as ibuprofen sodium dihydrate 384.36 mg) as a 15-minute intravenous infusion every 6 hours as needed; never more than 4 vials in 24 hours, which is 4000 mg paracetamol with 1200 mg ibuprofen',
  freq_ar = 'فيال واحد ١٠٠ مل (باراسيتامول ١٠٠٠ مجم مع إيبوبروفين ٣٠٠ مجم، في صورة إيبوبروفين صوديوم ثنائي الماء ٣٨٤٫٣٦ مجم) بالتسريب الوريدي خلال ١٥ دقيقة كل ٦ ساعات حسب الحاجة، وبحد أقصى ٤ فيالات في ٢٤ ساعة، أي ٤٠٠٠ مجم باراسيتامول مع ١٢٠٠ مجم إيبوبروفين',
  note_en = 'The 100 mL vial holds paracetamol 1000 mg with ibuprofen sodium dihydrate 384.36 mg, which is ibuprofen base 300 mg. The rule carries the paracetamol figure because the row''s concentration is 10 mg/mL on the paracetamol basis, so 1000 mg renders the whole 100 mL vial; the ibuprofen figure is named in the frequency text. Adults only: both leaflets say safety and efficacy under 18 are not established, so there is no child rule and none is inferred. The 4000 mg paracetamol ceiling and the 4-vial limit are the same number stated two ways.'
 where id = 397;
select id, fixed_mg_low, max_single_mg, max_daily_mg, review_status, left(freq_en,80) from public.dose_rule where id = 397;
