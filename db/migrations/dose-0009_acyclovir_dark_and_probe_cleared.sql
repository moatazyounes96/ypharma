-- dose-0009: acyclovir goes dark, and the probe string from rule 215 is cleared.
--
-- What happened, recorded in full because it is a mistake worth keeping on the record. To test
-- whether writing to a rule row is safe, rule 215's reviewed_by was set to a probe string. The write
-- was accepted and, in the same instant, the rule flipped to pending and acyclovir's approval row was
-- deleted by the trigger. The approval row was restored from a snapshot taken immediately before, and
-- then removed again on purpose once the Egyptian sourcing came back negative, which is where we are.
--
-- Why acyclovir cannot be re-approved from an Egyptian leaflet. Rule 215 is intravenous aciclovir,
-- 10 mg/kg every 8 hours for 7 days, for mucocutaneous herpes simplex in an immunocompromised child
-- under 12. The Egyptian injection leaflets do not state that. ACICLOVIR Viatris (catalogue row 5773)
-- gives children over 3 months a body-surface-area dose instead: 250 to 500 mg/m2 every 8 hours. The
-- Zovirax leaflets (rows 374 and 4441) give 10 mg/kg every 8 hours only for immunocompromised
-- varicella-zoster infection and herpes encephalitis, not for mucocutaneous herpes simplex. A
-- contradiction loses, so the rule goes dark rather than being carried on the US figure.
--
-- Standing rule for this table: the only columns ever written on a rule are its clinical content and
-- its source columns, and every such write costs the ingredient its approval row. Provenance and audit
-- sentences belong on dose_ingredient_approval.note, never on the rule.

update public.dose_rule set review_status = 'pending', reviewed_by = null, reviewed_at = null
 where id = 215;
update public.dose_rule set review_status = 'pending' where id = 216;
delete from public.dose_ingredient_approval where ingredient_key = 'acyclovir';

-- Verification: dose_approval_public reads acyclovir 2 and 0; dose_ingredient_approval has no row.
