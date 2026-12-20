-- pharmadex-drugs-details: full leaflet text, deduplicated. Same product ids (products.seq) as pharmadex-drugs.
create table public.leaflet_text(id int primary key, txt text not null) with (toast_tuple_target=128);
alter table public.leaflet_text alter column txt set storage extended;
create table public.product_sections(product_id int primary key,
 dosage_en int, dosage_ar int, warnings_en int, warnings_ar int, adverse_effects_en int, adverse_effects_ar int,
 interactions_en int, interactions_ar int, pregnancy_lactation_en int, pregnancy_lactation_ar int,
 overdose_en int, overdose_ar int, pharmacology_en int, pharmacology_ar int);
