import { kindLabel } from '../utils/agentStream'

export default function AgentSteps({ steps, pending }) {
  if (!steps?.length) return null

  return (
    <details className="agent-steps" open={pending}>
      <summary>
        <span className="agent-steps-dot" />
        {pending ? '正在规划行程' : '规划过程'}
        <span className="agent-steps-count">{steps.length} 步</span>
      </summary>
      <ol>
        {steps.map((step, index) => (
          <li key={`${step.kind}-${index}`} className={`step-${step.kind}`}>
            <span className="step-kind">{step.title || kindLabel(step.kind)}</span>
            <span className="step-detail">{step.detail || '…'}</span>
          </li>
        ))}
      </ol>
    </details>
  )
}
