-- dose-0223: suspend the two US-basis acyclovir injection rules, do not delete them.
--
-- Rules 215 and 216 dose children of 3 months to 12 years by weight: 10 mg/kg every 8 hours for 7 days
-- (215) and 20 mg/kg every 8 hours for 10 days (216). That is the US FDA label's basis.
--
-- The Egyptian leaflets for intravenous aciclovir, which come first in the source order, put the same
-- age band on body surface area. Two of them in the Drive folder, both powder for solution for infusion:
--   EDA-28098  ACICLOVIR Viatris 500 mg
--   EDA-24359  Aciclovir Mylan 250 mg
-- Section 4.2 of both states: in children over 3 months old the dose is calculated as a function of the
-- body surface area, 250 to 500 mg/m2 every 8 hours (adults 5 to 10 mg/kg every 8 hours, infants
-- 20 mg/kg every 8 hours). The Egyptian statement wins under the source order, so these two rules are
-- suspended rather than deleted: the American basis is real and becomes usable the moment the app can
-- take a body surface area.
--
-- The suspension is not a single-source doubt. The EU Zovirax IV SmPC (emc product 5472) also doses
-- children of 3 months to 12 years by body surface area, 250 and 500 mg/m2 every 8 hours.
--
-- review_status changes in the same statement as everything else, which is the one case where
-- dose_rule_edit_reset returns early, so no rules_version bump and no approval row is deleted.
-- Acyclovir's ingredient approval row is untouched: 4 of its 6 rules are approved and stay approved.
--
-- NOTE ON WHAT THIS DOES NOT FIX: dose_approval_public counts every rule of the ingredient regardless
-- of status, so the ingredient gate still reads 4 of 6 and all 22 acyclovir rows stay dark. And
-- dose_rule_public selects every row with no status filter, so a suspended rule is still delivered to
-- the app and would still be dosed if the gate passed. Both are build-side gaps, reported separately.
begin;

update public.dose_rule set
  review_status = 'suspended',
  reviewed_by = 'Moataz Younes (suspended under his source order, 2026-12-08)',
  reviewed_at = now(),
  note_en = 'Suspended 2026-12-08, not deleted. The Egyptian intravenous aciclovir leaflets dose children of 3 months to 12 years by body surface area, not by weight: EDA-28098 (ACICLOVIR Viatris 500 mg) and EDA-24359 (Aciclovir Mylan 250 mg), section 4.2, both state that in children over 3 months old the dose is calculated as a function of the body surface area, 250 to 500 mg/m2 every 8 hours. This rule states 10 mg/kg every 8 hours for the same band, which is the US FDA label basis. The Egyptian statement wins under the source order. The EU Zovirax IV SmPC (emc product 5472) also doses that band by body surface area, 250 and 500 mg/m2 every 8 hours, so this is not a single-source doubt. Restore when the app can take a body surface area.',
  note_ar = 'موقوفة في 2026-12-08 وليست محذوفة. نشرات الأسيكلوفير الوريدي المصرية تحسب جرعة الأطفال من 3 أشهر إلى 12 سنة حسب مساحة سطح الجسم لا الوزن: EDA-28098 (أسيكلوفير فياتريس 500 مجم) و EDA-24359 (أسيكلوفير مايلان 250 مجم)، القسم 4.2، تذكران أن جرعة الأطفال فوق 3 أشهر تُحسب حسب مساحة سطح الجسم، من 250 إلى 500 مجم لكل متر مربع كل 8 ساعات. هذه القاعدة تذكر 10 مجم لكل كجم كل 8 ساعات لنفس الفئة، وهو أساس نشرة FDA الأمريكية، والنشرة المصرية أولى وفق ترتيب المصادر. ونشرة Zovirax الوريدي الأوروبية (emc 5472) تحسب نفس الفئة بمساحة سطح الجسم أيضاً، فالإيقاف ليس شكاً في مصدر واحد. تُستعاد عند إضافة إدخال مساحة سطح الجسم إلى التطبيق.'
where id = 215;

update public.dose_rule set
  review_status = 'suspended',
  reviewed_by = 'Moataz Younes (suspended under his source order, 2026-12-08)',
  reviewed_at = now(),
  note_en = 'Suspended 2026-12-08, not deleted. The Egyptian intravenous aciclovir leaflets dose children of 3 months to 12 years by body surface area, not by weight: EDA-28098 (ACICLOVIR Viatris 500 mg) and EDA-24359 (Aciclovir Mylan 250 mg), section 4.2, both state that in children over 3 months old the dose is calculated as a function of the body surface area, 250 to 500 mg/m2 every 8 hours. This rule states 20 mg/kg every 8 hours for the same band, which is the US FDA label basis for herpes encephalitis. The Egyptian statement wins under the source order. The EU Zovirax IV SmPC (emc product 5472) also doses that band by body surface area, 250 and 500 mg/m2 every 8 hours, so this is not a single-source doubt. Restore when the app can take a body surface area.',
  note_ar = 'موقوفة في 2026-12-08 وليست محذوفة. نشرات الأسيكلوفير الوريدي المصرية تحسب جرعة الأطفال من 3 أشهر إلى 12 سنة حسب مساحة سطح الجسم لا الوزن: EDA-28098 (أسيكلوفير فياتريس 500 مجم) و EDA-24359 (أسيكلوفير مايلان 250 مجم)، القسم 4.2، تذكران أن جرعة الأطفال فوق 3 أشهر تُحسب حسب مساحة سطح الجسم، من 250 إلى 500 مجم لكل متر مربع كل 8 ساعات. هذه القاعدة تذكر 20 مجم لكل كجم كل 8 ساعات لنفس الفئة، وهو أساس نشرة FDA الأمريكية لالتهاب الدماغ، والنشرة المصرية أولى وفق ترتيب المصادر. ونشرة Zovirax الوريدي الأوروبية (emc 5472) تحسب نفس الفئة بمساحة سطح الجسم أيضاً، فالإيقاف ليس شكاً في مصدر واحد. تُستعاد عند إضافة إدخال مساحة سطح الجسم إلى التطبيق.'
where id = 216;

commit;

select id, review_status, rules_version, reviewed_by from public.dose_rule where id in (215, 216) order by id;
select ingredient_key, rule_count, approved_count, rules_version from public.dose_approval_public where ingredient_key = 'acyclovir';
select count(*) filter (where review_status = 'approved') as approved, count(*) filter (where review_status = 'suspended') as suspended, count(*) as total from public.dose_rule where ingredient_key = 'acyclovir';
