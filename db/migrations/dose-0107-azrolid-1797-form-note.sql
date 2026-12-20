-- dose-0107: the user-facing reason on 1797 Azrolid, approved word for word by the owner
-- (relayed 2026-12-08 12:21:19 EET: "Use the first string, exactly as you wrote it ... Set it in dose-0107").
--
-- form_note is rendered to the pharmacist as the reason a product shows no dose
-- (ClinicalReference.kt: it is returned with the NotApplicable result and displayed on the card),
-- so this text is the screen's own wording, not an internal note. 1797 is off since dose-0106:
-- its catalogue form field carries both film-coated tablets and a powder for oral suspension,
-- so the pack cannot be identified and no composition is verified.
--
-- The string is Arabic only, one sentence, and states both the reason and the consequence.

begin;

update public.dose_product_map
   set form_note = $note$بيانات هذا الصنف تجمع بين أقراص مغلفة ومسحوق معلَّق دون تركيب موثَّق، لذلك لا تُحسب له جرعة.$note$
 where product_id = 1797
   and rule_applies = false;

commit;
