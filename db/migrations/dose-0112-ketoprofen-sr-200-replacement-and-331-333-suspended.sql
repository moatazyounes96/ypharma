-- dose-0112: ketoprofen 200 mg extended-release rule 385, properly sourced, and rules 331 and 333
-- suspended in the same batch so no pack goes dark in between.
--
-- Why 331 and 333 go: both cite "Ketofan (row 69) 100 to 200 mg once daily" and "Kupan (row 1347)
-- 200 mg once daily", and no Kupan prolonged-release document exists in the owner's Drive (the only
-- Kupan leaflet is EDA 21603, Kupan 50 mg capsules, twice daily, maximum 200 mg). Main, 2026-12-08
-- 12:35:27 and 12:37:57 EET: a rule that cannot produce its second citation is replaced, not edited.
--
-- Rule 385's two documents, each with the upstream it declares, because the upstream matters as
-- much as the publisher (main, 2026-12-08 12:40:14 EET):
--   Ketofan 200 SR capsules, European Egyptian Pharmaceutical Industries, EDA 23269, approved
--   14/2/2023, declares "According to: HPRA": "The usual total daily dose is 100 to 200 mg as a
--   single dose to be taken with food. The maximum daily dose is 200 mg."
--   Gesifast SR 200 mg tablets, NAPCO Pharma, EDA 38149, Health Canada format label: "Patients with
--   rheumatoid arthritis or osteoarthritis on a maintenance dose of 200 mg/day may be changed to a
--   once daily dose of Gesifast SR 200 mg tablets ... The total daily dose of Gesifast SR tablets
--   should not exceed 200 mg per day."
-- Different declared upstreams (HPRA and Health Canada), which is the pairing the invariant is
-- after. They agree on once daily, on 200 mg and on the 200 mg ceiling; the 100 mg lower end is
-- stated by Ketofan only and the rule note says so.
--
-- No 150 mg replacement in this batch, deliberately: Ketofan 150 mg (EDA 35133) is not extended
-- release, it is a 150 mg scored tablet for migraine attacks, "start treatment with a half of
-- ketofan tablet (i.e. 75 mg) per attack", at most one dose per attack. The only extended-release
-- 150 mg document in the folder is Gesifast SR 150 (EDA 27843), a single document. The 150 mg packs
-- need an as-needed migraine rule of their own, which is a separate decision.

insert into public.dose_rule (id, ingredient_key, ingredient_label, route, population,
  age_min_months, age_max_months, per, fixed_mg_low, fixed_mg_high, interval_hours,
  max_doses_per_day, max_single_mg, max_daily_mg, freq_en, freq_ar, note_en, note_ar,
  source_publisher, source_title, source_section, source_quote, source_retrieved,
  review_status, reviewed_by, reviewed_at, rule_scope, required_ingredient_count, dose_basis,
  doses_per_day_min, doses_per_day_max, indication_key, indication_en, indication_ar,
  form_filter, rules_version, unit_strength_mg, dose_unit)
