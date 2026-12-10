-- dose-0095: two more of the 86 unclear salt rows settled from their own leaflets.
--
--   54714 Curiclav 457 mg/5 mL   91.84 -> 80.0
--     leaflet (EDA 29951): "Amoxicillin trihydrate 459.2 mg eq to amoxicillin 400 mg" per 5 mL,
--     so the concentration is 400/5. The old 91.84 was the trihydrate weight per mL.
--
--   59338 Fondaclav              16.0 -> 80.0
--     leaflet (EDA 36068 and EDA 37214, same sentence in both): "When reconstituted, every ml of oral
--     suspension contains amoxicillin trihydrate equivalent to 80 mg amoxicillin and potassium
--     clavulanate equivalent to 11.4 mg of clavulanic acid." That is 80 mg amoxicillin per mL, so the
--     old 16.0 (which is 80/5) had the app printing five times the right volume.
--
-- ROW PROBLEM LEFT OPEN on 59338, reported to main rather than changed here: the product's ingredient
-- rows store the leaflet's PER-ML figures as if they were per 5 mL (Amoxicillin trihydrate 80 mg per
-- "5 mL", clavulanic acid 11.4 mg per "5 mL"). The leaflet's per-5-mL composition is 400 mg amoxicillin
-- (as 459.2 mg trihydrate) with 57 mg clavulanic acid. The concentration above is now right, so the mL
-- line is right, but the composition text the row carries is not, and the catalogue file name says
-- 475 mg/5 mL where the leaflet adds up to 457. That is a row-and-pack-identity item, not a
-- concentration one.

-- Provenance note added to 59338's first ingredient row (origin column) on main's instruction, because the map
-- has no note column and form_note would trip the app's form_conflict gate. The note says the concentration comes
-- from the leaflet's per-mL sentence and that the per-5-mL composition and the pack identity are unsettled, so
-- nobody later reads the 80 as a number someone invented. The row's composition is unchanged.
update public.product_ingredients
   set origin = 'leaflet per-mL figure: EDA 36068 / EDA 37214 state ''every ml of oral suspension contains amoxicillin trihydrate equivalent to 80 mg amoxicillin and potassium clavulanate equivalent to 11.4 mg clavulanic acid'', and concentration_mg_per_ml = 80 comes from that sentence. The per-5-mL composition and the pack identity are NOT settled (catalogue file name says 475 mg/5 mL; the leaflet''s per-5-mL arithmetic gives 400 mg amoxicillin as 459.2 mg trihydrate with 57 mg clavulanic acid); held for the catalogue side, row composition left as found'
 where product_id = 59338 and position = 1;
