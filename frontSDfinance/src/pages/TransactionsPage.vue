<template>
  <!-- Page gestion des transactions + caisses (style gestionTransactions.html) -->
  <section class="gestion-transactions">
    <!-- Solde global -->
    <div class="solde-zone" v-if="currentRole !== 'MEMBRE'">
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
    <div class="transaction" v-if="currentRole !== 'MEMBRE'">
      <!-- Formulaire ajout -->
      <div class="AjoutTrans" v-if="canManageFinance">
        <h4>Ajouter une transaction</h4>
        <form id="form-transaction" @submit.prevent="ajouterTransaction">
          <label for="nature">Nature</label>
          <select id="nature" v-model="newTrans.nature" required>
            <option value="" disabled>Sélectionner la nature</option>
            <option value="Dépot">Dépot</option>
            <option value="Retrait">Retrait</option>
          </select>

          <!-- Liste déroulante des caisses de destination dès que Dépot ou Retrait est choisi -->
          <div v-if="newTrans.nature === 'Dépot' || newTrans.nature === 'Retrait'">
            <label for="caisseDest">Caisse destination</label>
            <select id="caisseDest" v-model="newTrans.caisseDestination" required>
              <option value="" disabled>Sélectionner une caisse</option>
              <option v-for="caisse in caissesDisponibles" :key="caisse.id" :value="caisse.id">
                {{ caisse.nom }}
              </option>
            </select>
          </div>

          <label for="montant">Montant</label>
          <input type="number" id="montant" v-model="newTrans.montant" placeholder="montant" required />

          <label for="motif">Motif</label>
          <select id="motif" v-model="newTrans.motif">
          <option value="FACTURES">sortie factures</option>
          <option value="CONSTRUCTION">sortie constructions</option>
          <option value="RECEPTION">sortie réception</option>
          <option value="TRANSPORT_DES_MEMBRES">sortie transport des membres</option>
          <option value="TAXI">sortie_taxi</option>
          <option value="SOUTIEN_DES_PASTEURS">sorie soutien des pasteurs </option>
          <option value="ASSISTANCE">sortie assistance </option>
          <option value="ACHAT_ET_DU_MATERIEL_ENTRETIEN">sortie Achat et entretien du matériel </option>
          <option value="SECRETARIAT">sortie secrétariat</option>
          <option value="TRVAUX_DIVERS">sortie travaux divers</option>
          <option value="EMPRUNT">sortie emprunt</option>
          <option value="REMPBOURSEMENT">entree remboursement</option>
          <option value="OFFRANDES">entree offrandes</option>
          <option value="DIMES">entree dîmes</option>
          <option value="ACTIONS_DE_GRACE">entree actions de grâces </option>
          <option value="VOEUX">entree vœux</option>
          <option value="DONS_VOLONTAIRES">entree dons volontaires</option>
          <option value="CONSECRATION">entree offrandes de consécration</option>
          <option value="PENTECOTE">entree collecte Pentecôte </option>
          <option value="PAQUE">entree collecte Pâques</option>
          <option value="RECOLTE">entree collecte Récoltes </option>
          <option value="EVANGELISATION">entree collecte Évangélisation</option>
        </select>

          <!-- Liste déroulante des caisses pour "entree remboursement" ou "sortie emprunt" -->
          <div v-if="newTrans.motif === 'REMPBOURSEMENT'">
            <label for="caisseMotifRemb">Caisse destinatrice du remboursement</label>
            <select id="caisseMotifRemb" v-model="newTrans.caisseDestination" required>
              <option value="" disabled>Sélectionner la caisse destinatrice</option>
              <option v-for="caisse in caissesDisponibles" :key="caisse.id" :value="caisse.id">
                {{ caisse.nom }}
              </option>
            </select>
          </div>
          <div v-else-if="newTrans.motif === 'EMPRUNT'">
            <label for="caisseMotifEmp">Caisse de provenance de l'argent</label>
            <select id="caisseMotifEmp" v-model="newTrans.caisseDestination" required>
              <option value="" disabled>Sélectionner la caisse de provenance</option>
              <option v-for="caisse in caissesDisponibles" :key="caisse.id" :value="caisse.id">
                {{ caisse.nom }}
              </option>
            </select>
          </div>

          <label for="date">Date</label>
          <input type="date" id="date" v-model="newTrans.date" />

          <!-- Espace de saisie pour Description -->
          <label for="desc">Description</label>
          <input type="text" id="desc" v-model="newTrans.description" placeholder="Description de la transaction (au besoin)" />

          <div class="pourAjout">
            <button class="btn" id="soumission" type="submit">Ajouter</button>
          </div>
        </form>
      </div>

      <!-- Liste transactions -->
      <div class="AfficTrans">
        <div class="trans-header">
          <h4>Liste des transactions</h4>
          <!-- Filtres dynamiques sur les transactions -->
          <div class="trans-filtres-zone">
            <div class="filtre-select-wrapper">
              <label for="filtreCritere" class="filtre-inline-label">Filtrer par :</label>
              <select id="filtreCritere" v-model="filtreCritere" class="filtre-critere-select">
                <option value="tous">Tous (Aucun filtre)</option>
                <option value="nom">Par noms</option>
                <option value="annee">Par année</option>
                <option value="motif">Par motif</option>
                <option value="mois">Par mois</option>
                <option value="semaine">Par semaine</option>
                <option value="nature">Par nature</option>
              </select>
            </div>

            <div class="filtre-valeur-wrapper" v-if="filtreCritere !== 'tous'">
              <!-- Valeur selon le filtre choisi -->
              <input
                v-if="filtreCritere === 'nom'"
                type="text"
                v-model="filtreValeur"
                placeholder="Entrer le nom de référence..."
                class="filtre-valeur-input"
              />
              <input
                v-else-if="filtreCritere === 'annee'"
                type="number"
                v-model="filtreValeur"
                placeholder="Ex: 2026"
                class="filtre-valeur-input"
              />
              <select
                v-else-if="filtreCritere === 'motif'"
                v-model="filtreValeur"
                class="filtre-valeur-input"
              >
                <option value="">Sélectionner un motif</option>
                <option value="FACTURES">sortie_factures</option>
                <option value="CONSTRUCTION">sortie_constructions</option>
                <option value="RECEPTION">sortie_réception</option>
                <option value="TRANSPORT_DES_MEMBRES">sortie_transport_des_membres</option>
                <option value="TAXI">sortie_taxi</option>
                <option value="SOUTIEN_DES_PASTEURS">sorie_soutien_des_pasteurs </option>
                <option value="ASSISTANCE">sortie_assistance </option>
                <option value="ACHAT_ET_DU_MATERIEL_ENTRETIEN">sortie_Achat_et_entretien_du_matériel </option>
                <option value="SECRETARIAT">sortie_secrétariat</option>
                <option value="TRVAUX_DIVERS">sortie_travaux_divers</option>
                <option value="EMPRUNT">sortie_emprunt</option>
                <option value="REMPBOURSEMENT">entree_remboursement</option>
                <option value="OFFRANDES">entree_offrandes</option>
                <option value="DIMES">entree_dîmes</option>
                <option value="ACTIONS_DE_GRACE">entree_actions_de_grâces </option>
                <option value="VOEUX">entree_vœux</option>
                <option value="DONS_VOLONTAIRES">entree_dons_volontaires</option>
                <option value="CONSECRATION">entree_offrandes_de_consécration</option>
                <option value="PENTECOTE">entree_collecte_Pentecôte </option>
                <option value="PAQUE">entree_collecte_Pâques</option>
                <option value="RECOLTE">entree_collecte_Récoltes </option>
                <option value="EVANGELISATION">entree_collecte_Évangélisation</option>
              </select>
              <input
                v-else-if="filtreCritere === 'mois'"
                type="month"
                v-model="filtreValeur"
                class="filtre-valeur-input"
              />
              <input
                v-else-if="filtreCritere === 'semaine'"
                type="week"
                v-model="filtreValeur"
                class="filtre-valeur-input"
              />
              <select
                v-else-if="filtreCritere === 'nature'"
                v-model="filtreValeur"
                class="filtre-valeur-input"
              >
                <option value="">Sélectionner la nature</option>
                <option value="depot">Dépot</option>
                <option value="retrait">Retrait</option>
              </select>

              <button
                v-if="filtreValeur"
                type="button"
                class="btn-reset-filtre"
                @click="filtreValeur = ''"
                title="Effacer la valeur"
              >
                ✕
              </button>
            </div>
          </div>
        </div>

        <table class="table">
          <thead>
            <tr>
              <th>Nature</th>
              <th>Montant</th>
              <th>Motif</th>
              <th>Date</th>
              <th>Description</th>
            </tr>
          </thead>
          <tbody class="tbBody">
            <tr v-if="isLoading">
              <td colspan="5">Chargement…</td>
            </tr>
            <tr v-else-if="transactionsFiltrees.length === 0">
              <td colspan="5">Aucune transaction trouvée</td>
            </tr>
            <tr v-for="t in transactionsFiltrees" :key="t.id">
              <td>{{ t.nature || t.description }}</td>
              <td>{{ formatCurrency(t.montant) }}</td>
              <td>{{ t.motif || '-' }}</td>
              <td>{{ t.date }}</td>
              <td>{{ t.descriptionDetaillee || t.description || '-' }}</td>
            </tr>
          </tbody>
        </table>
      </div>
    </div>

    <!-- Gestion des caisses -->
    <div class="gestion-caisses">
      <div>
        <h3>Gestion des caisses</h3>
        <ul class="cards-caisses">
          <li
            v-for="caisse in caisses.filter(c => c.id !== 'specifique')"
            :key="caisse.id"
            class="card-caisse"
             :class="{ active: caisseSelectionnee && caisseSelectionnee.id === caisse.id }"
            @click.stop="selectionnerCaisse(caisse)"
          >
            <h4>{{ caisse.nom }}</h4>
            <p>{{ caisse.solde }}</p>
          </li>
        </ul>
      </div>

      <!-- Détail caisse sélectionnée -->
      <div class="detail" v-if="caisseSelectionnee">
        <h4 id="titreCaisse">{{ caisseSelectionnee.nom }}</h4>

        <div class="detail1">
          <div class="AfficTrans">
            <h4 v-if="caisseSelectionnee && caisseSelectionnee.id === 'offrandes'">
              {{ currentRole === 'MEMBRE' ? 'Historique de mes Dîmes et Actions de grâce' : 'Liste des transactions' }}
            </h4>
            <h4 v-else>
              {{ currentRole === 'MEMBRE' ? 'Mon historique personnel' : 'Liste des entrées' }}
            </h4>
            <div class="filtres" v-if="caisseSelectionnee && caisseSelectionnee.id === 'offrandes' && currentRole !== 'PRESIDENT'">
              <template v-for="filtre in filtresPaiement" :key="filtre.value">
                <button
                  v-if="currentRole !== 'MEMBRE' || filtre.value !== 'offrande'"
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
              <input
                v-model="anneeFiltre"
                type="text"
                inputmode="numeric"
                placeholder="Saisir une année"
                class="input-annee"
              />
            </div>
            <table class="table" v-if="currentRole !== 'MEMBRE'">
  <thead>
    <tr>
      <th v-if="currentRole !== 'MEMBRE'">Nom</th>
      <th v-if="currentRole !== 'MEMBRE' && (currentRole === 'LEADER' || currentRole === 'COLLABORATOR')">Groupe</th>
      <th>Date</th>
      <th>Montant</th>
    </tr>
  </thead>
  <tbody>
    <tr v-for="p in paiementsFiltres" :key="p.id">
      <td v-if="currentRole !== 'MEMBRE'">{{ p.nom }}</td>
      <td v-if="currentRole !== 'MEMBRE' && (currentRole === 'LEADER' || currentRole === 'COLLABORATOR')">{{ getGroupeLabel(p.groupeId || p.groupe) }}</td>
      <td>{{ p.date }}</td>
      <td>{{ formatCurrency(p.montant) }}</td>
    </tr>
    <tr v-for="item in autresCaissesFiltres" :key="item.id">
      <td v-if="currentRole !== 'MEMBRE'">{{ item.nom }}</td>
      <td v-if="currentRole !== 'MEMBRE' && (currentRole === 'LEADER' || currentRole === 'COLLABORATOR')">{{ getGroupeLabel(item.groupeId || item.groupe) }}</td>
      <td>{{ item.date }}</td>
      <td>{{ formatCurrency(item.montant) }}</td>
    </tr>
  </tbody>
  <tfoot v-if="caisseSelectionnee?.id !== 'offrandes'">
    <tr>
      <td :colspan="currentRole === 'LEADER' || currentRole === 'COLLABORATOR' ? 3 : 2">Total</td>
      <td>{{ formatCurrency(totalCaisseComplet) }}</td>
    </tr>
  </tfoot>
