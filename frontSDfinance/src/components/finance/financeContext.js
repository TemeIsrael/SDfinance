import { inject } from 'vue'

/**
 * La page Transactions crée UN seul état finance (useFinance) et le partage avec ses
 * sous-composants : sans cela, chaque composant aurait ses propres données, désynchronisées.
 */
export const FINANCE_KEY = Symbol('finance')

export const useFinanceContext = () => {
  const finance = inject(FINANCE_KEY, null)
  if (!finance) throw new Error('useFinanceContext() doit être utilisé sous TransactionsPage')
  return finance
}

/** FACTURES -> « Factures », TRANSPORT_DES_MEMBRES -> « Transport des membres » */
export const motifLabel = (motif) => {
  if (!motif) return ''
  const s = motif.replace(/_/g, ' ').toLowerCase()
  return s.charAt(0).toUpperCase() + s.slice(1)
}
