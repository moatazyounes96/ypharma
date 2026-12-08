-- dose-0127: rule 388, aripiprazole oral liquid, 10 to 15 mg once a day, maximum 30 mg a day, so the
-- three aripiprazole oral solutions stop printing nothing.
--
-- Source: Aripiprazole 1 mg/mL oral solution, Protech Pharmaceutical Company, EDA 32071, the Egyptian
-- leaflet's own dosing table: schizophrenia in adults, initial dose 10 to 15 mg/day, recommended dose
-- 10 to 15 mg/day, maximum 30 mg/day. The leaflet states the number itself, which is the requirement
-- main set for a liquid rule; rule 270 (the tablet rule) carries the same numbers and is cited in the
-- note as corroboration, not as the source.
--
-- Approved on the single documented label policy in dose-0125, which rests on the owner's instruction
-- of 2026-12-08 05:58:06 EET (wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FCM0IxNzhGNDM1NDc4N0EwOEYA).

insert into public.dose_rule (id, ingredient_key, ingredient_label, route, population,
  age_min_months, age_max_months, per, fixed_mg_low, fixed_mg_high, interval_hours,
  max_doses_per_day, max_daily_mg, freq_en, freq_ar, note_en, note_ar,
  source_publisher, source_title, source_section, source_quote, source_retrieved,
  review_status, reviewed_by, reviewed_at, rule_scope, required_ingredient_count, dose_basis,
  doses_per_day_min, doses_per_day_max, indication_key, indication_en, indication_ar,
  form_filter, rules_version, dose_unit)
values (388, 'aripiprazole', 'Aripiprazole', 'oral', 'adult',
  216, null, 'day', 10, 15, 24,
  1, 30,
  '10 to 15 mg once a day; maximum 30 mg a day',
  '١٠ إلى ١٥ مجم مرة واحدة يوميًا، بحد أقصى ٣٠ مجم يوميًا',
  'The oral liquid rule for aripiprazole. The Egyptian leaflet for Aripiprazole 1 mg/mL oral solution (Protech, EDA 32071) states, for schizophrenia in adults, an initial dose of 10 to 15 mg a day and a maximum of 30 mg a day, and the app prints the volume from the 1 mg/mL concentration. Rule 270, the tablet rule, carries the same numbers. The leaflet also gives a 15 mg a day bipolar mania regimen and an adolescent regimen from 2 mg a day; those are not in this rule.',
  'قاعدة أريبيبرازول للشراب. نشرة أريبيبرازول ١ مجم/مل شراب (بروتك، هيئة الدواء ٣٢٠٧١) تعطي لمرض الفصام في البالغين جرعة بداية ١٠ إلى ١٥ مجم يوميًا وبحد أقصى ٣٠ مجم يوميًا، ويطبع التطبيق الحجم من تركيز ١ مجم/مل. قاعدة الأقراص ٢٧٠ تحمل نفس الأرقام. النشرة تعطي أيضًا نظام ١٥ مجم يوميًا لهوس ثنائي القطب ونظامًا للمراهقين من ٢ مجم، وليسا في هذه القاعدة.',
  'Egyptian leaflet - Aripiprazole 1 mg/mL oral solution, Protech (EDA 32071)',
  'Aripiprazole 1 mg/mL oral solution, Protech Pharmaceutical Company, EDA 32071',
  'Dosage table, schizophrenia in adults',
  'Schizophrenia - adults: initial dose 10 to 15 mg/day, recommended dose 10 to 15 mg/day, maximum dose 30 mg/day.',
  '2026-12-08',
  'pending', 'Moataz Younes (WhatsApp 2026-12-08 05:58:06 EET, "خد القرار المناسب للمصرين ومتربطش نفسك بقواعد مصدر او اتنين اعمل الاصح وراجع مع نتايج drugs.com ولو مظبوط اعتمد", wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FCM0IxNzhGNDM1NDc4N0EwOEYA); single documented label exception: this rule rests on the Egyptian leaflet for Aripiprazole 1 mg/mL oral solution (EDA 32071), which states the dose itself. Rule 270 corroborates with the same numbers. The basis is his instruction, not his line-by-line review of this rule.',
  '2026-12-08T11:04:00+00:00',
  'single', 1, 'day', 1, 1,
  'schizophrenia', 'Schizophrenia, oral liquid', 'الفصام، شراب',
  'oral_liquid', 1, 'mg');

insert into public.dose_rule_source (rule_id, publisher, product_title, setid, section, quote, dose_summary, agrees, recorded_by) values
 (388, 'Egyptian leaflet - Aripiprazole 1 mg/mL oral solution (catalogue row 62009)',
  'Aripiprazole 1 mg/mL oral solution, Protech Pharmaceutical Company, EDA 32071', 'catalogue:62009',
  'Dosage table, schizophrenia in adults',
  'Schizophrenia - adults: initial dose 10 to 15 mg/day, recommended dose 10 to 15 mg/day, maximum dose 30 mg/day.',
  '10 to 15 mg once a day, maximum 30 mg a day', true,
  'agent: aripiprazole oral liquid rule 388');

update public.dose_rule set review_status = 'approved' where id = 388;

insert into public.dose_ingredient_approval (ingredient_key, approved_by, approved_at, rules_version, note)
values ('aripiprazole', 'Moataz Younes', now(), 1,
  'Approved under his 2026-12-08 05:58:06 instruction (wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FCM0IxNzhGNDM1NDc4N0EwOEYA) that the rules not be bound to one or two sources. 2026-12-08 13:04 EET: rule 388 added, the oral liquid form, 10 to 15 mg once a day with a 30 mg ceiling, from the Egyptian leaflet for Aripiprazole 1 mg/mL oral solution (EDA 32071), which states the dose itself; rule 270 corroborates. Basis is his instruction, not his line-by-line review of this rule.')
on conflict (ingredient_key) do update set note = public.dose_ingredient_approval.note || ' 2026-12-08 13:04 EET: rule 388 added, the oral liquid form, 10 to 15 mg once a day with a 30 mg ceiling, from the Egyptian leaflet for Aripiprazole 1 mg/mL oral solution (EDA 32071).';

select id, ingredient_key, form_filter, fixed_mg_low, fixed_mg_high, max_daily_mg, review_status from public.dose_rule where id = 388;
select review_status, count(*) from public.dose_rule group by 1;
