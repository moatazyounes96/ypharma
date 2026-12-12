-- dose-0353: component ratios recorded where the product's own ingredient rows state the composition.
--
-- 31 products in metformin_sitagliptin and metformin_glibenclamide sit on a ratio-bearing rule with no ratio on their
-- profile, so no card can be served. Each product's own active ingredient rows state the milligram of every component, so
-- the ratio is read off the record rather than guessed: metformin/glibenclamide for the glibenclamide family,
-- sitagliptin/metformin for the sitagliptin family, which is the order the rules use.
--
-- 27 rows get a ratio here. Four products in the sitagliptin family are left alone because their sitagliptin is recorded
-- as 64.25 mg or 64.2 mg, which is the phosphate salt mass rather than the 50 mg base the rules are written at; filling
-- 50/1000 there would assert a base strength the record does not state, and filling 64.25/1000 would match no rule. Those
-- four are blocked on the salt-mass normalisation, not on this.
--
-- One row, Glybomide 850/5 (legacy 6112), records a ratio no rule covers. Its ratio is recorded here because it is true,
-- and it will read no_rule_for_this_strength until a rule for 850/5 is written from its leaflet.
begin;

create temp table m(legacy bigint primary key, ratio text) on commit drop;
insert into m(legacy, ratio) values
    (71859, '500/5'),
    (71860, '500/2.5'),
    (71862, '500/5'),
    (71858, '500/2.5'),
    (71861, '500/5'),
    (71863, '1000/5'),
    (56709, '500/2.5'),
    (56710, '500/5'),
    (6112, '850/5'),
    (71865, '500/2.5'),
    (71866, '500/2.5'),
    (71867, '500/5'),
    (60194, '50/500'),
    (60195, '50/500'),
    (79893, '50/500'),
    (60569, '50/500'),
    (60074, '50/500'),
    (6380, '50/1000'),
    (6379, '50/500'),
    (58472, '50/1000'),
    (81588, '50/1000'),
    (5303, '50/500'),
    (61870, '50/500'),
    (61871, '50/1000'),
    (54785, '50/1000'),
    (54786, '50/500'),
    (60639, '50/1000');

update clinical.product_dose_profile d
   set strength_ratio = m.ratio
  from m, catalog.product_identifier pi
 where pi.product_id = d.product_id
   and pi.scheme = 'legacy_row_id'
   and pi.value = m.legacy::text
   and d.strength_ratio is null;

set constraints all immediate;
commit;

select d.rule_key, count(*) filter (where d.strength_ratio is not null) with_ratio, count(*) profiles
from clinical.product_dose_profile d
where d.rule_key in ('metformin_sitagliptin','metformin_glibenclamide') group by 1;
