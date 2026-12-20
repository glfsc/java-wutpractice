import { useEffect, useState } from 'react'
import { newGame, sendCommand } from './api'
import RoomPanel from './components/RoomPanel'
import MapView from './components/MapView'
import LogPanel from './components/LogPanel'

const LOG_LIMIT = 40

export default function App() {
  const [state, setState] = useState(null)
  const [entries, setEntries] = useState([])
  const [input, setInput] = useState('')
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')

  useEffect(() => {
    startNewGame()
    // 初始化只执行一次。
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [])

  async function startNewGame() {
    if (busy) return
    setBusy(true)
    setError('')
    try {
      const next = await newGame()
      setState(next)
      setEntries([next.output.trim()].filter(Boolean))
      setInput('')
    } catch (cause) {
      setError(readError(cause))
    } finally {
      setBusy(false)
    }
  }

  async function runCommand(command) {
    const trimmed = command.trim()
    if (!trimmed || busy) return

    setBusy(true)
    setError('')
    try {
      const next = await sendCommand(trimmed)
      setState(next)
      const output = next.output.trim()
      setEntries((previous) => [...previous, `> ${trimmed}`, output].filter(Boolean).slice(-LOG_LIMIT))
      setInput('')
    } catch (cause) {
      setError(readError(cause))
    } finally {
      setBusy(false)
    }
  }

  function handleSubmit(event) {
    event.preventDefault()
    runCommand(input)
  }

  const done = Boolean(state?.done)
  const disabled = busy || done || !state

  return (
    <div className="app-shell">
      <header className="app-header">
        <div className="brand">
          <p className="eyebrow">Software Engineering Practice</p>
          <h1>World of Zuul</h1>
        </div>
        <div className="header-actions">
          <span className={`status-pill ${done ? 'is-done' : ''}`}>
            {done ? '本局已结束' : state ? '探索中' : '连接中'}
          </span>
          <button className="button primary" onClick={startNewGame} disabled={busy}>
            新游戏
          </button>
        </div>
      </header>

      {error && <div className="error-banner" role="alert">{error}</div>}

      <main className="layout">
        <div className="column primary-column">
          {state ? (
            <RoomPanel
              room={state.room}
              disabled={disabled}
              onExit={(direction) => runCommand(`go ${direction}`)}
            />
          ) : (
            <section className="panel loading-panel">正在连接游戏服务…</section>
          )}

          <section className="panel command-panel">
            <form className="command-form" onSubmit={handleSubmit}>
              <label className="sr-only" htmlFor="command-input">命令输入</label>
              <input
                id="command-input"
                className="command-input"
                value={input}
                onChange={(event) => setInput(event.target.value)}
                onKeyDown={(event) => {
                  if (event.key === 'Enter') {
                    event.preventDefault()
                    runCommand(input)
                  }
                }}
                placeholder="输入命令，例如 go east"
                autoComplete="off"
                disabled={disabled}
              />
              <button className="button" type="submit" disabled={disabled || !input.trim()}>
                执行
              </button>
            </form>
            <div className="quick-actions">
              <button className="button ghost" onClick={() => runCommand('back')} disabled={disabled}>
                返回上一房间
              </button>
              <button className="button ghost" onClick={() => runCommand('whereami')} disabled={disabled}>
                我在哪
              </button>
              <button className="button ghost" onClick={() => runCommand('help')} disabled={disabled}>
                帮助
              </button>
              <button className="button ghost danger" onClick={() => runCommand('quit')} disabled={disabled}>
                结束本局
              </button>
            </div>
          </section>

          <LogPanel entries={entries} />
        </div>

        <div className="column secondary-column">
          <MapView map={state?.map} />
        </div>
      </main>

      <footer className="app-footer">
        <span>Java 后端 · React 前端</span>
        <span>命令：go / back / whereami / help / quit</span>
      </footer>
    </div>
  )
}

function readError(cause) {
  if (cause instanceof Error) {
    return cause.message
  }
  return '请求失败，请确认 Java 服务器已启动。'
}