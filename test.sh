#!/bin/bash
set -eu
cd "$(dirname "$0")"
OUT=$(mktemp -d)
trap 'rm -rf "$OUT"' EXIT
if [ -n "${ECJ:-}" ]; then compiler=(java -jar "$ECJ" -1.8 -nowarn); else compiler=(javac); fi
"${compiler[@]}" -encoding UTF-8 -d "$OUT" java/iq/dhergam/saff/{Lens,Meter,Popup,Address,Rules,Filter,DnsFrame,Answer,Decisions}.java tests/*.java
for t in RulesTest FilterCheck DnsCheck AliasCheck Smoke AddressCheck PopupCheck LensTest; do java -ea -cp "$OUT" iq.dhergam.saff.$t; done
