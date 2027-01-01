const STORAGE_KEY = 'tuwen-chats-v1'

export function loadConversations() {
  try {
    const raw = localStorage.getItem(STORAGE_KEY)
    return raw ? JSON.parse(raw) : []
  } catch {
    return []
  }
}

export function saveConversations(conversations) {
  localStorage.setItem(STORAGE_KEY, JSON.stringify(conversations))
}

export function uid() {
  return `${Date.now()}-${Math.random().toString(36).slice(2, 8)}`
}

export function titleFrom(text) {
  const t = String(text || '').replace(/\s+/g, ' ').trim()
  return t.length > 22 ? `${t.slice(0, 22)}…` : t || '新对话'
}
