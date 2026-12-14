// Servidor MCP minimalista - coordena o projeto e delega linguagem ao OpenRouter
const { coordinate } = require('./coordinator');

async function main() {
    console.log('MCP server starting...');
    const result = await coordinate(process.argv[2] || 'target', process.argv[3] || 'summarize');
    console.log(JSON.stringify(result, null, 2));
}

main().catch((error) => {
    console.error(error);
    process.exit(1);
});
