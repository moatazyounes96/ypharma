-- dose-0255: four rules suspended (leaflet in the library is for a different form), and the two counting views
-- that made a suspended rule read as "written but not approved" instead of "not published for this form".
--
-- Suspended, not deleted: each rule keeps its record, its source and its numbers. Only the card withholds the figure.
--   354 ondansetron, oral solid: written from the Zofran injection SmPC; no Zofran tablet leaflet in the library.
--   368 amoxicillin + flucloxacillin, oral solid: the library's Flumox leaflet is the 250 mg/5 mL suspension.
--   371 chlorpheniramine + paracetamol + pseudoephedrine, oral solid: no Fever N Flu leaflet exists; Contafever N is ibuprofen.
--   372 same ingredient, oral solid: the library's Rhinocalm-N leaflet (EDA 38863) is the oral suspension.
--
-- View changes, both answers to the same fault (a count answering the question next to the real one):
--   dose_rule_public   excludes suspended rules, so a suspended rule is never rendered as a dose.
--   dose_approval_public  rule_count counts only rules that are not suspended, so suspending cannot turn an
--                         ingredient into "not approved". Verified on acyclovir, whose two suspended IV rules
--                         had it reading 4 of 6; it now reads 4 of 4.
--   dose_product_public   gains dose_withheld (true when this product's form has rules and every one of them is
--                         suspended) and dose_withheld_rule_ids.
--
-- Approved under the user's rule-writing grant of 2026-12-08 08:35:48 EET
-- (wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA), and the card wording the user approved on
-- 2026-12-08 through main: "Dose not shown. The leaflet in the library is for a different form of this medicine,
-- so we have not published a dose for this one yet."
begin;

update public.dose_rule
   set review_status = 'suspended',
       reviewed_by = 'Moataz Younes',
       reviewed_at = '2026-12-08T08:35:48+02:00',
       note_en = note_en || $n$ Suspended 2026-12-08, not deleted: this rule was written from the Zofran injection SmPC, and the library holds no Zofran tablet leaflet, so the oral tablet dose has no leaflet of its own to stand on. Rule 217 (intravenous) and rule 387 (oral liquid) are unchanged.$n$,
       note_ar = coalesce(note_ar, '') || $a$ موقوفة ٢٠٢٦-١٢-٠٨، ولم تُحذف: كُتبت هذه القاعدة من نشرة حقن Zofran، والمكتبة لا تحوي نشرة أقراص Zofran، فجرعة الأقراص ليس لها نشرة تستند إليها. القاعدة ٢١٧ (وريد) والقاعدة ٣٨٧ (شراب) لم تتغيرا.$a$
 where id = 354;

update public.dose_rule
   set review_status = 'suspended',
       reviewed_by = 'Moataz Younes',
       reviewed_at = '2026-12-08T08:35:48+02:00',
       note_en = note_en || $n$ Suspended 2026-12-08, not deleted: the library's Flumox leaflet is for the 250 mg/5 mL suspension, not the 500 mg capsule this rule describes, so the capsule dose has no leaflet of its own.$n$,
       note_ar = coalesce(note_ar, '') || $a$ موقوفة ٢٠٢٦-١٢-٠٨، ولم تُحذف: نشرة Flumox في المكتبة تخص معلق ٢٥٠ مجم/٥ مل، لا كبسولة ٥٠٠ مجم التي تصفها هذه القاعدة، فجرعة الكبسولة ليس لها نشرة خاصة بها.$a$
 where id = 368;

update public.dose_rule
   set review_status = 'suspended',
       reviewed_by = 'Moataz Younes',
       reviewed_at = '2026-12-08T08:35:48+02:00',
       note_en = note_en || $n$ Suspended 2026-12-08, not deleted: no Fever N Flu leaflet exists in the library, and the Contafever N tablets that are there are ibuprofen, a different medicine, so this rule has no leaflet for its form.$n$,
       note_ar = coalesce(note_ar, '') || $a$ موقوفة ٢٠٢٦-١٢-٠٨، ولم تُحذف: لا توجد نشرة Fever N Flu في المكتبة، وأقراص Contafever N الموجودة هي إيبوبروفين، أي دواء آخر، فليس لهذه القاعدة نشرة لشكلها.$a$
 where id = 371;

update public.dose_rule
   set review_status = 'suspended',
       reviewed_by = 'Moataz Younes',
       reviewed_at = '2026-12-08T08:35:48+02:00',
       note_en = note_en || $n$ Suspended 2026-12-08, not deleted: the library's Rhinocalm-N leaflet (EDA 38863) is the oral suspension, and this rule describes the tablet, so it has no leaflet for its form.$n$,
       note_ar = coalesce(note_ar, '') || $a$ موقوفة ٢٠٢٦-١٢-٠٨، ولم تُحذف: نشرة Rhinocalm-N في المكتبة (EDA 38863) تخص المعلق الفموي، وهذه القاعدة تصف الأقراص، فليس لها نشرة لشكلها.$a$
 where id = 372;

