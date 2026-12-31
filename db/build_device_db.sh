#!/bin/bash
# Build the pharmadex device database from the catalogue-only build.
#
#   ./db/build_device_db.sh <catalogue_only.db> <out-dir> [version]
#
# <catalogue_only.db> is the file you get by reassembling the published parts:
#
#   cat pharmadex_catalogue_only.db.gz.part-* | gunzip > pharmadex_catalogue_only.db
#   sha256sum pharmadex_catalogue_only.db     # expect 691d1af669841d63802a0e30ca7672e3…
#
# Output in <out-dir>: catalogue.v1.db, catalogue.v1.db.gz, catalogue.version.txt.
# See DEVICE-DB.md for what is in the build, what was dropped and why.
#
# Table names lose their schema prefix (catalog./clinical./content./market.) because the app
# queries them without quoting; the full mapping is written into the build_info table.
set -euo pipefail

SRC=${1:?usage: build_device_db.sh <catalogue_only.db> <out-dir> [version]}
OUT=${2:?usage: build_device_db.sh <catalogue_only.db> <out-dir> [version]}
VERSION=${3:-$(date -u +%Y%m%d)01}
BUILT=$(date -u +'%Y-%m-%d %H:%M:%S+00')

mkdir -p "$OUT"
DB=$OUT/catalogue.v1.db
rm -f "$DB" "$DB.gz" "$OUT/catalogue.version.txt"

sqlite3 "$SRC" <<SQL
ATTACH '$DB' AS d;

-- straight copies of the tables the app reads
CREATE TABLE d.product                  AS SELECT * FROM main."catalog.product";
CREATE TABLE d.pack                     AS SELECT * FROM main."catalog.pack";
CREATE TABLE d.product_ingredient       AS SELECT * FROM main."catalog.product_ingredient";
CREATE TABLE d.ingredient               AS SELECT * FROM main."catalog.ingredient";
CREATE TABLE d.company                  AS SELECT * FROM main."catalog.company";
CREATE TABLE d.atc_group                AS SELECT * FROM main."catalog.atc_group";
CREATE TABLE d.atc_index                AS SELECT * FROM main."catalog.atc_index";
CREATE TABLE d.dosage_form              AS SELECT * FROM main."catalog.dosage_form";
CREATE TABLE d.route                    AS SELECT * FROM main."catalog.route";
CREATE TABLE d.department               AS SELECT * FROM main."catalog.department";
CREATE TABLE d.product_form_route       AS SELECT * FROM main."catalog.product_form_route";
CREATE TABLE d.product_identifier       AS SELECT * FROM main."catalog.product_identifier";
CREATE TABLE d.product_composition_note AS SELECT * FROM main."catalog.product_composition_note";
CREATE TABLE d.product_key              AS SELECT * FROM main."clinical.product_key";
CREATE TABLE d.substance_key            AS SELECT * FROM main."clinical.substance_key";
CREATE TABLE d.substance_dictionary     AS SELECT * FROM main."clinical.substance_dictionary";
CREATE TABLE d.ingredient_base_map      AS SELECT * FROM main."clinical.ingredient_base_map";
CREATE TABLE d.dose_rule                AS SELECT * FROM main."clinical.dose_rule";
CREATE TABLE d.dose_rule_alias          AS SELECT * FROM main."clinical.dose_rule_alias";
CREATE TABLE d.dose_rule_source         AS SELECT * FROM main."clinical.dose_rule_source";
CREATE TABLE d.product_dose_profile     AS SELECT * FROM main."clinical.product_dose_profile";
CREATE TABLE d.home_slide               AS SELECT * FROM main."content.home_slide";
CREATE TABLE d.price_market             AS SELECT * FROM main."market.price_market";

