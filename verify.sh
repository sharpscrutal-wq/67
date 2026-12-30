#!/usr/bin/env bash
# verify.sh — static check, no gradle needed.
# Usage: cd /storage/emulated/0/67-main && bash verify.sh
set -uo pipefail

ROOT="${1:-.}"
cd "$ROOT" || { echo "root not found: $ROOT"; exit 1; }

SRC=app/src/main/java/ai/venice/rbxexec
PREFS=$SRC/data/Prefs.kt
SCREEN=$SRC/ui/screens/SettingsScreen.kt
ACT=$SRC/MainActivity.kt

problems=0
ok()   { echo "  OK    $*"; }
bad()  { echo "  FAIL  $*"; problems=$((problems + 1)); }
warn() { echo "  WARN  $*"; }

for f in "$PREFS" "$SCREEN" "$ACT"; do
  [ -f "$f" ] || { echo "missing file: $f"; exit 1; }
done

echo "== 1. Prefs.kt kind =="
if grep -qE '^[[:space:]]*object[[:space:]]+Prefs' "$PREFS"; then
  ok "object Prefs"
else
  bad "Prefs.kt is not 'object Prefs' — old class version still in place"
fi

echo "== 2. Prefs members (used vs defined) =="
grep -rhoE 'Prefs\.[A-Za-z_][A-Za-z0-9_]*' app/src/main/java --include=*.kt \
  | sed 's/^Prefs\.//' | sort -u > /tmp/pf_used
grep -oE '\b(var|val|fun|const val)[[:space:]]+[A-Za-z_][A-Za-z0-9_]*' "$PREFS" \
  | awk '{print $NF}' | sort -u > /tmp/pf_def
missing=$(comm -23 /tmp/pf_used /tmp/pf_def)
if [ -z "$missing" ]; then
  ok "all $(wc -l < /tmp/pf_used | tr -d ' ') referenced Prefs.* names are defined"
else
  bad "used somewhere but NOT defined in Prefs.kt:"
  echo "$missing" | sed 's/^/          /'
fi

echo "== 3. Prefs.init =="
if grep -q 'Prefs\.init' "$ACT"; then
  ok "MainActivity calls Prefs.init"
else
  warn "MainActivity does not call Prefs.init(...) — settings will not persist"
fi

echo "== 4. SettingsScreen call sites =="
if grep -nE 'vm\.set(AutoAttach|Accent)' "$SCREEN"; then
  bad "still calling vm.setAccent / vm.setAutoAttach (rename to applyAccent / applyAutoAttach)"
else
  ok "no vm.setAccent / vm.setAutoAttach left"
fi
grep -nE 'vm\.(applyAccent|applyAutoAttach)' "$SCREEN" | sed 's/^/          /'

echo "== 5. duplicate setter definitions =="
dup=$(grep -rnE 'fun [A-Za-z_.]*set(AutoAttach|Accent)' app/src/main/java --include=*.kt || true)
if [ -z "$dup" ]; then
  ok "no stray setAccent / setAutoAttach definitions"
else
  warn "found (should be none):"
  echo "$dup" | sed 's/^/          /'
fi

echo "== 6. ACCENTS[0] vs DEFAULT_ACCENT =="
grep -nE 'ACCENTS' "$SCREEN" | head -5 | sed 's/^/          /'
grep -nE 'DEFAULT_ACCENT' "$PREFS" | sed 's/^/          /'

echo "== 7. leftovers =="
[ -e "$SRC/VmSettingsExt.kt" ] && bad "$SRC/VmSettingsExt.kt still exists — delete it" \
                               || ok "no VmSettingsExt.kt"
[ -e apply-fix.sh ]            && warn "apply-fix.sh still in repo (harmless, delete it)" \
                               || ok "no apply-fix.sh"
for f in MainActivity.kt ScriptStore.kt; do
  [ -e "$f" ] && warn "stray $f in repo root (outside source set, ignored by Gradle)"
done

echo
if [ "$problems" -eq 0 ]; then
  echo "RESULT: no blocking problems found"
else
  echo "RESULT: $problems blocking problem(s) — paste the FAIL lines back"
fi
