-- dose-0243: six more solid rows from the twenty-seven that had no composition value.
--
-- Group 1, three metronidazole 500 mg tablets (rows 70117, 70133, 70169), from the Egyptian leaflet
-- "EDA-29910-Zolgaurd 500 mg Tablet metronidazole": "Each tablet contains Metronidazole 500 mg". The
-- catalogue cell states 500 mg and the leaflet states the same figure, so nothing is converted.
-- The leaflet was found in the Drive folder نشرات, not in the local export.
--
-- Group 2, three cefdinir 300 mg capsules (rows 69819, 69875, 69934), from DailyMed, the external source,
-- because no Egyptian cefdinir leaflet exists in either place. Where searched, 2026-12-08: the local leaflet
-- export (736 files) by molecule and by trade name, and the Drive folder نشرات by file name and by full text
-- ("name contains 'cefdinir'" and "fullText contains 'cefdinir'"); both empty. External is the third source in
-- the owner's order and is allowed when Egypt is silent, so this is a DailyMed-sourced strength with no
-- Egyptian equivalent found.
--   Source: DailyMed, "CEFDINIR capsule" label, https://dailymed.nlm.nih.gov/dailymed/drugInfo.cfm?setid=cb7366ce-1778-451f-aba5-65cf73c9b87a
--   Sentence: "Cefdinir capsules contain 300 mg of cefdinir and the following inactive ingredients..."
--   Read 2026-12-08. The catalogue cell independently states 300 mg.
--
-- Not in this migration: 5186 (Azatribact capsule) and 56332 (Ciprodur extended-release tablet) have neither a
-- strength nor a composition in the catalogue, so the pack size is the only thing that can settle them; the
-- pack file (pharmadex_in_26_2026-11-26_product_packs.jsonl.gz) keys on the catalogue's product_id while the map
-- keys on its row_no, so the crosswalk has to be established first. 78860 stays held: "1 gm" on a Tablet is not
-- a strength any Egyptian ciprofloxacin tablet comes in. 77843 ("Azithromycin", Tablet) carries no strength and
-- no trade name, so nothing identifies the pack.
begin;

update public.dose_product_map m set strength_mg_per_unit = v.s
  from (values (70117,500),(70133,500),(70169,500),(69819,300),(69875,300),(69934,300)) as v(id, s)
 where m.product_id = v.id;

commit;

select m.product_id, m.rule_key, m.form_class, m.strength_mg_per_unit
  from public.dose_product_map m
 where m.product_id in (70117,70133,70169,69819,69875,69934) order by m.rule_key, m.product_id;
