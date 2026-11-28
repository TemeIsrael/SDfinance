<template>
  <div>
    <div class="header-with-export">
      <h2 style="margin: 0">Liste des membres</h2>
      <ExportMenu
        title="Liste Officielle des Membres"
        subtitle="Communauté SDfinance"
        filename="membres_sdfinance"
        :headers="exportHeaders"
        :rows="exportRows"
        :summary="[{ label: 'Nombre total de membres', value: totalMembres }]"
      />
    </div>

    <!-- Filtre par groupe : visible uniquement pour le LEADER (vue globale) -->
    <div class="menu" v-if="isLeader">
      <label class="field-label" for="filtre-groupe">
        Filtrer par groupe
        <select id="filtre-groupe" v-model="membreFiltre">
          <option v-for="option in membreGroupOptions" :key="option.value" :value="option.value">
            {{ option.label }}
          </option>
        </select>
      </label>
    </div>

    <table class="table">
      <thead>
        <tr>
          <th>Profil</th>
          <th>Nom</th>
          <th v-if="isLeader">Groupe</th>
          <th>Date d'ajout</th>
          <th v-if="canLinkAccounts" title="Permet au membre de retrouver ses propres paiements">Compte de connexion</th>
        </tr>
      </thead>
      <tbody id="tbBody">
        <tr v-if="chargement">
          <td :colspan="nbColonnes">Chargement…</td>
        </tr>
        <tr v-else-if="membresFiltres.length === 0">
          <td :colspan="nbColonnes">Aucun membre enregistré</td>
        </tr>
        <tr v-for="m in membresFiltres" :key="m.id">
          <td class="avatar-cell">
            <img v-if="m.photoUrl" :src="m.photoUrl" alt="Photo" class="avatar-img" />
            <div v-else class="avatar-placeholder">
              {{ m.nom ? m.nom.charAt(0).toUpperCase() : '👤' }}
            </div>
          </td>
          <td>{{ m.nom }}</td>
          <td v-if="isLeader">{{ getGroupeLabel(m.groupe) }}</td>
          <td>{{ m.date }}</td>
          <td v-if="canLinkAccounts">
            <select
              class="compte-select"
              :value="m.username"
              :disabled="enCours === m.id"
              @change="lierCompte(m, $event.target.value)"
            >
              <option value="">— Aucun compte —</option>
              <option v-for="c in comptesDuGroupe(m.groupe, m.username)" :key="c" :value="c">{{ c }}</option>
            </select>
          </td>
        </tr>
      </tbody>
      <tfoot>
        <tr>
          <td :colspan="nbColonnes - 1">Nombre total</td>
          <td>{{ totalMembres }}</td>
        </tr>
      </tfoot>
    </table>

    <!-- Formulaire COLLABORATOR : ajout d'un enfant -->
    <form v-if="currentRole === 'COLLABORATOR'" id="form-membre" @submit.prevent="ajouterEnfant">
      <p class="form-hint">Ajouter un enfant</p>
      <input type="text" id="nomEnfant" v-model="newEnfant.nom" placeholder="Nom et Prénom de l'enfant" />
      <input type="url" id="photoEnfant" v-model="newEnfant.photoUrl" placeholder="Lien de la photo de profil (optionnel)" />
      <input type="date" id="dateAjoutEnfant" v-model="newEnfant.dateAjout" title="Date d'ajout (laisser vide pour aujourd'hui)" />
      <small style="display: block; margin-top: 2px; color: rgba(255, 255, 255, 0.8)">
        Date d'ajout (optionnel — aujourd'hui par défaut)
      </small>
      <div class="pourAjout">
        <button class="btn" type="submit">Ajouter</button>
      </div>
    </form>

    <!-- Formulaire PRESIDENT : ajouter un membre de son groupe -->
    <form v-else-if="currentRole === 'PRESIDENT'" id="form-membre" @submit.prevent="ajouterMembreCaisse">
      <p class="form-hint">Ajouter un nouveau membre (Persistant)</p>
      <input type="text" id="nomEtPrenom" v-model="newMembreCaisse.nom" placeholder="Nom et Prénom" required />
      <label for="photoMembre" class="photo-circle">
        <img v-if="newMembreCaisse.photoUrl" :src="newMembreCaisse.photoUrl" class="photo-preview" />
        <span v-else class="photo-plus">+</span>
      </label>
      <input type="file" id="photoMembre" accept="image/*" @change="onMemberPhotoSelected" style="display: none" />
      <input type="date" id="dateAjoutMembre" v-model="newMembreCaisse.dateAjout" title="Date d'ajout (laisser vide pour aujourd'hui)" />
      <small style="display: block; margin-top: 2px; color: rgba(255, 255, 255, 0.8)">
        Date d'ajout (optionnel — aujourd'hui par défaut)
      </small>
      <label class="field-label" for="compteMembre" style="margin-top: 8px">
        Compte de connexion (optionnel)
        <select id="compteMembre" v-model="newMembreCaisse.username">
          <option value="">— Aucun compte —</option>
          <option v-for="c in comptesDuGroupe(String(groupeCourant))" :key="c" :value="c">{{ c }}</option>
        </select>
      </label>
      <div class="pourAjout">
        <button class="btn" id="soumission" type="submit">Ajouter au Groupe</button>
      </div>
    </form>
  </div>
