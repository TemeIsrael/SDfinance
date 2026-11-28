/**
 * Client HTTP unique de l'application.
 *
 * - ajoute automatiquement le jeton de connexion (en-tête Authorization) ;
 * - sérialise / désérialise le JSON ;
 * - transforme les réponses d'erreur du backend ({ message }) en ApiError lisible ;
 * - en cas de session expirée (401), déconnecte l'utilisateur et le renvoie vers la connexion.
 *
 * Toutes les pages et composables passent par ce module au lieu d'appeler fetch() directement.
 */
import { useAuthStore } from '@/stores/auth'

export class ApiError extends Error {
  constructor(message, status) {
    super(message)
    this.name = 'ApiError'
    this.status = status
  }
}

async function readError(res) {
  try {
    const data = await res.json()
    if (data?.message) return data.message
  } catch {
    /* corps vide ou non JSON */
  }
  if (res.status === 403) return "Vous n'avez pas les droits pour effectuer cette action."
  if (res.status >= 500) return 'Le serveur a rencontré une erreur. Réessayez dans quelques instants.'
  return `Erreur ${res.status}`
}

function handleExpiredSession() {
  const { logout } = useAuthStore()
  logout()
  if (!globalThis.location.pathname.startsWith('/connexion')) {
    globalThis.location.assign('/connexion?session=expiree')
  }
}

/**
 * @param {string} path  URL relative, ex. '/api/members'
 * @param {object} [options]
 * @param {string} [options.method='GET']
 * @param {any}    [options.body]       objet sérialisé en JSON
 * @param {object} [options.query]      paramètres d'URL (les valeurs vides sont ignorées)
 * @param {boolean} [options.auth=true] ajouter le jeton de connexion
 * @param {'json'|'blob'|'none'} [options.responseType='json']
 */
export async function api(path, { method = 'GET', body, query, auth = true, responseType = 'json' } = {}) {
  const { state } = useAuthStore()
  const headers = {}
  if (auth && state.token) headers.Authorization = `Bearer ${state.token}`
  if (body !== undefined) headers['Content-Type'] = 'application/json'

  let url = path
  if (query) {
    const params = new URLSearchParams()
    Object.entries(query).forEach(([k, v]) => {
      if (v !== undefined && v !== null && String(v).trim() !== '') params.append(k, v)
    })
    const qs = params.toString()
    if (qs) url += (url.includes('?') ? '&' : '?') + qs
  }

  const init = { method, headers }
  if (body !== undefined) init.body = JSON.stringify(body)

  let res
  try {
    res = await fetch(url, init)
  } catch {
    throw new ApiError('Impossible de joindre le serveur. Vérifiez votre connexion.', 0)
  }

  if (res.status === 401 && auth && state.token) {
    handleExpiredSession()
    throw new ApiError('Votre session a expiré. Veuillez vous reconnecter.', 401)
  }
  if (!res.ok) {
    throw new ApiError(await readError(res), res.status)
  }
  if (responseType === 'none' || res.status === 204) return null
  if (responseType === 'blob') return res.blob()

  const text = await res.text()
  return text ? JSON.parse(text) : null
}

export const apiGet = (path, query) => api(path, { query })
export const apiPost = (path, body, query) => api(path, { method: 'POST', body, query })
export const apiPut = (path, body) => api(path, { method: 'PUT', body })
export const apiDelete = (path) => api(path, { method: 'DELETE', responseType: 'none' })

/** Télécharge un fichier protégé (ex. un rapport PDF) en le proposant à l'enregistrement. */
export async function downloadFile(path, filename) {
  const blob = await api(path, { responseType: 'blob' })
  const url = URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = url
  link.download = filename
  document.body.appendChild(link)
  link.click()
  link.remove()
  setTimeout(() => URL.revokeObjectURL(url), 1000)
}
