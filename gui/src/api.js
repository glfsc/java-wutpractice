async function request(path, options = {}) {
  const response = await fetch(path, options)
  if (!response.ok) {
    const text = await response.text()
    throw new Error(text || `HTTP ${response.status}`)
  }
  return response.json()
}

export function newGame() {
  return request('/api/new', { method: 'POST' })
}

export function sendCommand(command) {
  return request('/api/command', {
    method: 'POST',
    headers: { 'Content-Type': 'text/plain; charset=utf-8' },
    body: command
  })
}