-- dose-0365: withhold every product that is showing a dose card while its own contents cannot be stated.
--
-- Found while closing the release-form leaks: 13 products are served a card by a combination rule that reaches them on
-- rule_key alone, while catalog.product_ingredient holds no row with role='active' for them. A combination rule is not
-- evidence that the regimen applies to a product whose ingredients were never recorded, so the card is a claim about a
-- medicine we cannot describe. Withholding is the correct state until the ingredient rows exist.
--
-- These are all combination families (amoxicillin_clavulanate, amoxicillin_flucloxacillin, chlorpheniramine_paracetamol_
-- pseudoephedrine, empagliflozin_metformin, ezetimibe_atorvastatin, omeprazole_bicarbonate), which is why a rule can reach
-- them at all: the single-ingredient guard (rule_scope single/single_ingredient requires exactly one active row) does not
-- apply to combination-scoped rules, so zero active rows is not caught by anything downstream.
--
-- Gabacarbil (59189) is withheld in the same migration for a different reason. Its ingredient rows name gabapentin
-- enacarbil, a different molecule with its own once-daily regimen, while its profile rule_key says gabapentin; and five
-- excipients are recorded with role='active', which makes six active rows. No single-ingredient rule can reach it as it
-- stands, and no gabapentin rule should: the leaflets state that enacarbil cannot be swapped with other gabapentin
-- products. Its own rule is not written yet because a rule it cannot reach would be dead weight until the ingredient rows
-- are repaired.
--
-- Directed by Moataz Younes via main 2026-12-09 22:50 EET ("Find them, withhold them with that reason, and tell me which
-- they are"). This writes clinical.product_dose_profile, which is otherwise the schema agent's; the withhold is a rule-lane
-- judgement (no rule can legitimately serve these products) and sets no dose_withheld_rule_ids.
begin;

create temp table target (legacy_row_id text primary key, why text not null) on commit drop;

insert into target (legacy_row_id, why) values
  ('4012',  'no active ingredient rows: contents cannot be stated, card came from a combination rule matching rule_key alone'),
  ('4923',  'no active ingredient rows: contents cannot be stated, card came from a combination rule matching rule_key alone'),
  ('4961',  'no active ingredient rows: contents cannot be stated, card came from a combination rule matching rule_key alone'),
  ('55395', 'no active ingredient rows: contents cannot be stated, card came from a combination rule matching rule_key alone'),
  ('56444', 'no active ingredient rows: contents cannot be stated, card came from a combination rule matching rule_key alone'),
  ('711',   'no active ingredient rows: contents cannot be stated, card came from a combination rule matching rule_key alone'),
  ('4022',  'no active ingredient rows: contents cannot be stated, card came from a combination rule matching rule_key alone'),
  ('59198', 'no active ingredient rows: contents cannot be stated, card came from a combination rule matching rule_key alone'),
  ('59961', 'no active ingredient rows: contents cannot be stated, card came from a combination rule matching rule_key alone'),
  ('60143', 'no active ingredient rows: contents cannot be stated, card came from a combination rule matching rule_key alone'),
  ('82355', 'no active ingredient rows: contents cannot be stated, card came from a combination rule matching rule_key alone'),
  ('55393', 'no active ingredient rows: contents cannot be stated, card came from a combination rule matching rule_key alone'),
  ('55413', 'no active ingredient rows: contents cannot be stated, card came from a combination rule matching rule_key alone'),
  ('5505',  'no active ingredient rows: contents cannot be stated, card came from a combination rule matching rule_key alone'),
  ('59189', 'ingredient rows name gabapentin enacarbil, a different molecule, while the profile rule_key says gabapentin; five excipients are recorded as active, so no single-ingredient rule can reach it and no gabapentin rule should');

update clinical.product_dose_profile p
   set dose_withheld = true,
       dose_withheld_reason = t.why
  from target t
  join catalog.product_identifier i on i.value = t.legacy_row_id and i.scheme = 'legacy_row_id'
 where i.product_id = p.product_id
   and coalesce(p.dose_withheld, false) = false;

commit;
