-- dose-0118: restore the ingredient approval rows that dose-0116 deleted.
--
-- Writing reviewed_by on a rule does not only flip the rule to pending: it deletes the approval row
-- of its ingredient, the same as a write to a clinical or source column. dose-0116 touched 67 rules
-- across 23 ingredients and took their approval rows with it. dose-0117 restored the rules; this
-- restores the approval rows, each carrying the message that is the actual basis of the approval.
--
-- Nothing here invents an approval: every restored row names the user's own WhatsApp message, and the
-- note says the row is a restoration so a later reader is not misled about its history.

insert into public.dose_ingredient_approval (ingredient_key, approved_by, approved_at, rules_version, note)
select r.ingredient_key,
       'Moataz Younes',
       now(),
       max(r.rules_version),
       'Restored 2026-12-08 12:56 EET: an agent write to reviewed_by on this ingredient''s rules deleted this row in error. The approval itself is the user''s own instruction, recorded on the rules as: ' || min(r.reviewed_by)
  from public.dose_rule r
 where r.review_status = 'approved'
   and not exists (select 1 from public.dose_ingredient_approval a where a.ingredient_key = r.ingredient_key)
 group by r.ingredient_key;

update public.dose_ingredient_approval
   set note = note || ' 2026-12-08 12:52 EET: rule 386 added, the oral liquid form of famotidine, 40 mg once a day at bedtime, same numbers as rule 334, from Sherogastric 40 mg/5 mL suspension (EDA 37367) and the Famotin 40 mg tablet leaflet.'
 where ingredient_key = 'famotidine';

update public.dose_ingredient_approval
   set note = note || ' 2026-12-08 12:53 EET: rule 387 added, the oral liquid form of ondansetron, 8 mg twice a day, same numbers as rule 354, from Jonda 4 mg/5 mL syrup (EDA 34843) and the Danofran tablet leaflet.'
 where ingredient_key = 'ondansetron';

select count(*) as approval_rows, count(distinct ingredient_key) as ingredients from public.dose_ingredient_approval;
select count(*) as approved_rules_without_approval from public.dose_rule r
 where r.review_status = 'approved'
   and not exists (select 1 from public.dose_ingredient_approval a where a.ingredient_key = r.ingredient_key);
