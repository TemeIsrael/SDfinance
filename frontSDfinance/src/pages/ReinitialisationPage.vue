<template>
  <div class="page-auth">
    <header>
      <h1>SDfinance</h1>
      <p>la gestion de nos finances</p>
    </header>

    <form class="card" @submit.prevent="valider">
      <h2>Nouveau mot de passe</h2>

      <template v-if="jeton">
        <label for="mdp">Nouveau mot de passe</label>
        <div class="champ-mdp">
          <input
            id="mdp"
            v-model="motDePasse"
            :type="afficher ? 'text' : 'password'"
            :minlength="LONGUEUR_MIN"
            autocomplete="new-password"
            required
          />
          <span class="oeil" @click="afficher = !afficher">{{ afficher ? '👁️' : '🙈' }}</span>
        </div>
        <small class="aide">Au moins {{ LONGUEUR_MIN }} caractères.</small>

        <label for="confirmation">Confirmer le mot de passe</label>
        <input
          id="confirmation"
          v-model="confirmation"
          :type="afficher ? 'text' : 'password'"
          autocomplete="new-password"
          required
        />

        <button type="submit" :disabled="enCours">{{ enCours ? 'Enregistrement…' : 'Enregistrer' }}</button>
        <p v-if="erreur" class="error-msg">{{ erreur }}</p>
      </template>

      <p v-else class="error-msg">
        Ce lien est incomplet. Ouvrez le lien reçu par e-mail, ou faites une nouvelle demande.
      </p>

      <p class="lien-retour">
        <RouterLink to="/mot-de-passe-oublie">Faire une nouvelle demande</RouterLink>
        ·
        <RouterLink to="/connexion">Connexion</RouterLink>
      </p>
    </form>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { api } from '@/services/api'

const LONGUEUR_MIN = 8

const route = useRoute()
const router = useRouter()

// Le jeton est lu une fois puis retiré de la barre d'adresse (historique, partage d'écran…)
const jeton = ref(typeof route.query.jeton === 'string' ? route.query.jeton : '')
onMounted(() => {
  if (route.query.jeton) router.replace({ name: 'reinitialisation' })
})

const motDePasse = ref('')
const confirmation = ref('')
const afficher = ref(false)
const enCours = ref(false)
const erreur = ref('')

const valider = async () => {
  erreur.value = ''
  if (motDePasse.value.length < LONGUEUR_MIN) {
    erreur.value = `Le mot de passe doit contenir au moins ${LONGUEUR_MIN} caractères.`
    return
  }
  if (motDePasse.value !== confirmation.value) {
    erreur.value = 'Les deux mots de passe ne sont pas identiques.'
    return
  }
  enCours.value = true
  try {
    await api('/api/auth/mot-de-passe/reinitialisation', {
      method: 'POST',
      auth: false,
      body: { jeton: jeton.value, motDePasse: motDePasse.value },
    })
    router.replace({ name: 'connexion', query: { motdepasse: 'modifie' } })
  } catch (err) {
    erreur.value = err.message || "Le mot de passe n'a pas pu être modifié."
  } finally {
    enCours.value = false
  }
}
</script>

<style scoped>
.page-auth {
  min-height: 100vh;
  background: linear-gradient(135deg, white, var(--primary));
  font-family: 'Poppins', sans-serif;
}

header {
  text-align: center;
  padding: 20px 0 0;
}

header h1 {
  color: var(--primary-dark);
  font-size: 2rem;
}

header p {
  color: #666;
}

.card {
  max-width: 380px;
  margin: 30px auto;
  padding: 30px;
  background: white;
  border-radius: var(--radius);
  box-shadow: 0 6px 18px rgba(0, 0, 0, 0.12);
  display: flex;
  flex-direction: column;
}

.card h2 {
  text-align: center;
  margin-bottom: 16px;
  color: var(--primary-dark);
}

label {
  display: block;
  margin-top: 12px;
  font-weight: 600;
  color: black;
}

input {
  width: 100%;
  padding: 10px;
  margin-top: 6px;
  border: 1px solid #cbd5e1;
  border-radius: 6px;
  font-family: 'Poppins', sans-serif;
  box-sizing: border-box;
}

.champ-mdp {
  position: relative;
}

.oeil {
  position: absolute;
  right: 10px;
  top: 50%;
  transform: translateY(-40%);
  cursor: pointer;
  font-size: 1.2em;
}

.aide {
  font-size: 0.8rem;
  color: #555;
  margin-top: 4px;
}

button {
  width: 100%;
  display: block;
  margin-top: 20px;
  padding: 12px;
  background: var(--primary);
  color: white;
  border: none;
  border-radius: var(--radius);
  cursor: pointer;
  transition: all 0.5s;
  font-family: 'Poppins', sans-serif;
  font-size: 1rem;
  font-weight: 600;
}

button:hover:not(:disabled) {
  background: var(--primary-dark);
  transform: scale(1.03);
}

button:disabled {
  opacity: 0.6;
  cursor: wait;
}

.error-msg {
  color: red;
  text-align: center;
  margin-top: 10px;
  font-size: 0.9rem;
}

.lien-retour {
  text-align: center;
  margin-top: 14px;
  font-size: 0.9rem;
}

.lien-retour a {
  color: var(--primary-dark);
  font-weight: 600;
  text-decoration: none;
}

.lien-retour a:hover {
  text-decoration: underline;
}
</style>
