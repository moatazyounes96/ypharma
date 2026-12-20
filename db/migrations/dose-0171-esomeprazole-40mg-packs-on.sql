-- dose-0171: the 40 mg solid esomeprazole packs come back on now that rule 242 carries 40 mg.
-- Every row below states 40 mg in its own ingredient row (either "Esomeprazole 40mg" or the
-- 44.4/44.42/44.5/44.56 salt figure, whose base is 40 mg per EDA-29433). Rows whose own row states
-- 20 mg, a pellet percentage, or a bicarbonate figure are NOT in this list and stay off.
update public.dose_product_map set
  rule_applies = true,
  form_note = case when coalesce(form_note,'') like 'Switched off 2026-12-08: no rule matches%'
                   then 'Switched back on 2026-12-08 (dose-0171): rules 241 and 242 now carry unit strengths 20 and 40, so this 40 mg pack binds rule 242 and prints 40 mg once daily.'
                   else form_note end
 where product_id in (3062,3125,4126,4333,5490,5629,6085,6182,6598,55018,55021,55324,55349,55956,56015,
                      59982,60168,61027,61849,62035,71500,71502,71592,71611,71625,71642,77211,79188,80610,83138);
select count(*) as switched_on from public.dose_product_map where product_id in (3062,3125,4126,4333,5490,5629,6085,6182,6598,55018,55021,55324,55349,55956,56015,59982,60168,61027,61849,62035,71500,71502,71592,71611,71625,71642,77211,79188,80610,83138) and rule_applies;
