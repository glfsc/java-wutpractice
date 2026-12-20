import { useEffect, useState } from 'react'
import { newGame, sendCommand } from './api'
import RoomCaption from './components/RoomCaption'
import MapView from './components/MapView'
import ControlDock from './components/ControlDock'

export default function App() {
  const [state, setState] = useState(null)
  const [started, setStarted] = useState(false)
  const [input, setInput] = useState('')
  const [busy, setBusy] = useState(false)
  const [notice, setNotice] = useState('')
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
    setNotice('')
    try {
      const next = await newGame()
      setState(next)
      setStarted(false)
      setInput('')
    } catch (cause) {
      setError(readError(cause))
    } finally {
      setBusy(false)
    }
  }

  async function runCommand(command) {
    const trimmed = command.trim()
    if (!trimmed || busy || !started) return

    const previousRoom = state?.room?.name
    setBusy(true)
    setError('')
    try {
      const next = await sendCommand(trimmed)
      const roomChanged = next.room?.name !== previousRoom
      setState(next)
      setInput('')

      if (next.done) {
        setNotice('本局已结束。点击右上角「新游戏」重新开始。')
      } else if (roomChanged) {
        setNotice('')
      } else if (trimmed === 'whereami') {
        setNotice('已在地图上标记当前位置。')
      } else {
        setNotice(next.output.trim())
      }
    } catch (cause) {
      setError(readError(cause))
    } finally {
      setBusy(false)
    }
  }

  function handleStart() {
    setStarted(true)
    setNotice('')
  }

  function handleSubmit(event) {
    event.preventDefault()
    runCommand(input)
  }

  const done = Boolean(state?.done)
  const status = done ? '本局已结束' : started ? '探索中' : state ? '准备开始' : '连接中'

  return (
    <div className="game-shell">
      <header className="topbar">
        <div className="brand">
          <p className="eyebrow">World of Zuul</p>
          <h1>校园迷宫</h1>
        </div>
        <div className="topbar-actions">
          <span className={`status-pill ${done ? 'is-done' : started ? 'is-live' : ''}`}>
            <span className="status-dot" aria-hidden="true" />
            {status}
          </span>
          <button className="new-game-button" onClick={startNewGame} disabled={busy}>
            新游戏
          </button>
        </div>
      </header>

      <main className="stage">
        <RoomCaption room={state?.room} started={started} done={done} />
        <MapView map={state?.map} started={started} onStart={handleStart} />
        <ControlDock
          started={started}
          done={done}
          busy={busy}
          input={input}
          notice={notice}
          onInputChange={setInput}
          onSubmit={handleSubmit}
          onCommand={runCommand}
          onDismissNotice={() => setNotice('')}
        />
      </main>

      {error && (
        <div className="error-toast" role="alert">
          {error}
        </div>
      )}
    </div>
  )
}

function readError(cause) {
  if (cause instanceof Error) {
    return cause.message
  }
  return '请求失败，请确认 Java 服务器已启动。'
}