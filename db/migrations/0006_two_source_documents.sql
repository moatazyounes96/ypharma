-- 0006: the two-source gate counts source documents, not publisher strings.
--
-- Companion to 0003. dose_rule_require_two_sources counted distinct publisher text, so one
-- label recorded under two spellings satisfied it, and two catalogue rows of one trade name
-- satisfied it too.
--
-- A document is now the product the source points at:
--   * Egyptian leaflet rows: the trade name as recorded in the publisher, i.e. the publisher
--     with the "Egyptian leaflet - " prefix and the " (catalogue row N)" suffix removed,
--     lowercased. Two catalogue rows of the same trade name are one document, whether or not
--     they carry different setid values.
--   * every other row: the setid it carries (a DailyMed set id, or emc:<product id>), with a
--     non-empty url as the fallback.
-- A row that resolves to no document at all cannot count toward the two.
--
-- What a source row must carry to count:
--   * Egyptian leaflet: publisher in the form "Egyptian leaflet - <trade name> (catalogue row <n>)".
--     No setid or url is needed; if present they are not what the gate reads.
--   * DailyMed: setid = the label's set id (a uuid), as already stored.
--   * emc (UK) SmPC: setid = 'emc:<product id>', as already stored, or the url.
--
-- What it does not do: it gates approvals that happen after it is installed. It does not
-- unapprove anything already approved, and it does not fire on an INSERT that arrives already
-- approved (0007 adds that side).
--
-- Idempotent: create or replace of the existing function body. The BEFORE UPDATE trigger on
-- public.dose_rule keeps pointing at it.

create or replace function public.dose_rule_require_two_sources()
returns trigger
language plpgsql
as $$
declare
  n_docs int;
  n_pub int;
  bad int;
begin
  if new.review_status = 'approved' and (old.review_status is distinct from 'approved') then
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
  return new;
end $$;
