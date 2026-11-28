<template>
  <div class="event-page">
    <!-- Création d'un événement : PRESIDENT uniquement (pour son groupe) -->
    <section v-if="canManage" class="event-editor">
      <!-- Étape 1 : informations générales -->
      <div v-if="!showExpenseForm">
        <h3>Créer un événement</h3>
        <input v-model="newEventTitle" placeholder="Titre" />
        <input v-model="newEventDate" type="date" />
        <input v-model="newEventLocation" placeholder="Lieu" />
        <textarea v-model="newEventDesc" placeholder="Description (facultatif)" rows="2"></textarea>
        <button @click="passerAuxDepenses" class="btn primary">Détails</button>
      </div>

      <!-- Étape 2 : dépenses prévues, enregistrées avec l'événement -->
      <div v-else class="expense-form">
        <h4>Ajouter des dépenses à « {{ newEventTitle }} »</h4>
        <div class="add-expense">
          <input v-model="newExpenseDesc" placeholder="Description" />
          <input v-model.number="newExpenseAmt" type="number" min="0" placeholder="Montant" />
          <button @click="addTempExpense" class="btn primary">Ajouter</button>
        </div>
        <ul v-if="newExpenses.length > 0" class="temp-expenses">
          <li v-for="(exp, index) in newExpenses" :key="index">
            {{ exp.description }} : {{ formatCurrency(exp.amount) }}
            <button type="button" class="lien-retirer" @click="newExpenses.splice(index, 1)">retirer</button>
          </li>
        </ul>
        <div class="actions">
          <button @click="showExpenseForm = false" class="btn">Retour</button>
          <button @click="createNewEvent" class="btn primary" :disabled="enCours">
            {{ enCours ? 'Création…' : 'Créer' }}
          </button>
        </div>
      </div>
    </section>

    <!-- Liste des événements -->
    <section class="event-list">
      <header class="filter-bar">
        <input type="number" v-model="yearFilter" placeholder="Année" class="year-input" />
      </header>
      <p v-if="filteredEvents.length === 0" class="vide">Aucun événement.</p>
      <div class="cards">
        <div
          v-for="ev in filteredEvents"
          :key="ev.id"
          class="card"
          :class="{ active: activeEvent?.id === ev.id }"
          @click="selectEvent(ev)"
        >
          {{ ev.title }} – {{ formatDate(ev.startDate) }}
        </div>
      </div>
    </section>

    <section v-if="activeEvent" class="expenses-section">
      <div class="header-with-export">
        <h4 style="margin: 0">Détails de l'événement « {{ activeEvent.title }} »</h4>
        <ExportMenu
          :title="'Rapport Dépenses - ' + activeEvent.title"
          :subtitle="'Date : ' + formatDate(activeEvent.startDate) + (activeEvent.location ? ' | Lieu : ' + activeEvent.location : '')"
          :filename="'evenement_' + (activeEvent.id || 'depenses')"
          :headers="['Description', 'Montant (FCFA)']"
          :rows="expensesExportRows"
          :summary="expensesExportSummary"
          size="small"
        />
      </div>

      <!-- Informations : modifiables par le président, en lecture seule pour les autres -->
      <form v-if="canManage" class="edit-event" @submit.prevent="saveEventEdits">
        <label>Titre <input v-model="editEventTitle" required /></label>
        <label>Date <input v-model="editEventDate" type="date" /></label>
        <label>Lieu <input v-model="editEventLocation" /></label>
        <label class="large">Description <textarea v-model="editEventDesc" rows="2"></textarea></label>
        <div class="actions">
          <button type="button" class="btn danger" @click="supprimerEvenement">Supprimer l'événement</button>
          <button type="submit" class="btn primary">Enregistrer les modifications</button>
        </div>
      </form>
      <p v-else class="infos-event">
        <span v-if="activeEvent.location">📍 {{ activeEvent.location }}</span>
        <span v-if="activeEvent.description">{{ activeEvent.description }}</span>
      </p>

      <table class="table">
        <thead>
          <tr>
            <th>Description</th>
            <th>Montant (FCFA)</th>
            <th v-if="canManage">Actions</th>
          </tr>
        </thead>
        <tbody>
          <tr v-if="filteredExpenses.length === 0">
            <td :colspan="canManage ? 3 : 2">Aucune dépense enregistrée.</td>
          </tr>
          <tr v-for="exp in filteredExpenses" :key="exp.id">
            <template v-if="canManage && enEdition === exp.id">
              <td><input v-model="brouillon.description" /></td>
              <td><input v-model.number="brouillon.amount" type="number" min="0" /></td>
              <td class="cell-actions">
                <button type="button" class="btn primary" @click="saveExpense(exp)">Enregistrer</button>
                <button type="button" class="btn" @click="enEdition = null">Annuler</button>
              </td>
            </template>
            <template v-else>
              <td>{{ exp.description }}</td>
              <td>{{ formatCurrency(exp.amount) }}</td>
              <td v-if="canManage" class="cell-actions">
                <button type="button" class="btn" @click="modifierDepense(exp)">Modifier</button>
                <button type="button" class="btn danger" @click="removeExpense(exp)">Supprimer</button>
              </td>
            </template>
          </tr>
        </tbody>
        <tfoot>
          <tr>
            <th>Total</th>
            <th :colspan="canManage ? 2 : 1">{{ formatCurrency(totalExpensesAmt) }}</th>
          </tr>
        </tfoot>
      </table>

      <!-- Nouvelle dépense sur un événement existant -->
      <form v-if="canManage" class="add-expense" @submit.prevent="createExpense">
        <input v-model="expenseDesc" placeholder="Nouvelle dépense : description" />
        <input v-model.number="expenseAmt" type="number" min="0" placeholder="Montant" />
        <button type="submit" class="btn primary">Ajouter la dépense</button>
      </form>
    </section>
    <div v-else class="empty-state">Sélectionnez un événement</div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, watch } from 'vue'
