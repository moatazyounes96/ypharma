<<<<<<< HEAD
-- DO NOT APPLY WITHOUT CHECKING THE SALT PATH FIRST (main, 2026-12-11 01:44).
-- The app resolves salt spellings server side: api.product_interactions_for "resolves the product's own
-- ingredient names (salt spellings included)". This file rewrites active_ingredient_en for 56 rows, and
-- three of them spell the salt as "HCl". Before it runs, someone with the write key has to read that
-- function (and any other consumer of active_ingredient_en) and confirm it still resolves a row whose
-- ingredient now reads "Bromhexine hydrochloride" instead of "bromhexine HCl".
--
-- active_ingredient_en cleanup, 2026-12-11.
-- Display fix only: HCl/HBr spelled out, grade suffixes dropped, first letter capitalised,
-- word order corrected, one missing space fixed. No substance changes and no salt removed.
-- Source: packages.active_ingredient_en read from project xxqtzwfiegbyzxysgnna.
update products p set active_ingredient_en = v.after
=======
-- active_ingredient_en display cleanup, 2026-12-11.
--
-- WHAT THIS FILE IS: the version of the patch that was actually run against
-- project xxqtzwfiegbyzxysgnna on 2026-12-11, with the real column names.
-- The first version of this file joined on products.row_no and set
-- products.active_ingredient_en. Neither column exists: products keys the row as
-- seq, and the value lives in products.active_ingredients_en. The app reads them
-- through the packages view as row_no / active_ingredient_en
-- (packages.row_no = products.seq, packages.active_ingredient_en =
-- products.active_ingredients_en). Run verbatim, the old file failed on a
-- missing column.
--
-- SALT / INTERACTIONS PATH CHECKED (answers the caution added in a4046b4b): the interactions
-- read path does not read this column at all. public.product_interactions_for resolves names
-- from public.product_ingredients (ingredient_en), a separate table of 140,935 rows, of which
-- 483 still carry their own HCl spelling; it is untouched by this file. No routine in the
-- database references active_ingredients_en (either spelling) and the only view that does is
-- packages, the app's catalogue read path. Product 16 still returns "ciprofloxacin HCl"
-- resolved to dataset "Ciprofloxacin" after the cleanup.
--
-- APPLIED: 51 of the 56 analysed rows (docs/catalogue-fixes/ingredient-name-20261211.csv).
-- Verified after the write: 0 rows had drifted from their "before" value, 51 rows
-- updated, 0 read-back mismatches, products 83,404 rows before and after.
-- Across all 23,755 drug rows the same-ingredient group size changed for 0 rows
-- and the number of alternatives the app returns changed for 0 rows: the
-- IngredientKey in the app drops "hcl" and "hydrochloride" alike, so spelling the
-- salt out moves no group.
--
-- HELD (5 rows): 58, 181, 182, 225, 1489. Their word order flips to "Sodium ...",
-- and IngredientKey.lookupTerm fetches on the first non-salt token, so
-- "Sodium valproate" searches '%sodium%' instead of '%valproate%' and the price
-- window hides the peers (seq 58/181/182: 23 alternatives become 5; seq 1489:
-- 7 become 0). See ingredient-name-held-20261211.sql.
--
-- Display only: HCl/HBr spelled out, grade suffixes dropped, first letter
-- capitalised, word order corrected, one missing space fixed. No substance
-- removed, no salt dropped.
update products p set active_ingredients_en = v.after
>>>>>>> 8837a327 (docs(catalogue): record the ingredient-name patch as it was actually run)
from (values
  (16, 'ciprofloxacin HCl + Dexamethasone', 'Ciprofloxacin hydrochloride + Dexamethasone'),
  (93, 'cephradine L-arginine', 'Cephradine L-arginine'),
  (98, 'cephradine L-arginine', 'Cephradine L-arginine'),
  (256, 'Paracetamol + Chlorpheniramine maleate + pseudoephedrine HCl', 'Paracetamol + Chlorpheniramine maleate + Pseudoephedrine hydrochloride'),
  (299, 'ciprofloxacin HCl monohydrate', 'Ciprofloxacin hydrochloride monohydrate'),
  (362, 'bromhexine HCl', 'Bromhexine hydrochloride'),
  (391, 'amphotericin B', 'Amphotericin B'),
  (405, 'hyoscine-N-butyl bromide', 'Hyoscine-N-butyl bromide'),
  (530, 'Hydrochlorothiazide + amiloride HCl dihydrate', 'Hydrochlorothiazide + Amiloride hydrochloride dihydrate'),
  (538, 'cinchocaine HCl + Hydrocortisone', 'Cinchocaine hydrochloride + Hydrocortisone'),
  (542, 'Neomycin sulphate + polymyxin B sulphate + Gramicidin', 'Neomycin sulphate + Polymyxin B sulphate + Gramicidin'),
  (592, 'Chlorpheniramine maleate + phenylephrine HCl + Dextromethorphan', 'Chlorpheniramine maleate + Phenylephrine hydrochloride + Dextromethorphan'),
  (621, 'Paracetamol + Chlorpheniramine maleate + pseudoephedrine HCl', 'Paracetamol + Chlorpheniramine maleate + Pseudoephedrine hydrochloride'),
  (664, 'diphenhydramine HCl + Ammonium chloride', 'Diphenhydramine hydrochloride + Ammonium chloride'),
  (666, 'Paracetamol + metoclopramide HCl monohydrate', 'Paracetamol + Metoclopramide hydrochloride monohydrate'),
  (680, 'hyoscine-N-butyl bromide', 'Hyoscine-N-butyl bromide'),
  (698, 'Paracetamol microfined + Chlorpheniramine maleate + pseudoephedrine HCl', 'Paracetamol + Chlorpheniramine maleate + Pseudoephedrine hydrochloride'),
  (713, 'pseudoephedrine HCl + Chlorpheniramine maleate + Caffeine + Paracetamol', 'Pseudoephedrine hydrochloride + Chlorpheniramine maleate + Caffeine + Paracetamol'),
  (730, 'vitamin C', 'Vitamin C'),
  (732, 'Streptomycin sulphate + Diiodohydroxy quinoline + Sulphaguanidine + Nicotinamide + Kaolin + Pectin', 'Streptomycin sulphate + Diiodohydroxyquinoline + Sulphaguanidine + Nicotinamide + Kaolin + Pectin'),
  (733, 'oxytetracycline HCl', 'Oxytetracycline hydrochloride'),
  (735, 'vitamin C', 'Vitamin C'),
  (742, 'Hydroxyzine HCL', 'Hydroxyzine hydrochloride'),
  (760, 'Paracetamol microfined', 'Paracetamol'),
  (790, 'gluconate Calcium', 'Gluconate Calcium'),
  (797, 'cyproheptadine sesquihydrate HCl', 'Cyproheptadine sesquihydrate hydrochloride'),
  (813, 'tetracycline HCl', 'Tetracycline hydrochloride'),
  (833, 'Thiamine HCl + Pyridoxine HCl + Nicotinamide + Riboflavin sodium phosphate + pantothenate Calcium', 'Thiamine hydrochloride + Pyridoxine hydrochloride + Nicotinamide + Riboflavin sodium phosphate + Pantothenate Calcium'),
  (999, 'Streptomycin sulfate + Phthalylsulphathiazole + Diiodohydroxy quinoline + Homatropine methyl bromide', 'Streptomycin sulfate + Phthalylsulphathiazole + Diiodohydroxyquinoline + Homatropine methyl bromide'),
  (1019, 'isoflurane NLT', 'Isoflurane'),
  (1035, 'cephradine L-arginine + Salt amount', 'Cephradine L-arginine + Salt amount'),
  (1036, 'cephradine L-arginine + Salt amount', 'Cephradine L-arginine + Salt amount'),
  (1175, 'meclizine HCl', 'Meclizine hydrochloride'),
  (1199, 'Ferrous fumarate + vitamin C + Folic acid + Copper sulfate anhydrous + Manganese sulphate monohydrate', 'Ferrous fumarate + Vitamin C + Folic acid + Copper sulfate anhydrous + Manganese sulphate monohydrate'),
  (1206, 'Pantoprazole sesquihydrate sodium + Pantoprazole sodium', 'Pantoprazole sodium sesquihydrate + Pantoprazole sodium'),
  (1209, 'Carbocisteine + Guaifenesin + oxomemazine HCl', 'Carbocisteine + Guaifenesin + Oxomemazine hydrochloride'),
  (1212, 'venlafaxine HCl', 'Venlafaxine hydrochloride'),
  (1345, 'Iron dextran + iron III', 'Iron dextran + Iron III'),
  (1361, 'Framycetin + Gramicidin + Dexamethasone + cinchocaine HCl', 'Framycetin + Gramicidin + Dexamethasone + Cinchocaine hydrochloride'),
  (1369, 'Pantoprazole sesquihydrate sodium', 'Pantoprazole sodium sesquihydrate'),
  (1371, 'ambroxol HCl + Theophylline anhydrous + Guaifenesin', 'Ambroxol hydrochloride + Theophylline anhydrous + Guaifenesin'),
  (1389, 'B-escin + Hydrocortisone + cinchocaine HCl + Framycetin sulphate', 'B-escin + Hydrocortisone + Cinchocaine hydrochloride + Framycetin sulphate'),
  (1391, 'hyoscine-N-butyl bromide', 'Hyoscine-N-butyl bromide'),
  (1402, 'cephradine L-arginine', 'Cephradine L-arginine'),
  (1435, 'Ammonium chloride + diphenhydramine HCl', 'Ammonium chloride + Diphenhydramine hydrochloride'),
  (1441, 'Amoxicillin compacted trihydrate + Amoxicillin + likely OCR-cropped', 'Amoxicillin compacted trihydrate + Amoxicillin + Likely OCR-cropped'),
  (1461, 'Pantoprazole sesquihydrate sodium + Pantoprazole', 'Pantoprazole sodium sesquihydrate + Pantoprazole'),
  (1480, 'metoclopramide HCl + Paracetamol', 'Metoclopramide hydrochloride + Paracetamol'),
  (1486, 'hyoscine-N-butylbromide + Paracetamol', 'Hyoscine-N-butylbromide + Paracetamol'),
  (1490, 'chlorpromazine HCl', 'Chlorpromazine hydrochloride'),
  (1548, 'Dexamethasone + Neomycin sulfate + polymyxin B sulfate', 'Dexamethasone + Neomycin sulfate + Polymyxin B sulfate')
) as v(seq, before, after)
where p.seq = v.seq and p.active_ingredients_en = v.before;
