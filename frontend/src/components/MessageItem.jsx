import { useState } from 'react'
import AgentSteps from './AgentSteps'
import MarkdownView from './MarkdownView'

export default function MessageItem({ message }) {
  const [copied, setCopied] = useState(false)

  async function copyText() {
    const text = message.content || ''
    if (!text) return
    try {
      await navigator.clipboard.writeText(text)
      setCopied(true)
      setTimeout(() => setCopied(false), 1500)
    } catch {
      setCopied(false)
    }
  }

  if (message.role === 'user') {
    return (
      <article className="msg msg-user">
        <div className="bubble">{message.content}</div>
        <div className="avatar user-avatar">我</div>
      </article>
    )
  }

  const showTyping = message.pending && !message.content && !message.steps?.length
  const showAnswer = Boolean(message.content)

  return (
    <article className={`msg msg-assistant${message.pending ? ' is-streaming' : ''}`}>
      <div className="avatar bot-avatar">途</div>
      <div className="assistant-body">
        <div className="assistant-name">途问</div>
        {message.steps?.length ? (
          <AgentSteps steps={message.steps} pending={message.pending} />
        ) : null}
        <div className="bubble">
          {showTyping ? (
            <div className="typing" aria-label="正在思考">
              <span />
              <span />
              <span />
            </div>
          ) : showAnswer ? (
            <>
              <MarkdownView content={message.content} />
              {message.pending ? <span className="stream-caret" aria-hidden="true" /> : null}
            </>
          ) : message.pending ? (
            <div className="waiting">正在检索与规划，请稍候…</div>
          ) : (
            <div className="waiting">（空回复）</div>
          )}
        </div>
        {!message.pending && message.content ? (
          <div className="msg-actions">
            <button type="button" onClick={copyText}>
              {copied ? '已复制' : '复制'}
            </button>
          </div>
        ) : null}
      </div>
    </article>
  )
}
