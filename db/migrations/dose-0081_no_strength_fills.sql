-- dose-0081: fill the missing strength on six products that already carried their ingredient row but no strength in
-- the map, so the app could not check the strength at all. Each value is the leaflet's own composition line.
-- Approval basis: his WhatsApp message from his verified number +201010012564, 2026-12-08 09:55:32 EET,
-- wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0E4MkVGQzU1Qzk0RTU0QkJDMTYA ("صلح كله").
--
--   57857 Cetal oral solution      leaflet: each 1 ml contains paracetamol 10 mg          -> 10 mg/ml
--   55876 Ketoprek                 leaflet: each 5 ml contains ketoprofen 5 mg            -> 1 mg/ml
--   59950 Ciprofloxacin injection  leaflet: each 1 ml contains 2 mg ciprofloxacin         -> 2 mg/ml
--   62009/62010/62012 Schizoswab   leaflet: each ml of oral solution contains 1 mg aripiprazole -> 1 mg/ml
--
-- No switch is flipped here: these products' rule_applies is left exactly as it was. 57857 stays off, in line with
-- the other liquid paracetamol rows (11 of 30 are on), and the three Schizoswab oral solutions stay on, where the
-- aripiprazole rules are oral_solid only so the app reports the form as not covered rather than showing a dose.
update public.dose_product_map set concentration_mg_per_ml=10, per_amount_text='1 ml'
 where product_id=57857 and concentration_mg_per_ml is null;
update public.dose_product_map set concentration_mg_per_ml=1, per_amount_text='5 ml'
 where product_id=55876 and concentration_mg_per_ml is null;
update public.dose_product_map set concentration_mg_per_ml=2, per_amount_text='1 ml'
 where product_id=59950 and concentration_mg_per_ml is null;
update public.dose_product_map set concentration_mg_per_ml=1, per_amount_text='1 ml'
 where product_id in (62009,62010,62012) and concentration_mg_per_ml is null;
