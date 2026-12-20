-- dose-0241: 1714 and 5427, the azithromycin suspension the catalogue carries twice, on main's queue.
--
-- Both rows state "Azithromycin dihydrate 209.6 mg per 5 ml" (5427 spells it 209.618 mg per 5 ml of powder
-- for oral suspension). Both carried form_class = 'solid' with a note explaining why: "A capsule or tablet
-- has no concentration per mL, so none is stored." The note is the evidence that the map builder had the
-- wrong form, not that the product is a solid: a powder for oral suspension states its strength per 5 ml.
--
-- Same fix as 83236 in dose-0238, same leaflet: EDA-18285 Zithromax 200 mg/5 ml, "The reconstituted
-- suspension contains 40 mg of azithromycin per mL (200 mg for a 5 mL dose)". So the form is liquid and the
-- concentration is 40 mg/ml. The stale note is replaced rather than appended to, because it now states the
-- opposite of what the row is.
--
-- This does not merge the two catalogue rows. Whether the catalogue should carry the same pack twice is a
-- catalogue question, and it is recorded for main rather than repaired here.
begin;

update public.dose_product_map
   set form_class = 'liquid',
       concentration_mg_per_ml = 40,
       form_note = 'Form corrected to liquid 2026-12-08: this row is a powder for oral suspension (the strength is stated per 5 ml), not a capsule or tablet. The Egyptian leaflet states 200 mg per 5 ml, so the concentration is 40 mg/ml. The catalogue appears to carry this pack twice (rows 1714 and 5427).'
 where product_id in (1714, 5427);

commit;

select product_id, form_class, concentration_mg_per_ml, rule_applies, left(form_note, 60) as note
  from public.dose_product_map where product_id in (1714, 5427, 83236) order by product_id;
