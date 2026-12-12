-- dose-0360: correct source attribution on the pregabalin oral solution rules.
--
-- dose-0359's source insert matched both rules for every quote, so each rule ended up citing nine quotes including the
-- other product's leaflet. Both leaflets do state the same regimen, but a rule should cite its own product's document.
-- This removes the cross-attributed rows: the Lyrolin rule keeps the Lyrolin quotes and the Depapalin rule keeps the
-- Depapalin ones.
begin;

delete from clinical.dose_rule_source s
 using clinical.dose_rule r
 where s.rule_id = r.rule_id
   and r.ingredient_key = 'pregabalin' and r.form_filter = 'oral_liquid'
   and (   (r.unit_strength_mg = 20  and s.publisher like 'Egyptian leaflet - Depapalin%')
        or (r.unit_strength_mg = 100 and s.publisher like 'Egyptian leaflet - Lyrolin%') );

set constraints all immediate;
commit;

select r.rule_id, r.unit_strength_mg, count(s.source_id) srcs,
       string_agg(distinct split_part(s.publisher,' (',1), ' | ') publishers
  from clinical.dose_rule r left join clinical.dose_rule_source s on s.rule_id = r.rule_id
 where r.ingredient_key='pregabalin' and r.form_filter='oral_liquid'
 group by 1,2 order by 2;
