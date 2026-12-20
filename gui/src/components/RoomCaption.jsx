export default function RoomCaption({ room, started, done }) {
  if (!room) {
    return null
  }

  return (
    <aside className="room-caption">
      <span className="caption-label">
        {done ? '本局结束' : started ? '当前位置' : '准备开始'}
      </span>
      <strong className="caption-title">
        {started || done ? room.name : '等待进入'}
      </strong>
      <p className="caption-text">
        {done
          ? '点击右上角「新游戏」重新开始。'
          : started
            ? room.description
            : '点击地图上的「开始游戏」进入迷宫。'}
      </p>
    </aside>
  )
}