-- Interaction text is stored once. 116,244 pair rows in the source carry only 1,262 distinct
-- texts (mechanism, management, citation, source…), so the text lives in its own table and the
-- pair rows carry a rule_id. This is what took interaction_pair from 58 MB to a few MB.
CREATE TABLE d.interaction_text (
  id INTEGER PRIMARY KEY,
  severity TEXT, mechanism TEXT, management TEXT, evidence_level TEXT,
  source_name TEXT, source_licence TEXT, source_attribution TEXT,
  citation TEXT, source_url TEXT
);
INSERT INTO d.interaction_text
  (severity, mechanism, management, evidence_level, source_name, source_licence,
   source_attribution, citation, source_url)
SELECT severity, mechanism, management, evidence_level, source_name, source_licence,
       source_attribution, citation, source_url
FROM main."clinical.interaction_pair"
GROUP BY severity, mechanism, management, evidence_level, source_name, source_licence,
         source_attribution, citation, source_url;

CREATE INDEX d.ix_text_key ON interaction_text(mechanism, citation);

CREATE TABLE d.interaction_pair (
  pair_id INTEGER PRIMARY KEY,
  ingredient_a_id TEXT, ingredient_b_id TEXT,
  rule_id INTEGER REFERENCES interaction_text(id),
  low_evidence INTEGER, status TEXT
);
INSERT INTO d.interaction_pair
SELECT p.pair_id, p.ingredient_a_id, p.ingredient_b_id, x.id, p.low_evidence, p.status
FROM main."clinical.interaction_pair" p
JOIN d.interaction_text x
  ON x.severity IS p.severity AND x.mechanism IS p.mechanism
 AND x.management IS p.management AND x.evidence_level IS p.evidence_level
 AND x.citation IS p.citation AND x.source_url IS p.source_url
 AND x.source_name IS p.source_name AND x.source_licence IS p.source_licence
 AND x.source_attribution IS p.source_attribution;

-- The release row is rewritten: the published one still says 2026-12-09 and carries no counts.
CREATE TABLE d.data_release AS SELECT * FROM main."catalog.data_release";
DELETE FROM d.data_release;
INSERT INTO d.data_release
  (data_release_id, built_at, source_note, product_count, section_count,
   rule_count, pair_count, search_checksum, is_current)
VALUES (
  4, '$BUILT',
  'device build from pharmadex_catalogue_only.db; leaflet text and product_interaction excluded',
  (SELECT count(*) FROM d.product),
  0,
  (SELECT count(*) FROM d.interaction_text),
  (SELECT count(*) FROM d.interaction_pair),
  NULL, 1
);

CREATE TABLE d.build_info (key TEXT PRIMARY KEY, value TEXT);
INSERT INTO d.build_info VALUES
  ('format', 'pd-db'),
  ('format_version', '1'),
  ('version', '$VERSION'),
  ('built_at', '$BUILT'),
  ('source_file', 'pharmadex_catalogue_only.db'),
  ('products', (SELECT count(*) FROM d.product)),
  ('pairs', (SELECT count(*) FROM d.interaction_pair)),
  ('interaction_texts', (SELECT count(*) FROM d.interaction_text)),
  ('dose_rules', (SELECT count(*) FROM d.dose_rule)),
  ('excluded', 'content.leaflet_section_text (1.14 GB, full build only); content.product_section; clinical.product_interaction (6.4M rows: it answers product x partner-substance and disagrees with the ingredient-pair path the app uses, see DEVICE-DB.md); clinical.interaction_rule (every text already present in interaction_pair: 0 unmatched); interaction_pair_moiety; moiety_group; review/editorial columns'),
  ('name_map', 'product=catalog.product pack=catalog.pack product_ingredient=catalog.product_ingredient ingredient=catalog.ingredient company=catalog.company atc_group=catalog.atc_group atc_index=catalog.atc_index dosage_form=catalog.dosage_form route=catalog.route department=catalog.department product_form_route=catalog.product_form_route product_identifier=catalog.product_identifier product_composition_note=catalog.product_composition_note data_release=catalog.data_release product_key=clinical.product_key substance_key=clinical.substance_key substance_dictionary=clinical.substance_dictionary ingredient_base_map=clinical.ingredient_base_map dose_rule=clinical.dose_rule dose_rule_alias=clinical.dose_rule_alias dose_rule_source=clinical.dose_rule_source product_dose_profile=clinical.product_dose_profile home_slide=content.home_slide price_market=market.price_market interaction_pair=clinical.interaction_pair interaction_text=clinical.interaction_pair (deduped)'),
  ('producer_note', 'the script that built the source DB from the 163 CSV shards is not in this repo or in the source folder; a from-CSV rebuild needs it');

