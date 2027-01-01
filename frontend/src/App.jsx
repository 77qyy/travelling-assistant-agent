import { useEffect, useMemo, useRef, useState } from 'react'
import { streamChat, syncChat } from './api/chat'
import Composer from './components/Composer'
import MessageItem from './components/MessageItem'
import Sidebar from './components/Sidebar'
import Welcome from './components/Welcome'
import { dedupeMarkdownImages, parseAgentStream } from './utils/agentStream'
import {
  loadConversations,
  saveConversations,
  titleFrom,
  uid,
} from './utils/storage'
import './App.css'

function emptyAssistant() {
  return {
    role: 'assistant',
    content: '',
    raw: '',
    steps: [],
    pending: true,
  }
}

function normalizeConversations(list) {
  return list.map((conv) => ({
    ...conv,
    messages: (conv.messages || []).map((message) => {
      if (message.role !== 'assistant' || !message.raw) return message
      const parsed = parseAgentStream(message.raw)
      if (!parsed.isAgent) return message
      return {
        ...message,
        steps: parsed.steps,
        content: parsed.hasFinal ? dedupeMarkdownImages(parsed.answer) : message.content,
      }
    }),
  }))
}

export default function App() {
  const [conversations, setConversations] = useState(() =>
    normalizeConversations(loadConversations()),
  )
  const [currentId, setCurrentId] = useState(
    () => normalizeConversations(loadConversations())[0]?.id || null,
  )
  const [input, setInput] = useState('')
  const [sending, setSending] = useState(false)
  const [sidebarOpen, setSidebarOpen] = useState(false)
  const abortRef = useRef(null)
  const scrollRef = useRef(null)

  const current = useMemo(
    () => conversations.find((item) => item.id === currentId) || null,
    [conversations, currentId],
  )
  const messages = current?.messages || []
  const lastMessage = messages[messages.length - 1]

  useEffect(() => {
    saveConversations(conversations)
  }, [conversations])

  useEffect(() => {
    const el = scrollRef.current
    if (!el) return
    el.scrollTop = el.scrollHeight
  }, [messages.length, lastMessage?.content, lastMessage?.pending, sending])

  function startNewChat() {
    if (sending && abortRef.current) {
      abortRef.current.abort()
    }
    setCurrentId(null)
    setSidebarOpen(false)
    setInput('')
  }

  function selectChat(id) {
    if (sending) return
    setCurrentId(id)
    setSidebarOpen(false)
  }

  function deleteChat(id) {
    if (sending) return
    setConversations((prev) => {
      const next = prev.filter((item) => item.id !== id)
      if (currentId === id) {
        setCurrentId(next[0]?.id || null)
      }
      return next
    })
  }

  function patchLastAssistant(convId, patcher) {
    setConversations((prev) =>
      prev.map((conv) => {
        if (conv.id !== convId) return conv
        const nextMessages = [...conv.messages]
        const lastIndex = nextMessages.length - 1
        if (lastIndex < 0 || nextMessages[lastIndex].role !== 'assistant') {
          return conv
        }
        nextMessages[lastIndex] = patcher({ ...nextMessages[lastIndex] })
        return { ...conv, messages: nextMessages, updatedAt: Date.now() }
      }),
    )
  }

  function applyStreamChunk(convId, chunk) {
    patchLastAssistant(convId, (last) => {
      last.raw = `${last.raw || ''}${chunk}`
      const parsed = parseAgentStream(last.raw)
      if (parsed.isAgent) {
        last.steps = parsed.steps
        last.content = parsed.hasFinal ? dedupeMarkdownImages(parsed.answer) : ''
      } else {
        last.content = dedupeMarkdownImages(last.raw)
        last.steps = []
      }
      last.pending = true
      return last
    })
  }

  async function sendQuestion(rawQuestion) {
    const question = rawQuestion.trim()
    if (!question || sending) return

    const base = current || {
      id: uid(),
      title: titleFrom(question),
      messages: [],
      updatedAt: Date.now(),
    }
    const convId = base.id
    const nextConv = {
      ...base,
      title: base.messages.length ? base.title : titleFrom(question),
      messages: [...base.messages, { role: 'user', content: question }, emptyAssistant()],
      updatedAt: Date.now(),
    }

    setConversations((prev) => [nextConv, ...prev.filter((item) => item.id !== convId)])
    setCurrentId(convId)
    setInput('')
    setSending(true)

    const abort = new AbortController()
    abortRef.current = abort
    let gotAny = false

    try {
      await streamChat({
        question,
        sessionId: convId,
        signal: abort.signal,
        onChunk: (chunk) => {
          if (!chunk) return
          gotAny = true
          applyStreamChunk(convId, chunk)
        },
      })
      patchLastAssistant(convId, (last) => {
        last.pending = false
        if (!last.content) {
          last.content = dedupeMarkdownImages(last.raw) || '（空回复）'
        }
        return last
      })
    } catch (err) {
      if (err?.name === 'AbortError') {
        patchLastAssistant(convId, (last) => {
          last.pending = false
          if (!last.content) last.content = '（已停止生成）'
          return last
        })
      } else if (gotAny) {
        patchLastAssistant(convId, (last) => {
          last.pending = false
          if (!last.content) {
            last.content = dedupeMarkdownImages(last.raw) || `请求中断：${err?.message || '未知错误'}`
          }
          return last
        })
      } else {
        try {
          const fallback = await syncChat({
            question,
            sessionId: convId,
            signal: abort.signal,
          })
          const parsed = parseAgentStream(fallback)
          patchLastAssistant(convId, (last) => ({
            ...last,
            pending: false,
            raw: fallback,
            steps: parsed.isAgent ? parsed.steps : [],
            content: parsed.isAgent
              ? dedupeMarkdownImages(parsed.answer || fallback)
              : dedupeMarkdownImages(fallback) || '（空回复）',
          }))
        } catch (syncErr) {
          patchLastAssistant(convId, (last) => ({
            ...last,
            pending: false,
            content: `请求失败：${syncErr?.message || err?.message || '请确认后端已启动'}`,
          }))
        }
      }
    } finally {
      setSending(false)
      abortRef.current = null
    }
  }

  return (
    <div className="app">
      <Sidebar
        open={sidebarOpen}
        conversations={conversations}
        currentId={currentId}
        disabled={sending}
        onNewChat={startNewChat}
        onSelect={selectChat}
        onDelete={deleteChat}
      />
      {sidebarOpen ? (
        <button
          type="button"
          className="sidebar-backdrop"
          aria-label="关闭菜单"
          onClick={() => setSidebarOpen(false)}
        />
      ) : null}

      <main className="main">
        <header className="main-bar">
          <button
            type="button"
            className="btn-menu"
            aria-label="打开菜单"
            onClick={() => setSidebarOpen(true)}
          >
            ☰
          </button>
          <span className="main-title">{current?.title || '新对话'}</span>
        </header>

        <section className="chat-scroll" ref={scrollRef}>
          {!messages.length ? (
            <Welcome onPick={sendQuestion} />
          ) : (
            <div className="messages">
              {messages.map((message, index) => (
                <MessageItem key={`${message.role}-${index}`} message={message} />
              ))}
            </div>
          )}
        </section>

        <Composer
          value={input}
          sending={sending}
          onChange={setInput}
          onSend={() => sendQuestion(input)}
          onStop={() => abortRef.current?.abort()}
        />
      </main>
    </div>
  )
}
