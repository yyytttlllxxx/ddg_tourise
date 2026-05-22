import { api } from './http'

export const generateTravelPlan = (payload) => api.post('/ai/travel-plan', payload)

const API_BASE = import.meta.env.VITE_API_BASE ?? '/api'

export async function streamTravelPlan(payload, handlers = {}) {
  const response = await fetch(`${API_BASE}/ai/travel-plan/stream`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(payload),
    signal: handlers.signal
  })

  if (!response.ok) {
    const errorText = await response.text()
    let message = '生成行程失败'
    try {
      message = JSON.parse(errorText)?.message || message
    } catch {
      if (errorText) message = errorText
    }
    throw new Error(message)
  }

  if (!response.body) {
    const { data } = await generateTravelPlan(payload)
    handlers.onMeta?.({ model: data?.model })
    handlers.onDelta?.(data?.plan || '')
    handlers.onDone?.()
    return
  }

  const reader = response.body.getReader()
  const decoder = new TextDecoder('utf-8')
  let buffer = ''

  while (true) {
    const { value, done } = await reader.read()
    if (done) break

    buffer += decoder.decode(value, { stream: true })
    buffer = buffer.replace(/\r\n/g, '\n')

    let boundary = buffer.indexOf('\n\n')
    while (boundary !== -1) {
      const block = buffer.slice(0, boundary)
      buffer = buffer.slice(boundary + 2)
      dispatchSseBlock(block, handlers)
      boundary = buffer.indexOf('\n\n')
    }
  }

  if (buffer.trim()) {
    dispatchSseBlock(buffer, handlers)
  }
}

function dispatchSseBlock(block, handlers) {
  const lines = block.split('\n')
  let event = 'message'
  const dataLines = []

  for (const line of lines) {
    if (line.startsWith('event:')) {
      event = line.slice(6).trim()
    } else if (line.startsWith('data:')) {
      dataLines.push(line.slice(5).trimStart())
    }
  }

  const dataText = dataLines.join('\n')
  if (!dataText) return

  let data = dataText
  try {
    data = JSON.parse(dataText)
  } catch {
    // Keep raw text for non-JSON events.
  }

  if (event === 'delta') {
    handlers.onDelta?.(typeof data === 'string' ? data : data?.content || '')
  } else if (event === 'meta') {
    handlers.onMeta?.(data)
  } else if (event === 'usage') {
    handlers.onUsage?.(data?.usage)
  } else if (event === 'done') {
    handlers.onDone?.()
  } else if (event === 'error') {
    throw new Error(typeof data === 'string' ? data : data?.message || 'AI流式输出失败')
  }
}
