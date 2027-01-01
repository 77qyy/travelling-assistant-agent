import { readSseReply } from '../utils/sse'

const STREAM_URL = '/chat/stream'
const SYNC_URL = '/chat/sync'

function formBody(question, sessionId) {
  const body = new URLSearchParams()
  body.set('question', question)
  body.set('sessionId', sessionId)
  return body
}

export async function streamChat({ question, sessionId, signal, onChunk }) {
  const res = await fetch(STREAM_URL, {
    method: 'POST',
    headers: {
      'Content-Type': 'application/x-www-form-urlencoded;charset=UTF-8',
      Accept: 'text/event-stream',
    },
    body: formBody(question, sessionId),
    signal,
  })

  if (!res.ok) {
    const errText = await res.text().catch(() => '')
    throw new Error(`流式请求失败（${res.status}）${errText ? `：${errText}` : ''}`)
  }

  await readSseReply(res, onChunk)
}

export async function syncChat({ question, sessionId, signal }) {
  const res = await fetch(SYNC_URL, {
    method: 'POST',
    headers: {
      'Content-Type': 'application/x-www-form-urlencoded;charset=UTF-8',
    },
    body: formBody(question, sessionId),
    signal,
  })

  const text = await res.text()
  if (!res.ok) {
    throw new Error(`同步请求失败（${res.status}）${text ? `：${text}` : ''}`)
  }
  return text
}
