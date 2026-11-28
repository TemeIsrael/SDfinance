<template>
  <!--
    Saisie du nom d'un membre avec suggestions issues de l'annuaire.
    - Nom choisi dans la liste : l'opération sera liée à la fiche membre (lien fiable).
    - Nom libre : accepté (personne sans fiche), enregistré seulement par son nom.
  -->
  <div>
    <input
      type="text"
      :list="listId"
      :value="modelValue"
      placeholder="Nom du membre"
      autocomplete="off"
      @input="onInput"
    />
    <datalist :id="listId">
      <option v-for="m in annuaire" :key="m.id" :value="nomComplet(m)" />
    </datalist>
    <small v-if="membre" class="lien-membre">✓ Lié à la fiche de {{ nomComplet(membre) }}</small>
    <small v-else-if="modelValue && modelValue.trim()" class="lien-membre libre">
      Nom libre (aucune fiche membre correspondante)
    </small>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { nomComplet } from '@/composable/useFinance'
import { useFinanceContext } from './financeContext'

const props = defineProps({ modelValue: { type: String, default: '' } })
const emit = defineEmits(['update:modelValue'])

const { annuaire, trouverMembreParNom, chargerAnnuaire } = useFinanceContext()
const listId = `annuaire-${Math.random().toString(36).slice(2, 8)}`

const membre = computed(() => trouverMembreParNom(props.modelValue))

let timer = null
function onInput(event) {
  const value = event.target.value
  emit('update:modelValue', value)
  // Recherche côté serveur (tolérante aux accents et à l'ordre nom/prénom), avec un léger délai
  clearTimeout(timer)
  timer = setTimeout(() => chargerAnnuaire(value), 250)
}
</script>

<style scoped src="./finance.css"></style>
