-- dose-0075: ingredient rows for seven of the thirteen products the catalogue side settled in
-- pack-identity-22-20260812.tsv, each from the named leaflet's own composition statement.
--
-- Approval basis: his WhatsApp message from his verified number +201010012564, 2026-12-08 09:55:32 EET,
-- wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0E4MkVGQzU1Qzk0RTU0QkJDMTYA ("صلح كله").
--
-- Leaflet statements:
--   57590 Atomoxapex 4 mg/ml   EDA-35021: "Each mL of oral solution contains 4.6 mg atomoxetine
--                             hydrochloride equivalent to 4 mg of atomoxetine."
--   62034 Esmorap 20 mg sachet EDA-33463: "Esmorap 20 mg: Each sachet contains 99.11 mg esomeprazole
--   62035 Esmorap 40 mg sachet  pellets 22.5%w/w contains: 20 mg esomeprazole (as magnesium trihydrate
--                             22.3 mg)"; the 40 mg sachet is 197.77 mg pellets, 40 mg esomeprazole.
--   79962 Olfen 50 mg         EDA-16925: "Gastro-resistant film-coated tablets containing 50 mg",
--                             active substance diclofenac sodium.
--   79963 Olfen 75 mg/2 ml    EDA-17193: "1 ampoule of 2 ml contains 75 mg diclofenac sodium, 20 mg
--                             lidocaine hydrochloride monohydrate."
--   80160 Pantroglob 40 mg    EDA-36157: "Medicinal ingredients: pantoprazole 40mg (as pantoprazole
--                             sodium sesquihydrate 45.1 mg)", lyophilized powder for IV infusion.
--   82500 Schizoperdal syrup  EDA-25854: "Active Ingredients & Strength: Risperidone 1 mg / 1 ml".
--
-- Not written, and why: 59955/59956/59957 Aciglotir were filled in dose-0074; 79961 Olfen 1% gel and
-- 82938 Vigamox eye drops stay refused under the standing limit on topical and ophthalmic forms;
-- 80840 Chenaromita is a vaginal ovule, a topical form, and stays refused for the same reason.

insert into public.product_ingredients (product_id, position, ingredient_en, strength_value, strength_unit, per_amount, origin)
select v.pid, v.pos, v.ing, v.sv, 'mg', v.pa, 'leaflet composition line'
from (values
  (57590,1,'Atomoxetine','4','ml'),
  (62034,1,'Esomeprazole','20','sachet'),
  (62035,1,'Esomeprazole','40','sachet'),
  (79962,1,'Diclofenac sodium','50','tablet'),
  (79963,1,'Diclofenac sodium','75','2 ml ampoule'),
  (79963,2,'Lidocaine hydrochloride','20','2 ml ampoule'),
  (80160,1,'Pantoprazole','40','vial'),
  (82500,1,'Risperidone','1','ml')
) as v(pid,pos,ing,sv,pa)
where not exists (select 1 from public.product_ingredients p where p.product_id = v.pid);

-- Map corrections that the same leaflets settle. Each update is guarded on the before value.
update public.dose_product_map set per_amount_text='1 ml', concentration_mg_per_ml=4
 where product_id=57590 and per_amount_text='ml';
update public.dose_product_map set form_class='solid', per_amount_text='sachet', strength_mg_per_unit=20, rule_applies=true
 where product_id=62034 and form_class='liquid';
update public.dose_product_map set form_class='solid', per_amount_text='sachet', strength_mg_per_unit=40, rule_applies=true
 where product_id=62035 and form_class='liquid';
update public.dose_product_map set form_class='solid', route_class='oral', per_amount_text='tablet', strength_mg_per_unit=50, rule_applies=true
 where product_id=79962 and form_class='other';
update public.dose_product_map set form_class='injection', route_class='injection', per_amount_text='ampoule', strength_mg_per_unit=75, rule_applies=true
 where product_id=79963 and form_class='other';
update public.dose_product_map set per_amount_text='vial', strength_mg_per_unit=40, rule_applies=true
 where product_id=80160 and per_amount_text='tablet';
update public.dose_product_map set per_amount_text='1 ml', concentration_mg_per_ml=1
 where product_id=82500 and per_amount_text='ml';
