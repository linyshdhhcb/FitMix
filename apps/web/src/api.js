import { translate } from './i18n'

const API_BASE = import.meta.env.VITE_API_BASE_URL || ''
const SESSION_KEY = 'fitmix.auth.session'
let refreshPromise = null

export function readSession() {
  try {
    return JSON.parse(localStorage.getItem(SESSION_KEY) || 'null')
  } catch {
    return null
  }
}

export function saveSession(session) {
  const { refreshToken: _refreshToken, ...browserSession } = session || {}
  localStorage.setItem(SESSION_KEY, JSON.stringify(browserSession))
}

export function clearSession() {
  localStorage.removeItem(SESSION_KEY)
}

async function parseResponse(response) {
  if (response.status === 204) return null
  const body = await response.text()
  if (!body) return null
  try {
    return JSON.parse(body)
  } catch {
    return body
  }
}

async function refreshSession(session) {
  const response = await fetch(`${API_BASE}/api/v1/auth/token/refresh`, {
    method: 'POST',
    credentials: 'include',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({}),
  })
  if (!response.ok) throw new Error(translate('api.sessionExpired'))
  const data = await parseResponse(response)
  const next = { ...session, ...data }
  saveSession(next)
  return next
}

function refreshSessionOnce(session) {
  if (!refreshPromise) {
    refreshPromise = refreshSession(session).finally(() => { refreshPromise = null })
  }
  return refreshPromise
}

async function sessionFetch(path, options = {}, retry = true) {
  const session = readSession()
  const headers = new Headers(options.headers || {})
  if (session?.accessToken) headers.set('Authorization', `Bearer ${session.accessToken}`)

  const response = await fetch(`${API_BASE}${path}`, {
    ...options,
    headers,
    credentials: 'include',
  })

  if (response.status === 401 && retry && session) {
    try {
      await refreshSessionOnce(session)
      return sessionFetch(path, options, false)
    } catch {
      clearSession()
      window.dispatchEvent(new Event('fitmix:session-expired'))
    }
  }

  return response
}

export async function apiFetch(path, options = {}) {
  const response = await sessionFetch(path, options)
  if (!response.ok) {
    const error = await parseResponse(response)
    throw new Error(error?.message || error?.code || translate('api.requestFailed', undefined, { status: response.status }))
  }
  return parseResponse(response)
}

export const requestCode = (email) => apiFetch('/api/v1/auth/email/code', {
  method: 'POST',
  headers: { 'Content-Type': 'application/json' },
  body: JSON.stringify({ email }),
})

export const verifyCode = (email, code) => apiFetch('/api/v1/auth/email/verify', {
  method: 'POST',
  headers: { 'Content-Type': 'application/json' },
  body: JSON.stringify({ email, code, clientType: 'WEB', deviceName: 'FitMix Web' }),
})

export const listWardrobe = () => apiFetch('/api/v1/wardrobe/items')

export const uploadWardrobe = (file) => {
  const body = new FormData()
  body.append('file', file)
  return apiFetch('/api/v1/wardrobe/items', { method: 'POST', body })
}

export const createAnalysisTask = (file) => {
  const body = new FormData()
  body.append('file', file)
  return apiFetch('/api/v1/analysis-tasks', { method: 'POST', body })
}

export const getAnalysisTask = (taskId) => apiFetch(`/api/v1/analysis-tasks/${taskId}`)
export const rerunAnalysisTask = (taskId) => apiFetch(`/api/v1/analysis-tasks/${taskId}/rerun`, { method: 'POST' })

export const listAnalysisTasks = (page) => apiFetch(`/api/v1/analysis-tasks?page=${page}`)
export const saveAnalysisResult = (taskId, type) => apiFetch(
  `/api/v1/analysis-tasks/${taskId}/results/${type}/library`, { method: 'PUT' },
)
export const listAnalysisLibrary = (type) => apiFetch(`/api/v1/analysis-tasks/library/${type}`)

export const listWorks = () => apiFetch('/api/v1/works')
export const getWork = (workId) => apiFetch(`/api/v1/works/${workId}`)
export const listOutfitHistory = (page, signal) => apiFetch(`/api/v1/works/history?page=${page}`, { signal })

export const createWork = (formData) => apiFetch('/api/v1/works', {
  method: 'POST',
  body: formData,
})

export const getMaterialCatalog = (slot, adult = false) => apiFetch(`/api/v1/material-catalogs/${slot}?adult=${adult}`)

export async function fetchProtectedImageBlob(url, signal) {
  const response = await sessionFetch(url, { signal })
  if (!response.ok) throw new Error(translate('api.imageUnavailable'))
  return response.blob()
}

export async function fetchProtectedImage(url, signal) {
  return URL.createObjectURL(await fetchProtectedImageBlob(url, signal))
}

export async function logout() {
  try {
    await apiFetch('/api/v1/auth/logout', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({}),
    })
  } finally {
    clearSession()
  }
}