values (385, 'ketoprofen', 'Ketoprofen', 'oral', 'adult',
  216, null, 'per_day', 100, 200, 24,
  1, 200, 200,
  '100 to 200 mg once a day, taken with food; no more than 200 mg in 24 hours',
  'من ١٠٠ إلى ٢٠٠ مجم مرة واحدة يوميًا مع الطعام؛ ولا يزيد المجموع عن ٢٠٠ مجم في ٢٤ ساعة',
  'The extended-release ketoprofen rule, bound to the 200 mg pack by unit strength. Ketofan 200 SR (EDA 23269, declares According to: HPRA) states 100 to 200 mg as a single daily dose with a 200 mg maximum. Gesifast SR 200 (EDA 38149, Health Canada format label) states that a patient on 200 mg a day may move to a once daily 200 mg tablet and that the total daily dose must not exceed 200 mg. The two declare different upstreams, so this is two authorities, not one transcribed twice. The 100 mg lower end of the range is stated by Ketofan only. Gesifast allows up to 300 mg a day in a severe flare; the rule keeps the 200 mg ceiling the owner decided on.',
  'قاعدة كيتوبروفين ممتدة المفعول، مرتبطة بعبوة ٢٠٠ مجم بحسب قوة الوحدة. كيتوفان ٢٠٠ SR (هيئة الدواء ٢٣٢٦٩، تذكر أنها وفق HPRA) تعطي ١٠٠ إلى ٢٠٠ مجم جرعة واحدة يوميًا بحد أقصى ٢٠٠ مجم. جيسيفاست SR ٢٠٠ (هيئة الدواء ٣٨١٤٩، نشرة بصيغة Health Canada) تذكر أن من كان على ٢٠٠ مجم يوميًا يمكن تحويله إلى قرص واحد ٢٠٠ مجم يوميًا، وأن مجموع الجرعة اليومية لا يزيد عن ٢٠٠ مجم. المستندان يذكران جهتين مرجعيتين مختلفتين. الحد الأدنى ١٠٠ مجم مذكور في كيتوفان فقط.',
  'Egyptian leaflets - Ketofan 200 SR (EDA 23269) and Gesifast SR 200 mg (EDA 38149)',
  'Ketofan 200 SR capsules (European Egyptian Pharmaceutical Industries); Gesifast SR 200 mg tablets (NAPCO Pharma)',
  '4.2 Posology and method of administration / 4.2 Recommended Dose and Dosage Adjustment - adults',
  'The usual total daily dose is 100 to 200 mg as a single dose to be taken with food. The maximum daily dose is 200 mg. / Patients with rheumatoid arthritis or osteoarthritis on a maintenance dose of 200 mg/day may be changed to a once daily dose of Gesifast SR 200 mg tablets administered in the morning or evening. The total daily dose of Gesifast SR tablets should not exceed 200 mg per day.',
  '2026-12-08',
  'pending', 'Moataz Younes (WhatsApp 2026-12-08 08:35:48 EET)', '2026-12-08T10:41:00+00:00',
  'single', 1, 'per_day', 1, 1,
  'pain_sr_200mg', 'Pain and inflammation, 200 mg extended-release', 'ألم والتهاب، ٢٠٠ مجم ممتد المفعول',
  'oral_solid', 3, 200, 'mg');

insert into public.dose_rule_source (rule_id, publisher, product_title, setid, section, quote, dose_summary, agrees, recorded_by) values
 (385, 'Egyptian leaflet - Ketofan 200 SR (catalogue row 69)',
  'Ketofan 200 SR hard gelatin capsules containing sustained release pellets, European Egyptian Pharmaceutical Industries, EDA 23269, approved 14/2/2023; leaflet declares According to: HPRA', 'eda:23269',
  '4.2 Posology and method of administration - adults',
  'The usual total daily dose is 100 to 200 mg as a single dose to be taken with food. The maximum daily dose is 200 mg.',
  '100 to 200 mg once a day, maximum 200 mg a day; declared upstream HPRA', true,
  'agent: ketoprofen extended-release 200 mg rule 385'),
 (385, 'Egyptian leaflet - Gesifast SR 200 mg (EDA 38149)',
  'Gesifast SR 200 mg sustained-release tablets, NAPCO Pharma, EDA 38149; label in Health Canada format, section 4.2 Recommended Dose and Dosage Adjustment', 'eda:38149',
  '4.2 Recommended Dose and Dosage Adjustment - adults, rheumatoid arthritis and osteoarthritis',
  'Patients with rheumatoid arthritis or osteoarthritis on a maintenance dose of 200 mg/day may be changed to a once daily dose of Gesifast SR 200 mg tablets administered in the morning or evening. The total daily dose of Gesifast SR tablets should not exceed 200 mg per day.',
  '200 mg once a day, total daily dose not to exceed 200 mg; declared upstream Health Canada', true,
  'agent: ketoprofen extended-release 200 mg rule 385');

update public.dose_rule set review_status = 'approved' where id = 385;

update public.dose_rule set review_status = 'pending' where id in (331, 333) and review_status = 'approved';

update public.dose_ingredient_approval
   set note = note || ' 2026-12-08 12:41 EET: rules 331 and 333 suspended and replaced by rule 385 (200 mg extended release, 100 to 200 mg once a day, ceiling 200 mg), sourced from Ketofan 200 SR (EDA 23269, declares HPRA) and Gesifast SR 200 (EDA 38149, Health Canada format), two different upstreams. No 150 mg replacement yet: Ketofan 150 mg (EDA 35133) is a migraine scored tablet, half a tablet per attack, not an extended-release product, so the 150 mg packs need an as-needed rule of their own.'
 where ingredient_key = 'ketoprofen';

select id, review_status, unit_strength_mg, fixed_mg_low, fixed_mg_high, max_daily_mg, doses_per_day_max, rules_version from public.dose_rule where ingredient_key='ketoprofen' order by id;
select rule_id, count(*) sources from public.dose_rule_source where rule_id=385 group by 1;
