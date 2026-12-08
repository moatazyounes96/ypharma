-- dose-0050: azithromycin gets its intravenous rule, and 12 vials come alive.
--
-- Xithrone (catalogue row 55718) and Azrolanta (row 56175) both state 500 mg once daily by the intravenous route for
-- adults with community-acquired pneumonia, with oral azithromycin after the intravenous course. Rule 363 carries it.
-- The minimum two-day intravenous course both labels state is in the note, because the calculator doses rather than
-- scheduling a course.
--
-- Approval basis: his message of 2026-12-08 08:35:48 EET,
-- wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA ("اكتب واعتمد مباشرة").

insert into public.dose_rule (id, ingredient_key, ingredient_label, route, population, age_min_months, per, fixed_mg_low,
  fixed_mg_high, interval_hours, max_doses_per_day, max_single_mg, max_daily_mg, freq_en, freq_ar, note_en, note_ar,
  source_publisher, source_title, source_section, source_quote, source_retrieved, review_status, rule_scope,
  required_ingredient_count, dose_basis, doses_per_day_min, doses_per_day_max, indication_key, indication_en,
  indication_ar, form_filter, rules_version, dose_unit)
values
  (363, 'azithromycin', 'Azithromycin', 'iv', 'adult', 216, 'dose', 500, 500, 24, 1, 500, 500,
   '500 mg once daily by intravenous infusion, then oral azithromycin',
   '٥٠٠ مجم مرة يوميًا بالتسريب الوريدي، ثم أزيثرومايسين بالفم',
   'Azithromycin powder for solution for infusion. Xithrone (catalogue row 55718) and Azrolanta (row 56175) both state 500 mg once daily by the intravenous route for adults with community-acquired pneumonia, and both say to continue with oral azithromycin after the intravenous course. The labels put the intravenous course at a minimum of two days; that duration is in the note rather than in the rule because the calculator doses, it does not schedule a course.',
   'أزيثرومايسين مسحوق لمحلول التسريب الوريدي. تذكر Xithrone (صف ٥٥٧١٨) و Azrolanta (صف ٥٦١٧٥) ٥٠٠ مجم مرة يوميًا بالوريد للبالغين في الالتهاب الرئوي المكتسب من المجتمع، وتذكران الاستمرار بأزيثرومايسين بالفم بعد العلاج الوريدي. وتحدد النشرتان مدة العلاج الوريدي بيومين على الأقل، وهذه المدة مذكورة في الملاحظة لا في القاعدة لأن الحاسبة تعطي الجرعة ولا تضع جدولًا زمنيًا للعلاج.',
   'Egyptian leaflet - Xithrone (catalogue row 55718)', 'Xithrone', 'Dosage and administration',
   'Community-acquired pneumonia: for adults with community-acquired pneumonia caused by the listed organisms, the recommended Xithrone for injection dose is 500 mg once daily by intravenous route for at least 2 days, followed by oral therapy.', '2026-12-08', 'pending', 'single_ingredient', 1, 'per_dose', 1, 1,
   'pneumonia_iv',
   'Community-acquired pneumonia requiring hospital treatment, intravenous',
   'الالتهاب الرئوي المكتسب من المجتمع الذي يحتاج علاجًا بالمستشفى، وريديًا',
   'injection', 2, 'mg')
on conflict (id) do nothing;

insert into public.dose_rule_source (rule_id, publisher, product_title, section, quote, dose_summary, agrees, recorded_by)
values
  (363, 'Egyptian leaflet - Xithrone (catalogue row 55718)', 'Xithrone', 'Dosage and administration',
   'Community-acquired pneumonia: for adults with community-acquired pneumonia caused by the listed organisms, the recommended Xithrone for injection dose is 500 mg once daily by intravenous route for at least 2 days, followed by oral therapy.', '500 mg once daily', true, 'written from the leaflet dosage section'),
  (363, 'Egyptian leaflet - Azrolanta (catalogue row 56175)', 'Azrolanta', 'Dosage and administration',
   'For adults with community-acquired pneumonia from the indicated susceptible organisms, the advised dose of Azrolanta (azithromycin lyophilized powder for reconstitution for IV infusion) is 500 mg as one intravenous dose daily.', '500 mg once daily', true, 'written from the leaflet dosage section')
on conflict (rule_id, publisher, (coalesce(setid, ''))) do nothing;

update public.dose_rule set review_status = 'approved' where id = 363;

update public.dose_ingredient_approval
set approved_by = 'Moataz Younes',
    approved_at = '2026-12-08T07:14:40+00:00',
    note = note || ' Re-approved 2026-12-08 after rule 363 was added for the intravenous form, on his message of 2026-12-08 08:35:48 EET, wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA ("اكتب واعتمد مباشرة"): write and approve in the same pass.'
where ingredient_key = 'azithromycin';

-- Three form corrections, all left refused:
--   row 6090 (Xithrobiotic) is an eye drop whose map row was classified as an injection; it is moved to ophthalmic and
--     joins the drops group.
--   rows 56171 (Zithromax 524.1 mg tablet) and 57357 (Zisrocin capsules) are oral products classified as injections;
--     both are moved to the solid class and go to the oral queue.
update public.dose_product_map set form_class = 'ophthalmic' where product_id = 6090;
update public.dose_product_map set form_class = 'solid' where product_id in (56171, 57357);


update public.dose_product_map set rule_applies = true
where rule_key = 'azithromycin' and form_class = 'injection' and rule_applies = false and form_note is null
  and product_id in (
    6147, 6200, 55718, 56175, 56221, 56260, 57484, 57835, 59488, 59552,
    60582, 83284);

-- Verification: dose_approval_public reads azithromycin 3 and 3 approved, and products calculating rises by 12.
