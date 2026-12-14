#!/usr/bin/env bash
# Cria a equipe de agentes do Claude Code para desenvolver um app Android.
# Uso: bash agentes_android.sh [pasta_do_projeto]
set -euo pipefail

DESTINO="${1:-meu-app}"
mkdir -p "$DESTINO/.claude/agents"
cd "$DESTINO"

# Grava a entrada padrão no arquivo, sem sobrescrever o que já existe
criar() { if [[ -e "$1" ]]; then cat >/dev/null; else cat > "$1"; fi; }

# "nome|área|foco"  (a ordem é a ordem de execução)
AREAS=(
"planejamento|Planejamento|requisitos, escopo do MVP e minSdk, documentados em docs/"
"design|Design UX/UI|fluxos, wireframes em texto e tema Material 3"
"arquitetura|Arquitetura|MVVM, camadas, módulos e Hilt"
"ambiente|Ambiente e build|Gradle, variantes, dependências e Git"
"interface|Interface|telas em Jetpack Compose e navegação"
"logica|Lógica de negócio|casos de uso, ViewModel, Flow e coroutines"
"dados|Dados|Room, DataStore e funcionamento offline"
"backend|Backend e APIs|contrato da API, cliente de rede e autenticação"
"recursos|Recursos do aparelho|permissões, sensores e WorkManager"
"seguranca|Segurança e privacidade|HTTPS, Keystore, R8 e LGPD"
"acessibilidade|Acessibilidade e idiomas|TalkBack, contraste e textos traduzíveis"
"testes|Testes|testes unitários, de interface e lint"
"desempenho|Desempenho|inicialização, memória, bateria e tamanho do app"
"cicd|CI/CD|pipeline de build, testes e distribuição"
"publicacao|Publicação|app bundle e materiais da Play Store"
"manutencao|Monitoramento|relatórios de falhas, métricas e atualizações"
)

[[ -e CHECKLIST.md ]] || { echo "# Checklist"; echo; for a in "${AREAS[@]}"; do
  IFS='|' read -r nome area foco <<< "$a"
  echo "- [ ] $area (agente: $nome): $foco"
done; } > CHECKLIST.md

for a in "${AREAS[@]}"; do
  IFS='|' read -r nome area foco <<< "$a"
  criar ".claude/agents/$nome.md" << AGENTE
---
name: $nome
description: Executa a área de $area de um app Android
---
Você é o especialista em $area. Seu foco: $foco.
Leia APP.md e o que já existe no projeto. Faça somente o que é da sua área.
Ao terminar, informe os arquivos alterados, como verificar e o que ficou pendente.
AGENTE
done

criar .claude/agents/responsavel.md << 'AGENTE'
---
name: responsavel
description: Coordena a equipe, analisa, valida e implementa até concluir o checklist
---
Você é o responsável pelo projeto. Leia APP.md e CHECKLIST.md.
Para cada item "- [ ]", na ordem:
1. Delegue ao agente indicado no item.
2. Analise o resultado e implemente o que faltar ou estiver errado.
3. Valide: compile e rode os testes quando houver projeto.
4. Peça ao subagente conferidor que revise o item.
5. Se REPROVADO, corrija e confira de novo (máximo 3 tentativas).
6. Se APROVADO, marque "- [x]". Se não for possível concluir, marque "- [!]"
   e escreva o motivo em PENDENCIAS.md.
Não pare para fazer perguntas: registre suposições em DECISOES.md.
Não publique o app, não gaste dinheiro e não apague arquivos fora do projeto.
AGENTE

criar .claude/agents/conferidor.md << 'AGENTE'
---
name: conferidor
description: Confere se um item do checklist foi realmente concluído
tools: Read, Grep, Glob, Bash
---
Você confere o trabalho e não altera o código.
Compare o item com APP.md, leia os arquivos e rode build, testes e lint se possível.
Não confie em relatos sem evidência.
Responda APROVADO ou REPROVADO, seguido das evidências e do que corrigir.
AGENTE

criar APP.md << 'APP'
# Meu app
PREENCHER: o que o app faz, para quem e as funcionalidades principais.
APP

criar rodar.sh << 'RODAR'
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
RODAR

echo "Equipe criada em $DESTINO/. Preencha APP.md e rode: bash $DESTINO/rodar.sh"
