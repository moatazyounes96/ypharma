-- dose-0284: eight approved rules suspended because the rule itself carries no source.
--
-- Why these eight: each one is approved and renders a dose, but its own source columns are empty -
-- no publisher, no title, no label id, no url, no section, no excerpt. The card therefore printed a
-- number above an empty source line, which reads as sourced and is not. The instruction from main on
-- 2026-12-08 18:36:38 EET was to suspend these before anything else and bring them back only with a
-- document behind them.
--
-- They are not without provenance internally: each has dose_rule_source rows naming Egyptian catalogue
-- rows (and for 329 and 380 an emc SmPC). Those rows are a claim about a document, not the document:
-- none of the named leaflets has been opened and read for these rules. They stay suspended until they
-- are re-cited through the catalogue provenance export to a document that can be opened, with the
-- numbers read out of it.
--
-- Suspended, not deleted: every rule keeps its numbers and its source rows. Only the card withholds.
-- Approved under the user's rule-writing grant of 2026-12-08 08:35:48 EET
-- (wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA).
begin;

update public.dose_rule r
   set review_status = 'suspended',
       reviewed_by = 'Moataz Younes',
       reviewed_at = '2026-12-08T18:36:38+02:00',
       note_en = coalesce(r.note_en, '') || v.ne,
       note_ar = coalesce(r.note_ar, '') || v.na
  from (values
    (329, $n$ Suspended 2026-12-08, not deleted: this rule names no document of its own. Its source rows point at two Egyptian catalogue rows (473 and 808) and an emc SmPC, but the rule carries no publisher, no title and no excerpt, so the card printed a dose above an empty source line. It returns only when it is re-cited to a document that can be opened and read.$n$,
          $a$ موقوفة ٢٠٢٦-١٢-٠٨، ولم تُحذف: هذه القاعدة لا تسمّي مستندًا خاصًا بها. صفوف مصدرها تشير إلى صفَّي كتالوج مصريين (٤٧٣ و٨٠٨) وإلى نشرة emc، لكن القاعدة نفسها بلا ناشر ولا عنوان ولا اقتباس، فكانت البطاقة تعرض جرعة فوق سطر مصدر فارغ. لا تعود إلا بعد أن يُعاد إسنادها إلى مستند يمكن فتحه وقراءته.$a$),
    (374, $n$ Suspended 2026-12-08, not deleted: this rule names no document of its own. Its source rows point at two Egyptian catalogue rows (Empacyrl Trio 59052, Mellitofix Trio 59656), but the rule carries no publisher, no title and no excerpt, so the card printed a dose above an empty source line. It returns only when it is re-cited to a document that can be opened and read.$n$,
          $a$ موقوفة ٢٠٢٦-١٢-٠٨، ولم تُحذف: هذه القاعدة لا تسمّي مستندًا خاصًا بها. صفوف مصدرها تشير إلى صفَّي كتالوج مصريين (Empacyrl Trio ٥٩٠٥٢، Mellitofix Trio ٥٩٦٥٦)، لكن القاعدة بلا ناشر ولا عنوان ولا اقتباس، فكانت البطاقة تعرض جرعة فوق سطر مصدر فارغ. لا تعود إلا بعد أن يُعاد إسنادها إلى مستند يمكن فتحه وقراءته.$a$),
    (375, $n$ Suspended 2026-12-08, not deleted: this rule names no document of its own. Its source rows point at two Egyptian catalogue rows (Adol extra 4001, Panadol Extra 4269), but the rule carries no publisher, no title and no excerpt, so the card printed a dose above an empty source line. It returns only when it is re-cited to a document that can be opened and read.$n$,
          $a$ موقوفة ٢٠٢٦-١٢-٠٨، ولم تُحذف: هذه القاعدة لا تسمّي مستندًا خاصًا بها. صفوف مصدرها تشير إلى صفَّي كتالوج مصريين (Adol extra ٤٠٠١، Panadol Extra ٤٢٦٩)، لكن القاعدة بلا ناشر ولا عنوان ولا اقتباس، فكانت البطاقة تعرض جرعة فوق سطر مصدر فارغ. لا تعود إلا بعد أن يُعاد إسنادها إلى مستند يمكن فتحه وقراءته.$a$),
    (376, $n$ Suspended 2026-12-08, not deleted: this rule names no document of its own. Its source rows point at two Egyptian catalogue rows (Brufen Cold 3763, Ibucold 54589), but the rule carries no publisher, no title and no excerpt, so the card printed a dose above an empty source line. It returns only when it is re-cited to a document that can be opened and read.$n$,
          $a$ موقوفة ٢٠٢٦-١٢-٠٨، ولم تُحذف: هذه القاعدة لا تسمّي مستندًا خاصًا بها. صفوف مصدرها تشير إلى صفَّي كتالوج مصريين (Brufen Cold ٣٧٦٣، Ibucold ٥٤٥٨٩)، لكن القاعدة بلا ناشر ولا عنوان ولا اقتباس، فكانت البطاقة تعرض جرعة فوق سطر مصدر فارغ. لا تعود إلا بعد أن يُعاد إسنادها إلى مستند يمكن فتحه وقراءته.$a$),
    (377, $n$ Suspended 2026-12-08, not deleted: this rule names no document of its own. Its source rows point at two Egyptian catalogue rows (Mepabrufen 3678, Parofen 1278), but the rule carries no publisher, no title and no excerpt, so the card printed a dose above an empty source line. It returns only when it is re-cited to a document that can be opened and read.$n$,
          $a$ موقوفة ٢٠٢٦-١٢-٠٨، ولم تُحذف: هذه القاعدة لا تسمّي مستندًا خاصًا بها. صفوف مصدرها تشير إلى صفَّي كتالوج مصريين (Mepabrufen ٣٦٧٨، Parofen ١٢٧٨)، لكن القاعدة بلا ناشر ولا عنوان ولا اقتباس، فكانت البطاقة تعرض جرعة فوق سطر مصدر فارغ. لا تعود إلا بعد أن يُعاد إسنادها إلى مستند يمكن فتحه وقراءته.$a$),
    (378, $n$ Suspended 2026-12-08, not deleted: this rule names no document of its own. Its source rows point at two Egyptian catalogue rows (Amaglust 5962, Zanoglide 5536), but the rule carries no publisher, no title and no excerpt, so the card printed a dose above an empty source line. It returns only when it is re-cited to a document that can be opened and read.$n$,
          $a$ موقوفة ٢٠٢٦-١٢-٠٨، ولم تُحذف: هذه القاعدة لا تسمّي مستندًا خاصًا بها. صفوف مصدرها تشير إلى صفَّي كتالوج مصريين (Amaglust ٥٩٦٢، Zanoglide ٥٥٣٦)، لكن القاعدة بلا ناشر ولا عنوان ولا اقتباس، فكانت البطاقة تعرض جرعة فوق سطر مصدر فارغ. لا تعود إلا بعد أن يُعاد إسنادها إلى مستند يمكن فتحه وقراءته.$a$),
    (379, $n$ Suspended 2026-12-08, not deleted: this rule names no document of its own. Its source rows point at two Egyptian catalogue rows (Cetafen 78838, Megafen 79771), but the rule carries no publisher, no title and no excerpt, so the card printed a dose above an empty source line. It returns only when it is re-cited to a document that can be opened and read.$n$,
          $a$ موقوفة ٢٠٢٦-١٢-٠٨، ولم تُحذف: هذه القاعدة لا تسمّي مستندًا خاصًا بها. صفوف مصدرها تشير إلى صفَّي كتالوج مصريين (Cetafen ٧٨٨٣٨، Megafen ٧٩٧٧١)، لكن القاعدة بلا ناشر ولا عنوان ولا اقتباس، فكانت البطاقة تعرض جرعة فوق سطر مصدر فارغ. لا تعود إلا بعد أن يُعاد إسنادها إلى مستند يمكن فتحه وقراءته.$a$),
    (380, $n$ Suspended 2026-12-08, not deleted: this rule names no document of its own. Its source rows point at an Egyptian catalogue row (Cetafen 58450) and an emc SmPC, but the rule carries no publisher, no title and no excerpt, so the card printed a dose above an empty source line. It returns only when it is re-cited to a document that can be opened and read.$n$,
          $a$ موقوفة ٢٠٢٦-١٢-٠٨، ولم تُحذف: هذه القاعدة لا تسمّي مستندًا خاصًا بها. صفوف مصدرها تشير إلى صف كتالوج مصري (Cetafen ٥٨٤٥٠) وإلى نشرة emc، لكن القاعدة بلا ناشر ولا عنوان ولا اقتباس، فكانت البطاقة تعرض جرعة فوق سطر مصدر فارغ. لا تعود إلا بعد أن يُعاد إسنادها إلى مستند يمكن فتحه وقراءته.$a$)
  ) as v(id, ne, na)
 where r.id = v.id;

