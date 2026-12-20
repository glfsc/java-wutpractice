const ARROWS = {
  north: '↑',
  south: '↓',
  east: '→',
  west: '←'
}

const DIRECTION_NAMES = {
  north: '北',
  south: '南',
  east: '东',
  west: '西'
}

export default function RoomPanel({ room, disabled, onExit }) {
  if (!room) {
    return null
  }

  return (
    <section className="panel room-panel">
      <div className="panel-heading">
        <span>当前位置</span>
        <span className="room-code">{room.name}</span>
      </div>
      <h2 className="room-title">{room.name}</h2>
      <p className="room-description">{room.description}</p>

      <div className="room-meta">
        <span>出口</span>
        <span>{room.exits.length} 个方向</span>
      </div>

      <div className="exit-grid">
        {room.exits.length === 0 ? (
          <p className="muted">这个房间没有出口。</p>
        ) : (
          room.exits.map((exit) => (
            <button
              key={exit.direction}
              className="exit-card"
              onClick={() => onExit(exit.direction)}
              disabled={disabled}
            >
              <span className="exit-arrow" aria-hidden="true">
                {ARROWS[exit.direction] || '•'}
              </span>
              <span className="exit-direction">{exit.direction}</span>
              <span className="exit-cn">{DIRECTION_NAMES[exit.direction] || ''}</span>
              <span className="exit-target">{exit.target}</span>
            </button>
          ))
        )}
      </div>
    </section>
  )
}