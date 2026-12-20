-- dose-0382: settle the 25 leaflet-form mismatches with the product name as the tiebreaker.
--
-- Per main's direction: where the product name itself names a form, the name decides and a
-- contradicting leaflet is recorded as misattached; where the name names no form, the leaflet's
-- opening route line decides and form_class/route_class are corrected from it; where neither
-- settles it, the row is withheld. Each corrected row carries the sentence it was corrected from
-- in form_note. Nothing in the catalogue is touched.
--
-- Split of the 25: 1 name decides and the leaflet is wrong (Hydrocortisone Eye), 24 the leaflet
-- decides and the profile is corrected, 0 unresolved.

begin;


-- Clinacyn-t: name names no form, leaflet opening decides (topical -> solid).
update clinical.product_dose_profile
   set form_class = 'solid', route_class = 'oral',
       form_note = 'form corrected from the leaflet (leaflet-en-s011-002.json.gz): "For moderately severe infection, the usual adult oral dose is 150 to 300 mg every 6 hours, and for severe infection 300 to 450 mg every 6 hours."'
 where product_id = '857dbbb8-5bbd-4f1d-9183-836060a06d29';

-- Clindacin Kahira: name names no form, leaflet opening decides (topical -> solid).
update clinical.product_dose_profile
   set form_class = 'solid', route_class = 'oral',
       form_note = 'form corrected from the leaflet (leaflet-en-s014-003.json.gz): "For moderately severe infection, the usual adult oral dose is 150 to 300 mg every 6 hours, and for severe infection 300 to 450 mg every 6 hours."'
 where product_id = 'a8d55ec3-f19b-416b-b510-2c2718ecba4a';

-- Clindaval: name names no form, leaflet opening decides (topical -> solid).
update clinical.product_dose_profile
   set form_class = 'solid', route_class = 'oral',
       form_note = 'form corrected from the leaflet (leaflet-en-s006-001.json.gz): "For moderately severe infection, the usual adult oral dose is 150 to 300 mg every 6 hours, and for severe infection 300 to 450 mg every 6 hours."'
 where product_id = '47a74ae6-962c-4829-b0ad-d52a50c0d1bd';

-- Clindaval Cream2%: name names no form, leaflet opening decides (topical -> vaginal).
update clinical.product_dose_profile
   set form_class = 'vaginal', route_class = 'vaginal',
       form_note = 'form corrected from the leaflet (leaflet-en-s007-000.json.gz): "Insert one applicator full intravaginally at bedtime for 7 consecutive days."'
 where product_id = '51ae354f-fb70-410f-9264-c04d6ac09a01';

-- Clindavert: name names no form, leaflet opening decides (topical -> vaginal).
update clinical.product_dose_profile
   set form_class = 'vaginal', route_class = 'vaginal',
       form_note = 'form corrected from the leaflet (leaflet-en-s016-000.json.gz): "One full applicator intravaginally at bedtime for 7 days in a row."'
 where product_id = 'ba92fe2e-bf27-41ff-bfdc-df2d64b4e38a';

-- Clinocid: name names no form, leaflet opening decides (topical -> solid).
update clinical.product_dose_profile
   set form_class = 'solid', route_class = 'oral',
       form_note = 'form corrected from the leaflet (leaflet-en-s006-005.json.gz): "For moderately severe infection, the usual adult oral dose is 150 to 300 mg every 6 hours, and for severe infection 300 to 450 mg every 6 hours."'
 where product_id = '4fcf62b9-b3cd-4047-bd3c-b54d7b1f5628';

-- Clinocid: name names no form, leaflet opening decides (topical -> solid).
update clinical.product_dose_profile
   set form_class = 'solid', route_class = 'oral',
       form_note = 'form corrected from the leaflet (leaflet-en-s004-001.json.gz): "For moderately severe infection, the usual adult oral dose is 150 to 300 mg every 6 hours, and for severe infection 300 to 450 mg every 6 hours."'
 where product_id = '3237491a-e014-411c-972b-b07b2eaf1bf0';