</table>

<table class="table" v-else-if="caisseSelectionnee && ['fonctionnement','epargne','basilique'].includes(caisseSelectionnee.id)">
  <thead>
    <tr>
      <th>Date</th>
      <th>Montant</th>
    </tr>
  </thead>
  <tbody>
    <tr v-for="p in paiementsFiltres" :key="p.id">
      <td>{{ p.date }}</td>
      <td>{{ formatCurrency(p.montant) }}</td>
    </tr>
    <tr v-for="item in autresCaissesFiltres" :key="item.id">
      <td>{{ item.date }}</td>
      <td>{{ formatCurrency(item.montant) }}</td>
    </tr>
  </tbody>
  <tfoot v-if="caisseSelectionnee && caisseSelectionnee.id !== 'offrandes'">
    <tr>
      <td colspan="1">Total</td>
      <td>{{ formatCurrency(totalAutresCaisses) }}</td>
    </tr>
  </tfoot>
</table>
          </div>

          <div class="AjoutTrans" v-if="canManageFinance && caisseSelectionnee && caisseSelectionnee.id === 'offrandes'">
            <form @submit.prevent="ajouterPaiement">
              <h4>Ajouter un paiement</h4>
              <select v-model="newPaiement.nom" @change="newPaiement.groupe = membresCaisse.find(m => m.nom === newPaiement.nom)?.groupe">
                <option value="" disabled>Sélectionner un membre</option>
                <option v-for="m in membresCaisse" :key="m.id" :value="m.nom">{{ m.nom }}</option>
              </select>
              <input type="number" v-model="newPaiement.montant" placeholder="montant" />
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
              <select v-model="newAutreCaisse.nom" @change="newAutreCaisse.groupe = membresCaisse.find(m => m.nom === newAutreCaisse.nom)?.groupe">
                <option value="" disabled>Sélectionner un membre</option>
                <option v-for="m in membresCaisse" :key="m.id" :value="m.nom">{{ m.nom }}</option>
              </select>
              <input type="number" v-model="newAutreCaisse.montant" placeholder="Montant" />
              <input type="date" v-model="newAutreCaisse.date" />
              <div class="pourAjout">
                <button class="btn" type="submit">Ajouter</button>
              </div>
            </form>
          </div>
        </div>
      </div>
    </div>
  </section>
