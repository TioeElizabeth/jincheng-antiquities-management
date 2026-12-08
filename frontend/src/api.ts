/** API 错误保留 HTTP 状态，供列表、表单和路由显示对应反馈。 */
export class ApiError extends Error {
  constructor(
    public status: number,
    message: string,
  ) {
    super(message)
  }
}
export interface Page<T> {
  list: T[]
  total: number
}
export interface User {
  id: number
  username: string
  displayName: string
  roleId: number
  roleName: string
  permissions: string[]
}
export interface Archive {
  id: number
  code: string
  name: string
  categoryId: number
  longitude?: number
  latitude?: number
  categoryName: string
  district: string
  location: string
  level: string
  ownerUnit: string
  ownership: string
  ownershipStatus: string
  area: number
  description: string
  creatorId: number
  updatedAt: string
  version: number
}
export interface Category {
  id: number
  name: string
  description: string
  parentId?: number
}
export interface Case {
  id: number
  kind: string
  title: string
  archiveId: number
  archiveName: string
  archiveLevel?: string
  category: string
  severity: string
  description: string
  oldOwner: string
  newOwner: string
  directoryId: number
  directoryName?: string
  fileName?: string
  fileSize?: number
  resourceName?: string
  part?: string
  fileId: number
  resourceId: number
  creatorId: number
  creatorName: string
  status: string
  createdAt: string
  updatedAt: string
  lastReviewerId?: number
  history?: {
    id: number
    action: string
    note: string
    resultText?: string
    fileId?: number
    createdAt: string
    actorName: string
  }[]
  downloads?: { createdAt: string; actorName: string }[]
}
export const tokenKey = 'jincheng.session'
export function query(path: string, params: Record<string, unknown>) {
  const q = new URLSearchParams()
  Object.entries(params).forEach(([k, v]) => {
    if (v !== '' && v != null) q.set(k, String(v))
  })
  return path + '?' + q.toString()
}
async function request(path: string, method: string, body?: unknown) {
  const headers = new Headers()
  const token = sessionStorage.getItem(tokenKey)
  if (token) headers.set('Authorization', 'Bearer ' + token)
  const file = body instanceof FormData
  if (body !== undefined && !file) headers.set('Content-Type', 'application/json')
  let response: Response
  try {
    response = await fetch('/api' + path, {
      method,
      headers,
      body: file ? body : body === undefined ? undefined : JSON.stringify(body),
    })
  } catch {
    throw new ApiError(0, '连接服务失败，请检查网络后重试。')
  }
  if (!response.ok) {
    const err = await response.json().catch(() => ({}))
    if (response.status === 401 && token && path !== '/auth/login')
      window.dispatchEvent(new Event('session-expired'))
    throw new ApiError(response.status, err.message || '服务暂时不可用，请重试。')
  }
  return response
}
export async function api<T = unknown>(path: string, method = 'GET', body?: unknown): Promise<T> {
  const r = await request(path, method, body)
  const result = await r.json()
  if (result.code !== 0) throw new ApiError(r.status, result.message)
  return result.data
}
export async function download(path: string, fallback: string) {
  const resp = await request(path, 'GET')
  const raw = resp.headers.get('content-disposition') || ''
  const encoded = raw.match(/filename\*=UTF-8''([^;]+)/i)?.[1]
  const filename = encoded
    ? decodeURIComponent(encoded)
    : raw.match(/filename="([^"]+)"/i)?.[1] || fallback
  const url = URL.createObjectURL(await resp.blob())
  const a = document.createElement('a')
  a.href = url
  a.download = filename
  a.click()
  setTimeout(() => URL.revokeObjectURL(url), 1000)
}
export function dateText(value: string) {
  return value ? value.replace('T', ' ').slice(0, 16) : '—'
}
export function errorText(e: unknown) {
  return e instanceof Error ? e.message : '请求失败，请重试。'
}
