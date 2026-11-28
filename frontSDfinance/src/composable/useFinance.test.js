import { describe, expect, it } from 'vitest'
import { normaliserNom, nomComplet } from './useFinance'
import { motifLabel } from '@/components/finance/financeContext'

describe('recherche de membres par nom', () => {
  it('ignore la casse, les accents et les espaces superflus', () => {
    expect(normaliserNom('  ÉLOÏSE   Ngoma ')).toBe('eloise ngoma')
    expect(normaliserNom(null)).toBe('')
  })

  it('affiche les fiches au format « Nom Prénom »', () => {
    expect(nomComplet({ nom: 'Dupont', prenom: 'Jean' })).toBe('Dupont Jean')
  })
})

describe('motifs de transaction', () => {
  it('rend les codes lisibles', () => {
    expect(motifLabel('TRANSPORT_DES_MEMBRES')).toBe('Transport des membres')
    expect(motifLabel('FACTURES')).toBe('Factures')
    expect(motifLabel('')).toBe('')
    expect(motifLabel(null)).toBe('')
  })
})
