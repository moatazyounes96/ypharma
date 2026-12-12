-- dose-0370b: remove three sources that dose-0370 attached to the wrong rule.
--
-- In dose-0370 the temp table new_r was reused between the two rule blocks, so the second block's source insert
-- cross-joined both rules and gave rule 467 the three 250 mg trichomoniasis quotes (sources 864, 865, 866). Rule 467
-- is the 500 mg anaerobic rule and those quotes do not support it. Rule 468 keeps its own copies (867, 868, 869).
begin;
delete from clinical.dose_rule_source where source_id in (864,865,866) and rule_id = 467;
commit;
select r.rule_id, coalesce(r.unit_strength_mg::text,'-') str, count(s.source_id) srcs
  from clinical.dose_rule r left join clinical.dose_rule_source s on s.rule_id=r.rule_id
 where r.rule_id in (467,468) group by 1,2 order by 1;
