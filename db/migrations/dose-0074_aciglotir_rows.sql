-- dose-0074: ingredient rows for the three Aciglotir tablets, from the leaflet composition line.
-- No change to the count: aciclovir stays dark under the standing limit on the BSA against the mg/kg unit.
--
-- Approval basis: his WhatsApp message from his verified number +201010012564, 2026-12-08 09:55:32 EET,
-- wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0E4MkVGQzU1Qzk0RTU0QkJDMTYA ("صلح كله").
-- The Aciglotir leaflet (EDA-36589/36590/36591, one document covering the 200, 400 and 800 mg tablets) states:
-- each tablet contains 200 mg, 400 mg or 800 mg aciclovir. Each catalogue row's own strength in the map names which
-- pack it is (800 for 59955, 400 for 59956, 200 for 59957), so no pack had to be guessed.

insert into public.product_ingredients (product_id, position, ingredient_en, strength_value, strength_unit, per_amount, origin)
select v.pid, 1, 'Aciclovir', v.sv, 'mg', 'tablet', 'leaflet composition line'
from (values (59957,'200'),(59956,'400'),(59955,'800')) as v(pid,sv)
where not exists (select 1 from public.product_ingredients p where p.product_id = v.pid);