insert into public.dose_ingredient_approval (ingredient_key, approved_by, approved_at, rules_version, note)
select v.ingredient_key, 'Moataz Younes', '2026-12-08T08:35:48+02:00', v.rules_version,
       $note$Approval record kept after rule suspension on 2026-12-08. Basis: the user's instruction of 2026-12-08 08:35:48 EET, wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA. The ingredient's only rules for this form are suspended; nothing is calculated for it.$note$
  from (select ingredient_key, max(rules_version) as rules_version
          from public.dose_rule
         where ingredient_key in ('ondansetron','amoxicillin_flucloxacillin','chlorpheniramine_paracetamol_pseudoephedrine')
         group by ingredient_key) v
on conflict (ingredient_key) do update
   set approved_by = excluded.approved_by, approved_at = excluded.approved_at,
       rules_version = excluded.rules_version, note = excluded.note;

-- dose_rule_public: a suspended rule is never rendered as a dose.
create or replace view public.dose_rule_public as
 SELECT id,
    ingredient_key,
    ingredient_label,
    route,
    indication,
    population,
    age_min_months,
    age_max_months,
    weight_min_kg,
    weight_max_kg,
    per,
    mg_per_kg_low,
    mg_per_kg_high,
    fixed_mg_low,
    fixed_mg_high,
    interval_hours,
    max_doses_per_day,
    max_single_mg,
    max_daily_mg,
    max_mg_per_kg_per_day,
    freq_en,
    freq_ar,
    note_en,
    note_ar,
    source_publisher,
    source_title,
    source_label_id,
    source_url,
    source_section,
    source_quote,
    source_retrieved,
    review_status,
    reviewed_by,
    reviewed_at,
    rule_scope,
    required_ingredient_count,
    dose_basis,
    doses_per_day_min,
    doses_per_day_max,
    indication_key,
    indication_en,
    indication_ar,
    condition_en,
    condition_ar,
    form_filter,
    strength_ratio,
    age_floor_assumed,
    weight_floor_kg,
    weight_floor_note,
    rules_version,
    ingredient_approved_by,
    ingredient_approved_at,
    unit_strength_mg,
    dose_unit,
    mg_per_m2_low,
    mg_per_m2_high
   FROM dose_rule
  WHERE review_status <> 'suspended'::text;

-- dose_approval_public: rule_count counts only rules that are not suspended.
create or replace view public.dose_approval_public as
 SELECT ingredient_key,
    ingredient_label,
    count(*) FILTER (WHERE review_status <> 'suspended'::text) AS rule_count,
    count(*) FILTER (WHERE review_status = 'approved'::text) AS approved_count,
    max(rules_version) AS rules_version,
    ( SELECT a.approved_by
           FROM dose_ingredient_approval a
          WHERE a.ingredient_key = r.ingredient_key) AS approved_by,
    ( SELECT a.approved_at
           FROM dose_ingredient_approval a
          WHERE a.ingredient_key = r.ingredient_key) AS approved_at
   FROM dose_rule r
  GROUP BY ingredient_key, ingredient_label;


-- dose_product_public: the flag the card reads, plus the ids behind it.
create or replace view public.dose_product_public as
 SELECT product_id,
    rule_key,
    ingredient_count,
    is_combo,
    rule_applies,
    route_class,
    form_class,
    strength_ratio,
    strength_mg_per_unit,
    concentration_mg_per_ml,
    form_note,
     CASE
       WHEN EXISTS (SELECT 1 FROM public.dose_rule r
                     WHERE r.ingredient_key = m.rule_key AND r.review_status <> 'suspended'::text
                       AND ((m.form_class = 'solid' AND r.form_filter = ANY (ARRAY['oral_solid'::text, 'oral_any'::text]))
          OR (m.form_class = 'liquid' AND r.form_filter = ANY (ARRAY['oral_liquid'::text, 'oral_any'::text]))
          OR m.form_class = r.form_filter)) THEN false
       WHEN EXISTS (SELECT 1 FROM public.dose_rule r
                     WHERE r.ingredient_key = m.rule_key AND r.review_status = 'suspended'::text
                       AND ((m.form_class = 'solid' AND r.form_filter = ANY (ARRAY['oral_solid'::text, 'oral_any'::text]))
          OR (m.form_class = 'liquid' AND r.form_filter = ANY (ARRAY['oral_liquid'::text, 'oral_any'::text]))
          OR m.form_class = r.form_filter)) THEN true
       ELSE false
     END AS dose_withheld,
     (SELECT string_agg(r.id::text, ',' ORDER BY r.id) FROM public.dose_rule r
       WHERE r.ingredient_key = m.rule_key AND r.review_status = 'suspended'::text
         AND ((m.form_class = 'solid' AND r.form_filter = ANY (ARRAY['oral_solid'::text, 'oral_any'::text]))
          OR (m.form_class = 'liquid' AND r.form_filter = ANY (ARRAY['oral_liquid'::text, 'oral_any'::text]))
          OR m.form_class = r.form_filter)) AS dose_withheld_rule_ids
  FROM dose_product_map m;
set constraints all immediate;

commit;

select public.dose_check_approval_record();

select ingredient_key, rule_count, approved_count,
       (approved_count > 0 and approved_count >= rule_count and approved_by is not null) as app_would_approve
  from public.dose_approval_public
 where ingredient_key in ('acyclovir','ondansetron','amoxicillin_flucloxacillin','chlorpheniramine_paracetamol_pseudoephedrine')
 order by ingredient_key;

select id, review_status, left(note_en, 40) as note from public.dose_rule where id in (354,368,371,372) order by id;

select count(*) as withheld_products from public.dose_product_public where dose_withheld;
