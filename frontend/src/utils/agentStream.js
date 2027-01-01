const AGENT_MARK = /【(步骤(?:\s*\d+)?|思考|行动|观察|状态|错误|最终行程|提示)】/
const FINAL_MARK = '【最终行程】'

export function isAgentStream(raw) {
  return AGENT_MARK.test(raw || '')
}

export function parseAgentStream(raw) {
  const text = raw || ''
  const idx = text.indexOf(FINAL_MARK)
  const progressText = idx >= 0 ? text.slice(0, idx) : text
  const answer = idx >= 0 ? text.slice(idx + FINAL_MARK.length).trim() : ''

  const steps = []
  for (const rawLine of progressText.split('\n')) {
    const line = rawLine.trim()
    if (!line) continue
    const match = line.match(/^【([^】]+)】(.*)$/)
    if (match) {
      const rawKind = match[1].trim()
      const kind = rawKind.startsWith('步骤') ? '步骤' : rawKind
      steps.push({
        kind,
        title: rawKind,
        detail: match[2].trim(),
      })
      continue
    }
    const last = steps[steps.length - 1]
    if (last) {
      last.detail = last.detail ? `${last.detail}\n${line}` : line
    } else {
      steps.push({ kind: 'log', title: '过程', detail: line })
    }
  }

  return {
    isAgent: isAgentStream(text),
    steps,
    answer,
    hasFinal: idx >= 0,
  }
}

export function dedupeMarkdownImages(text) {
  const seen = new Set()
  return String(text || '').replace(/!\[([^\]]*)]\(([^)]+)\)/g, (full, _alt, url) => {
    const key = String(url || '').trim()
    if (!key || seen.has(key)) return ''
    seen.add(key)
    return full
  })
}

export function kindLabel(kind) {
  const map = {
    步骤: '步骤',
    思考: '思考',
    行动: '行动',
    观察: '观察',
    状态: '状态',
    错误: '错误',
    提示: '提示',
    log: '过程',
  }
  return map[kind] || kind
}
