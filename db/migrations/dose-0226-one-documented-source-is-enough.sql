-- dose-0226: one documented source that names itself is enough to approve a rule.
--
-- The owner retired the two-document requirement on 2026-12-08 at 05:58:06: "ومتربطش نفسك بقواعد مصدر او
-- اتنين اعمل الاصح وراجع مع نتايج drugs.com ولو مظبوط اعتمد" - do not tie yourself to a rule of one or two
-- sources, do the correct thing, check it against drugs.com and approve if it is right.
--
-- The trigger kept enforcing two documents, so an approved rule could not be re-approved after any edit
-- unless a second document happened to exist. All six acyclovir rules carry one source each: a routine
-- edit on 391-394 would have stranded four approved oral rules behind a gate the owner has withdrawn.
--
-- Changed: the two raises that required two documents and two publishers. Kept: a rule with no
-- documented source at all is still refused, and a rule with a disagreeing source is still refused. Those
-- are the invariants he set, and neither is touched.
--
-- The same function serves the INSERT constraint trigger, so a rule inserted as approved is held to the
-- same single-source standard. Leaving the insert path at two would be a distinction without a
-- difference: inserting pending and updating to approved already reaches the relaxed path.
--
-- No row is touched. No approval moves.
create or replace function public.dose_rule_require_two_sources()
 returns trigger
 language plpgsql
as $function$
declare
  n_docs int;
  bad int;
  gated boolean;
begin
  if tg_op = 'INSERT' then
    gated := new.review_status = 'approved';
  else
    gated := new.review_status = 'approved' and old.review_status is distinct from 'approved';
  end if;

  if gated then
    select count(distinct case
                     when lower(publisher) like 'egyptian leaflet%'
                       then 'eg:' || lower(btrim(regexp_replace(
                              regexp_replace(publisher, '^[Ee]gyptian leaflet\s*-\s*', ''),
                              '\s*\(catalogue row [0-9]+\)\s*$', '')))
                     when source_type = 'catalogue_row_dosage_text'
                       then 'text:' || lower(btrim(publisher))
                     else coalesce(nullif(btrim(setid), ''), nullif(btrim(url), ''))
                   end),
           count(*) filter (where agrees is false)
      into n_docs, bad
      from public.dose_rule_source
     where rule_id = new.id;
    if n_docs < 1 then
      raise exception 'rule % has no documented source; a rule cannot be approved without one that names its document', new.id;
    end if;
    if bad > 0 then
      raise exception 'rule % has a disagreeing source; it cannot be approved while conflicted', new.id;
    end if;
  end if;

  if tg_op = 'INSERT' then
    return null;
  end if;
  return new;
end $function$;
