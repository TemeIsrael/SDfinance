import { ref, computed } from 'vue'
import { useAuthStore } from '@/stores/auth'
import { apiGet, apiPost, apiPut, apiDelete } from '@/services/api'

/** « AAAA-MM-JJ » (champ date) -> « AAAA-MM-JJT00:00:00 » attendu par le backend (LocalDateTime). */
export const versDateHeure = (date) => (date ? `${date}T00:00:00` : null)

export const useEvent = () => {
  const { currentUser } = useAuthStore()

  const events = ref([]) // [{id, title, startDate, ...}]
  const activeEvent = ref(null)
  const expenses = ref([]) // [{id, description, amount, date}]
  const yearFilter = ref('')
  const expenseYearFilter = ref('')

  // Seul le PRESIDENT (de son groupe) gère événements et dépenses ; LEADER et TRESORIER consultent.
  // Même règle que le backend et que utils/permissions.js (events.canManage).
  const canManage = computed(() => currentUser.value?.role === 'PRESIDENT')

  /** Exécute un appel et affiche l'erreur à l'utilisateur au lieu de l'ignorer silencieusement. */
  const safely = async (fn) => {
    try {
      return await fn()
    } catch (err) {
      alert(err.message)
      return undefined
    }
  }

  const fetchEvents = async () => {
    try {
      events.value = await apiGet('/api/events')
    } catch (err) {
      console.error('Erreur chargement événements:', err)
    }
  }

  const fetchExpenses = async (eventId) => {
    try {
      expenses.value = await apiGet(`/api/events/${eventId}/expenses`)
    } catch (err) {
      expenses.value = []
      console.error('Erreur chargement dépenses:', err)
    }
  }

  const selectEvent = async (ev) => {
    activeEvent.value = ev
    await fetchExpenses(ev.id)
  }

  // ----- Dépenses -----
  const addExpense = async (payload, eventId = activeEvent.value?.id) => {
    if (!canManage.value || !eventId) return null
    const created = await safely(() => apiPost(`/api/events/${eventId}/expenses`, payload))
    if (created && eventId === activeEvent.value?.id) expenses.value.push(created)
    return created ?? null
  }

  const updateExpense = async (expId, payload) => {
    if (!canManage.value) return false
    const updated = await safely(() => apiPut(`/api/events/${activeEvent.value.id}/expenses/${expId}`, payload))
    if (updated) {
      const idx = expenses.value.findIndex((e) => e.id === expId)
      if (idx >= 0) expenses.value[idx] = updated
    }
    return !!updated
  }

  const deleteExpense = async (expId) => {
    if (!canManage.value) return false
    const ok = await safely(async () => {
      await apiDelete(`/api/events/${activeEvent.value.id}/expenses/${expId}`)
      return true
    })
    if (ok) expenses.value = expenses.value.filter((e) => e.id !== expId)
    return !!ok
  }

  // ----- Événements -----
  const createEvent = async (payload) => {
    if (!canManage.value) return null
    const created = await safely(() => apiPost('/api/events', payload))
    if (created) events.value.unshift(created)
    return created ?? null
  }

  const updateEvent = async (eventId, payload) => {
    if (!canManage.value) return false
    const updated = await safely(() => apiPut(`/api/events/${eventId}`, payload))
    if (updated) {
      const idx = events.value.findIndex((e) => e.id === eventId)
      if (idx >= 0) events.value[idx] = updated
      if (activeEvent.value?.id === eventId) activeEvent.value = updated
    }
    return !!updated
  }

  const deleteEvent = async (eventId) => {
    if (!canManage.value) return false
    const ok = await safely(async () => {
      await apiDelete(`/api/events/${eventId}`)
      return true
    })
    if (ok) {
      events.value = events.value.filter((e) => e.id !== eventId)
      if (activeEvent.value?.id === eventId) {
        activeEvent.value = null
        expenses.value = []
      }
    }
    return !!ok
  }

  return {
    events,
    activeEvent,
    expenses,
    yearFilter,
    expenseYearFilter,
    fetchEvents,
    selectEvent,
    addExpense,
    updateExpense,
    deleteExpense,
    createEvent,
    updateEvent,
    deleteEvent,
    canManage,
  }
}
