export function resolveFileUrl(path) {
  const raw = String(path || '').trim()
  if (!raw) return ''
  if (/^https?:\/\//i.test(raw)) return raw
  // Ignore placeholder-like non-file values to prevent noisy 404 logs.
  const isLikelyFilePath = raw.startsWith('/')
    || raw.startsWith('static/')
    || raw.startsWith('uploads/')
    || raw.includes('/')
    || /\.[a-z0-9]{2,6}($|\?)/i.test(raw)
  if (!isLikelyFilePath) return ''
  const base = (import.meta.env.VITE_FILE_BASE || '').replace(/\/$/, '')
  if (!base) return raw
  if (raw.startsWith('/')) return `${base}${raw}`
  return `${base}/${raw}`
}

