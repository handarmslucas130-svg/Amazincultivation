# FileBox

App Android de gerenciamento de arquivos similar ao EX File Manager.

## Para quem
Usuarios que precisam navegar, copiar, mover, renomear, excluir, compactar e extrair arquivos no dispositivo Android.

## Funcionalidades principais
- Navegacao de pastas e arquivos com tema escuro.
- Gaveta lateral com categorias: Inicio, Recentes, Favoritos, Arquivos grandes, Analisador, Configuracoes.
- Abertura de ZIP como pasta e extracao.
- Miniaturas de imagem com cache em memoria.
- Selecao multipla com acoes Copiar, Cortar, Apagar, Renomear.
- Filtro por tipo de arquivo.
- Criar arquivo e pasta.
- Favoritos.
- Detalhes e instalacao de APK.
- Propriedades de arquivo e de APK.
- Menu de contexto com Esconder, Compartilhar, Compactar, Extrair para, Pesquisar na Web, Mover/Copiar para, Topo, Propriedades.
- Menu de tres pontos: Novo, Atualizar, Visualizar, Janelas, Analisar, Historico, Fechar outras paginas.

## Stack
Java puro, sem AndroidX/Gradle. Build manual: aapt2 -> javac -> d8 -> zipalign -> apksigner. minSdk 24, targetSdk 35.
