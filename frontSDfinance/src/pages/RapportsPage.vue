<template>
  <main class="rapports">
    <header class="rapports-header">
      <div>
        <h2>Rapports financiers mensuels</h2>
        <p class="aide">
          Un rapport PDF est généré automatiquement le 1<sup>er</sup> de chaque mois pour le mois écoulé, puis envoyé
          par e-mail à tous les leaders qui ont renseigné leur adresse.
        </p>
      </div>
      <form class="generer" @submit.prevent="generer">
        <label for="periode">Mois</label>
        <input id="periode" v-model="periode" type="month" :max="moisCourant" required />
        <button class="btn" type="submit" :disabled="generation">
          {{ generation ? 'Génération…' : existeDeja ? 'Régénérer et renvoyer' : 'Générer et envoyer' }}
        </button>
      </form>
    </header>

    <p v-if="message" :class="['bandeau', message.type]">{{ message.texte }}</p>

    <table class="table">
      <thead>
        <tr>
          <th>Mois</th>
          <th>Entrées</th>
          <th>Sorties</th>
          <th>Solde</th>
          <th>Opérations</th>
          <th>Envoi</th>
          <th>PDF</th>
        </tr>
      </thead>
      <tbody>
        <tr v-if="chargement">
          <td colspan="7">Chargement…</td>
        </tr>
        <tr v-else-if="rapports.length === 0">
          <td colspan="7">Aucun rapport pour le moment.</td>
        </tr>
        <tr v-for="r in rapports" :key="r.id">
          <td>
            <strong>{{ moisLabel(r.periode) }}</strong>
            <small class="genere">généré le {{ new Date(r.generatedAt).toLocaleString('fr-FR') }}</small>
          </td>
          <td>{{ formatCurrency(r.totalEntrees) }}</td>
          <td>{{ formatCurrency(r.totalSorties) }}</td>
          <td :class="{ negatif: r.totalEntrees - r.totalSorties < 0 }">
            {{ formatCurrency(r.totalEntrees - r.totalSorties) }}
          </td>
          <td>{{ r.nombreOperations }}</td>
          <td>
            <span :class="['statut', r.statutEnvoi]" :title="r.erreur || r.destinataires || ''">
              {{ statutLabel[r.statutEnvoi] || r.statutEnvoi }}
            </span>
            <small v-if="r.statutEnvoi === 'ENVOYE'" class="detail">{{ r.destinataires }}</small>
            <small v-else-if="r.erreur" class="detail erreur">{{ r.erreur }}</small>
          </td>
          <td>
            <button class="btn btn-small" type="button" @click="telecharger(r)">Télécharger</button>
          </td>
        </tr>
      </tbody>
    </table>
  </main>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { apiGet, apiPost, downloadFile } from '@/services/api'
import { formatCurrency } from '@/data/financeData.js'

const rapports = ref([])
const chargement = ref(false)
const generation = ref(false)
const message = ref(null)

const pad = (n) => String(n).padStart(2, '0')
const maintenant = new Date()
const moisCourant = `${maintenant.getFullYear()}-${pad(maintenant.getMonth() + 1)}`
const moisPrecedent = (() => {
  const d = new Date(maintenant.getFullYear(), maintenant.getMonth() - 1, 1)
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}`
})()
const periode = ref(moisPrecedent)

const existeDeja = computed(() => rapports.value.some((r) => r.periode === periode.value))

const statutLabel = {
  ENVOYE: '✅ Envoyé',
  AUCUN_DESTINATAIRE: '⚠️ Aucun destinataire',
  ECHEC_ENVOI: '❌ Échec de l’envoi',
}

const moisLabel = (p) => {
  const [a, m] = p.split('-').map(Number)
  const s = new Date(a, m - 1, 1).toLocaleDateString('fr-FR', { month: 'long', year: 'numeric' })
  return s.charAt(0).toUpperCase() + s.slice(1)
}

const charger = async () => {
  chargement.value = true
  try {
    rapports.value = await apiGet('/api/finance/reports')
  } catch (err) {
    message.value = { type: 'erreur', texte: err.message }
  } finally {
    chargement.value = false
  }
}

const generer = async () => {
  generation.value = true
  message.value = null
  try {
    const r = await apiPost('/api/finance/reports', undefined, { periode: periode.value })
    const texte = {
      ENVOYE: `Rapport de ${moisLabel(r.periode).toLowerCase()} envoyé à : ${r.destinataires}.`,
      AUCUN_DESTINATAIRE: `Rapport de ${moisLabel(r.periode).toLowerCase()} généré, mais aucun leader n'a d'adresse e-mail : il n'a été envoyé à personne.`,
      ECHEC_ENVOI: `Rapport généré, mais l'envoi a échoué : ${r.erreur}`,
    }[r.statutEnvoi]
    message.value = { type: r.statutEnvoi === 'ENVOYE' ? 'succes' : 'attention', texte }
    await charger()
  } catch (err) {
    message.value = { type: 'erreur', texte: err.message }
  } finally {
    generation.value = false
  }
}

