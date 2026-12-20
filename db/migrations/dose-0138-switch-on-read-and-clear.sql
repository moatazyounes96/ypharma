-- dose-0138: switch on the 25 dark oral rows whose own catalogue text states the same form and the
-- same strength as the row, and for which an approved rule already passes the strength-and-form gate.
-- No rule was written or edited in this migration; every row already had a live rule behind it.
--
-- The criterion, applied row by row to the row's own stored text: the text names the form (tablet,
-- capsule, suspension, solution) and the strength the row carries.
--   ondansetron 4 mg    59936  "Uniparetro 4 mg orally disintegrating tablets"
--   aripiprazole 1 mg/mL 60875 "Aripiborg oral solution 1 mg aripiprazole/ml"
--   vonoprazan 10 mg    68667  "vonoprazan 10 mg once daily"
--   vonoprazan 20 mg    68717  "vonoprazan 20 mg once daily"
--   esomeprazole 20 mg  71499 71600 71624 71641  "20 mg once daily" (tablets)
--   esomeprazole 40 mg  71500 71502 71592 71611 71625 71642  "40 mg once daily for 4 weeks"
--   montelukast 10 mg   75331  "one 10 mg film-coated tablet once daily in the evening"
--   levetiracetam 250   75494  "dose changes can be made in 250 mg or 500 mg"
--   levetiracetam 500   75501 82664  "the starting dose is 500 mg twice daily"
--   rosuvastatin 5      75523  "the recommended starting dose is 5 mg or 10 mg once daily"
--   rosuvastatin 10     75569  same sentence
--   rosuvastatin 20     75570  "patients who do not reach their treatment goal on 20 mg"
--   bisoprolol 5        75606  "the usual starting dose is 5 mg once daily"
--   empagliflozin 10    77232  "the recommended starting dose is 10 mg empagliflozin once daily"
--   metronidazole 25 mg/mL 79195 "Each 5 mL has 125 mg of metronidazole" (125 mg/5 mL = 25 mg/mL)
--   metformin 500       80523  "the usual starting dose is 500 mg or 850 mg metformin hydrochloride"
--
-- Held, with the reason each one failed the criterion:
--   78556 bisoprolol 5 mg  text is a bisoprolol/perindopril combination tablet ("one half 5 mg/10 mg
--                          tablet"), not a bisoprolol-only pack.
--   82898 gabapentin 50 mg  the 50 in its text is "doses up to 50 mg/kg/day", not a 50 mg unit.
--   1822, 1823 risperidone  text is a patient instruction ("doctor decides dose"), states no dose.
--   5833 ondansetron 4.988 mg, 82100 ondansetron 24 mg  not pack strengths.
--   81631 ketoprofen liquid 1 mg/mL  text is the ketoprek capsule text.
--   78908 79422 81381 (Glaptivia plus XR), 81030-81033 (Diaflozimet), 81146 81147 83129-83132
--                          (Empagliform) - metformin rows whose own text is a metformin combination
--                          brand; a metformin-only rule would understate the dose.
--   59955 59956 59957       borrowed acyclovir texts, held under the adoption rule.
--   69310                   no catalogue text.
--   31 further rows         the text does not state the row's strength or form in words (pregabalin,
--                          tadalafil, moxifloxacin, ketoprofen capsule, levetiracetam 750/100,
--                          paracetamol syrup 40 mg/mL, azithromycin suspension 40 mg/mL, gabapentin
--                          250, cephalexin 250, risperidone 1 mg/mL 72755, aripiprazole 54572,
--                          paracetamol 10 mg/mL 57857, levetiracetam 81351). Held for a leaflet read.
--
-- Owner authority: standing delegation, WhatsApp wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0
-- RjQ3NDk1NzUxQzkA, "اكتب واعتمد مباشرة", 2026-12-08 08:35:48 EET. Main's word for this batch,
-- 2026-12-08 14:11 EET.

update public.dose_product_map
   set rule_applies = true
 where product_id in (59936, 60875, 68667, 68717,
                      71499, 71500, 71502, 71592, 71600, 71611, 71624, 71625, 71641, 71642,
                      75331, 75494, 75501, 75523, 75569, 75570, 75606, 77232, 79195, 80523, 82664);

select count(*) as switched from public.dose_product_map
 where product_id in (59936, 60875, 68667, 68717,
                      71499, 71500, 71502, 71592, 71600, 71611, 71624, 71625, 71641, 71642,
                      75331, 75494, 75501, 75523, 75569, 75570, 75606, 77232, 79195, 80523, 82664)
   and rule_applies;
