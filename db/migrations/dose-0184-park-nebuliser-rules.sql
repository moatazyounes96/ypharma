-- dose-0184: dose-0180 made the two nebuliser rules live, and the app applies every rule whose form_filter
-- allows the product's form class. form_class "inhalation" covers a metered-dose inhaler as well, so the
-- five salbutamol 100 microgram inhalers started showing "5 mg nebulised" and "2.5 mg nebulised" next to
-- their 2-puff rule. That is a wrong instruction on the thing in the patient's hand, so both rules are
-- parked on the form filter the build side is going to add ("nebuliser"), which the app does not
-- recognise and therefore fails closed on: they bind nothing today and go live when the split lands.
-- They are NOT set back to pending, because the app blocks an ingredient entirely when its approved
-- count is below its rule count, and that would darken all five inhalers as well.
create temp table keep_sal as select * from public.dose_ingredient_approval where ingredient_key='salbutamol';
update public.dose_rule set review_status='pending' where id in (400,401);
update public.dose_rule set review_status='approved', form_filter='nebuliser',
  note_en = coalesce(note_en,'') || ' Parked 2026-12-08 (dose-0184): held on the form filter "nebuliser", which the app does not recognise yet, so this rule binds nothing until the build side adds that form class. It was briefly live on form_filter inhalation and showed a nebulised dose on the 100 microgram metered-dose inhalers, which share the same form class.'
 where id in (400,401);
insert into public.dose_ingredient_approval select * from keep_sal
 on conflict (ingredient_key) do update set approved_by=excluded.approved_by, approved_at=excluded.approved_at,
   rules_version=excluded.rules_version, note=excluded.note;
select id, form_filter, population, review_status from public.dose_rule where ingredient_key='salbutamol' order by id;
select ingredient_key, approved_by, rules_version from public.dose_ingredient_approval where ingredient_key='salbutamol';
select count(*) filter (where review_status='approved') approved, count(*) total from public.dose_rule where ingredient_key='salbutamol';