-- indexes the app queries through
CREATE UNIQUE INDEX d.ix_product_pk    ON product(product_id);
CREATE INDEX d.ix_product_name         ON product(name_key);
CREATE INDEX d.ix_product_name_ar      ON product(name_key_ar);
CREATE INDEX d.ix_product_brand        ON product(brand_key);
CREATE INDEX d.ix_product_company      ON product(company_id);
CREATE INDEX d.ix_product_dept         ON product(department_id);
CREATE INDEX d.ix_product_atc          ON product(atc_code);
CREATE INDEX d.ix_pack_product         ON pack(product_id);
CREATE INDEX d.ix_pi_product           ON product_ingredient(product_id);
CREATE INDEX d.ix_pi_ingredient        ON product_ingredient(ingredient_id);
CREATE INDEX d.ix_pair_a               ON interaction_pair(ingredient_a_id);
CREATE INDEX d.ix_pair_b               ON interaction_pair(ingredient_b_id);
CREATE INDEX d.ix_product_key_product  ON product_key(product);
CREATE INDEX d.ix_pfr_product          ON product_form_route(product_id);
CREATE INDEX d.ix_ident_product        ON product_identifier(product_id);
CREATE INDEX d.ix_dose_profile_product ON product_dose_profile(product_id);
VACUUM;
SQL

# ---- the pharmadex names ---------------------------------------------------------------
# The source catalogue is built outside this repo and carries the old yp_ prefix in its column
# names and in the product/ingredient codes (yp_med, YP-MED-00001, ...). The device file is built
# with the app's own names: the rename happens here, once, on the built file, and SQLite rewrites
# the indexes and views that reference those columns with it. It also fails the build if anything
# old is left, so a half-renamed file can never be published.
python3 "$(dirname "$0")/rebrand_device_db.py" "$DB"

# search_checksum: sha256 over product_id|name_key|name_key_ar in product_id order, so two builds
# of the same data agree and a changed row changes the checksum.
SUM=$(sqlite3 "$DB" "SELECT product_id || '|' || ifnull(name_key,'') || '|' || ifnull(name_key_ar,'') FROM product ORDER BY product_id;" | sha256sum | cut -d' ' -f1)
sqlite3 "$DB" "UPDATE data_release SET search_checksum='$SUM';"
sqlite3 "$DB" "INSERT INTO build_info VALUES ('search_checksum', '$SUM');"

# A company whose name is initials reads the same in Arabic as in English - GSK stays GSK, never
# جي إس كيه - because the card is not the only screen that prints it and a display rule cannot reach
# the data. The rule lives in ci/company_initials.py, and the build refuses to seal a pack that still
# carries a spelled-out Arabic name for an initials-only company (main, 31 Dec 2026).
python3 "$(cd "$(dirname "$0")/.." && pwd)/ci/company_initials.py" "$DB" --fix --assert

gzip -9 -c "$DB" > "$DB.gz"
SHA=$(sha256sum "$DB.gz" | cut -d' ' -f1)
BYTES=$(stat -c %s "$DB.gz")
DISK=$(stat -c %s "$DB")

cat > "$OUT/catalogue.version.txt" <<JSON
{"version":$VERSION,"bytes":$BYTES,"db_bytes":$DISK,"sha256":"$SHA","built":"${BUILT%% *}","products":$(sqlite3 "$DB" 'select count(*) from product'),"pairs":$(sqlite3 "$DB" 'select count(*) from interaction_pair'),"dose_rules":$(sqlite3 "$DB" 'select count(*) from dose_rule'),"leaflet":false}
JSON

echo "db_bytes=$DISK"
echo "gz_bytes=$BYTES"
echo "gz_sha256=$SHA"
echo "search_checksum=$SUM"
