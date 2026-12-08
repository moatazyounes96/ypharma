-- 0007: a rule cannot arrive already approved.
--
-- The two-source gate is a BEFORE UPDATE trigger, so a rule that arrives by INSERT already
-- carrying review_status = 'approved' never passes through it. That is how the 64 single-source
-- rules came to be approved: they were inserted approved.
--
-- This adds the insert side as a deferred constraint trigger, so the invariant is "by the time
-- the transaction commits, an approved rule has its documents". A legitimate import that inserts
-- the rule and its sources in one transaction still works; a rule that is born approved on one
-- document, or none, is refused at commit.
--
-- The gate function gains the tg_op branch it needs for that: on INSERT there is no OLD record,
-- and an AFTER trigger must count the sources that exist at commit, not at the moment of insert.
-- It also returns NULL for the insert side (an AFTER trigger ignores the return) and NEW for the
-- update side, where a NULL return would cancel the update.
--
-- The document test is the product-level one from 0006: the trade name for an Egyptian leaflet
-- row, the setid with url fallback for everything else.
--
-- Idempotent.

create or replace function public.dose_rule_require_two_sources()
returns trigger
language plpgsql
as $$
declare
  n_docs int;
  n_pub int;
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
                     else coalesce(nullif(btrim(setid), ''), nullif(btrim(url), ''))
                   end),
           count(distinct publisher),
           count(*) filter (where agrees is false)
      into n_docs, n_pub, bad
      from public.dose_rule_source
     where rule_id = new.id;
    if n_docs < 2 then
      raise exception 'rule % needs two independent source documents, has %', new.id, n_docs;
    end if;
    if n_pub < 2 then
      raise exception 'rule % needs two independent publishers, has %', new.id, n_pub;
    end if;
    if bad > 0 then
      raise exception 'rule % has a disagreeing source; it cannot be approved while conflicted', new.id;
    end if;
  end if;

  if tg_op = 'INSERT' then
    return null;
  end if;
  return new;
end $$;

drop trigger if exists dose_rule_two_sources_ins on public.dose_rule;
create constraint trigger dose_rule_two_sources_ins
  after insert on public.dose_rule
  deferrable initially deferred
  for each row
  execute function public.dose_rule_require_two_sources();
