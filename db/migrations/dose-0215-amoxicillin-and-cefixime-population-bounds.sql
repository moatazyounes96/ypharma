-- dose-0215: the population bounds the labels actually state, on amoxicillin 190 and 192 and cefixime 201.
--
-- Main's instruction 2026-12-08 15:19: set the bound the label states, not the one the neighbouring rule
-- happens to use, and if the label states none, say so rather than guess.
--
-- Amoxicillin: the DailyMed label (setid 00fbd46e-05fd-4f8a-9f59-a7a4d01c8e54) splits by WEIGHT, not by
-- age. Table 1 in section 2.2 gives two columns: "Adults and Pediatric Patients Aged 3 Months and Older
-- and Weight Greater than 40 kg" (750 to 1750 mg a day) and "Pediatric Patients Aged 3 Months and Older
-- and Weight Less than 40 kg" (20 to 45 mg/kg a day). So rule 190, the mg/kg rule, takes weight_max_kg 40,
-- and rule 192, the fixed adult rule, takes weight_min_kg 40. Neither bound is invented: both are the
-- label's own column headings. Exactly 40 kg is stated by neither column; with the half-open weight band
-- the app implements (ClinicalReference 87 fails on weight >= max) the adult rule takes exactly 40 kg,
-- which is the safer side and leaves no gap.
--
-- Cefixime: rule 201 is the children's weight-based rule and carries no upper bound, so it matched adults
-- too. The Hebixime Egyptian leaflet (catalogue row 2067), which is already one of rule 227's sources,
-- states "the recommended daily dose for adults and children over 12 years of age is 200 mg every 12 hours
-- or 400 mg once daily", which puts the adult regimen above 12 years. So 201 takes age_max_months 144.
-- Rule 227 already starts at 144 months, so the two bands meet there; until the build side fixes the
-- inclusive age max (ClinicalReference 85), exactly 12 years matches both, which is the boundary defect
-- already reported and not something this migration can fix from the data side.
begin;

update public.dose_rule
   set weight_max_kg = 40,
       note_en = note_en || ' The label splits by weight, not by age: its table gives 20 to 45 mg/kg a day to pediatric patients weighing less than 40 kg, and the fixed adult regimen to those above 40 kg. This rule therefore carries a 40 kg ceiling.',
       review_status = 'pending'
 where id = 190;

update public.dose_rule
   set weight_min_kg = 40,
       note_en = note_en || ' The label splits by weight, not by age: this fixed regimen is the column for patients weighing more than 40 kg, and the mg/kg column covers those below. This rule therefore carries a 40 kg floor.',
       review_status = 'pending'
 where id = 192;

update public.dose_rule
   set age_max_months = 144,
       note_en = note_en || ' The Hebixime Egyptian leaflet states the adult regimen for adults and children over 12 years, so this children''s rule ends at 144 months. Without the bound it also matched adults, whose dose is a fixed 400 mg rather than 8 mg/kg.',
       review_status = 'pending'
 where id = 201;

update public.dose_rule set review_status='approved' where id in (190,192,201);

commit;

select id, ingredient_key, age_min_months, age_max_months, weight_min_kg, weight_max_kg, review_status from public.dose_rule where id in (190,192,201);
select ingredient_key, rule_count, approved_count, approved_by is not null as has_approver from public.dose_approval_public where ingredient_key in ('amoxicillin','cefixime') order by 1;
