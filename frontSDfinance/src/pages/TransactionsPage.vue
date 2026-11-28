<template>
  <!-- Page gestion des transactions + caisses -->
  <section class="gestion-transactions">
    <p v-if="finance.erreur.value" class="erreur-chargement">{{ finance.erreur.value }}</p>

    <TransactionsCaisse v-if="currentRole !== 'MEMBRE'" :can-manage-finance="canManageFinance" />

    <!-- Gestion des caisses -->
    <div class="gestion-caisses">
      <div>
        <h3>Gestion des caisses</h3>
        <ul class="cards-caisses">
          <li
            v-for="caisse in caissesVisibles"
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

      <DetailCaisse v-if="caisseSelectionnee" :can-manage-finance="canManageFinance" />
    </div>
  </section>
</template>

<script setup>
import { computed, onMounted, provide } from 'vue'
import { useFinance } from '@/composable/useFinance.js'
import { useAuthStore } from '@/stores/auth'
import { hasPermission } from '@/utils/permissions'
import { FINANCE_KEY } from '@/components/finance/financeContext'
import TransactionsCaisse from '@/components/finance/TransactionsCaisse.vue'
import DetailCaisse from '@/components/finance/DetailCaisse.vue'

// Un seul état finance pour toute la page, partagé avec les sous-composants
const finance = useFinance()
provide(FINANCE_KEY, finance)
const { caisses, caisseSelectionnee, selectionnerCaisse, fetchFinanceData, chargerAnnuaire } = finance

const { currentRole } = useAuthStore()
const canManageFinance = computed(() => hasPermission(currentRole.value, 'finance', 'canManage'))
const caissesVisibles = computed(() => caisses.value.filter((c) => c.id !== 'specifique'))

onMounted(() => {
  fetchFinanceData()
  // Suggestions de noms pour la saisie des paiements
  if (canManageFinance.value) chargerAnnuaire()
})
</script>

<style scoped src="../components/finance/finance.css"></style>
