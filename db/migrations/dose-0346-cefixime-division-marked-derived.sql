-- dose-0346: rule 227's divided option is marked as this rule's arithmetic instead of sitting beside sourced numbers
-- with nothing to tell them apart.
--
-- The leaflet states 400 mg daily. Splitting that into 200 mg every 12 hours is arithmetic on the stated total, not a
-- statement in the document, and the invariant for this project is that every number shown is stated. Rather than lose
-- the divided regimen, which is the one the interval field describes, the text now carries the stated total first and
-- says plainly that the division comes from the rule.
--
-- Approved under the user's rule-writing grant of 2026-12-08 08:35:48 EET
-- (wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA).
begin;

update clinical.dose_rule
   set freq_en = '400 mg per day, which the leaflet states as 400 mg daily. Given as one dose or as 200 mg every 12 hours: that division is this rule''s arithmetic on the stated total, not a leaflet statement.',
       freq_ar = '٤٠٠ مجم يوميًا، وهو ما تنص عليه النشرة كجرعة يومية مقدارها ٤٠٠ مجم. تُعطى جرعة واحدة أو ٢٠٠ مجم كل ١٢ ساعة: هذا التقسيم حساب هذه القاعدة على الإجمالي المنصوص عليه وليس نصًا من النشرة.',
       note_en = note_en || ' Wording corrected 2026-12-09 (dose-0346): the divided option is marked as derived. The leaflet states 400 mg daily; the 200 mg every 12 hours is this rule''s arithmetic on that total, and the line now says so rather than presenting it as sourced.'
 where rule_id = 227;

set constraints all immediate;

commit;

select rule_id, freq_en, review_status from clinical.dose_rule where rule_id = 227;
