import Markdown from 'react-markdown'
import remarkGfm from 'remark-gfm'

function MarkdownImage({ src, alt }) {
  if (!src) return null
  return <img src={src} alt={alt || '配图'} loading="lazy" />
}

export default function MarkdownView({ content }) {
  return (
    <div className="md">
      <Markdown
        remarkPlugins={[remarkGfm]}
        components={{ img: MarkdownImage }}
      >
        {content || ''}
      </Markdown>
    </div>
  )
}