-- The suspension trigger drops the ingredient approval rows; restore them, as dose-0255 did, so the
-- ingredient is not left approved with no record behind it. Two of these ingredients (paracetamol,
-- ibuprofen_paracetamol) keep other approved rules, so their record must exist for the guard to pass.
insert into public.dose_ingredient_approval (ingredient_key, approved_by, approved_at, rules_version, note)
select v.ingredient_key, 'Moataz Younes', '2026-12-08T08:35:48+02:00', v.rules_version,
       $note$Approval record kept after rule suspension on 2026-12-08. Basis: the user's instruction of 2026-12-08 08:35:48 EET, wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA. Suspended rules are named in the notes of the rules themselves; they are not calculated while suspended.$note$
  from (select ingredient_key, max(rules_version) as rules_version
          from public.dose_rule
         where ingredient_key in ('paracetamol','empagliflozin_linagliptin_metformin','paracetamol_caffeine',
                                  'ibuprofen_pseudoephedrine','ibuprofen_paracetamol','glimepiride_pioglitazone')
         group by ingredient_key) v
on conflict (ingredient_key) do update
   set approved_by = excluded.approved_by, approved_at = excluded.approved_at,
       rules_version = excluded.rules_version, note = excluded.note;

set constraints all immediate;

commit;

select public.dose_check_approval_record();

select review_status, count(*) from public.dose_rule group by 1 order by 1;

select ingredient_key, rule_count, approved_count,
       (approved_count > 0 and approved_count >= rule_count and approved_by is not null) as app_would_approve
  from public.dose_approval_public
 where ingredient_key in ('paracetamol','empagliflozin_linagliptin_metformin','paracetamol_caffeine',
                          'ibuprofen_pseudoephedrine','ibuprofen_paracetamol','glimepiride_pioglitazone')
 order by ingredient_key;

select count(*) as withheld_products from public.dose_product_public where dose_withheld;

-- no rule outside the eight may still render a dose with an empty source line
select count(*) as approved_with_no_source
  from public.dose_rule
 where review_status = 'approved'
   and (coalesce(source_publisher,'') = '' or coalesce(source_quote,'') = '' or coalesce(source_title,'') = '');