</template>

<script setup>
import { ref, computed, watch, onMounted } from 'vue'
import { useGetData } from '@/composable/useGetData.js'
import { useFinance } from '@/composable/useFinance.js'
import { formatCurrency, getGroupeLabel, membreGroupOptions, initialCaisses } from '@/data/financeData.js'
import { useAuthStore } from '@/stores/auth'
import { hasPermission } from '@/utils/permissions'

const { isLoading, getData } = useGetData()
const {
  transactions,
  caisses,
  caisseSelectionnee,
  filtresPaiement,
  filtreActif,
  membreFiltre,
  anneeFiltre,
  newTrans,
  newPaiement,
  newMembreCaisse,
  newAutreCaisse,
  membresCaisse,
  totalEntrees,
  totalSorties,
  ajouterTransaction,
  selectionnerCaisse,
  ajouterPaiement,
  ajouterMembreCaisse,
  ajouterAutreCaisse,
  paiementsFiltres,
  membresFiltres,
  totalMembres,
  autresCaissesFiltres,
  totalAutresCaisses,
  totalCaisseComplet,
  fetchFinanceData,
} = useFinance()

const { currentRole } = useAuthStore()
const canManageFinance = computed(() => hasPermission(currentRole.value, 'finance', 'canManage'))

const groupeOptions = computed(() => membreGroupOptions)
const groupeFormOptions = computed(() =>
  membreGroupOptions.filter((option) => option.value !== 'tous'),
)

