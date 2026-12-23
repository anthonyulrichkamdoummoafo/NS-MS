/** Resolve uploaded/media paths for same-origin production (HTTPS tunnel/host). */
export function mediaUrl(path?: string | null, cacheKey?: string | number | null): string {
  if (!path) return ''
  if (/^https?:\/\//i.test(path) || path.startsWith('data:')) return path
  const base = path.startsWith('/') ? path : `/${path}`
  if (cacheKey == null || cacheKey === '') return base
  const join = base.includes('?') ? '&' : '?'
  return `${base}${join}v=${encodeURIComponent(String(cacheKey))}`
}
