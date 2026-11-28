import { describe, expect, it } from 'vitest'
import { hasPermission, requiresGroupContext } from './permissions'

describe('permissions', () => {
  it('réserve les rapports mensuels aux leaders', () => {
    expect(hasPermission('LEADER', 'reports', 'canView')).toBe(true)
    for (const role of ['ADMIN', 'PRESIDENT', 'TRESORIER_CAISSIER', 'MEMBRE', 'COLLABORATOR']) {
      expect(hasPermission(role, 'reports', 'canView')).toBe(false)
    }
  })

  it("donne au membre une vue personnelle des finances, sans droit de saisie", () => {
    expect(hasPermission('MEMBRE', 'finance', 'canViewPersonal')).toBe(true)
    expect(hasPermission('MEMBRE', 'finance', 'canManage')).toBe(false)
  })

  it("réserve la gestion des utilisateurs à l'administrateur", () => {
    expect(hasPermission('ADMIN', 'users', 'canManage')).toBe(true)
    expect(hasPermission('LEADER', 'users', 'canManage')).toBe(false)
  })

  it('refuse par défaut un rôle, un module ou une action inconnus', () => {
    expect(hasPermission(undefined, 'finance', 'canView')).toBe(false)
    expect(hasPermission('LEADER', 'inexistant', 'canView')).toBe(false)
    expect(hasPermission('LEADER', 'finance', 'inexistante')).toBe(false)
  })

  it('identifie les rôles limités à un groupe', () => {
    expect(requiresGroupContext('PRESIDENT')).toBe(true)
    expect(requiresGroupContext('LEADER')).toBe(false)
  })
})
