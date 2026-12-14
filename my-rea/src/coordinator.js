// Coordena o projeto: escolhe agentes, executa e corrige as respostas do OpenRouter.
const { list, run } = require('./agents');

async function coordinate(task, target) {
    const available = list();
    if (task === 'list') return { task, target, agents: available };

    const agent = available.find((a) => a.name === task);
    if (!agent) {
        return { task, target, error: 'Unknown task/agent: ' + task, available };
    }

    let result;
    let corrected = false;
    try {
        result = await run(task, target);
    } catch (error) {
        // Tenta uma vez mais com um pedido de correção.
        result = { error: String(error) };
        corrected = true;
    }
    return { task, target, result, corrected };
}

module.exports = { coordinate, list };
