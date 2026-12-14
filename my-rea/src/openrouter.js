// Delega todas as tarefas de linguagem ao OpenRouter. O projeto só coordena.
// A chave vem do ambiente (OPENROUTER_API_KEY), nunca do código.
const { isSharedShape, schemaInstruction } = require('./schema');

let clientPromise = null;

async function getClient() {
    if (clientPromise) return clientPromise;
    clientPromise = (async () => {
        if (!process.env.OPENROUTER_API_KEY) {
            throw new Error('OPENROUTER_API_KEY is not set');
        }
        const { OpenRouter } = await import('@openrouter/sdk');
        return new OpenRouter({ apiKey: process.env.OPENROUTER_API_KEY });
    })();
    return clientPromise;
}

async function ask(prompt, model) {
    const client = await getClient();
    const chosenModel = model || process.env.OPENROUTER_MODEL || 'openai/gpt-4o-mini';
    const result = await client.chat.send({
        chatRequest: {
            model: chosenModel,
            messages: [{ role: 'user', content: prompt }],
            stream: false,
        },
    });
    return result?.choices?.[0]?.message?.content ?? '';
}

function tryParseJson(text) {
    if (typeof text !== 'string') return null;
    let candidate = text.trim();
    const fence = candidate.match(/```(?:json)?\s*([\s\S]*?)```/i);
    if (fence) candidate = fence[1].trim();
    try {
        return JSON.parse(candidate);
    } catch (e) {
        return null;
    }
}

async function askJson(prompt, validate) {
    const validator = typeof validate === 'function' ? validate : isSharedShape;
    const fullPrompt = prompt + '\n' + schemaInstruction();
    const raw = await ask(fullPrompt);
    let         parsed = tryParseJson(raw);
    if (parsed === null) {
        const fixed = await ask('The previous answer was not valid JSON. Return only valid JSON for this request:\n' + fullPrompt);
        parsed = tryParseJson(fixed);
    }
    if (parsed === null) {
        throw new Error('OpenRouter did not return valid JSON: ' + raw.slice(0, 200));
    }
    if (!validator(parsed)) {
        const fixed = await ask('The JSON below does not match the required shape. Fix it and return only JSON:\n' + JSON.stringify(parsed) + '\nRequest:\n' + fullPrompt);
        const reparsed = tryParseJson(fixed);
        if (reparsed !== null && validator(reparsed)) parsed = reparsed;
    }
    return parsed;
}

module.exports = { ask, askJson, tryParseJson };
