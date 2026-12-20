export default function MapView({ map, started, onStart }) {
  if (!map) {
    return (
      <div className="map-stage map-loading">
        <span className="loading-orbit" aria-hidden="true" />
        <p>正在生成地图…</p>
      </div>
    )
  }

  const nodes = map.nodes ?? []
  const edges = map.edges ?? []

  if (nodes.length === 0) {
    return (
      <div className="map-stage map-loading">
        <div className="map-progress">
          已探索 <strong>0</strong> / {map.total}
        </div>
        <p className="map-empty">还没有探索任何房间。</p>
      </div>
    )
  }

  const byId = new Map(nodes.map((node) => [node.id, node]))
  const minX = Math.min(...nodes.map((node) => node.x))
  const maxX = Math.max(...nodes.map((node) => node.x))
  const minY = Math.min(...nodes.map((node) => node.y))
  const maxY = Math.max(...nodes.map((node) => node.y))
  const columns = maxX - minX + 1
  const rows = maxY - minY + 1
  const centerX = (value) => ((value - minX + 0.5) / columns) * 100
  const centerY = (value) => ((value - minY + 0.5) / rows) * 100
  const gridStyle = {
    gridTemplateColumns: `repeat(${columns}, 1fr)`,
    gridTemplateRows: `repeat(${rows}, 1fr)`
  }

  return (
    <div className="map-stage">
      <div className="map-progress">
        已探索 <strong>{map.explored}</strong> / {map.total}
      </div>

      <svg className="map-links" viewBox="0 0 100 100" preserveAspectRatio="none" aria-hidden="true">
        {edges.map((edge) => {
          const from = byId.get(edge.from)
          const to = byId.get(edge.to)
          if (!from || !to) {
            return null
          }
          return (
            <line
              key={`${edge.from}-${edge.to}`}
              x1={centerX(from.x)}
              y1={centerY(from.y)}
              x2={centerX(to.x)}
              y2={centerY(to.y)}
              vectorEffect="non-scaling-stroke"
            />
          )
        })}
      </svg>

      <div className="map-grid" style={gridStyle}>
        {nodes.map((node) => {
          const showStart = node.current && !started
          const classes = `map-node${node.current ? ' is-current' : ''}${showStart ? ' is-start' : ''}`
          const style = {
            gridColumn: node.x - minX + 1,
            gridRow: node.y - minY + 1
          }
          const content = (
            <>
              <span className="node-name">{node.name}</span>
              {node.current && (
                <span className="node-badge">{showStart ? '开始游戏' : '你在这里'}</span>
              )}
            </>
          )

          if (showStart) {
            return (
              <button key={node.id} type="button" className={classes} style={style} onClick={onStart}>
                {content}
              </button>
            )
          }

          return (
            <div key={node.id} className={classes} style={style}>
              {content}
            </div>
          )
        })}
      </div>
    </div>
  )
}