-- dose-0126: the two Empacombomet rows carry a form_note that says "Left switched off pending main's
-- word on bringing it on", but dose-0105 Part B switched both on. The note is stale and contradicts the
-- row it sits on, so it is corrected here to say what actually happened. No dose, no rule, no status
-- change.

update public.dose_product_map
   set form_note = 'Empagliflozin 10 mg with metformin 1000 mg per tablet. Rows written 2026-12-08 from EDA-37461; switched on in dose-0105 Part B after main''s word. Dose rule 364 applies (empagliflozin 10 mg a day in two doses with metformin, up to 25 mg a day).'
 where product_id = 59098;

update public.dose_product_map
   set form_note = 'Empagliflozin 12.5 mg with metformin 1000 mg per tablet. Rows written 2026-12-08 from EDA-37462; switched on in dose-0105 Part B after main''s word. Dose rule 364 applies (empagliflozin 10 mg a day in two doses with metformin, up to 25 mg a day).'
 where product_id = 79140;

select product_id, rule_applies, left(form_note, 90) from public.dose_product_map where product_id in (59098, 79140) order by product_id;
