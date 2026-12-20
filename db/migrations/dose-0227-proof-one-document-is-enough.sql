-- dose-0227: proof that one documented source is enough, run on rule 405.
--
-- Rule 405 is metformin_sitagliptin, approved, one source (the Egyptian Sitagliform 50/500 mg leaflet,
-- EDA 31468), and five switched-on products. It is not acyclovir on purpose: if the proof went wrong the
-- loss is five combination rows that can be re-approved by hand, not four oral aciclovir rules.
--
-- What this does: an update that does not change review_status trips dose_rule_edit_reset, which sets the
-- rule pending, bumps its rules_version and deletes the ingredient's approval row. The next statement
-- re-approves it. Before dose-0226 that second statement was refused - one document is not two - unless
-- the rule carried the "single documented label exception" marker in reviewed_by. It no longer needs it.
--
-- Idempotent: the block only runs while rule 405 sits at rules_version 2, so a second run is a no-op.
-- The content of the rule is untouched; note_en is assigned to itself to make the update real.
do $$
declare
  v int;
begin
  select rules_version into v from public.dose_rule where id = 405;
  if v = 2 then
    update public.dose_rule set note_en = note_en where id = 405;
    update public.dose_rule set review_status = 'approved' where id = 405;
  end if;
end $$;

select ingredient_key, ingredient_label, rule_count, approved_count, rules_version
from public.dose_approval_public where ingredient_key = 'metformin_sitagliptin';