-- Clinocid: name names no form, leaflet opening decides (topical -> solid).
update clinical.product_dose_profile
   set form_class = 'solid', route_class = 'oral',
       form_note = 'form corrected from the leaflet (leaflet-en-s001-004.json.gz): "For moderately severe infection, the usual adult oral dose is 150 to 300 mg every 6 hours, and for severe infection 300 to 450 mg every 6 hours."'
 where product_id = '1483d6aa-e5cf-499e-866d-e2aa6c1979b9';

-- Dalacin: name names no form, leaflet opening decides (topical -> vaginal).
update clinical.product_dose_profile
   set form_class = 'vaginal', route_class = 'vaginal',
       form_note = 'form corrected from the leaflet (leaflet-en-s015-003.json.gz): "Wash your hands well with soap and water before and after using the vaginal applicator."'
 where product_id = 'b46c5ad4-f6e7-4af4-93ec-c3ff5132625e';

-- Dalacin: name names no form, leaflet opening decides (injection -> solid).
update clinical.product_dose_profile
   set form_class = 'solid', route_class = 'oral',
       form_note = 'form corrected from the leaflet (leaflet-en-s006-003.json.gz): "It is recommended to swallow the capsules whole with a full glass of water and at least 30 minutes before lying down, to avoid irritation of the oesophagus."'
 where product_id = '4b7fd272-9e71-436d-badb-74f71204ddc8';

-- Dalacin: name names no form, leaflet opening decides (topical -> vaginal).
update clinical.product_dose_profile
   set form_class = 'vaginal', route_class = 'vaginal',
       form_note = 'form corrected from the leaflet (leaflet-en-s009-003.json.gz): "Wash your hands well with soap and water before and after using the vaginal applicator."'
 where product_id = '6ef8a8b5-2569-4d38-8bfe-50c54e035e92';

-- Dalacin C: name names no form, leaflet opening decides (injection -> solid).
update clinical.product_dose_profile
   set form_class = 'solid', route_class = 'oral',
       form_note = 'form corrected from the leaflet (leaflet-en-s005-005.json.gz): "It is recommended to swallow the capsules whole with a full glass of water and at least 30 minutes before lying down, to avoid irritation of the oesophagus."'
 where product_id = '432d54ac-0938-4e70-bd53-9a392120ceb0';

-- Dalacin C: name names no form, leaflet opening decides (injection -> solid).
update clinical.product_dose_profile
   set form_class = 'solid', route_class = 'oral',
       form_note = 'form corrected from the leaflet (leaflet-en-s002-005.json.gz): "Swallow the capsules whole with a full glass of water, and not less than 30 minutes before lying down, to avoid irritation of the oesophagus."'
 where product_id = '219d54f8-8689-4eb1-9fb7-95d67552cccb';

-- Magicmycin: name names no form, leaflet opening decides (topical -> vaginal).
update clinical.product_dose_profile
   set form_class = 'vaginal', route_class = 'vaginal',
       form_note = 'form corrected from the leaflet (leaflet-en-s018-003.json.gz): "Fill one applicator and insert it into the vagina at bedtime for 7 days in a row."'
 where product_id = 'd70a01ad-03c7-433d-a5c4-0fb7879d7a05';

-- Utoclind: name names no form, leaflet opening decides (topical -> vaginal).
update clinical.product_dose_profile
   set form_class = 'vaginal', route_class = 'vaginal',
       form_note = 'form corrected from the leaflet (leaflet-en-s011-004.json.gz): "One full applicator intravaginally at bedtime for 7 days in a row."'
 where product_id = '8814dae4-ce1f-4bae-900d-8e202dd94589';

-- Vagiclind: name names no form, leaflet opening decides (topical -> vaginal).
update clinical.product_dose_profile
   set form_class = 'vaginal', route_class = 'vaginal',
       form_note = 'form corrected from the leaflet (leaflet-en-s012-004.json.gz): "Insert one applicator full intravaginally at bedtime for 7 consecutive days."'
 where product_id = '94137d13-556c-472e-a1aa-c0ca862f48a4';

-- Vimodame: name names no form, leaflet opening decides (topical -> vaginal).
update clinical.product_dose_profile
   set form_class = 'vaginal', route_class = 'vaginal',
       form_note = 'form corrected from the leaflet (leaflet-en-s009-002.json.gz): "Insert one applicator full (about 5 grams) of cream into the vagina daily for 7 consecutive days, at bedtime."'
 where product_id = '6d7c69a5-dd6d-496e-917d-7357525a9fe8';

