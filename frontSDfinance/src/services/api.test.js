import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { api, apiGet, ApiError } from './api'
import { useAuthStore } from '@/stores/auth'

const reponse = (status, body) => ({
  ok: status >= 200 && status < 300,
  status,
  text: async () => (body === undefined ? '' : JSON.stringify(body)),
  json: async () => body,
  blob: async () => new Blob([JSON.stringify(body)]),
})

describe('client API', () => {
  const { login, logout, state } = useAuthStore()

  beforeEach(() => {
    vi.stubGlobal('fetch', vi.fn())
    globalThis.location.pathname = '/'
    globalThis.location.assign.mockClear()
    login({ username: 'Jean Dupont', role: 'PRESIDENT', groupeIds: [1] }, 'jeton-de-test')
  })

  afterEach(() => {
    logout()
  })

  it('ajoute le jeton de connexion et décode le JSON', async () => {
    fetch.mockResolvedValue(reponse(200, [{ id: 1 }]))

    const data = await apiGet('/api/members')

    expect(data).toEqual([{ id: 1 }])
    const [url, init] = fetch.mock.calls[0]
    expect(url).toBe('/api/members')
    expect(init.headers.Authorization).toBe('Bearer jeton-de-test')
    expect(init.body).toBeUndefined()
  })

  it('sérialise le corps et ignore les paramètres vides', async () => {
    fetch.mockResolvedValue(reponse(200, { ok: true }))

    await api('/api/finance/records', { method: 'POST', body: { montant: 10 }, query: { nom: 'jean', vide: '', rien: null } })

    const [url, init] = fetch.mock.calls[0]
    expect(url).toBe('/api/finance/records?nom=jean')
    expect(init.headers['Content-Type']).toBe('application/json')
    expect(JSON.parse(init.body)).toEqual({ montant: 10 })
  })

  it("remonte le message d'erreur renvoyé par le backend", async () => {
    fetch.mockResolvedValue(reponse(409, { message: 'Ce nom d’utilisateur existe déjà.' }))

    await expect(apiGet('/api/x')).rejects.toMatchObject({ status: 409, message: 'Ce nom d’utilisateur existe déjà.' })
  })

  it('déconnecte et redirige quand la session a expiré (401)', async () => {
    fetch.mockResolvedValue(reponse(401, { message: 'expired' }))

    await expect(apiGet('/api/members')).rejects.toBeInstanceOf(ApiError)
    expect(state.token).toBeNull()
    expect(globalThis.location.assign).toHaveBeenCalledWith('/connexion?session=expiree')
  })

  it("n'envoie pas de jeton pour les appels publics", async () => {
    fetch.mockResolvedValue(reponse(200, { token: 't' }))

    await api('/api/auth/login', { method: 'POST', auth: false, body: {} })

    expect(fetch.mock.calls[0][1].headers.Authorization).toBeUndefined()
  })

  it('signale clairement un serveur injoignable', async () => {
    fetch.mockRejectedValue(new TypeError('Failed to fetch'))

    await expect(apiGet('/api/members')).rejects.toMatchObject({ status: 0 })
  })
})