const telecharger = async (r) => {
  try {
    await downloadFile(`/api/finance/reports/${r.id}/pdf`, `rapport-financier-${r.periode}.pdf`)
  } catch (err) {
    message.value = { type: 'erreur', texte: err.message }
  }
}

onMounted(charger)
</script>

<style scoped>
.rapports {
  margin: 10px auto;
  padding: 18px;
  width: 100%;
  max-width: 980px;
  background: var(--primary);
  border-radius: var(--radius);
  box-shadow: 0 6px 18px rgba(0, 0, 0, 0.12);
  color: white;
}

.rapports-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-end;
  gap: 16px;
  flex-wrap: wrap;
  margin-bottom: 14px;
}

.rapports-header h2 {
  margin: 0 0 4px;
}

.aide {
  margin: 0;
  max-width: 520px;
  font-size: 0.85rem;
  opacity: 0.9;
}

.generer {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}

.generer label {
  font-weight: 600;
  font-size: 0.85rem;
}

.generer input {
  padding: 6px 8px;
  border-radius: var(--radius);
  border: 1px solid #cbd5e1;
  font-family: 'Poppins', sans-serif;
}

.btn {
  border: none;
  padding: 8px 16px;
  color: aliceblue;
  background-color: var(--primary-dark);
  cursor: pointer;
  border-radius: var(--radius);
  font-family: 'Poppins', sans-serif;
  font-weight: 600;
  transition: all 0.3s;
}

.btn:hover:not(:disabled) {
  background-color: black;
}

.btn:disabled {
  opacity: 0.6;
  cursor: wait;
}

.btn-small {
  padding: 4px 10px;
  font-size: 0.8rem;
}

.bandeau {
  border-radius: var(--radius);
  padding: 8px 12px;
  font-weight: 600;
  margin-bottom: 12px;
}

.bandeau.succes {
  background: #dcfce7;
  color: #14532d;
}

.bandeau.attention {
  background: #fef3c7;
  color: #78350f;
}

.bandeau.erreur {
  background: #fee2e2;
  color: #991b1b;
}

.table {
  width: 100%;
  background: white;
  color: black;
  border-collapse: collapse;
}

th,
td {
  border: 1px solid black;
  padding: 8px;
  text-align: center;
  font-size: 0.85rem;
  vertical-align: middle;
}

th {
  background-color: rgb(148, 74, 74);
  color: white;
}

.genere,
.detail {
  display: block;
  font-size: 0.72rem;
  color: #64748b;
  margin-top: 2px;
  word-break: break-word;
}

.detail.erreur {
  color: #b91c1c;
}

.negatif {
  color: #b91c1c;
  font-weight: 600;
}

.statut {
  font-weight: 600;
  white-space: nowrap;
}

@media (max-width: 768px) {
  .rapports {
    padding: 10px;
    overflow-x: auto;
  }

  th,
  td {
    padding: 4px;
    font-size: 0.75rem;
  }
}
</style>
