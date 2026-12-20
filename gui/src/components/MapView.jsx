const CELLS = 3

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
  const byId = new Map(nodes.map((node) => [node.id, node]))
  const center = (value) => ((value + 0.5) / CELLS) * 100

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
              x1={center(from.x)}
              y1={center(from.y)}
              x2={center(to.x)}
              y2={center(to.y)}
              vectorEffect="non-scaling-stroke"
            />
          )
        })}
      </svg>

      <div className="map-grid">
        {nodes.map((node) => {
          const showStart = node.current && !started
          const classes = `map-node${node.current ? ' is-current' : ''}${showStart ? ' is-start' : ''}`
          const style = { gridColumn: node.x + 1, gridRow: node.y + 1 }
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