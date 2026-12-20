-- dose-0248: rules 300 and 301 atomoxetine, on main's condition of 16:54.
--
-- The question was whether the label's lower figure is only an initiation step or also a maintenance dose for
-- some patients. It is both, and the label says so in its own dosing table and again for a named population:
--
--   Table: "Initial Daily Dose | Target Total Daily Dose | Maximum Daily Dose
--           Children and adolescents up to 70 kg: 0.5 mg/kg | 1.2 mg/kg | 1.4 mg/kg
--           Children and adolescents over 70 kg and adults: 40 mg | 80 mg | 100 mg"
--
--   "In children and adolescents up to 70 kg body weight administered strong CYP2D6 inhibitors, e.g.,
--    paroxetine, fluoxetine, and quinidine, or in patients who are known to be CYP2D6 PMs, atomoxetine
--    hydrochloride should be initiated at 0.5 mg/kg/day and only increased to the usual target dose of
--    1.2 mg/kg/day if symptoms fail to improve after 4 weeks and the initial dose is well tolerated."
--
-- The same sentence exists for adults at 40 mg/day, increased to the usual target of 80 mg/day only if
-- symptoms fail to improve. So the lower figure is a dose a patient may stay on, not only a step, and the
-- numbers stay as they are. What changes is the excerpt, which now states the initial-to-target shape in the
-- label's own words, and the note, which records the CYP2D6 population the lower figure is a maintenance dose
-- for. This calculator does not model CYP2D6 status.
--
-- Approved under the user's rule-writing grant of 2026-12-08 08:35:48 EET
-- (wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA).
begin;

update public.dose_rule
   set source_quote = 'Atomoxetine capsules should be initiated at a total daily dose of approximately 0.5 mg/kg and increased after a minimum of 3 days to a target total daily dose of approximately 1.2 mg/kg administered either as a single daily dose in the morning or as evenly divided doses in the morning and late afternoon/early evening.',
       note_en = note_en || ' The label names 0.5 mg/kg/day the initial daily dose and 1.2 mg/kg/day the target, with 1.4 mg/kg/day the maximum. For patients on a strong CYP2D6 inhibitor or known CYP2D6 poor metabolizers the label keeps them on the initial dose: "should be initiated at 0.5 mg/kg/day and only increased to the usual target dose of 1.2 mg/kg/day if symptoms fail to improve after 4 weeks and the initial dose is well tolerated." This calculator does not ask about CYP2D6 status.'
 where id = 300;

update public.dose_rule
   set source_quote = 'Atomoxetine capsules should be initiated at a total daily dose of 40 mg and increased after a minimum of 3 days to a target total daily dose of approximately 80 mg administered either as a single daily dose in the morning or as evenly divided doses in the morning and late afternoon/early evening.',
       note_en = note_en || ' The label names 40 mg/day the initial daily dose and 80 mg/day the target, with 100 mg/day the maximum. For patients on a strong CYP2D6 inhibitor or known CYP2D6 poor metabolizers the label keeps them on the initial dose: it "should be initiated at 40 mg/day and only increased to the usual target dose of 80 mg/day if symptoms fail to improve after 4 weeks and the initial dose is well tolerated." This calculator does not ask about CYP2D6 status.'
 where id = 301;

update public.dose_rule
   set review_status = 'approved',
       ingredient_approved_by = 'Moataz Younes',
       ingredient_approved_at = '2026-12-08T08:35:48+02:00'
 where id in (300, 301) and review_status = 'pending';

insert into public.dose_ingredient_approval (ingredient_key, approved_by, approved_at, rules_version, note)
values ('atomoxetine', 'Moataz Younes', '2026-12-08T08:35:48+02:00',
        (select max(rules_version) from public.dose_rule where ingredient_key = 'atomoxetine'),
        $$Approved by the user's own instruction: WhatsApp from his verified number +201010012564, 2026-12-08 08:35:48 EET, wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA ("اكتب واعتمد مباشرة"). Rules 300 and 301 keep their numbers (0.5 to 1.2 mg/kg/day and 40 to 80 mg/day); their source quotes were replaced with the label's own initial-and-target sentences, and their notes now record that the lower figure is a maintenance dose for patients on strong CYP2D6 inhibitors or known poor metabolizers.$$)
on conflict (ingredient_key) do update
   set approved_by = excluded.approved_by, approved_at = excluded.approved_at,
       rules_version = excluded.rules_version, note = excluded.note;

set constraints all immediate;

commit;

select id, mg_per_kg_low as low, mg_per_kg_high as high, fixed_mg_low as flow, fixed_mg_high as fhigh, review_status,
       left(source_quote, 70) as quote from public.dose_rule where id in (300,301) order by id;
select public.dose_check_approval_record();
