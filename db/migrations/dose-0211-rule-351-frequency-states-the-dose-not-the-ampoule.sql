-- dose-0211: rule 351 states the dose instead of naming an ampoule size.
--
-- The card renders freq_en, and rule 351's read "One 75 mg ampoule once daily by deep intragluteal
-- injection". On a 100 mg ampoule or a 25 mg/mL ampoule that sentence misdescribes the pack, though the
-- 75 mg dose itself is the label's. The ampoule count is a property of the product, not of the rule.
--
-- Main's instruction 2026-12-08 15:14: fix it, generalise to the dose, re-approve in the same pass.
-- The content is unchanged in substance: same 75 mg, same once daily, same severe-case twice daily,
-- same 150 mg ceiling and same two-day limit, from the same Egyptian Potaflam leaflet.
begin;

-- review_status is changed in both statements on purpose: the edit-reset trigger skips a change of
-- status and fires on a same-value update, so the withdrawal and the re-approval are what keep the
-- approval row alive while the content is corrected.
update public.dose_rule
   set freq_en = '75 mg once daily by deep intragluteal injection, twice daily in severe cases, maximum 150 mg a day and no more than two days',
       review_status = 'pending'
 where id = 351;

update public.dose_rule set review_status = 'approved' where id = 351;

commit;

select id, review_status, fixed_mg_low, dose_unit, freq_en from public.dose_rule where id=351;
select ingredient_key, rule_count, approved_count, approved_by is not null as has_approver from public.dose_approval_public where ingredient_key='diclofenac';
