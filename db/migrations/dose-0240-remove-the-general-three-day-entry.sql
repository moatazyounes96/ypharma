-- dose-0240: remove rule 428, on main's decision of 16:28.
--
-- 428 (azithromycin, paediatric_three_day_course, 10 mg/kg once daily for 3 days) restated a course that
-- approved rules 196 (sinusitis) and 197 (otitis_media) already state in the same words. It was written on
-- my own wrong summary that only the five-day course was on a rule. Two identical numbers on one chooser
-- teach a prescriber that the chooser is noise, so the general entry goes and the course stays where it
-- already lives, per indication.
--
-- RECORDED SO IT IS NOT RE-PROPOSED: the idea of a single general "three-day course" entry, covering
-- infections that have no indication-specific rule, was tried on 2026-12-08 and rejected by main for that
-- reason. Do not add it back as a general key; a course length belongs to the indication it was read for.
--
-- Nothing else changes: no rule's numbers, keys or status, and the three-day course remains available on
-- 196 and 197. The source row cascades with the rule.
begin;

delete from public.dose_rule where id = 428 and indication_key = 'paediatric_three_day_course';

update public.dose_ingredient_approval
   set note = note || ' | 2026-12-08 16:28 EET: rule 428 (paediatric_three_day_course) removed on main''s decision because rules 196 and 197 already state the same three-day course; the general-entry idea is recorded as tried and rejected.'
 where ingredient_key = 'azithromycin';

commit;

select id, indication_key, review_status, mg_per_kg_low, freq_en from public.dose_rule where ingredient_key = 'azithromycin' order by id;
select ingredient_key, rule_count, approved_count from public.dose_approval_public where ingredient_key = 'azithromycin';
select count(*) as rules, count(*) filter (where review_status = 'approved') as approved from public.dose_rule;
select public.dose_check_approval_record();
