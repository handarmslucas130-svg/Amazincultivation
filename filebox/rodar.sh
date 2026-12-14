#!/usr/bin/env bash
set -uo pipefail
cd "$(dirname "$0")"
ROOT="$(pwd)"
MYREA="$(cd "$ROOT/../my-rea" && pwd)"

if grep -q "PREENCHER" APP.md; then
  echo "Preencha o APP.md primeiro."
  exit 1
fi

for rodada in $(seq 1 20); do
  grep -q '^- \[ \]' CHECKLIST.md || break
  echo "== Rodada $rodada =="
  node "$MYREA/bin/agents.js" checklist "$ROOT/CHECKLIST.md" "$ROOT" \
    || { echo "Falha ao executar agentes."; break; }
done

echo "Pendentes: $(grep -c '^- \[ \]' CHECKLIST.md)"
echo "Bloqueados: $(grep -c '^- \[!\]' CHECKLIST.md)"
