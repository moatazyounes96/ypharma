-- dose-0381: undo the collateral of dose-0380's withhold step.
--
-- dose-0380 withheld products by trade name, which also caught their solid catalogue rows. The
-- withholding reason is a form mismatch ("leaflet directions are for tablets/capsules/film while the
-- catalogue form is a syrup"), and that mismatch exists only on the liquid rows: on the solid rows
-- the catalogue form and the leaflet agree, so withholding them removed cards that were answering.
--
-- This restores only rows that (a) carry one of dose-0380's three reason strings and (b) are solid,
-- which is exactly the set dose-0380 hit by accident. Liquid rows keep their withholding.

begin;

create temp table restored on commit drop as
  select product_id from clinical.product_dose_profile
   where form_class = 'solid'
     and dose_withheld
     and dose_withheld_reason in (
       'leaflet directions are for tablets while the catalogue form is a syrup; the form is unresolved so no dose is shown',
       'leaflet is an orodispersible film for erectile dysfunction, not an oral suspension for pulmonary arterial hypertension; form and indication unresolved',
       'leaflet directions are for capsules while the catalogue form is a syrup; the form is unresolved so no dose is shown');

update clinical.product_dose_profile pf
   set dose_withheld = false, dose_withheld_reason = null
 where pf.product_id in (select product_id from restored);

commit;

select count(*) as withheld_now from clinical.product_dose_profile where dose_withheld;
