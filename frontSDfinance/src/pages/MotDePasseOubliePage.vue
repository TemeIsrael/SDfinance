<template>
  <div class="page-auth">
    <header>
      <h1>SDfinance</h1>
      <p>la gestion de nos finances</p>
    </header>

    <form class="card" @submit.prevent="envoyer">
      <h2>Mot de passe oublié</h2>

      <template v-if="!confirmation">
        <p class="aide">
          Saisissez votre nom d'utilisateur ou votre adresse e-mail. Si votre compte a une adresse e-mail,
          vous recevrez un lien pour choisir un nouveau mot de passe.
        </p>

        <label for="identifiant">Nom d'utilisateur ou e-mail</label>
        <input
          id="identifiant"
          v-model="identifiant"
          type="text"
          placeholder="Prénom Nom ou adresse e-mail"
          autocomplete="username"
          required
        />

        <button type="submit" :disabled="enCours">{{ enCours ? 'Envoi…' : 'Recevoir le lien' }}</button>
        <p v-if="erreur" class="error-msg">{{ erreur }}</p>
      </template>

      <template v-else>
        <p class="succes">{{ confirmation }}</p>
        <p class="aide">
          Le lien est valable 1 heure. Votre compte n'a pas d'adresse e-mail ? Demandez à votre président
          ou à un leader de vous aider.
        </p>
      </template>

      <p class="lien-retour">
        <RouterLink to="/connexion">← Retour à la connexion</RouterLink>
      </p>
    </form>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { useRoute } from 'vue-router'
import { api } from '@/services/api'

const route = useRoute()

// Pré-remplit l'identifiant déjà saisi sur la page de connexion
const identifiant = ref(route.query.identifiant || '')
const enCours = ref(false)
const erreur = ref('')
const confirmation = ref('')

const envoyer = async () => {
  if (!identifiant.value.trim()) return
  erreur.value = ''
  enCours.value = true
  try {
    const data = await api('/api/auth/mot-de-passe/oublie', {
      method: 'POST',
      auth: false,
      body: { identifiant: identifiant.value.trim() },
    })
    confirmation.value = data.message
  } catch (err) {
    erreur.value = err.message || "La demande n'a pas pu être envoyée."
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

.aide {
  font-size: 0.9rem;
  color: #444;
  margin: 0 0 8px;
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

.succes {
  color: #166534;
  background: #dcfce7;
  border-radius: 6px;
  padding: 10px;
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
