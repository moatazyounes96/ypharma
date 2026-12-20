-- dose-0098: Augmentin Es-600 (3207) concentration nulled, with the reason written on the row
--
-- Authority: main agent message 2026-12-08 11:59:57 EET, "3207 Augmentin Es-600: null its concentration the
-- same way as the Curam pair. A leaflet that contradicts itself cannot be the source of a number."
--
-- The leaflet is EDA-25981. Section 2 says, per 5 mL after reconstitution:
--   "Amoxicillin trihydrate 759.043 mg Eq. to Amoxicillin 652.75 mg"
-- That line contradicts itself: 759.043 mg of the trihydrate carries 661.3 mg of amoxicillin at the standard
-- factor, not 652.75 mg. It also contradicts the pack name, ES-600, which the US label states as 600 mg/5 mL.
-- So the line cannot supply the base per mL, and 151.8086 (the salt weight) printed volumes about 12.9% low.
-- The column is set to NULL, which means no mL line prints for this product, as with Curam 3093 and 3188.
--
-- The question goes to the catalogue side: what is the Egyptian ES-600 figure per 5 mL, given the pack name
-- says 600 and the leaflet's own arithmetic gives 661.3?
--
-- rule_applies is untouched (true); only the concentration column and the row's provenance note change.

begin;

update dose_product_map
set concentration_mg_per_ml = null
where product_id = 3207;

update product_ingredients
set origin = 'ingredients_summary; concentration left NULL: EDA-25981 states per 5 mL "Amoxicillin trihydrate 759.043 mg Eq. to Amoxicillin 652.75 mg", which contradicts itself (the trihydrate factor gives 661.3 mg amoxicillin, not 652.75) and contradicts the pack name ES-600 (600 mg/5 mL); figure pending from the catalogue side'
where product_id = 3207 and position = 1;

commit;