// Caisses disponibles pour le formulaire de transaction
const caissesDisponibles = computed(() => {
  return initialCaisses.filter((c) => c.id !== 'specifique')
})

// Filtres pour la liste des transactions
const filtreCritere = ref('tous')
const filtreValeur = ref('')

// Réinitialiser la valeur quand on change de critère
watch(filtreCritere, () => {
  filtreValeur.value = ''
})

// Obtenir le numéro de semaine ISO (ex: "2026-W12")
const getISOWeekString = (dateObj) => {
  if (!dateObj || isNaN(dateObj.getTime())) return ''
  const tempDate = new Date(dateObj.getTime())
  // Day of week with Monday = 1, Sunday = 7
  const day = (tempDate.getDay() + 6) % 7
  tempDate.setDate(tempDate.getDate() - day + 3)
  const firstThursday = tempDate.getTime()
  tempDate.setMonth(0, 1)
  if (tempDate.getDay() !== 4) {
    tempDate.setMonth(0, 1 + ((4 - tempDate.getDay() + 7) % 7))
  }
  const weekNum = 1 + Math.ceil((firstThursday - tempDate.getTime()) / 604800000)
  const year = new Date(firstThursday).getFullYear()
  return `${year}-W${String(weekNum).padStart(2, '0')}`
}

