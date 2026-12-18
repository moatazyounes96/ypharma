#!/usr/bin/env bash
# The build reads its endpoint configuration from local.properties, which is gitignored and holds
# keys. On CI the values come from repository secrets when the owner has added them; otherwise the
# build still compiles and the app still launches, but every screen that needs the network shows its
# error state. Never commit real values here.
set -euo pipefail
SDK="${ANDROID_SDK_ROOT:-${ANDROID_HOME:-}}"
[ -n "$SDK" ] || { echo "no Android SDK on this runner" >&2; exit 1; }
# Placeholders are shaped like the real values (a URL parses, a key is long enough) so the app starts
# and shows its error states instead of failing on a malformed constant.
w() { printf '%s=%s\n' "$1" "${2:-${3:-placeholder}}"; }
{
  w sdk.dir "$SDK"
  w SUPABASE_PRIMARY_URL   "${SUPABASE_PRIMARY_URL:-}" "https://placeholder.invalid"
  w SUPABASE_PRIMARY_ANON_KEY "${SUPABASE_PRIMARY_ANON_KEY:-}" "placeholder-key-not-a-real-credential"
  w SUPABASE_SECONDARY_URL "${SUPABASE_SECONDARY_URL:-}" "https://placeholder.invalid"
  w SUPABASE_SECONDARY_ANON_KEY "${SUPABASE_SECONDARY_ANON_KEY:-}" "placeholder-key-not-a-real-credential"
  w PD_API_URL     "${PD_API_URL:-}" "https://placeholder.invalid"
  w PD_API_KEY     "${PD_API_KEY:-}" "placeholder-key-not-a-real-credential"
  w PD_LEAFLET_KEY "${PD_LEAFLET_KEY:-}" "placeholder-key-not-a-real-credential"
  w CLINICAL_URL   "${CLINICAL_URL:-}" "https://placeholder.invalid"
  w CLINICAL_ANON_KEY "${CLINICAL_ANON_KEY:-}" "placeholder-key-not-a-real-credential"
  w AUTH_URL       "${AUTH_URL:-}" "https://placeholder.invalid"
  w AUTH_PUBLISHABLE_KEY "${AUTH_PUBLISHABLE_KEY:-}" "placeholder-key-not-a-real-credential"
} > local.properties
echo "wrote local.properties with $([ -n "${SUPABASE_PRIMARY_URL:-}" ] && echo 'repository secrets' || echo 'placeholders')"