</template>

<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import ExportMenu from '@/components/ExportMenu.vue'
import { useFinance } from '@/composable/useFinance.js'
import { getGroupeLabel, membreGroupOptions } from '@/data/financeData.js'
import { apiGet, apiPut } from '@/services/api'

const {
  membreFiltre,
  newMembreCaisse,
  ajouterMembreCaisse,
  creerMembre,
  membresFiltres,
  totalMembres,
  currentRole,
  fetchMembres,
  activeGroupeId,
  userGroups,
} = useFinance()

const isLeader = computed(() => currentRole.value === 'LEADER')
const canLinkAccounts = computed(() => ['PRESIDENT', 'LEADER'].includes(currentRole.value))
const nbColonnes = computed(() => 3 + (isLeader.value ? 1 : 0) + (canLinkAccounts.value ? 1 : 0))
const groupeCourant = computed(() => Number(activeGroupeId.value || userGroups.value?.[0] || 1))
const chargement = ref(false)

// ---- Lien fiche membre <-> compte de connexion ----
const comptesParGroupe = ref({}) // { '1': ['Jean Dupont', ...] }
const enCours = ref(null)

const chargerComptes = async (groupeIds) => {
  for (const g of groupeIds) {
    if (comptesParGroupe.value[g]) continue
    try {
      const comptes = await apiGet('/api/auth/comptes', { groupeId: g })
      comptesParGroupe.value = { ...comptesParGroupe.value, [g]: comptes.map((c) => c.username) }
    } catch (err) {
      console.warn(`Comptes du groupe ${g} indisponibles :`, err.message)
    }
  }
}

/** Comptes proposés pour un groupe (en gardant le compte déjà lié, même s'il a changé de groupe). */
const comptesDuGroupe = (groupe, compteActuel) => {
  const comptes = comptesParGroupe.value[groupe] || []
  return compteActuel && !comptes.includes(compteActuel) ? [compteActuel, ...comptes] : comptes
}

const lierCompte = async (membre, username) => {
  enCours.value = membre.id
  try {
    await apiPut(`/api/members/${membre.id}/compte`, { username: username || null })
    membre.username = username
  } catch (err) {
    alert(err.message)
    await fetchMembres() // rétablit l'affichage réel
  } finally {
    enCours.value = null
  }
}

watch(
  [membresFiltres, canLinkAccounts],
  ([membres, canLink]) => {
    if (!canLink) return
    const groupes = new Set(membres.map((m) => String(m.groupe)))
    if (currentRole.value === 'PRESIDENT') groupes.add(String(groupeCourant.value))
    chargerComptes([...groupes])
  },
  { immediate: true },
)

// ---- Export ----
const exportHeaders = computed(() => (isLeader.value ? ['Nom', 'Groupe', "Date d'ajout"] : ['Nom', "Date d'ajout"]))
const exportRows = computed(() =>
  (membresFiltres.value || []).map((m) =>
    isLeader.value ? [m.nom || '', getGroupeLabel(m.groupe), m.date || ''] : [m.nom || '', m.date || ''],
  ),
)

// ---- Ajouts ----
function onMemberPhotoSelected(event) {
  const file = event.target.files[0]
  if (!file) return
  const reader = new FileReader()
  reader.onload = (e) => {
    newMembreCaisse.value.photoUrl = e.target.result
  }
  reader.readAsDataURL(file)
}

// Formulaire enfants (COLLABORATOR)
const newEnfant = ref({ nom: '', photoUrl: '', dateAjout: '' })
const ajouterEnfant = async () => {
  if (!newEnfant.value.nom) return
  try {
    await creerMembre({
      nomComplet: newEnfant.value.nom,
      groupeId: 5, // Groupe Enfants
      photoUrl: newEnfant.value.photoUrl,
      dateAjout: newEnfant.value.dateAjout,
    })
    newEnfant.value = { nom: '', photoUrl: '', dateAjout: '' }
  } catch (err) {
    alert(err.message || "Erreur lors de l'ajout de l'enfant.")
  }
}

onMounted(async () => {
  chargement.value = true
  await fetchMembres()
  chargement.value = false
})
</script>

<style scoped src="./membres.css"></style>
