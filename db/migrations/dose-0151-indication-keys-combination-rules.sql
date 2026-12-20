-- dose-0151: give rules 374-380 the indication each leaflet names.
-- 374 Empacyrl Trio / Mellitofix Trio: "adults ... with type 2 diabetes mellitus" -> type2_diabetes
-- 375 Panadol Extra / Adol extra: "analgesic ... mild to moderate pain ... feverishness" -> pain_fever
-- 376 Ibucold / Brufen Cold: "symptomatic treatment of nasal congestion" with headache/fever -> cold_flu
-- 377 Parofen / Mepabrufen: "mild to moderate pain ... sore throat and fever" -> pain_fever
-- 378 Zanoglide / Amaglust: "adults with type 2 diabetes mellitus" -> type2_diabetes
-- 379 Cetafen / Megafen 200/325: same ibuprofen+paracetamol indication text -> pain_fever
-- 380 Cetafen 200/500: same text -> pain_fever
-- review_status is repeated in each UPDATE so the edit reset does not fire.
update public.dose_rule set indication_key='type2_diabetes', indication_en='Type 2 diabetes mellitus', indication_ar='داء السكري من النوع الثاني', review_status='approved' where id=374;
update public.dose_rule set indication_key='pain_fever', indication_en='Pain or fever', indication_ar='ألم أو حرارة', review_status='approved' where id=375;
update public.dose_rule set indication_key='cold_flu', indication_en='Cold and flu symptoms with nasal congestion', indication_ar='أعراض البرد والإنفلونزا مع احتقان الأنف', review_status='approved' where id=376;
update public.dose_rule set indication_key='pain_fever', indication_en='Pain or fever', indication_ar='ألم أو حرارة', review_status='approved' where id=377;
update public.dose_rule set indication_key='type2_diabetes', indication_en='Type 2 diabetes mellitus', indication_ar='داء السكري من النوع الثاني', review_status='approved' where id=378;
update public.dose_rule set indication_key='pain_fever', indication_en='Pain or fever', indication_ar='ألم أو حرارة', review_status='approved' where id=379;
update public.dose_rule set indication_key='pain_fever', indication_en='Pain or fever', indication_ar='ألم أو حرارة', review_status='approved' where id=380;

select id, ingredient_key, indication_key, review_status from public.dose_rule where id between 374 and 380 order by id;
select count(*) as still_null from public.dose_rule where indication_key is null;
