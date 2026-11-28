import { ref } from 'vue'
import { useAuthStore } from '@/stores/auth'
import { apiGet, apiPost, api } from '@/services/api'

/** Prise d'appel : sessions (cultes, réunions) et feuilles de présence. */
export const useAttendance = () => {
  const { activeGroupeId, userGroups } = useAuthStore()

  const sessionsList = ref([])
  const activeSession = ref(null)
  const currentRecords = ref([])
  const isSubmittingSession = ref(false)
  const newSession = ref({ titre: '', typeCulte: 'CULTE_DIMANCHE', libelle: '' })

  const fetchAttendanceSessions = async () => {
    try {
      sessionsList.value = await apiGet('/api/members/attendance/sessions')
    } catch (err) {
      console.error("Erreur chargement sessions d'appel:", err)
    }
  }

  const creerSessionAppel = async () => {
    if (!newSession.value.titre) return
    if (newSession.value.typeCulte === 'AUTRE' && !newSession.value.libelle) {
      alert('Le libellé est obligatoire pour le type Autre')
      return
    }
    isSubmittingSession.value = true
    try {
      await apiPost('/api/members/attendance/sessions', {
        titre: newSession.value.titre,
        typeCulte: newSession.value.typeCulte,
        libelle: newSession.value.typeCulte === 'AUTRE' ? newSession.value.libelle : null,
        groupeId: Number(activeGroupeId.value || userGroups.value?.[0] || 1),
      })
      newSession.value = { titre: '', typeCulte: 'CULTE_DIMANCHE', libelle: '' }
      await fetchAttendanceSessions()
    } catch (err) {
      alert(err.message || "Erreur lors de la création de la session d'appel")
    } finally {
      isSubmittingSession.value = false
    }
  }

  const ouvrirFeuilleAppel = async (session) => {
    if (activeSession.value?.id === session.id) {
      activeSession.value = null
      currentRecords.value = []
      return
    }
    activeSession.value = session
    try {
      currentRecords.value = await apiGet(`/api/members/attendance/sessions/${session.id}/records`)
    } catch (err) {
      console.error("Erreur chargement feuille d'appel:", err)
    }
  }

  const enregistrerAppel = async (sessionId) => {
    const items = currentRecords.value.map((r) => ({ memberId: r.memberId, statut: r.statut }))
    try {
      await apiPost(`/api/members/attendance/sessions/${sessionId}/batch`, { items })
      alert('Appel enregistré avec succès !')
      await fetchAttendanceSessions()
    } catch (err) {
      alert(err.message || "Erreur lors de l'enregistrement de l'appel")
    }
  }

  const cloturerSession = async (sessionId) => {
    if (!confirm("Êtes-vous sûr de vouloir clôturer cette session d'appel ?")) return
    try {
      await api(`/api/members/attendance/sessions/${sessionId}/close`, { method: 'PUT' })
      alert("Session d'appel clôturée !")
      await fetchAttendanceSessions()
      if (activeSession.value?.id === sessionId) {
        activeSession.value.cloturee = true
      }
    } catch (err) {
      alert(err.message)
    }
  }

  return {
    sessionsList,
    activeSession,
    currentRecords,
    isSubmittingSession,
    newSession,
    fetchAttendanceSessions,
    creerSessionAppel,
    ouvrirFeuilleAppel,
    enregistrerAppel,
    cloturerSession,
  }
}
