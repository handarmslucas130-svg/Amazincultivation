#!/usr/bin/env node
const { list, coordinate } = require('../src/coordinator');

async function main() {
    const [, , cmd, name, ...rest] = process.argv;
    const target = rest.join(' ') || process.argv[4] || '';
    if (cmd === 'list' || cmd === 'agents') {
        console.log(JSON.stringify(list(), null, 2));
        return;
    }
    if (cmd === 'run') {
        if (!name) {
            console.error('Usage: agents run <agent> <target>');
            process.exit(2);
        }
        const result = await coordinate(name, target);
        console.log(JSON.stringify(result, null, 2));
        return;
    }
    console.log('Usage: agents [list|run <agent> <target>]');
}

main().catch((error) => {
    console.error(error);
    process.exit(1);
});
