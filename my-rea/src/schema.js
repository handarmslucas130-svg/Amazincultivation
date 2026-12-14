// Esquema compartilhado para todas as respostas dos agentes.
// Todo agente devolve este formato; o askJson corrige desvios.
const SHARED_SCHEMA = {
    summary: 'string: resumo curto do resultado',
    findings: 'array de { title: string, detail: string, severity: one of info|low|medium|high }',
    actions: 'array de strings: próximos passos sugeridos',
    unknowns: 'array de strings: o que ficou sem resposta',
    confidence: 'one of low|medium|high',
};

function schemaInstruction() {
    return [
        'Return JSON with exactly these keys:',
        '- summary: string',
        '- findings: array of { "title": string, "detail": string, "severity": "info"|"low"|"medium"|"high" }',
        '- actions: array of strings',
        '- unknowns: array of strings',
        '- confidence: "low"|"medium"|"high"',
        'No extra keys. No prose outside the JSON.',
    ].join('\n');
}

function isSharedShape(value) {
    if (!value || typeof value !== 'object' || Array.isArray(value)) return false;
    if (typeof value.summary !== 'string') return false;
    if (!Array.isArray(value.findings)) return false;
    for (const item of value.findings) {
        if (!item || typeof item !== 'object' || Array.isArray(item)) return false;
        if (typeof item.title !== 'string') return false;
        if (typeof item.detail !== 'string') return false;
        if (!['info', 'low', 'medium', 'high'].includes(item.severity)) return false;
    }
    if (!Array.isArray(value.actions)) return false;
    if (!value.actions.every((a) => typeof a === 'string')) return false;
    if (!Array.isArray(value.unknowns)) return false;
    if (!value.unknowns.every((u) => typeof u === 'string')) return false;
    if (!['low', 'medium', 'high'].includes(value.confidence)) return false;
    return true;
}

module.exports = { SHARED_SCHEMA, schemaInstruction, isSharedShape };
