/**
 * Parse Spring WebFlux TEXT_EVENT_STREAM (Flux<String>) frames.
 * Events are separated by blank lines; multi-line data is joined with \n.
 */
export function consumeSseBuffer(buffer) {
  const parts = buffer.split(/\r?\n\r?\n/)
  const rest = parts.pop() ?? ''
  const chunks = []

  for (const part of parts) {
    if (!part.trim()) continue
    const dataLines = []
    for (const line of part.split(/\r?\n/)) {
      if (
        line.startsWith(':') ||
        line.startsWith('event:') ||
        line.startsWith('id:') ||
        line.startsWith('retry:')
      ) {
        continue
      }
      if (line.startsWith('data:')) {
        let value = line.slice(5)
        if (value.startsWith(' ')) value = value.slice(1)
        dataLines.push(value)
      }
    }
    if (dataLines.length) {
      chunks.push(dataLines.join('\n'))
    }
  }

  return { chunks, rest }
}

export async function readSseReply(res, onChunk) {
  if (!res.body) {
    const text = await res.text()
    if (text) onChunk(text)
    return
  }

  const reader = res.body.getReader()
  const decoder = new TextDecoder('utf-8')
  let buffer = ''

  while (true) {
    const { done, value } = await reader.read()
    if (done) break
    buffer += decoder.decode(value, { stream: true })
    const { chunks, rest } = consumeSseBuffer(buffer)
    buffer = rest
    for (const chunk of chunks) {
      onChunk(chunk)
    }
  }

  buffer += decoder.decode()
  if (buffer.trim()) {
    const { chunks } = consumeSseBuffer(`${buffer}\n\n`)
    for (const chunk of chunks) {
      onChunk(chunk)
    }
    if (!chunks.length && buffer.trim() && !buffer.includes('data:')) {
      onChunk(buffer.trim())
    }
  }
}
