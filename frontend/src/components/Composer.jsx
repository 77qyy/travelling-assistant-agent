import { useEffect, useRef } from 'react'

export default function Composer({ value, disabled, sending, onChange, onSend, onStop }) {
  const ref = useRef(null)

  useEffect(() => {
    const el = ref.current
    if (!el) return
    el.style.height = 'auto'
    el.style.height = `${Math.min(el.scrollHeight, 180)}px`
  }, [value])

  function handleKeyDown(event) {
    if (event.key === 'Enter' && !event.shiftKey) {
      event.preventDefault()
      onSend()
    }
  }

  return (
    <footer className="composer-wrap">
      <form
        className="composer"
        onSubmit={(event) => {
          event.preventDefault()
          onSend()
        }}
      >
        <textarea
          ref={ref}
          rows={1}
          value={value}
          disabled={disabled}
          placeholder="给途问发送消息，例如：帮我规划桂林三日游"
          onChange={(event) => onChange(event.target.value)}
          onKeyDown={handleKeyDown}
        />
        {sending ? (
          <button type="button" className="btn-stop" onClick={onStop} aria-label="停止生成">
            <span />
          </button>
        ) : (
          <button
            type="submit"
            className="btn-send"
            disabled={!value.trim()}
            aria-label="发送"
          >
            <svg width="18" height="18" viewBox="0 0 24 24" fill="none" aria-hidden="true">
              <path
                d="M12 19V5M12 5l-6 6M12 5l6 6"
                stroke="currentColor"
                strokeWidth="2.2"
                strokeLinecap="round"
                strokeLinejoin="round"
              />
            </svg>
          </button>
        )}
      </form>
      <p className="composer-hint">普通问答会流式回复；行程规划会调用搜索并多步推理，可能需要更长时间</p>
    </footer>
  )
}
