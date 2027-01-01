const SUGGESTIONS = [
  { title: '规划桂林三日游', query: '帮我规划桂林三日游，直接给出按天行程' },
  { title: '漓江怎么玩', query: '漓江有哪些经典玩法和注意事项？' },
  { title: '阳朔美食推荐', query: '阳朔西街附近有什么好吃的？' },
  { title: '龙脊梯田提示', query: '第一次去龙脊梯田要注意什么？' },
]

export default function Welcome({ onPick }) {
  return (
    <div className="welcome">
      <div className="welcome-mark">途</div>
      <h1>你好，我是途问</h1>
      <p>问景点、查攻略，或直接让我帮你规划完整行程</p>
      <div className="suggestions">
        {SUGGESTIONS.map((item) => (
          <button
            key={item.query}
            type="button"
            className="chip"
            onClick={() => onPick(item.query)}
          >
            <span className="chip-title">{item.title}</span>
            <span className="chip-query">{item.query}</span>
          </button>
        ))}
      </div>
    </div>
  )
}
