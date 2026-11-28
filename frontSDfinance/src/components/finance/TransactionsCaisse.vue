<template>
  <!-- Solde global -->
  <div class="solde-zone">
    <h3>Gestion des transactions</h3>
    <div class="containerSolde">
      <div class="entree">
        <h4>Entrées</h4>
        <p class="montant" id="montantEntree">{{ formatCurrency(totalEntrees) }}</p>
      </div>
      <div class="sorties">
        <h4>Sorties</h4>
        <p class="montant" id="montantSorties">{{ formatCurrency(totalSorties) }}</p>
      </div>
    </div>
  </div>

  <!-- Transactions -->
  <div class="transaction">
    <!-- Formulaire ajout -->
    <div class="AjoutTrans" v-if="canManageFinance">
      <h4>Ajouter une transaction</h4>
      <form id="form-transaction" @submit.prevent="ajouterTransaction">
        <label for="desc">Type de transaction</label>
        <select id="desc" v-model="newTrans.description">
          <option value="" disabled>Sélectionner (depot/retrait)</option>
          <option value="depot">Dépôt (Entrée)</option>
          <option value="retrait">Retrait (Sortie)</option>
        </select>
        <label for="montant">Montant</label>
        <input type="number" id="montant" v-model="newTrans.montant" placeholder="Montant" />
        <label for="motif">Motif</label>
        <select id="motif" v-model="newTrans.motif">
          <option value="" disabled>Sélectionner un motif</option>
          <option v-for="m in motifs" :key="m.value" :value="m.value">{{ m.label }}</option>
        </select>
        <label for="date">Date</label>
        <input type="date" id="date" v-model="newTrans.date" />
        <div class="pourAjout">
          <button class="btn" id="soumission" type="submit">Ajouter</button>
        </div>
      </form>
    </div>

    <!-- Liste transactions -->
    <div class="AfficTrans">
      <div class="header-with-export">
        <h4>Liste des transactions</h4>
        <ExportMenu
          title="Rapport des Transactions Financières"
          filename="transactions_financieres"
          :headers="['Description', 'Montant', 'Motif', 'Date']"
          :rows="exportRows"
          :summary="exportSummary"
          size="small"
        />
      </div>
      <table class="table">
        <thead>
          <tr>
            <th>Description</th>
            <th>Montant</th>
            <th>Motif</th>
            <th>Date</th>
          </tr>
        </thead>
        <tbody class="tbBody">
          <tr v-if="chargement">
            <td colspan="4">Chargement…</td>
          </tr>
          <tr v-else-if="transactions.length === 0">
            <td colspan="4">Aucune transaction enregistrée</td>
          </tr>
          <tr v-for="t in transactions" :key="t.id">
            <td>{{ t.description }}</td>
            <td>{{ formatCurrency(t.montant) }}</td>
            <td>{{ motifLabel(t.motif) }}</td>
            <td>{{ t.date }}</td>
          </tr>
        </tbody>
      </table>
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import ExportMenu from '@/components/ExportMenu.vue'
import { formatCurrency } from '@/data/financeData.js'
import { useFinanceContext, motifLabel } from './financeContext'

defineProps({ canManageFinance: { type: Boolean, default: false } })

const { transactions, newTrans, totalEntrees, totalSorties, ajouterTransaction, chargement } = useFinanceContext()

// Valeurs enregistrées en base : ne pas les renommer sans migrer les données existantes
const motifs = [
  { value: 'FACTURES', label: 'sortie_factures' },
  { value: 'CONSTRUCTION', label: 'sortie_constructions' },
  { value: 'RECEPTION', label: 'sortie_réception' },
  { value: 'TRANSPORT_DES_MEMBRES', label: 'sortie_transport_des_membres' },
  { value: 'TAXI', label: 'sortie_taxi' },
  { value: 'SOUTIEN_DES_PASTEURS', label: 'sortie_soutien_des_pasteurs' },
  { value: 'ASSISTANCE', label: 'sortie_assistance' },
  { value: 'ACHAT_ET_DU_MATERIEL_ENTRETIEN', label: 'sortie_Achat_et_entretien_du_matériel' },
  { value: 'SECRETARIAT', label: 'sortie_secrétariat' },
  { value: 'TRVAUX_DIVERS', label: 'sortie_travaux_divers' },
  { value: 'EMPRUNT', label: 'sortie_emprunt' },
  { value: 'REMPBOURSEMENT', label: 'entree_remboursement' },
  { value: 'OFFRANDES', label: 'entree_offrandes' },
  { value: 'DIMES', label: 'entree_dîmes' },
  { value: 'ACTIONS_DE_GRACE', label: 'entree_actions_de_grâces' },
  { value: 'VOEUX', label: 'entree_vœux' },
  { value: 'DONS_VOLONTAIRES', label: 'entree_dons_volontaires' },
  { value: 'CONSECRATION', label: 'entree_offrandes_de_consécration' },
  { value: 'PENTECOTE', label: 'entree_collecte_Pentecôte' },
  { value: 'PAQUE', label: 'entree_collecte_Pâques' },
  { value: 'RECOLTE', label: 'entree_collecte_Récoltes' },
  { value: 'EVANGELISATION', label: 'entree_collecte_Évangélisation' },
]

const exportRows = computed(() =>
  (transactions.value || []).map((t) => [t.description || '', formatCurrency(t.montant), motifLabel(t.motif), t.date || '']),
)

const exportSummary = computed(() => [
  { label: 'Total Entrées', value: formatCurrency(totalEntrees.value) },
  { label: 'Total Sorties', value: formatCurrency(totalSorties.value) },
])
</script>

<style scoped src="./finance.css"></style>
