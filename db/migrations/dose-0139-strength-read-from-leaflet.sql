-- dose-0139: the 18 dark rows whose own stored text never names the strength or form, but whose
-- leaflet does. Each note below names the leaflet that states both, and the row goes on under the
-- approved rule it already had. No rule was written or edited here.
--
-- Pregabalin, capsules. EDA-24923, Lyrica, page 1: "Lyrica 50 mg hard gelatin capsules, Lyrica 75 mg
-- hard gelatin capsules, Lyrica 150mg hard gelatin capsules, Lyrica 300 mg hard gelatin capsules".
--   50 mg  71890 71904
--   75 mg  71889 71891
--   150 mg 71892 71893 71894 71895 71896* 71897 71905   (*71896 is 300 mg, listed below)
--   300 mg 55198 71896 71903
-- Pregabalin 100 mg is not a Lyrica strength, so it rests on EDA-26380, KEMIRICA: "Each hard Gelatin
-- capsule contains 25,50,75,100,150,200&300 mg of pregabalin."
--   100 mg 3310 71902
-- Tadalafil 20 mg: EDA-38068, Impocand 20 mg film-coated tablets, "Each film-coated tablet contains
-- 20 mg of Tadalafil."  68977 69037
-- Ketoprofen 25 mg: EDA-24248, Mepacofen 25 mg tablets, "Ketoprofen 25 mg" in the composition line,
-- form stated as tablets.  69313
--
-- Held, and each one now on the no-source list because no leaflet in the folder states its strength
-- and form: moxifloxacin 400 mg solids (73000 73047 73065), risperidone 1 mg/mL liquid (72755),
-- risperidone 3 mg and 1 mg solids (1822 1823), aripiprazole 1 mg/mL liquid (54572), paracetamol
-- 10 mg/mL (57857) and 40 mg/mL (81265), azithromycin 40 mg/mL (82847), gabapentin 250 mg (81357),
-- cephalexin 250 mg solid (82610 - the only 250 mg cephalexin leaflets are 250 mg/5 mL suspensions).
-- Held for a regimen reason rather than a source reason: levetiracetam 750 mg (75438). Its only
-- leaflet at that strength, EDA-30097 Liptitam, is an extended-release tablet taken once daily,
-- while rule 251 is written twice daily. Putting an IR regimen on an XR pack would misstate the
-- frequency, so it waits for an XR rule or an IR 750 mg leaflet.

update public.dose_product_map set rule_applies = true,
  form_note = 'Strength and form confirmed from the leaflet: EDA-24923 Lyrica, which lists 50, 75, 150 and 300 mg hard gelatin capsules.'
 where product_id in (71890, 71904, 71889, 71891, 71892, 71893, 71894, 71895, 71897, 71905, 55198, 71896, 71903);

update public.dose_product_map set rule_applies = true,
  form_note = 'Strength and form confirmed from the leaflet: EDA-26380 KEMIRICA, "Each hard Gelatin capsule contains 25,50,75,100,150,200&300 mg of pregabalin".'
 where product_id in (3310, 71902);

update public.dose_product_map set rule_applies = true,
  form_note = 'Strength and form confirmed from the leaflet: EDA-38068 Impocand 20 mg film-coated tablets, "Each film-coated tablet contains 20 mg of Tadalafil".'
 where product_id in (68977, 69037);

update public.dose_product_map set rule_applies = true,
  form_note = 'Strength and form confirmed from the leaflet: EDA-24248 Mepacofen 25 mg tablets.'
 where product_id = 69313;

select count(*) as switched from public.dose_product_map
 where product_id in (71890, 71904, 71889, 71891, 71892, 71893, 71894, 71895, 71897, 71905, 55198, 71896, 71903, 3310, 71902, 68977, 69037, 69313)
   and rule_applies;
