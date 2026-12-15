#!/usr/bin/env bash
# Controlli statici veloci (nessun SDK, pochi secondi): girano in CI a ogni push/PR e prima di ogni build da tag.
# Uso: Tools/ci-guards.sh [tag]   — con un tag (es. v0.1.2) verifica anche che coincida con MORSEGRAM_VERSION.
set -euo pipefail
TAG="${1:-}"
cd "$(dirname "$0")/.."
fail=0
ok()  { printf '  ok   %s\n' "$1"; }
ko()  { printf '  KO   %s\n' "$1"; fail=1; }

echo "Morsegram — controlli statici"

# 1. targetSdk del telefono = 36 (Play), orologio = 35 (Wear OS su Play)
# (dal rebase su 13.4.6/AGP 9 la libreria non dichiara piu' targetSdk: conta quello del modulo app)
for f in TMessagesProj_App/build.gradle; do
  grep -qE '^\s*targetSdk(Version)? 36\b' "$f" && ok "targetSdk 36 in $f" || ko "targetSdk diverso da 36 in $f"
done
grep -qE '^\s*targetSdk(Version)? 35\b' TMessagesProj_Wear/build.gradle && ok "targetSdk 35 in TMessagesProj_Wear" || ko "targetSdk Wear diverso da 35"

# 2. credenziali mai nel repository (vanno in ~/.gradle/gradle.properties o nei secret della CI)
if git grep -nE '^\s*MORSEGRAM_APP_(ID|HASH)\s*=' -- '*.properties' >/dev/null; then
  ko "MORSEGRAM_APP_ID/HASH committati in un .properties"
else
  ok "api_id/api_hash non committati"
fi
if git ls-files | grep -E '\.(jks|keystore)$' | grep -v '^TMessagesProj/config/release.keystore$' >/dev/null; then
  ko "keystore committato: $(git ls-files | grep -E '\.(jks|keystore)$' | grep -v '^TMessagesProj/config/release.keystore$' | tr '\n' ' ')"
else
  ok "nessun keystore oltre a quello dummy upstream"
fi

# 3. stringhe Morsegram: stesso insieme di chiavi in inglese (default) e italiano
keys() { grep -oE 'name="Morsegram[A-Za-z0-9_]*"' "$1" | sort -u; }
en=TMessagesProj_App/src/main/res/values/strings.xml
it=TMessagesProj_App/src/main/res/values-it/strings.xml
# source set "sideload": stringhe che esistono solo nella build con -PMORSEGRAM_SIDELOAD (sblocchi, backup)
sen=TMessagesProj_App/src/sideload/res/values/strings.xml
sit=TMessagesProj_App/src/sideload/res/values-it/strings.xml
for pair in "$en $it" "$sen $sit"; do
  read -r a b <<< "$pair"
  [ -f "$a" ] || continue
  d="$(diff <(keys "$a") <(keys "$b") || true)"
  [ -z "$d" ] && ok "chiavi Morsegram allineate en/it in ${a%/values/strings.xml} ($(keys "$a" | wc -l | tr -d ' '))" || { ko "chiavi Morsegram diverse tra en e it in ${a%/values/strings.xml}:"; echo "$d" | sed 's/^/         /'; }
done

# 4. ogni chiave Morsegram usata nel codice esiste nelle risorse
missing="$(grep -rhoE 'LocaleController\.(getString|formatString)\("Morsegram[A-Za-z0-9_]*"' TMessagesProj/src/main/java/it \
  | grep -oE '"Morsegram[A-Za-z0-9_]*"' | tr -d '"' | sort -u | while read -r k; do cat "$en" $( [ -f "$sen" ] && echo "$sen" ) | grep -q "name=\"$k\"" || echo "$k"; done)"
[ -z "$missing" ] && ok "tutte le chiavi usate nel codice esistono" || ko "chiavi usate ma non definite: $(echo $missing)"

# 5. marcatori del perimetro bilanciati nei file upstream toccati
unbalanced="$(git grep -l '<morsegram>' -- 'TMessagesProj/src/main/java/org' 'TMessagesProj_App/src/main/java/org' | while read -r f; do
  o=$(grep -o '<morsegram' "$f" | wc -l); c=$(grep -o '</morsegram>' "$f" | wc -l); [ "$o" -eq "$c" ] || echo "$f($o/$c)"; done)"
[ -z "$unbalanced" ] && ok "marcatori <morsegram> bilanciati" || ko "marcatori sbilanciati: $unbalanced"

# 6. tag = versione di prodotto
if [ -n "$TAG" ]; then
  ver="$(sed -n 's/^MORSEGRAM_VERSION=//p' gradle.properties)"
  [ "${TAG#v}" = "$ver" ] && ok "tag $TAG = MORSEGRAM_VERSION $ver" || ko "tag $TAG diverso da MORSEGRAM_VERSION=$ver in gradle.properties"
fi

[ $fail -eq 0 ] && echo "ESITO: ok" || { echo "ESITO: FALLITO"; exit 1; }
