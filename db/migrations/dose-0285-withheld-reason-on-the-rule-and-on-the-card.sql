-- dose-0285: the card needs to say why a dose is withheld, not only that it is.
--
-- dose-0255 gave dose_product_public a boolean, dose_withheld, and one sentence behind it: the library
-- holds a leaflet for a different form. Since then a second reason has appeared, and on 2026-12-08 the
-- eight rules suspended by dose-0284 are the example: there is no document at all. A card that printed
-- the wrong-form sentence for those would be telling the user a false reason, which is the same fault
-- as the empty source line it replaced.
--
-- So the reason is stored where it is a fact - on the rule - and the product view derives it:
--   dose_rule.withheld_reason     'no_document' | 'wrong_form' | 'not_expressible'
--   dose_product_public.dose_withheld          boolean, unchanged for existing readers
--   dose_product_public.dose_withheld_reason   the single reason behind the withheld dose,
--                                              'mixed' if the suspended rules for that form disagree,
--                                              null when nothing is withheld
--
-- The three reasons, as they stand today:
--   no_document     329, 374, 375, 376, 377, 378, 379, 380 - the rule carries no document of its own.
--   wrong_form      372 - the library's leaflet for that ingredient is the oral suspension, the rule is
--                   the tablet. (215 and 216 are not in this class; see below.)
--   not_expressible 215, 216 - the Egyptian aciclovir intravenous leaflets dose children by body surface
--                   area, which this calculator has no field for. The document exists and was read; the
--                   card cannot state its number as a weight-based dose.
--
-- The edit-reset trigger turns any content write on a rule into a reset to pending, which is exactly
-- wrong for a backfill of a column that says why a rule is already suspended. It is disabled for the
-- backfill statement only and re-enabled in the same transaction.
--
-- Approved under the user's rule-writing grant of 2026-12-08 08:35:48 EET
-- (wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA), and the wording decision relayed
-- by main on 2026-12-08 18:38:35 EET.
begin;

alter table public.dose_rule add column if not exists withheld_reason text;

alter table public.dose_rule drop constraint if exists dose_rule_withheld_reason_chk;
alter table public.dose_rule
  add constraint dose_rule_withheld_reason_chk
  check (withheld_reason is null or withheld_reason in ('no_document','wrong_form','not_expressible'));

alter table public.dose_rule disable trigger dose_rule_edit_reset;

update public.dose_rule set withheld_reason = 'no_document'
 where id in (329,374,375,376,377,378,379,380);

update public.dose_rule set withheld_reason = 'wrong_form'
 where id = 372;

update public.dose_rule set withheld_reason = 'not_expressible'
 where id in (215,216);

-- The enable cannot run in the same transaction as the updates: the deferred constraint trigger on
-- dose_rule has pending events, and Postgres refuses an ALTER TABLE on a table with pending trigger
-- events. So the backfill commits first, the trigger is re-enabled immediately after, and the view
-- change runs in its own transaction.
commit;

alter table public.dose_rule enable trigger dose_rule_edit_reset;

begin;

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
                      AND ((m.form_class = 'solid'::text AND (r.form_filter = ANY (ARRAY['oral_solid'::text, 'oral_any'::text])))
                        OR (m.form_class = 'liquid'::text AND (r.form_filter = ANY (ARRAY['oral_liquid'::text, 'oral_any'::text])))
                        OR m.form_class = r.form_filter)) THEN false
      WHEN EXISTS (SELECT 1 FROM public.dose_rule r
                    WHERE r.ingredient_key = m.rule_key AND r.review_status = 'suspended'::text
                      AND ((m.form_class = 'solid'::text AND (r.form_filter = ANY (ARRAY['oral_solid'::text, 'oral_any'::text])))
                        OR (m.form_class = 'liquid'::text AND (r.form_filter = ANY (ARRAY['oral_liquid'::text, 'oral_any'::text])))
                        OR m.form_class = r.form_filter)) THEN true
      ELSE false
    END AS dose_withheld,
    (SELECT string_agg(r.id::text, ','::text ORDER BY r.id)
       FROM public.dose_rule r
      WHERE r.ingredient_key = m.rule_key AND r.review_status = 'suspended'::text
        AND ((m.form_class = 'solid'::text AND (r.form_filter = ANY (ARRAY['oral_solid'::text, 'oral_any'::text])))
          OR (m.form_class = 'liquid'::text AND (r.form_filter = ANY (ARRAY['oral_liquid'::text, 'oral_any'::text])))
          OR m.form_class = r.form_filter)) AS dose_withheld_rule_ids,
    CASE
      WHEN EXISTS (SELECT 1 FROM public.dose_rule r
                    WHERE r.ingredient_key = m.rule_key AND r.review_status <> 'suspended'::text
                      AND ((m.form_class = 'solid'::text AND (r.form_filter = ANY (ARRAY['oral_solid'::text, 'oral_any'::text])))
                        OR (m.form_class = 'liquid'::text AND (r.form_filter = ANY (ARRAY['oral_liquid'::text, 'oral_any'::text])))
                        OR m.form_class = r.form_filter)) THEN NULL::text
      ELSE (SELECT CASE WHEN count(DISTINCT r.withheld_reason) > 1 THEN 'mixed'::text
                        ELSE min(r.withheld_reason) END
              FROM public.dose_rule r
             WHERE r.ingredient_key = m.rule_key AND r.review_status = 'suspended'::text
               AND ((m.form_class = 'solid'::text AND (r.form_filter = ANY (ARRAY['oral_solid'::text, 'oral_any'::text])))
                 OR (m.form_class = 'liquid'::text AND (r.form_filter = ANY (ARRAY['oral_liquid'::text, 'oral_any'::text])))
                 OR m.form_class = r.form_filter))
    END AS dose_withheld_reason
   FROM public.dose_product_map m;

set constraints all immediate;

commit;

select public.dose_check_approval_record();

select review_status, count(*) from public.dose_rule group by 1 order by 1;

select id, review_status, withheld_reason from public.dose_rule where review_status = 'suspended' order by id;

select dose_withheld_reason, count(*) as products
  from public.dose_product_public where dose_withheld group by 1 order by 2 desc;

select count(*) as reason_on_unsuspended_rule
  from public.dose_rule where review_status <> 'suspended' and withheld_reason is not null;

select tgname, tgenabled from pg_trigger
 where tgrelid = 'public.dose_rule'::regclass and not tgisinternal
 order by tgname;
