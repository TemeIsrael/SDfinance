<template>
  <main class="container">
    <div class="header-tabs">
      <button :class="['tab-btn', activeTab === 'membres' ? 'active' : '']" @click="activeTab = 'membres'">
        👥 Liste des Membres
      </button>
      <button :class="['tab-btn', activeTab === 'appel' ? 'active' : '']" @click="activeTab = 'appel'">
        📋 Prise d'Appel & Présences
      </button>
    </div>

    <!-- Onglet 1 : liste des membres -->
    <ListeMembres v-if="activeTab === 'membres'" />

    <!-- Onglet 2 : prise d'appel & présences (sessions chargées à l'ouverture de l'onglet) -->
    <PriseAppel v-else />
  </main>
</template>

<script setup>
import { ref } from 'vue'
import ListeMembres from '@/components/membres/ListeMembres.vue'
import PriseAppel from '@/components/membres/PriseAppel.vue'

const activeTab = ref('membres')
</script>

<style scoped src="../components/membres/membres.css"></style>
