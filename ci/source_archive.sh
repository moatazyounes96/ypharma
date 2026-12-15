#!/usr/bin/env bash
# One archive of the branch, for reading the code outside this machine.
#
# It is cut from a commit, not from the working tree, so what the reader opens is exactly what was
# pushed. Binary files are left out: images, fonts, the logo pack, keystores, jars, databases and
# downloaded data. What stays is every file you read rather than view: Kotlin, Gradle, SQL, Python,
# shell, XML, YAML, Markdown, properties.
#
#   ci/source_archive.sh <commit> <out.tar.gz>
set -euo pipefail

COMMIT="${1:?commit sha}"
OUT="${2:?output path}"
WORK="$(mktemp -d)"
trap 'rm -rf "$WORK"' EXIT

git archive "$COMMIT" | tar -x -C "$WORK"

# Not code, or not readable as text: nothing here is needed to review the source.
find "$WORK" -type d \( -name '__pycache__' -o -name '.git' -o -name 'build' -o -name '.gradle' \) \
    -prune -exec rm -rf {} +
find "$WORK" -type f \( \
    -name '*.png' -o -name '*.jpg' -o -name '*.jpeg' -o -name '*.webp' -o -name '*.gif' \
    -o -name '*.ttf' -o -name '*.otf' -o -name '*.woff' -o -name '*.woff2' \
    -o -name '*.so' -o -name '*.jar' -o -name '*.aar' -o -name '*.keystore' -o -name '*.jks' \
    -o -name '*.dat' -o -name '*.db' -o -name '*.db-wal' -o -name '*.db-shm' -o -name '*.gz' \
    -o -name '*.xz' -o -name '*.zip' -o -name '*.apk' -o -name '*.aab' -o -name '*.mp4' -o -name '*.pdf' \
    -o -name '*.csv' -o -name '*.log' \
    \) -delete

# Not source, and not something to hand to a service outside this machine: the Firebase client
# config carries a project API key, and the server-side worker carries the catalogue project's URL
# and its publishable key. Neither is needed to read the app or the pipeline. Signing material and
# local.properties never reach git, but they are named here so a later change cannot slip them in.
rm -rf "$WORK/workers"
rm -f "$WORK/app/google-services.json" "$WORK/local.properties" "$WORK/app/local.properties"
find "$WORK" -type f \( -name '*.jks' -o -name '*.keystore' -o -name '*.p12' -o -name '.env*' \
    -o -name 'google-services.json' \) -delete

# Empty directories left behind by the deletions.
find "$WORK" -type d -empty -delete

SIZE="$(du -sh "$WORK" | cut -f1)"
FILES="$(find "$WORK" -type f | wc -l | tr -d ' ')"
SUBJECT="$(git log -1 --format='%s' "$COMMIT")"
DATE="$(git log -1 --format='%cI' "$COMMIT")"

cat > "$WORK/README-ARCHIVE.md" <<EOF
# ypharma source archive

This is the source of the ypharma Android app and of the database pipeline that builds the three
catalogue files it downloads, as it stood on the branch \`feature/local-db-pipeline-20261214\`.

- **Commit:** \`$COMMIT\`
- **Subject:** $SUBJECT
- **Commit date:** $DATE
- **Files:** $FILES (about $SIZE unpacked)

## What is in it

- \`app/src/main/java/\` - the app's Kotlin sources, including \`data/DeviceDb.kt\` (the three-file
  download and update path), \`data/OfflineBundle.kt\` and \`data/StaticCatalog.kt\` (reads of the
  local database), and \`ui/screens2/\` (search, home, the download bar and the database card on the
  updates page).
- \`app/src/test/\` - the unit and screenshot tests, including the ones that render the download
  states without a network.
- \`db/\` - the pipeline that builds the three database files, its SQL migrations, and its notes.
- \`ci/\` and \`.github/workflows/\` - the render and emulator-walk workflows.
- \`docs/\` - the notes written while building this.
- Gradle files: \`build.gradle.kts\`, \`settings.gradle.kts\`, \`gradle.properties\`, \`app/build.gradle.kts\`.

## What is not in it

- Images, fonts, the company logo pack, keystores and jars, the SQLite databases themselves, the
  downloaded CSVs, the compressed data files, PDFs and build outputs. They are binary, large, or
  generated, and none of them is needed to read the code.
- The compiled APK and any screenshot frames.
- Git history: this is one commit's tree, without \`.git\`.

### Left out because it is configuration rather than source, or because it names a service

- The Firebase client configuration (\`app/google-services.json\`), which carries a project API key.
- The server-side worker directory (\`workers/\`), which carries the catalogue project's URL and its
  publishable key.
- Signing material and \`local.properties\`: never in the repository, and excluded here as well.
- No credential is printed anywhere in this archive. Where the code needs one it reads it from the
  environment: \`SUPABASE_ACCESS_TOKEN\`, \`YPHARMA_KEYSTORE_FILE\`, the workflow's own
  \`GH_TOKEN\`. The names appear in the code; the values appear nowhere.

## Where the data comes from

The three files are served from \`https://ypharma.kineticegypt.com/db/\`:

| file | codec | compressed | unpacked |
| --- | --- | --- | --- |
| \`catalogue-static.v1.db.xz\` | xz -9 | 21,359,584 B | 191,680,512 B |
| \`catalogue-changing.v1.db.xz\` | xz -9 | 1,381,296 B | 25,305,088 B |
| \`leaflet.v1.db.gz\` | gzip -9 | 316,132,832 B | 333,295,616 B |

Each has a \`.version.txt\` beside it carrying the version, the build date, the byte count and the
sha256 of the unpacked file, and each can update on its own.
EOF

tar -czf "$OUT" -C "$WORK" .
echo "wrote $OUT ($(du -h "$OUT" | cut -f1), $FILES files, $SIZE unpacked) from $COMMIT"
