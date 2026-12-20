insert into products
select (jsonb_populate_record(null::products,
  to_jsonb(p) || jsonb_build_object(
    'id', '87395',
    'seq', 87395,
    'dosage_form_en', 'Film-coated tablets, oral',
    'dosage_form_ar', 'أقراص مغلفة',
    'dosage_form_short_en', 'F.C. Tab.',
    'dosage_form_short_ar', 'أقراص مغلفة',
    'strength_text_en', null,
    'strength_text_ar', null,
    'composition_text_en', null,
    'composition_text_ar', null,
    'registration_no', null,
    'price_egp', null
  ))).*
from products p
where p.seq = 1714 and p.id::text = '1714';
update products set
  dosage_form_en = 'Powder for oral suspension (with solvent), oral',
  dosage_form_ar = 'بودرة لمعلق فموي',
  dosage_form_short_en = 'Pwd. for Oral Susp.',
  dosage_form_short_ar = 'بودرة لمعلق فموي'
where seq = 1714 and id::text = '1714'
  and dosage_form_short_en = 'F.C. Tab. + Pwd. for Oral Susp.';
