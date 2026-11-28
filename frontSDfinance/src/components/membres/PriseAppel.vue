<template>
  <div class="attendance-section">
    <h2>Prise d'Appel (Cultes & Réunions)</h2>

    <!-- Formulaire création de session d'appel (PRESIDENT uniquement) -->
    <div v-if="currentRole === 'PRESIDENT'" class="card-form">
      <h3>➕ Nouvelle Session d'Appel</h3>
      <form @submit.prevent="creerSessionAppel">
        <div class="form-group">
          <label>Titre de la séance</label>
          <input type="text" v-model="newSession.titre" placeholder="Ex: Culte du Dimanche, Réunion de Prière..." required />
        </div>

        <div class="form-group">
          <label>Type de Culte</label>
          <select v-model="newSession.typeCulte" required>
            <option value="CULTE_DIMANCHE">Culte Dimanche</option>
            <option value="CULTE_MARDI">Culte Mardi</option>
            <option value="ETUDE_JEUDI">Étude Jeudi</option>
            <option value="PRIERE">Réunion de Prière</option>
            <option value="ETUDE_BIBLIQUE">Étude Biblique</option>
            <option value="REPETITION">Répétition</option>
            <option value="AUTRE">Autre</option>
          </select>
        </div>

        <!-- Libellé spécifique si typeCulte === 'AUTRE' -->
        <div v-if="newSession.typeCulte === 'AUTRE'" class="form-group">
          <label>Libellé spécifique (Obligatoire pour Autre)</label>
          <input
            type="text"
            v-model="newSession.libelle"
            placeholder="Ex: Répétition Chorale, Réunion Spéciale Jeunesse..."
            required
          />
        </div>

        <button class="btn btn-success" type="submit" :disabled="isSubmittingSession">
          {{ isSubmittingSession ? 'Création en cours...' : "Ouvrir la session d'appel" }}
        </button>
      </form>
    </div>

    <!-- Liste des sessions d'appel -->
    <div class="sessions-list">
      <h3>📋 Séances d'appel enregistrées</h3>
      <p v-if="sessionsList.length === 0" class="empty-msg">Aucune session d'appel créée pour le moment.</p>

      <div v-for="sess in sessionsList" :key="sess.id" class="session-card">
        <div class="session-header">
          <div>
            <strong>{{ sess.titre }}</strong>
            <span class="badge-type">
              {{ sess.typeCulte === 'AUTRE' && sess.libelle ? sess.libelle : sess.typeCulte }}
            </span>
          </div>
          <span :class="['badge-status', sess.cloturee ? 'closed' : 'open']">
            {{ sess.cloturee ? '🔒 Clôturée' : '🟢 Ouverte' }}
          </span>
        </div>

        <div class="session-details">
          <small>📅 {{ new Date(sess.dateSession).toLocaleString('fr-FR') }}</small>
          <div class="stats-pills">
            <span class="pill present">Présents : {{ sess.totalPresents }}</span>
            <span class="pill absent">Absents : {{ sess.totalAbsents }}</span>
          </div>
        </div>

        <div class="session-actions">
          <button class="btn btn-small" @click="ouvrirFeuilleAppel(sess)">
            {{ activeSession?.id === sess.id ? "Masquer la feuille d'appel" : "Faire / Consulter l'appel" }}
          </button>
        </div>

        <!-- Feuille d'appel dépliée pour la session active -->
        <div v-if="activeSession?.id === sess.id" class="feuille-appel">
          <div class="header-with-export" style="margin-bottom: 8px">
            <h4 style="margin: 0">Feuille d'Appel : {{ sess.titre }}</h4>
            <ExportMenu
              :title="'Rapport Présences - ' + sess.titre"
              :subtitle="'Date : ' + new Date(sess.dateSession).toLocaleString('fr-FR') + ' | Type : ' + sess.typeCulte"
              :filename="'appel_' + sess.id"
              :headers="['Membre', 'Statut Présence']"
              :rows="appelExportRows"
              :summary="[
                { label: 'Présents', value: sess.totalPresents },
                { label: 'Absents', value: sess.totalAbsents },
              ]"
              size="small"
            />
          </div>
          <p v-if="sess.cloturee" class="warn-msg">⚠️ Cette séance est clôturée. La modification est désactivée.</p>

          <table class="table table-appel">
            <thead>
              <tr>
                <th>Membre</th>
                <th>Présence</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="rec in currentRecords" :key="rec.memberId">
                <td>
                  <strong>{{ rec.memberNom }} {{ rec.memberPrenom }}</strong>
                </td>
                <td class="presence-toggle">
                  <button
                    type="button"
                    :disabled="sess.cloturee"
                    :class="['btn-toggle', rec.statut === 'PRESENT' ? 'btn-present' : '']"
                    @click="rec.statut = 'PRESENT'"
                  >
                    ✅ Présent
                  </button>
                  <button
                    type="button"
                    :disabled="sess.cloturee"
                    :class="['btn-toggle', rec.statut === 'ABSENT' ? 'btn-absent' : '']"
                    @click="rec.statut = 'ABSENT'"
                  >
                    ❌ Absent
                  </button>
                </td>
              </tr>
            </tbody>
          </table>

          <div v-if="!sess.cloturee && currentRole === 'PRESIDENT'" class="batch-actions">
            <button class="btn btn-success" @click="enregistrerAppel(sess.id)">💾 Enregistrer l'appel</button>
            <button class="btn btn-warning" @click="cloturerSession(sess.id)">🔒 Clôturer la séance</button>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted } from 'vue'
import ExportMenu from '@/components/ExportMenu.vue'
import { useAttendance } from '@/composable/useAttendance'
import { useAuthStore } from '@/stores/auth'

const { currentRole } = useAuthStore()
const {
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
} = useAttendance()

const appelExportRows = computed(() =>
  (currentRecords.value || []).map((r) => [
    `${r.memberNom || ''} ${r.memberPrenom || ''}`.trim(),
    r.statut === 'PRESENT' ? 'Présent' : 'Absent',
  ]),
)

onMounted(fetchAttendanceSessions)
</script>

<style scoped src="./membres.css"></style>
