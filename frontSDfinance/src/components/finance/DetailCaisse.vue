<template>
  <div class="detail">
    <h4 id="titreCaisse">{{ caisseSelectionnee.nom }}</h4>

    <div class="detail1">
      <div class="AfficTrans">
        <div class="header-with-export">
          <h4 v-if="estCaisseEglise" style="margin: 0">
            {{ estMembre ? 'Historique de mes Dîmes et Actions de grâce' : 'Liste des transactions' }}
          </h4>
          <h4 v-else style="margin: 0">
            {{ estMembre ? 'Mon historique personnel' : 'Liste des entrées' }}
          </h4>
          <ExportMenu
            :title="'Rapport - Caisse ' + (caisseSelectionnee?.nom || 'Financière')"
            :subtitle="'Filtre actif : ' + (filtreActif || anneeFiltre || 'Tous')"
            :filename="'caisse_' + (caisseSelectionnee?.id || 'export')"
            :headers="exportHeaders"
            :rows="exportRows"
            :summary="exportSummary"
            size="small"
          />
        </div>

        <div class="filtres" v-if="estCaisseEglise && currentRole !== 'PRESIDENT'">
          <template v-for="filtre in filtresPaiement" :key="filtre.value">
            <button
              v-if="!estMembre || filtre.value !== 'offrande'"
              class="filtre-btn"
              :class="{ actif: filtreActif === filtre.value }"
              type="button"
              @click="filtreActif = filtre.value"
            >
              {{ filtre.label }}
            </button>
          </template>
        </div>
        <div class="filtres" v-else>
          <input v-model="anneeFiltre" type="text" inputmode="numeric" placeholder="Saisir une année" class="input-annee" />
        </div>

        <!-- Vue gestionnaire : nom (et groupe pour LEADER / COLLABORATOR) -->
        <table class="table" v-if="!estMembre">
          <thead>
            <tr>
              <th>Nom</th>
              <th v-if="afficheGroupe">Groupe</th>
              <th>Date</th>
              <th>Montant</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="ligne in lignes" :key="ligne.id">
              <td>{{ ligne.nom }}</td>
              <td v-if="afficheGroupe">{{ getGroupeLabel(ligne.groupeId || ligne.groupe) }}</td>
              <td>{{ ligne.date }}</td>
              <td>{{ formatCurrency(ligne.montant) }}</td>
            </tr>
          </tbody>
          <tfoot v-if="!estCaisseEglise">
            <tr>
              <td :colspan="afficheGroupe ? 3 : 2">Total</td>
              <td>{{ formatCurrency(totalCaisseComplet) }}</td>
            </tr>
          </tfoot>
        </table>

        <!-- Vue MEMBRE : uniquement ses propres opérations -->
        <table class="table" v-else>
          <thead>
            <tr>
              <th>Date</th>
              <th>Montant</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="ligne in lignes" :key="ligne.id">
              <td>{{ ligne.date }}</td>
              <td>{{ formatCurrency(ligne.montant) }}</td>
            </tr>
          </tbody>
          <tfoot>
            <tr>
              <td colspan="1">Total</td>
              <td>{{ formatCurrency(totalCaisseComplet) }}</td>
            </tr>
          </tfoot>
        </table>
      </div>

      <div class="AjoutTrans" v-if="canManageFinance && estCaisseEglise">
        <form @submit.prevent="ajouterPaiement">
          <h4>Ajouter un paiement</h4>
          <MembreNomInput v-model="newPaiement.nom" />
          <input type="number" v-model="newPaiement.montant" placeholder="Montant" />
          <label for="typePaiement">Type</label>
          <select id="typePaiement" v-model="newPaiement.type">
            <option value="dime">Dime</option>
            <option value="offrande">Offrande</option>
            <option value="action de grace">Action de grâce</option>
          </select>
          <input type="date" v-model="newPaiement.date" />
          <div class="pourAjout">
            <button class="btn" type="submit">Ajouter</button>
          </div>
        </form>
      </div>

      <div class="AjoutTrans" v-else-if="canManageFinance">
        <form @submit.prevent="ajouterAutreCaisse">
          <h4>Ajouter une entrée</h4>
          <MembreNomInput v-model="newAutreCaisse.nom" />
          <input type="number" v-model="newAutreCaisse.montant" placeholder="Montant" />
          <input type="date" v-model="newAutreCaisse.date" />
          <div class="pourAjout">
            <button class="btn" type="submit">Ajouter</button>
          </div>
        </form>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import ExportMenu from '@/components/ExportMenu.vue'
import MembreNomInput from './MembreNomInput.vue'
import { formatCurrency, getGroupeLabel } from '@/data/financeData.js'
import { useFinanceContext } from './financeContext'

defineProps({ canManageFinance: { type: Boolean, default: false } })

const {
  caisseSelectionnee,
  filtresPaiement,
  filtreActif,
  anneeFiltre,
  newPaiement,
  newAutreCaisse,
  ajouterPaiement,
  ajouterAutreCaisse,
  paiementsFiltres,
  autresCaissesFiltres,
  totalAutresCaisses,
  totalCaisseComplet,
  currentRole,
} = useFinanceContext()

const estMembre = computed(() => currentRole.value === 'MEMBRE')
const estCaisseEglise = computed(() => caisseSelectionnee.value?.id === 'offrandes')
const afficheGroupe = computed(() => ['LEADER', 'COLLABORATOR'].includes(currentRole.value))

/** Paiements puis entrées de la caisse sélectionnée, affichés dans un même tableau. */
const lignes = computed(() => [...(paiementsFiltres.value || []), ...(autresCaissesFiltres.value || [])])

const exportHeaders = computed(() => {
  if (estMembre.value) return ['Date', 'Montant']
  if (afficheGroupe.value) return ['Nom', 'Groupe', 'Date', 'Montant']
  return ['Nom', 'Date', 'Montant']
})

const exportRows = computed(() =>
  lignes.value.map((l) => {
    if (estMembre.value) return [l.date || '', formatCurrency(l.montant)]
    if (afficheGroupe.value) return [l.nom || '', getGroupeLabel(l.groupeId || l.groupe), l.date || '', formatCurrency(l.montant)]
    return [l.nom || '', l.date || '', formatCurrency(l.montant)]
  }),
)

const exportSummary = computed(() => [
  {
    label: 'Total ' + (caisseSelectionnee.value?.nom || 'Caisse'),
    value: formatCurrency(estCaisseEglise.value ? totalCaisseComplet.value : totalCaisseComplet.value || totalAutresCaisses.value),
  },
])
</script>

<style scoped src="./finance.css"></style>
