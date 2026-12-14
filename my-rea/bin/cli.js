#!/usr/bin/env node
const [, , cmd] = process.argv;
if (cmd === 'setup') {
  console.log('Configurando agente...');
} else {
  console.log('Uso: my-rea setup');
}
