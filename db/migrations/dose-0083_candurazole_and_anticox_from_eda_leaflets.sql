-- dose-0083: two catalogue rows settled by their own EDA leaflets, both sourced into Drive "نشرات من الإنترنت"
-- (folder 1vv4_BYvQ5RRbQLOOuAT5YLKu2FqNaa9z, manifest.csv carries the PDF URL and the date for each).
--
-- Approval basis: his WhatsApp message from his verified number +201010012564, 2026-12-08 09:55:32 EET,
-- wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0E4MkVGQzU1Qzk0RTU0QkJDMTYA ("صلح كله"), which covers the catalogue
-- repair: the leaflet's composition line decides every row, and the pack identity decides the switch.
--
--   68832 Candurazole 150 mg hard capsules (EDA, Tabuk Trading, approved 16/2/2025, PDF 242378136_2414235572025436)
--     Composition: "Candeurazole 150 mg: Each hard gelatin capsule contains: Fluconazole 150 mg."
--     Lactose monohydrate is in the excipient list of section 6.1 only, so the row that carried it as a second
--     ingredient is removed. That row alone was what made the capsule read as a two-ingredient combination and
--     kept it dark. With one active row at 150 mg per capsule the fluconazole rule 214 (oral_any, mg/kg) covers
--     the form, so the product is switched on. The count goes 3,434 -> 3,435.
--
--   68968 Anticox II 15 mg rectal suppositories (EDA / Adwia, approval stamp 24/4/2018, PDF 85529124_1814751382023239)
--     Composition: "Each suppository contains 15 mg of Meloxicam." Section 3: Rectal Suppository. Section 4.2:
--     "Rectal use ... 15 mg per day, or one suppository of 15 mg." The PDF is a scan with no text layer, so this
--     was read off the page image, not the OCR.
--     The row was already on and already carried meloxicam 15 mg, but route_class said oral and the stale
--     form_note said no rule applies to this form. Rule 353 is a 15 mg rectal suppository rule and does apply,
--     so route_class becomes rectal, the strength and per_amount are filled, and the note is cleared. The switch
--     was already on, so the count does not move here.
--
-- Not done here, deliberately: the same spurious "Lactose monohydrate 123 mg per 150 mg capsule" row sits on
-- 68807, 68874, 68879, 68912, 68915 and 68908 (an injection). They have no leaflet in hand, so under the same
-- instruction they are left as they are and put on the leaflet list.
--
-- Every write is guarded on its before-value.
delete from public.product_ingredients
 where product_id=68832 and position=2 and ingredient_en='Lactose monohydrate'
   and origin like 'excipient%';

update public.dose_product_map
   set is_combo=false, ingredient_count=1, strength_mg_per_unit=150,
       per_amount_text='1 capsule', rule_applies=true
 where product_id=68832 and is_combo is true and ingredient_count=2 and rule_applies is false;

update public.dose_product_map
   set route_class='rectal', strength_mg_per_unit=15, per_amount_text='1 suppository', form_note=null
 where product_id=68968 and route_class='oral' and form_class='rectal';
