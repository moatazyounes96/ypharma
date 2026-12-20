-- dose-0383: label the two clindamycin oral bands with the severity each belongs to.
--
-- Rules 273 and 274 both serve the same oral capsules and together already show both bands, but
-- neither said which band belonged to which severity, so a reader could not tell which line applied
-- to them. The sources make the split: the UK SmPC says "Moderately severe infection, 150 - 300 mg
-- every six hours; severe infection, 300 - 450 mg every six hours", and the Egyptian leaflet already
-- attached to both rules says "usual dose 150-450 mg every six hours, depending on severity of
-- infection". DailyMed labels the lower band "Serious infections", which is why the lower line reads
-- "moderately severe to serious" rather than picking one source's word over the other.
--
-- No number changes: the bands, the maximum single dose and the daily maximum stay exactly as they
-- were. Only the labels and the note are rewritten, and the severity words come from the sources
-- already attached to these rules.

begin;

update clinical.dose_rule
   set freq_en = 'Moderately severe to serious infection: 150 to 300 mg every 6 hours',
       freq_ar = 'عدوى متوسطة الشدة إلى خطيرة: ١٥٠ إلى ٣٠٠ مجم كل ٦ ساعات',
       note_en = coalesce(note_en || ' ', '') || 'Band label added 2026-12-12 (dose-0383): the UK SmPC calls this band moderately severe infection and DailyMed calls it serious infections; the Egyptian leaflet on this rule gives the full range as 150-450 mg every six hours depending on severity.',
       note_ar = coalesce(note_ar || ' ', '') || 'أُضيف وصف الشدة ٢٠٢٦-١٢-١٢: النشرة المصرية على القاعدة تعطي المدى كاملًا ١٥٠-٤٥٠ مجم كل ٦ ساعات حسب شدة العدوى.'
 where rule_id = 273;

update clinical.dose_rule
   set freq_en = 'Severe infection: 300 to 450 mg every 6 hours',
       freq_ar = 'عدوى شديدة: ٣٠٠ إلى ٤٥٠ مجم كل ٦ ساعات',
       note_en = coalesce(note_en || ' ', '') || 'Band label added 2026-12-12 (dose-0383): the UK SmPC calls this band severe infection; the Egyptian leaflet on this rule gives the full range as 150-450 mg every six hours depending on severity.',
       note_ar = coalesce(note_ar || ' ', '') || 'أُضيف وصف الشدة ٢٠٢٦-١٢-١٢: النشرة المصرية على القاعدة تعطي المدى كاملًا ١٥٠-٤٥٠ مجم كل ٦ ساعات حسب شدة العدوى.'
 where rule_id = 274;

commit;

select rule_id, freq_en from clinical.dose_rule where rule_id in (273,274) order by 1;