-- Anusol HC: name names no form, leaflet opening decides (topical -> rectal).
update clinical.product_dose_profile
   set form_class = 'rectal', route_class = 'rectal',
       form_note = 'form corrected from the leaflet (leaflet-en-s013-006.json.gz): "The suppositories should be inserted into the rectum twice daily, morning and evening, and after each bowel movement."'
 where product_id = 'a25412df-12cb-4093-9140-6319f3ea1790';

-- Axolprocto: name names no form, leaflet opening decides (topical -> rectal).
update clinical.product_dose_profile
   set form_class = 'rectal', route_class = 'rectal',
       form_note = 'form corrected from the leaflet (leaflet-en-s005-003.json.gz): "For use in the rectum, apply the ointment with the special applicator."'
 where product_id = '40ada7bf-95d8-4590-b1d4-c10f4e6acbd3';

-- Hemerods-F: name names no form, leaflet opening decides (topical -> rectal).
update clinical.product_dose_profile
   set form_class = 'rectal', route_class = 'rectal',
       form_note = 'form corrected from the leaflet (leaflet-en-s005-003.json.gz): "The suppositories should be inserted into the rectum twice daily, morning and evening, and after each bowel movement."'
 where product_id = '41197169-07ef-438d-baab-32afe53b5ce9';

-- Hydrocortisone Eye: the name names the form (Eye); the attached leaflet gives an injection. The leaflet is the
-- wrong one for this product. Profile unchanged, mismatch recorded.
update clinical.product_dose_profile
   set form_note = 'leaflet misattached: product name says Eye, attached leaflet (leaflet-en-s011-000.json.gz) opens "Give this medicine by injection into a vein, by infusion into a vein, or by injection into a muscle."'
 where product_id = '811bf667-7a6e-454e-bd2a-b8f0e4b19f99';

-- Proctosedyl: name names no form, leaflet opening decides (topical -> rectal).
update clinical.product_dose_profile
   set form_class = 'rectal', route_class = 'rectal',
       form_note = 'form corrected from the leaflet (leaflet-en-s008-004.json.gz): "One suppository should be inserted into the rectum in the morning and at night and after each bowel movement."'
 where product_id = '6585733d-e66c-4750-96f6-8612e23ac11b';

-- Xemzalier 1% (this registry row): name names no form, leaflet opening decides (topical -> ophthalmic).
update clinical.product_dose_profile
   set form_class = 'ophthalmic', route_class = 'ophthalmic',
       form_note = 'form corrected from the leaflet (leaflet-en-s011-000.json.gz): "Apply a ribbon of ointment about 1 cm long into the conjunctival sac of each affected eye, or onto the affected eyelid, 2-3 times daily."'
 where product_id = '805d9bc9-c091-4c4e-9e16-a07f58c25b63';

-- Xemzalier 2.5 %: name names no form, leaflet opening decides (topical -> ophthalmic).
update clinical.product_dose_profile
   set form_class = 'ophthalmic', route_class = 'ophthalmic',
       form_note = 'form corrected from the leaflet (leaflet-en-s014-005.json.gz): "Apply a ribbon of ointment about 1 cm long into the conjunctival sac of each affected eye, or onto the affected eyelid, 2-3 times daily."'
 where product_id = 'ac726985-56ec-4f99-9db7-37371c118585';

-- Ketolgin: name names no form, leaflet opening decides (topical -> injection).
update clinical.product_dose_profile
   set form_class = 'injection', route_class = 'injection',
       form_note = 'form corrected from the leaflet (leaflet-en-s021-005.json.gz): "Strictly intramuscular: inject under strictly aseptic conditions into the outer part of the upper outer quadrant of the buttock, deeply and slowly."'
 where product_id = 'fe990f9c-9e63-40cd-93b2-6086a56d4a6c';

commit;

select form_class, route_class, count(*) from clinical.product_dose_profile
 where form_note like 'form corrected from the leaflet%' or form_note like 'leaflet misattached%'
 group by 1,2 order by 3 desc;

