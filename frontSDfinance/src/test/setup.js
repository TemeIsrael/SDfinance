// Environnement de test minimal : le store d'authentification lit localStorage dès son import,
// et le client API redirige via globalThis.location (= window.location dans le navigateur).
import { vi } from 'vitest'

const memoire = new Map()
vi.stubGlobal('localStorage', {
  getItem: (k) => (memoire.has(k) ? memoire.get(k) : null),
  setItem: (k, v) => memoire.set(k, String(v)),
  removeItem: (k) => memoire.delete(k),
  clear: () => memoire.clear(),
})

vi.stubGlobal('location', { pathname: '/', assign: vi.fn() })
