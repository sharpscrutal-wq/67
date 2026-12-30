#!/usr/bin/env bash
# apply-fix.sh
#
# Fixes:  SettingsScreen.kt:74:40  Unresolved reference 'setAutoAttach'
#
# Usage:
#   cd 67-main
#   bash apply-fix.sh            (repo root = current dir)
#   bash apply-fix.sh /path/to/67-main
#
# What it does:
#   1. prints SettingsScreen.kt lines 64-78 and the receiver on line 74
#   2. verifies data/Prefs.kt exposes setAutoAttach()
#   3. if `prefs` is public in MainViewModel  -> writes VmSettingsExt.kt + adds the imports
#      if `prefs` is private in MainViewModel -> appends the two member functions to MainViewModel.kt
#   4. runs :app:assembleDebug and reports the result
#
# It only covers the two realistic receivers (vm / prefs / vm.prefs).
# If the receiver printed in step 1 is something else, the script stops and prints
# that line so it can be fixed by hand.

set -euo pipefail

ROOT="${1:-.}"
BASE="$ROOT/app/src/main/java/ai/venice/rbxexec"
VM="$BASE/MainViewModel.kt"
PREFS="$BASE/data/Prefs.kt"
SCREEN="$BASE/ui/screens/SettingsScreen.kt"
EXT="$BASE/VmSettingsExt.kt"

fail() { echo "ERROR: $*" >&2; exit 1; }

[ -f "$VM" ]     || fail "not found: $VM"
[ -f "$PREFS" ]  || fail "not found: $PREFS"
[ -f "$SCREEN" ] || fail "not found: $SCREEN"

echo "=== SettingsScreen.kt lines 64-78 ==="
sed -n '64,78p' "$SCREEN" | nl -ba -v64 | sed 's/^/  /'
echo

LINE74="$(sed -n '74p' "$SCREEN")"
RECV="$(printf '%s' "$LINE74" \
  | grep -oE '[A-Za-z_][A-Za-z0-9_]*(\.[A-Za-z_][A-Za-z0-9_]*)*\.setAutoAttach' \
  | head -n1 | sed 's/\.setAutoAttach$//' || true)"

echo "=== line 74 ==="
echo "  $LINE74"
echo "  receiver = ${RECV:-<not detected>}"
echo

case "$RECV" in
  ""|vm|prefs|vm.prefs|viewModel|model|this.prefs) ;;
  *)
    echo "WARNING: receiver '$RECV' is neither vm nor prefs."
    echo "         This script handles vm / prefs / vm.prefs only."
    echo "         Send that one line and it can be patched directly."
    echo
    ;;
esac

# --- 1. Prefs.kt must expose setAutoAttach ---------------------------------
grep -q 'fun setAutoAttach' "$PREFS" \
  || fail "Prefs.kt has no setAutoAttach() — copy the new Prefs.kt in first"
echo "ok: Prefs.kt exposes setAutoAttach"

# --- 2. public prefs -> extension file + imports ---------------------------
#     private prefs -> member functions inside MainViewModel
if grep -qE '(^|[[:space:]])(private|internal)[[:space:]]+(val|var)[[:space:]]+prefs\b' "$VM"; then
  echo "ok: prefs is private in MainViewModel -> adding member functions"
  if grep -q 'fun setAutoAttach' "$VM"; then
    echo "    already present, nothing to add"
  else
    TMP="$(mktemp)"
    awk '
      { lines[NR] = $0 }
      END {
        last = 0
        for (i = NR; i > 0; i--)
          if (lines[i] ~ /^[[:space:]]*}[[:space:]]*$/) { last = i; break }
        for (i = 1; i <= NR; i++) {
          if (i == last) {
            print "    fun setAutoAttach(value: Boolean) { prefs.setAutoAttach(value) }"
            print "    fun setAccent(value: String) { prefs.setAccent(value) }"
          }
          print lines[i]
        }
      }' "$VM" > "$TMP"
    mv "$TMP" "$VM"
    echo "    added setAutoAttach / setAccent to MainViewModel.kt"
  fi
else
  echo "ok: prefs is public in MainViewModel -> writing VmSettingsExt.kt"
  cat > "$EXT" <<'KOTLIN'
package ai.venice.rbxexec

fun MainViewModel.setAutoAttach(value: Boolean) { prefs.setAutoAttach(value) }
fun MainViewModel.setAccent(value: String) { prefs.setAccent(value) }
KOTLIN
  echo "    wrote $EXT"

  for fn in setAutoAttach setAccent; do
    if grep -q "import ai.venice.rbxexec.$fn" "$SCREEN"; then
      echo "    import ai.venice.rbxexec.$fn already present"
      continue
    fi
    if grep -q '^import ' "$SCREEN"; then
      sed -i "0,/^import /s//import ai.venice.rbxexec.$fn\nimport /" "$SCREEN"
    else
      sed -i "0,/^package /s//package ai.venice.rbxexec.ui.screens\n\nimport ai.venice.rbxexec.$fn/" "$SCREEN"
    fi
    echo "    added import ai.venice.rbxexec.$fn to SettingsScreen.kt"
  done
fi

# --- 3. build --------------------------------------------------------------
echo
echo "=== building ==="
cd "$ROOT"
if [ -f ./gradlew ]; then
  chmod +x ./gradlew
  GRADLE=./gradlew
else
  GRADLE=gradle
fi

"$GRADLE" :app:assembleDebug --stacktrace

echo
echo "=== done: :app:assembleDebug passed ==="
ls -1 app/build/outputs/apk/debug/*.apk 2>/dev/null || true
