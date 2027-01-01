import Markdown from 'react-markdown'
import remarkGfm from 'remark-gfm'

export default function MarkdownView({ content }) {
  return (
    <div className="md">
      <Markdown remarkPlugins={[remarkGfm]}>{content || ''}</Markdown>
    </div>
  )
}