const parseDateStrToDate = (dateStr, rawDate) => {
  if (rawDate) {
    const d = new Date(rawDate)
    if (!isNaN(d.getTime())) return d
  }
  if (!dateStr) return null
  if (dateStr.includes('/')) {
    const parts = dateStr.split('/')
    if (parts.length === 3) {
      return new Date(`${parts[2]}-${parts[1]}-${parts[0]}`)
    }
  }
  const d = new Date(dateStr)
  return isNaN(d.getTime()) ? null : d
}

// Transactions filtrées selon le filtre sélectionné
const transactionsFiltrees = computed(() => {
  if (!filtreCritere.value || filtreCritere.value === 'tous' || !filtreValeur.value) {
    return transactions.value
  }

  const query = String(filtreValeur.value).trim().toLowerCase()

  return transactions.value.filter((t) => {
    const d = parseDateStrToDate(t.date, t.rawDate)

    switch (filtreCritere.value) {
      case 'nom': {
        const nom = (t.nom || '').toLowerCase()
        return nom.includes(query)
      }
      case 'annee': {
        if (!d) return false
        return d.getFullYear().toString() === query
      }
      case 'motif': {
        const motif = (t.motif || '').toLowerCase()
        return motif === query || motif.includes(query)
      }
      case 'mois': {
        if (!d) return false
        // query is YYYY-MM
        const yearMonth = `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}`
        return yearMonth === query
      }
      case 'semaine': {
        if (!d) return false
        // query is YYYY-Www
        const isoWeek = getISOWeekString(d)
        return isoWeek.toLowerCase() === query
      }
      case 'nature': {
        const nature = (t.nature || t.description || '').toLowerCase()
        return nature.includes(query)
      }
      default:
        return true
    }
  })
})

onMounted(() => {
  getData('transactions')
  fetchFinanceData()
})
</script>

<style scoped>
.gestion-transactions {
  display: flex;
  flex-direction: column;
  gap: 14px;
  padding: 10px;
  width: 100%;
}

.solde-zone {
  background: var(--primary);
  border-radius: var(--radius);
  padding: 14px;
  box-shadow: 0 6px 18px rgba(0, 0, 0, 0.12);
}

.solde-zone h3 {
  text-align: center;
  margin-bottom: 8px;
  color: white;
}

.containerSolde {
  display: flex;
  gap: 20px;
  justify-content: center;
  flex-wrap: wrap;
}

.entree,
.sorties {
  width: min(180px, 100%);
  min-height: 80px;
  border-radius: 10px;
  background: white;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
}

.montant {
  font-weight: 700;
  color: var(--primary-dark);
}

.transaction,
.detail1 {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
}

.AjoutTrans {
  width: min(220px, 100%);
  background: var(--primary);
  border-radius: var(--radius);
  padding: 12px;
  flex-shrink: 0;
}

.AjoutTrans h4 {
  text-align: center;
  margin-bottom: 6px;
}

.AfficTrans {
  flex: 1;
  background: linear-gradient(135deg, rgb(207, 232, 239), var(--primary));
  border-radius: var(--radius);
  padding: 10px;
  overflow-x: auto;
}

.pourAjout {
  display: flex;
  justify-content: center;
  margin-top: 10px;
}