import { useAuthStore } from '@/stores/auth'
import { useEvent, versDateHeure } from '@/composable/useEvent'
import { formatCurrency } from '@/data/financeData.js'
import ExportMenu from '@/components/ExportMenu.vue'

const { state } = useAuthStore()

const {
  events,
  activeEvent,
  expenses,
  fetchEvents,
  selectEvent,
  addExpense,
  updateExpense,
  deleteExpense,
  createEvent,
  updateEvent,
  deleteEvent,
  canManage,
} = useEvent()

// ---- Filtres et totaux ----
const yearFilter = ref('')
const filteredEvents = computed(() => {
  if (!yearFilter.value) return events.value
  return events.value.filter((ev) => new Date(ev.startDate).getFullYear() === Number(yearFilter.value))
})
const filteredExpenses = computed(() => expenses.value)
const totalExpensesAmt = computed(() =>
  (filteredExpenses.value || []).reduce((sum, exp) => sum + Number(exp.amount || 0), 0),
)

const expensesExportRows = computed(() =>
  (filteredExpenses.value || []).map((exp) => [exp.description || '', formatCurrency(exp.amount)]),
)
const expensesExportSummary = computed(() => [{ label: 'Total Dépenses', value: formatCurrency(totalExpensesAmt.value) }])

const formatDate = (dateStr) => (dateStr ? new Date(dateStr).toLocaleDateString('fr-FR') : '')

onMounted(fetchEvents)

// ---- Création (2 étapes) ----
const newEventTitle = ref('')
const newEventDate = ref('')
const newEventDesc = ref('')
const newEventLocation = ref('')
const showExpenseForm = ref(false)
const newExpenses = ref([]) // dépenses saisies avant l'enregistrement de l'événement
const newExpenseDesc = ref('')
const newExpenseAmt = ref(null)
const enCours = ref(false)

const passerAuxDepenses = () => {
  if (!newEventTitle.value.trim()) {
    alert("Le titre de l'événement est obligatoire.")
    return
  }
  showExpenseForm.value = true
}

const addTempExpense = () => {
  if (!newExpenseDesc.value.trim() || !(newExpenseAmt.value > 0)) return
  newExpenses.value.push({ description: newExpenseDesc.value.trim(), amount: newExpenseAmt.value })
  newExpenseDesc.value = ''
  newExpenseAmt.value = null
}

const createNewEvent = async () => {
  if (!newEventTitle.value.trim()) return
  enCours.value = true
  try {
    const created = await createEvent({
      title: newEventTitle.value.trim(),
      startDate: versDateHeure(newEventDate.value) ?? new Date().toISOString().slice(0, 19),
      description: newEventDesc.value,
      location: newEventLocation.value,
      groupeId: Number(state.activeGroupeId || state.user?.groupeIds?.[0] || 1),
    })
    if (!created) return // l'erreur a déjà été affichée

    for (const exp of newExpenses.value) {
      await addExpense({ description: exp.description, amount: Number(exp.amount) }, created.id)
    }
    await selectEvent(created)

    newEventTitle.value = ''
    newEventDate.value = ''
    newEventDesc.value = ''
    newEventLocation.value = ''
    newExpenses.value = []
    showExpenseForm.value = false
  } finally {
    enCours.value = false
  }
}

// ---- Modification / suppression de l'événement sélectionné ----
const editEventTitle = ref('')
const editEventDate = ref('')
const editEventDesc = ref('')
const editEventLocation = ref('')

watch(activeEvent, (ev) => {
  enEdition.value = null
  if (ev) {
    editEventTitle.value = ev.title || ''
    editEventDate.value = ev.startDate ? ev.startDate.slice(0, 10) : ''
    editEventDesc.value = ev.description || ''
    editEventLocation.value = ev.location || ''
  }
})

