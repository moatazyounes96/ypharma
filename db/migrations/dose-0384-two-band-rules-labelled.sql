-- dose-0384: rule 19 presents both ibuprofen bands with their situations, rule 314 and 277 keep their
-- numbers and record why.
--
-- Rule 19 (ibuprofen 600 mg tablets): the sources state two daily bands, "1200-1800 mg daily in
-- divided doses" for rheumatic conditions and "600-1200 mg/day maintenance ... suits some patients",
-- plus a single-dose ceiling of 800 mg and a daily ceiling of 2400 mg. The card showed only the
-- per-dose 600 mg line as if it were the whole answer. The bands are now both stated in the label
-- text; fixed_mg_low/high, max_single_mg and max_daily_mg are unchanged, so no number moves.
--
-- Rule 314 (dexamethasone): the 0.5-10 mg line in one source is the same variable adult starting
-- range stated slightly wider, not a second starting situation, so the band stays 0.75-9 mg and the
-- difference is recorded on the row instead of being presented as a second band.
--
-- Rule 277 (quetiapine): the 200-800 mg range in its source is the titration that leads to the
-- 400-800 mg maintenance dose, which is not the shape of a second band. The row is left exactly as
-- it is and the reason is recorded on it.

begin;

update clinical.dose_rule
   set freq_en = '600 mg (one tablet) per dose. The leaflets give 1,200 to 1,800 mg a day in divided doses for rheumatic conditions, and some patients are maintained on 600 to 1,200 mg a day; a single dose must not exceed 800 mg and the daily maximum is 2,400 mg',
       freq_ar = '٦٠٠ مجم (قرص واحد) لكل جرعة. النشرات تعطي ١٢٠٠ إلى ١٨٠٠ مجم يوميًا على جرعات مقسمة للحالات الروماتيزمية، وبعض المرضى يستمرون على ١٢٠٠-٦٠٠ مجم يوميًا؛ والجرعة الواحدة لا تزيد على ٨٠٠ مجم والحد الأقصى اليومي ٢٤٠٠ مجم',
       note_en = coalesce(note_en || ' ', '') || 'Both bands stated 2026-12-12 (dose-0384): Alphafen and Flabu leaflets give 600-1200 mg a day as maintenance for some patients, Flabu, Brufen Cold and Profusol give 1200-1800 mg a day, Profusol caps a single dose at 800 mg and Brufen Cold caps the day at 2400 mg. No dose value changed.',
       note_ar = coalesce(note_ar || ' ', '') || 'أُضيف المدى الآخر ٢٠٢٦-١٢-١٢: نشرات ألفافين وفلابو تعطي ٦٠٠-١٢٠٠ مجم يوميًا لبعض المرضى، وفلابو وبروفين كولد وبروفيسول تعطي ١٢٠٠-١٨٠٠ مجم يوميًا. لم تتغير أي قيمة.'
 where rule_id = 19;

update clinical.dose_rule
   set note_en = coalesce(note_en || ' ', '') || 'Checked 2026-12-12 (dose-0384): four sources give 0.75 to 9 mg a day as the variable adult starting range; the Orazone leaflet states the same range slightly wider as "0.5 - 10 mg ... usually enough". That is the same starting situation, not a second one, so the band is left at 0.75-9 mg and the wider line is recorded here rather than presented as a second band.'
 where rule_id = 314;

update clinical.dose_rule
   set note_en = coalesce(note_en || ' ', '') || 'Left as written 2026-12-12 (dose-0384): the 200-800 mg range in the DailyMed quote is the titration that leads to the 400-800 mg maintenance dose, not a second band for a different situation. Rewriting it as two bands would misstate the regimen.'
 where rule_id = 277;

commit;

select rule_id, left(freq_en,90) from clinical.dose_rule where rule_id in (19,277,314) order by 1;