label {
  display: block;
  margin-top: 10px;
  font-weight: 600;
  color: black;
  font-size: 0.85rem;
}

input,
select {
  width: 100%;
  padding: 8px;
  margin-top: 4px;
  border: 1px solid #cbd5e1;
  border-radius: 6px;
  font-family: 'Poppins', sans-serif;
}

.input-annee {
  min-width: 140px;
  max-width: 180px;
}

.input-annee {
  min-width: 140px;
  max-width: 180px;
}

.btn {
  border: none;
  padding: 6px 18px;
  color: aliceblue;
  background-color: var(--primary-dark);
  cursor: pointer;
  border-radius: var(--radius);
  transition: all 0.5s;
  font-family: 'Poppins', sans-serif;
}

.btn:hover {
  background-color: black;
}

.table {
  width: 100%;
  background: white;
  border-collapse: collapse;
}

th,
td {
  border: 1px solid black;
  padding: 6px;
  text-align: center;
  font-size: 0.85rem;
}

th {
  background-color: rgb(148, 74, 74);
  color: white;
}

/* caisses */
.gestion-caisses {
  display: flex;
  flex-direction: column;
  gap: 10px;
  background: var(--primary);
  border-radius: var(--radius);
  padding: 12px;
}

.gestion-caisses h3 {
  color: white;
}

.cards-caisses {
  list-style: none;
  display: flex;
  gap: 8px;
  overflow-x: auto;
  padding: 8px 0;
  scroll-snap-type: x proximity;
}

.card-caisse {
  min-width: 160px;
  scroll-snap-align: start;
  border: 1px solid #ccc;
  border-radius: 10px;
  background: white;
  cursor: pointer;
  display: flex;
  flex-direction: column;
  justify-content: center;
  align-items: center;
  padding: 8px;
  transition: 0.3s;
}

.card-caisse:hover,
.card-caisse.active {
  background: var(--primary-dark);
  color: white;
  border-color: var(--primary-dark);
}

.card-caisse p {
  font-size: 13px;
  font-weight: bold;
  color: #444;
  margin-top: 4px;
}

.card-caisse.active p,
.card-caisse:hover p {
  color: white;
}

.detail {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.detail h2 {
  color: white;
}

.filtres {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
  margin-bottom: 8px;
}

.filtre-btn {
  border: none;
  background: white;
  color: var(--primary-dark);
  padding: 6px 10px;
  border-radius: 999px;
  cursor: pointer;
  font-weight: 600;
}

.filtre-btn.actif {
  background: var(--primary-dark);
  color: white;
}

/* En-tête et filtres des transactions */
.trans-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  flex-wrap: wrap;
  gap: 10px;
  margin-bottom: 10px;
}

.trans-filtres-zone {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}

.filtre-select-wrapper {
  display: flex;
  align-items: center;
  gap: 6px;
}

.filtre-inline-label {
  margin: 0;
  font-size: 0.85rem;
  font-weight: 600;
  white-space: nowrap;
}

.filtre-critere-select {
  padding: 5px 8px;
  font-size: 0.85rem;
  margin: 0;
  min-width: 140px;
  border-radius: 6px;
  background-color: white;
}

.filtre-valeur-wrapper {
  display: flex;
  align-items: center;
  gap: 4px;
}

.filtre-valeur-input {
  padding: 5px 8px;
  font-size: 0.85rem;
  margin: 0;
  min-width: 160px;
  border-radius: 6px;
  background-color: white;
}

.btn-reset-filtre {
  border: none;
  background: #cbd5e1;
  color: #333;
  width: 24px;
  height: 24px;
  border-radius: 50%;
  cursor: pointer;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  font-weight: bold;
  font-size: 0.75rem;
  transition: 0.2s;
}

.btn-reset-filtre:hover {
  background: #94a3b8;
  color: white;
}

@media (max-width: 768px) {
  .gestion-transactions {
    padding: 6px;
  }

  .containerSolde {
    gap: 10px;
  }

  .entree,
  .sorties,
  .AjoutTrans {
    width: 100%;
  }

  .transaction,
  .detail1 {
    flex-direction: column;
  }

  .AfficTrans {
    min-width: 0;
  }

  .table {
    font-size: 0.8rem;
  }

  th,
  td {
    padding: 4px;
    white-space: nowrap;
  }
}
</style>
