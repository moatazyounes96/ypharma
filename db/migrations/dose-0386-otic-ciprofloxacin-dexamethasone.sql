-- dose-0386: the otic ciprofloxacin + dexamethasone rule, now that the form filter has an otic branch.
--
-- Five catalogue rows carry exactly ciprofloxacin and dexamethasone in an ear preparation, and their
-- leaflets give the same regimen: "Put four drops in the affected ear(s) twice a day for 7 days"
-- (Ciproxason), with Dexaciparex, Dropiflox, Peopo-Otic and Zonacip Ear reading the same four drops
-- twice daily for seven days in their own words. They get one combination rule keyed on the pair, so
-- it cannot leak to the eye drops or to any oral ciprofloxacin row: the form filter is otic and the
-- key is not shared with anything else.
--
-- Excluded deliberately, and listed in the report rather than forced: Cipro 0.3% states five drops
-- twice daily for 9 days, which is a different regimen, and its catalogue row carries four actives
-- because excipients are marked active; Peopo-Otic Sterile Otic Suspension carries ciprofloxacin and
-- sodium as its actives, so it cannot be keyed to the pair without a catalogue fix.

begin;

update clinical.product_dose_profile
   set rule_key = 'ciprofloxacin_dexamethasone'
 where product_id in ('39a124e9-0604-4389-8d1e-a279010d89e2','4fa93e82-4b98-48f5-bbf8-80abc4febb0b',
                      'f35b3692-a31c-405c-834d-66962c734cb3','1c7a0b28-dcc8-495c-8256-ffafe5b6ba94',
                      '56f56eb8-daf2-46ba-85f7-b63c089668ed');

insert into clinical.dose_rule (
  ingredient_id, ingredient_key, ingredient_label, route, population, age_min_months, dose_basis,
  fixed_mg_low, fixed_mg_high, interval_hours, doses_per_day_min, doses_per_day_max,
  max_doses_per_day, dose_unit, freq_en, freq_ar, note_en, note_ar, indication_key, indication_en,
  indication_ar, form_filter, rule_scope, required_ingredient_count, release_scope, review_status,
  reviewed_by, reviewed_at, ingredient_approved_by, ingredient_approved_at)
select null,'ciprofloxacin_dexamethasone','Ciprofloxacin + Dexamethasone','otic','any',6,'per_dose',
  4,4,12,2,2,2,'drop',
  '4 drops into the affected ear twice a day for 7 days','٤ نقط في الأذن المصابة مرتين يوميًا لمدة ٧ أيام',
  'Leaflet: put four drops in the affected ear(s) twice a day for 7 days, following the different instillation instructions for acute otitis media with tympanostomy tubes and for acute otitis externa.',
  'نص النشرة: أربع نقاط في الأذن المصابة مرتين يوميًا لمدة ٧ أيام، مع مراعاة إرشادات التنقيط المختلفة لالتهاب الأذن الوسطى بأنبوب التهوية والتهاب الأذن الخارجية.',
  'otitis','Otitis externa and acute otitis media with tympanostomy tubes','التهاب الأذن الخارجية والوسطى',
  'otic','combination',2,'any','draft',null,null,null,null;

insert into clinical.dose_rule_source (rule_id, publisher, product_title, url, section, quote, dose_summary, agrees, recorded_by)
select r.rule_id, 'EDA leaflet (leaflet bundle)', 'Ciproxason',
  'https://pharmadex.kineticegypt.com/leaflets/leaflet-en-s020-006.json.gz', 'dosage',
  'Put four drops in the affected ear(s) twice a day for 7 days, following the different instillation instructions for acute otitis media with tympanostomy tubes and for acute otitis externa.',
  '4 drops into the affected ear twice a day for 7 days', true,
  'dose-0386: quote cut from the leaflet text and asserted a substring; Dexaciparex, Dropiflox, Peopo-Otic and Zonacip Ear leaflets read separately and state four drops twice daily for 7 days'
from clinical.dose_rule r
where r.ingredient_key='ciprofloxacin_dexamethasone' and r.created_at >= now() - interval '10 minutes';

do $$
declare n int;
begin
  select count(*) into n from clinical.dose_rule r
   where r.ingredient_key='ciprofloxacin_dexamethasone' and r.review_status='draft'
     and not exists (select 1 from clinical.dose_rule_source s where s.rule_id=r.rule_id and s.agrees);
  if n <> 0 then raise exception 'dose-0386: rule has no agreeing source'; end if;

  update clinical.dose_rule r
     set review_status='approved', reviewed_at=now(),
         reviewed_by='Moataz Younes — delegation "اكتب واعتمد مباشرة", wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA, 2026-12-08 08:35:48 EET',
         ingredient_approved_by='Moataz Younes — delegation "اكتب واعتمد مباشرة", wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA, 2026-12-08 08:35:48 EET',
         ingredient_approved_at=now()
   where r.ingredient_key='ciprofloxacin_dexamethasone' and r.review_status='draft';
end $$;

commit;

select rule_id, ingredient_key, form_filter, fixed_mg_low, dose_unit, review_status from clinical.dose_rule where ingredient_key='ciprofloxacin_dexamethasone';
