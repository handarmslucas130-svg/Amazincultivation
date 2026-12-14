#!/usr/bin/env bash
set -uo pipefail
cd "$(dirname "$0")"
grep -q "PREENCHER" APP.md && { echo "Preencha o APP.md primeiro."; exit 1; }

for rodada in $(seq 1 10); do
  grep -q '^- \[ \]' CHECKLIST.md || break
  echo "== Rodada $rodada =="
  claude --agent responsavel --permission-mode auto \
    -p "Continue o CHECKLIST.md até não restar item pendente." \
    || { echo "O Claude Code encerrou com erro."; exit 1; }
done

echo "Pendentes: $(grep -c '^- \[ \]' CHECKLIST.md)"
echo "Bloqueados: $(grep -c '^- \[!\]' CHECKLIST.md)"
