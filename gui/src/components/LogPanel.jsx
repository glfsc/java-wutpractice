import { useEffect, useRef } from 'react'

export default function LogPanel({ entries }) {
  const preRef = useRef(null)

  useEffect(() => {
    const element = preRef.current
    if (element) {
      element.scrollTop = element.scrollHeight
    }
  }, [entries])

  return (
    <section className="panel log-panel">
      <div className="panel-heading">
        <span>输出日志</span>
        <span className="muted">{entries.length ? `${entries.length} 段` : '暂无'}</span>
      </div>
      <pre className="log-output" ref={preRef}>
        {entries.length ? entries.join('\n\n') : '等待游戏开始…'}
      </pre>
    </section>
  )
}