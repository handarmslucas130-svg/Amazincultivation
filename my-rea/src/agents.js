// Agentes auxiliares de desenvolvimento. Cada um delega ao OpenRouter.
const { askJson } = require('./openrouter');

const AGENTS = [
    {
        name: 'inspector',
        description: 'Descreve o comportamento de um alvo com evidência.',
        run: async (target) => askJson(
            'Inspect this target and describe its behavior with evidence: ' + target
        ),
    },
    {
        name: 'summarizer',
        description: 'Resume o comportamento e lista o que ficou desconhecido.',
        run: async (target) => askJson(
            'Summarize the behavior of this target and list unknowns: ' + target
        ),
    },
    {
        name: 'code-reviewer',
        description: 'Revisa código em busca de bugs e melhorias.',
        run: async (target) => askJson(
            'Review this code for bugs, risks and improvements. Target: ' + target
        ),
    },
    {
        name: 'test-writer',
        description: 'Gera testes para o código do alvo.',
        run: async (target) => askJson(
            'Write tests for this code. Target: ' + target
        ),
    },
    {
        name: 'doc-writer',
        description: 'Gera documentação do alvo.',
        run: async (target) => askJson(
            'Write documentation for this target: ' + target
        ),
    },
    {
        name: 'bug-fixer',
        description: 'Propõe correções para bugs do alvo.',
        run: async (target) => askJson(
            'Propose fixes for bugs in this target: ' + target
        ),
    },
    {
        name: 'refactorer',
        description: 'Sugere refatorações seguras para o alvo.',
        run: async (target) => askJson(
            'Suggest safe refactors for this target: ' + target
        ),
    },
];

function list() {
    return AGENTS.map((agent) => ({ name: agent.name, description: agent.description }));
}

async function run(name, target) {
    const agent = AGENTS.find((a) => a.name === name);
    if (!agent) throw new Error('Unknown agent: ' + name);
    return agent.run(target);
}

module.exports = { AGENTS, list, run };
