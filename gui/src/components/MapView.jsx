const CELL_WIDTH = 146
const CELL_HEIGHT = 108
const NODE_WIDTH = 124
const NODE_HEIGHT = 64

export default function MapView({ map }) {
  const nodes = map?.nodes ?? []
  const edges = map?.edges ?? []

  if (!map) {
    return (
      <section className="panel map-panel">
        <div className="panel-heading">
          <span>已探索地图</span>
        </div>
        <p className="muted">等待游戏开始…</p>
      </section>
    )
  }

  const maxX = Math.max(0, ...nodes.map((node) => node.x))
  const maxY = Math.max(0, ...nodes.map((node) => node.y))
  const width = maxX * CELL_WIDTH + NODE_WIDTH + 24
  const height = maxY * CELL_HEIGHT + NODE_HEIGHT + 24
  const byId = new Map(nodes.map((node) => [node.id, node]))

  return (
    <section className="panel map-panel">
      <div className="panel-heading">
        <span>已探索地图</span>
        <span className="muted">
          {map.explored} / {map.total}
        </span>
      </div>

      <div className="map-viewport">
        <div className="map-canvas" style={{ width, height }}>
          <svg className="map-edges" width={width} height={height} aria-hidden="true">
            {edges.map((edge) => {
              const from = byId.get(edge.from)
              const to = byId.get(edge.to)
              if (!from || !to) {
                return null
              }
              return (
                <line
                  key={`${edge.from}-${edge.to}`}
                  x1={from.x * CELL_WIDTH + NODE_WIDTH / 2}
                  y1={from.y * CELL_HEIGHT + NODE_HEIGHT / 2}
                  x2={to.x * CELL_WIDTH + NODE_WIDTH / 2}
                  y2={to.y * CELL_HEIGHT + NODE_HEIGHT / 2}
                />
              )
            })}
          </svg>

          {nodes.map((node) => (
            <div
              key={node.id}
              className={`map-node ${node.current ? 'is-current' : ''}`}
              style={{
                left: node.x * CELL_WIDTH,
                top: node.y * CELL_HEIGHT,
                width: NODE_WIDTH,
                height: NODE_HEIGHT
              }}
            >
              <span className="map-node-name">{node.name}</span>
              {node.current && <span className="map-node-badge">你在这里</span>}
            </div>
          ))}
        </div>
      </div>

      <p className="map-legend">已探索的房间会逐步出现在地图上，高亮框表示当前位置。</p>
    </section>
  )
}