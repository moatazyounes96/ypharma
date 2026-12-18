#!/usr/bin/env bash
#
# Creates a release keystore for pharmadex and the base64 blob the CI workflow expects.
#
#   ./generate-keystore.sh [keystore-file] [key-alias]
#
# Then, in the GitHub repository: Settings -> Secrets and variables -> Actions -> New secret
#   ANDROID_KEYSTORE_BASE64    = the whole contents of the .base64 file
#   ANDROID_KEYSTORE_PASSWORD  = the store password you typed
#   ANDROID_KEY_ALIAS          = the alias you passed (default: pharmadex)
#   ANDROID_KEY_PASSWORD       = the key password (same as the store password is fine)
#
# Keep the .jks file somewhere safe and out of the repository. Losing it means you cannot
# update the app on Play for anyone who installed the signed build.

set -euo pipefail

KEYSTORE="${1:-pharmadex-release.jks}"
ALIAS="${2:-pharmadex}"

if [ -e "$KEYSTORE" ]; then
  echo "Refusing to overwrite the existing $KEYSTORE" >&2
  exit 1
fi

keytool -genkeypair -v \
  -keystore "$KEYSTORE" \
  -alias "$ALIAS" \
  -keyalg RSA -keysize 4096 -validity 10000 \
  -dname "CN=pharmadex, OU=Mobile, O=pharmadex, L=Cairo, C=EG"

# GNU coreutils: base64 -w0 ; BSD/macOS: base64 -i <file> -o <file>
if base64 --help 2>&1 | grep -q -- '-w'; then
  base64 -w0 "$KEYSTORE" > "$KEYSTORE.base64"
else
  base64 -i "$KEYSTORE" -o "$KEYSTORE.base64"
fi

echo
echo "Wrote $KEYSTORE and $KEYSTORE.base64"
echo "Paste the contents of $KEYSTORE.base64 into the ANDROID_KEYSTORE_BASE64 secret."
