export default function Sidebar({
  open,
  conversations,
  currentId,
  disabled,
  onNewChat,
  onSelect,
  onDelete,
}) {
  return (
    <aside className={`sidebar${open ? ' open' : ''}`}>
      <div className="sidebar-brand">
        <div className="brand-mark">途</div>
        <div>
          <div className="brand-name">途问</div>
          <div className="brand-sub">旅游助手</div>
        </div>
      </div>

      <button type="button" className="btn-new" onClick={onNewChat} disabled={disabled}>
        <span>+</span>
        新对话
      </button>

      <div className="sidebar-label">历史对话</div>
      <nav className="history" aria-label="对话历史">
        {!conversations.length ? (
          <div className="history-empty">还没有对话，开始提问吧</div>
        ) : (
          conversations.map((item) => (
            <div
              key={item.id}
              className={`history-item${item.id === currentId ? ' active' : ''}`}
            >
              <button
                type="button"
                className="history-title"
                disabled={disabled}
                onClick={() => onSelect(item.id)}
              >
                {item.title}
              </button>
              <button
                type="button"
                className="history-delete"
                aria-label="删除对话"
                disabled={disabled}
                onClick={() => onDelete(item.id)}
              >
                ×
              </button>
            </div>
          ))
        )}
      </nav>
    </aside>
  )
}