const saveEventEdits = async () => {
  if (!activeEvent.value || !editEventTitle.value.trim()) return
  const ok = await updateEvent(activeEvent.value.id, {
    title: editEventTitle.value.trim(),
    startDate: versDateHeure(editEventDate.value) ?? activeEvent.value.startDate,
    description: editEventDesc.value,
    location: editEventLocation.value,
  })
  if (ok) alert('Événement mis à jour.')
}

const supprimerEvenement = async () => {
  if (!activeEvent.value) return
  if (!confirm(`Supprimer l'événement « ${activeEvent.value.title} » et toutes ses dépenses ?`)) return
  await deleteEvent(activeEvent.value.id)
}

// ---- Dépenses d'un événement existant ----
const expenseDesc = ref('')
const expenseAmt = ref(null)

const createExpense = async () => {
  if (!expenseDesc.value.trim() || !(expenseAmt.value > 0)) {
    alert('Indiquez une description et un montant supérieur à zéro.')
    return
  }
  const created = await addExpense({ description: expenseDesc.value.trim(), amount: Number(expenseAmt.value) })
  if (created) {
    expenseDesc.value = ''
    expenseAmt.value = null
  }
}

const enEdition = ref(null) // id de la dépense en cours de modification
const brouillon = ref({ description: '', amount: 0 })

const modifierDepense = (exp) => {
  brouillon.value = { description: exp.description, amount: Number(exp.amount) }
  enEdition.value = exp.id
}

const saveExpense = async (exp) => {
  const ok = await updateExpense(exp.id, {
    description: brouillon.value.description,
    amount: Number(brouillon.value.amount),
    date: exp.date,
  })
  if (ok) enEdition.value = null
}

const removeExpense = async (exp) => {
  if (!confirm(`Supprimer la dépense « ${exp.description} » ?`)) return
  await deleteExpense(exp.id)
}
</script>

<style scoped>
.event-page {
  display: flex;
  flex-direction: column;
  gap: 24px;
  padding: 16px;
}
.event-list,
.event-editor,
.expenses-section {
  background: #fff;
  border-radius: var(--radius);
  border: 1px solid #ddd;
  padding: 16px;
}
.cards {
  display: flex;
  flex-direction: column;
  gap: 8px;
  margin-top: 12px;
}
.card {
  padding: 8px 12px;
  cursor: pointer;
  transition: background 0.2s;
}
.card.active {
  background: var(--primary);
  color: #fff;
}
.filter-bar {
  display: flex;
  justify-content: flex-end;
}
.year-input {
  width: 80px;
  padding: 4px;
}
.table {
  width: 100%;
  border-collapse: collapse;
  margin-top: 12px;
}
.table th,
.table td {
  border: 1px solid #eee;
  padding: 6px;
}
.add-expense {
  display: flex;
  gap: 8px;
  margin-top: 12px;
}
.btn {
  padding: 6px 12px;
  border: none;
  border-radius: 4px;
}
.btn.primary {
  background: var(--primary-dark);
  color: #fff;
  transition: all 0.3s ease
}
.btn.primary:hover{
  background-color:black;
}
.btn.danger {
  background: #d9534f;
  color: #fff;
}
.empty-state {
  grid-column: 1 / -1;
  text-align: center;
  color: #666;
  padding: 40px 0;
}
.temp-expenses {
  margin-top: 10px;
  list-style: disc;
  padding-left: 20px;
  font-size: 0.9em;
  color: #555;
}
.event-editor input,
.event-editor textarea,
.edit-event input,
.edit-event textarea {
  width: 100%;
  padding: 6px;
  margin: 4px 0;
  border: 1px solid #cbd5e1;
  border-radius: 4px;
  font-family: inherit;
}
.edit-event {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(180px, 1fr));
  gap: 8px;
  margin: 12px 0;
}
.edit-event label {
  display: flex;
  flex-direction: column;
  font-size: 0.85rem;
  font-weight: 600;
}
.edit-event .large {
  grid-column: 1 / -1;
}
.actions {
  grid-column: 1 / -1;
  display: flex;
  justify-content: flex-end;
  gap: 8px;
  flex-wrap: wrap;
  margin-top: 8px;
}
.cell-actions {
  display: flex;
  gap: 6px;
  justify-content: center;
  flex-wrap: wrap;
}
.table td input {
  width: 100%;
  padding: 4px;
}
.infos-event {
  display: flex;
  flex-direction: column;
  gap: 4px;
  margin: 10px 0;
  color: #475569;
}
.lien-retirer {
  border: none;
  background: none;
  color: #b91c1c;
  cursor: pointer;
  text-decoration: underline;
  font-size: 0.8rem;
  margin-left: 6px;
}
.vide {
  color: #64748b;
  font-style: italic;
}
.btn:disabled {
  opacity: 0.6;
  cursor: wait;
}
</style>
