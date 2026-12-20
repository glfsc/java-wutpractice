const DIRECTIONS = [
  { key: 'north', label: '北', arrow: '↑', area: 'north' },
  { key: 'west', label: '西', arrow: '←', area: 'west' },
  { key: 'east', label: '东', arrow: '→', area: 'east' },
  { key: 'south', label: '南', arrow: '↓', area: 'south' }
]

export default function ControlDock({
  started,
  done,
  busy,
  input,
  notice,
  onInputChange,
  onSubmit,
  onCommand,
  onDismissNotice
}) {
  const disabled = !started || done || busy

  return (
    <section className="control-dock" aria-label="游戏操作">
      {notice && (
        <div className="notice" role="status" aria-live="polite">
          <pre className="notice-text">{notice}</pre>
          <button type="button" className="notice-close" onClick={onDismissNotice} aria-label="关闭提示">
            ×
          </button>
        </div>
      )}

      <div className="dock-main">
        <div className="compass" aria-label="方向选择">
          {DIRECTIONS.map((direction) => (
            <button
              key={direction.key}
              type="button"
              className={`direction ${direction.area}`}
              onClick={() => onCommand(`go ${direction.key}`)}
              disabled={disabled}
              aria-label={`向${direction.label}移动`}
            >
              <span className="direction-arrow" aria-hidden="true">{direction.arrow}</span>
              <span className="direction-label">{direction.label}</span>
            </button>
          ))}
          <span className="compass-center" aria-hidden="true">◈</span>
        </div>

        <div className="command-area">
          <form className="command-form" onSubmit={onSubmit}>
            <label className="sr-only" htmlFor="command-input">命令输入</label>
            <input
              id="command-input"
              className="command-input"
              value={input}
              onChange={(event) => onInputChange(event.target.value)}
              onKeyDown={(event) => {
                if (event.key === 'Enter') {
                  event.preventDefault()
                  onCommand(input)
                }
              }}
              placeholder="输入命令，例如 go east"
              autoComplete="off"
              disabled={disabled}
            />
            <button className="execute-button" type="submit" disabled={disabled || !input.trim()}>
              执行
            </button>
          </form>

          <div className="secondary-actions">
            <button type="button" className="text-button" onClick={() => onCommand('back')} disabled={disabled}>
              返回上一房间
            </button>
            <button type="button" className="text-button" onClick={() => onCommand('help')} disabled={disabled}>
              帮助
            </button>
            {!started && <span className="dock-hint">先点击地图上的「开始游戏」</span>}
            {started && done && <span className="dock-hint">点击右上角「新游戏」重新开始</span>}
            {started && !done && busy && <span className="dock-hint">处理中…</span>}
          </div>
        </div>
      </div>
    </section>
  )
}