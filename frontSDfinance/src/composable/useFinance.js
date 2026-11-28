import { computed, ref } from 'vue'
import { initialCaisses, paiementFilters } from '@/data/financeData.js'
import { useAuthStore } from '@/stores/auth'
import { apiGet, apiPost } from '@/services/api'

/** Normalise un nom pour la comparaison : minuscules, sans accents, espaces simples. */
export const normaliserNom = (value) =>
  String(value ?? '')
    .normalize('NFD')
    .replace(/\p{M}/gu, '')
    .toLowerCase()
    .trim()
    .replace(/\s+/g, ' ')

/** Libellé d'affichage d'une fiche membre (même format que la liste des membres). */
export const nomComplet = (m) => `${m.nom} ${m.prenom}`.trim()

const parseDateFr = (str) => (str ? new Date(str.split('/').reverse().join('-')) : null)

export const useFinance = () => {
  const { activeGroupeId, currentRole, currentUser, userGroups } = useAuthStore()

  // États alimentés par l'API
  const records = ref([])
  const membresCaisse = ref([])
  const annuaire = ref([]) // fiches membres pour l'autocomplétion par nom
  const erreur = ref('')
  const chargement = ref(false)

  // Répartition des opérations dans les 3 catégories de l'interface
  const transactions = computed(() => records.value.filter((r) => r.typeRecord === 'TRANSACTION_CAISSE'))
  const paiements = computed(() => records.value.filter((r) => r.typeRecord === 'PAIEMENT_MEMBRE'))
  const autresCaisses = computed(() => records.value.filter((r) => r.typeRecord === 'ENTREE_CAISSE'))

  const caisses = computed(() => {
    if (['PRESIDENT', 'TRESORIER_CAISSIER'].includes(currentRole.value)) {
      return initialCaisses.filter((c) => c.id !== 'offrandes')
    }
    return initialCaisses
  })

  const caisseSelectionnee = ref(null)
  const caisseId = computed(() => caisseSelectionnee.value?.id)
  const filtreActif = ref('dime')
  const membreFiltre = ref('tous')
  const anneeFiltre = ref('')

  const newTrans = ref({ description: '', montant: '', motif: '', date: '' })
  const newPaiement = ref({ nom: '', groupe: '', montant: '', date: '', type: 'dime' })
  const newMembreCaisse = ref({ nom: '', groupe: '', photoUrl: '', dateAjout: '', username: '' })
  const newAutreCaisse = ref({ nom: '', groupe: '', montant: '', date: '' })

  const groupeCourant = () => Number(activeGroupeId.value || userGroups.value?.[0] || 1)

  const fetchFinanceData = async () => {
    chargement.value = true
    try {
      const data = await apiGet('/api/finance/records')
      records.value = data.map((r) => ({
        id: r.id,
        typeRecord: r.typeRecord,
        caisse: r.caisseId,
        montant: r.montant,
        date: r.dateOperation ? new Date(r.dateOperation).toLocaleDateString('fr-FR') : '',
        description: r.description,
        motif: r.motif || '',
        type: r.description, // pour les paiements, description = type (dime, offrande…)
        nom: r.membreNom || '',
        membreId: r.membreId,
        groupeId: r.groupeId,
        groupe: r.membreGroupeId ? String(r.membreGroupeId) : '',
      }))
      erreur.value = ''
    } catch (err) {
      erreur.value = err.message
      console.error('Erreur chargement finance:', err)
    } finally {
      chargement.value = false
    }
  }

  /**
   * Charge l'annuaire des membres (recherche par nom côté serveur).
   * Silencieux en cas d'échec : la saisie libre d'un nom reste toujours possible.
   */
  const chargerAnnuaire = async (nom = '') => {
    try {
      annuaire.value = await apiGet('/api/members/annuaire', { nom })
    } catch (err) {
      annuaire.value = []
      console.warn('Annuaire des membres indisponible :', err.message)
    }
  }

  /** Retrouve la fiche membre correspondant exactement au nom saisi (insensible aux accents et à l'ordre). */
  const trouverMembreParNom = (nom) => {
    const cible = normaliserNom(nom)
    if (!cible) return null
    return (
      annuaire.value.find(
        (m) => normaliserNom(nomComplet(m)) === cible || normaliserNom(`${m.prenom} ${m.nom}`) === cible,
      ) || null
    )
  }

  const totalEntrees = computed(() =>
    transactions.value
      .filter((t) => t.description === 'depot')
      .reduce((sum, t) => sum + Number(t.montant), 0),
  )

  const totalSorties = computed(() =>
    transactions.value
      .filter((t) => t.description === 'retrait')
      .reduce((sum, t) => sum + Number(t.montant), 0),
  )

  const ajouterRecord = async ({ typeRecord, caisseId, montant, description, dateStr, membreNom = null, motif = null }) => {
    const groupeId = groupeCourant()

    // JJ/MM/AAAA -> AAAA-MM-JJ pour le backend
    let dateOperation = null
    if (dateStr && dateStr.includes('/')) {
      const [j, m, a] = dateStr.split('/')
      dateOperation = `${a}-${m}-${j}`
    } else if (dateStr && dateStr.includes('-')) {
      dateOperation = dateStr
    }

    // Lien fiable vers la fiche membre si le nom saisi correspond à un membre de l'annuaire ;
    // sinon on enregistre seulement le nom (personne sans fiche, saisie libre).
    const membre = membreNom ? trouverMembreParNom(membreNom) : null

    try {
      await apiPost('/api/finance/records', {
        typeRecord,
        caisseId,
        montant: Number(montant),
        dateOperation,
        description,
        motif,
        membreNom: membre ? nomComplet(membre) : membreNom,
        membreId: membre?.id ?? null,
        membreGroupeId: membreNom ? (membre?.groupeId ?? groupeId) : null,
        groupeId,
      })
      await fetchFinanceData()
      return true
    } catch (err) {
      alert(err.message)
      return false
    }
  }

  const ajouterTransaction = async () => {
    if (!newTrans.value.description || !newTrans.value.montant) return
    const success = await ajouterRecord({
      typeRecord: 'TRANSACTION_CAISSE',
      caisseId: caisseId.value || 'fonctionnement',
      montant: newTrans.value.montant,
      description: newTrans.value.description, // 'depot' ou 'retrait'
      motif: newTrans.value.motif || null,
      dateStr: newTrans.value.date || new Date().toISOString().slice(0, 10),
    })
    if (success) {
      newTrans.value = { description: '', montant: '', motif: '', date: '' }
    }
  }

  const selectionnerCaisse = (c) => {
    caisseSelectionnee.value = c
  }

  const ajouterPaiement = async () => {
    if (!newPaiement.value.nom || !newPaiement.value.montant) return
    const success = await ajouterRecord({
      typeRecord: 'PAIEMENT_MEMBRE',
      caisseId: 'offrandes', // dîmes, offrandes et actions de grâce vont dans la caisse de l'église
      montant: newPaiement.value.montant,
      description: newPaiement.value.type,
      dateStr: newPaiement.value.date || new Date().toISOString().slice(0, 10),
      membreNom: newPaiement.value.nom.trim(),
    })
    if (success) {
      newPaiement.value = { nom: '', groupe: '', montant: '', date: '', type: 'dime' }
    }
  }

  const fetchMembres = async () => {
    try {
      const data = await apiGet('/api/members')
      membresCaisse.value = data.map((m) => ({
        id: m.id,
        nom: nomComplet(m),
        groupe: String(m.groupeId),
        photoUrl: m.photoUrl || '',
        username: m.username || '',
        date: m.dateAjout
          ? new Date(m.dateAjout).toLocaleDateString('fr-FR')
          : new Date().toLocaleDateString('fr-FR'),
      }))
    } catch (err) {
      console.error('Erreur chargement membres API:', err)
    }
  }

  /** Découpe « Nom Prénom » saisi dans un seul champ. */
  const separerNomPrenom = (fullName) => {
    const nomTrim = fullName.trim()
    const i = nomTrim.indexOf(' ')
    return i > 0 ? { nom: nomTrim.substring(0, i), prenom: nomTrim.substring(i + 1) } : { nom: nomTrim, prenom: '.' }
  }

  const creerMembre = async ({ nomComplet: full, groupeId, photoUrl, dateAjout, username }) => {
    const { nom, prenom } = separerNomPrenom(full)
    await apiPost('/api/members', {
      nom,
      prenom,
      sexe: 'H',
      statut: 'ACTIF',
      groupeId,
      photoUrl: photoUrl || null,
      dateAjout: dateAjout || null,
      username: username || null,
    })
    await fetchMembres()
  }

  const ajouterMembreCaisse = async () => {
    if (!newMembreCaisse.value.nom) return
    try {
      await creerMembre({
        nomComplet: newMembreCaisse.value.nom,
        groupeId: groupeCourant(),
        photoUrl: newMembreCaisse.value.photoUrl,
        dateAjout: newMembreCaisse.value.dateAjout,
        username: newMembreCaisse.value.username,
      })
      newMembreCaisse.value = { nom: '', groupe: '', photoUrl: '', dateAjout: '', username: '' }
    } catch (err) {
      alert(err.message || "Erreur lors de l'ajout du membre. Veuillez réessayer.")
    }
  }

  const filtrerParAnnee = (items) => {
    const annee = String(anneeFiltre.value || '').trim()
    if (!annee) return items
    return items.filter((item) => item.date && parseDateFr(item.date).getFullYear().toString() === annee)
  }

  const paiementsFiltres = computed(() => {
    let filtered = paiements.value.filter((p) => p.caisse === caisseSelectionnee.value?.id)

    if (caisseSelectionnee.value?.id === 'offrandes') {
      if (currentRole.value === 'MEMBRE') {
        filtered = filtered.filter((p) => p.type !== 'offrande')
      }
      if (filtreActif.value && currentRole.value !== 'MEMBRE') {
        filtered = filtered.filter((p) => p.type === filtreActif.value)
      }
    }
    return filtrerParAnnee(filtered)
  })

  const membresFiltres = computed(() => {
    let filtered = membresCaisse.value
    if (currentRole.value !== 'LEADER') {
      filtered = filtered.filter((m) => String(m.groupe) === String(groupeCourant()))
    } else if (membreFiltre.value !== 'tous') {
      filtered = filtered.filter((m) => String(m.groupe) === String(membreFiltre.value))
    }
    return filtered.slice().sort((a, b) => a.nom.localeCompare(b.nom))
  })

  const totalMembres = computed(() => membresFiltres.value.length)

  const autresCaissesFiltres = computed(() => {
    // Pour un MEMBRE, le backend ne renvoie déjà que ses propres opérations
    // (lien vers sa fiche membre) : inutile — et faux — de refiltrer par nom ici.
    const items = filtrerParAnnee(autresCaisses.value.filter((item) => item.caisse === caisseSelectionnee.value?.id))

    if (caisseSelectionnee.value?.id !== 'epargne') {
      return items
    }

    // Épargne : cumul par personne et par année
    const grouped = new Map()
    items.forEach((item) => {
      const annee = item.date ? item.date.slice(-4) : ''
      const key = `${item.membreId ?? normaliserNom(item.nom)}::${annee}`
      const existing = grouped.get(key)
      if (!existing) {
        grouped.set(key, { ...item, montant: Number(item.montant) })
      } else {
        existing.montant = Number(existing.montant) + Number(item.montant)
      }
    })
    return Array.from(grouped.values())
  })

  const totalAutresCaisses = computed(() =>
    autresCaissesFiltres.value.reduce((sum, item) => sum + Number(item.montant), 0),
  )

  const totalCaisseComplet = computed(() => {
    const totalP = paiementsFiltres.value.reduce((sum, p) => sum + Number(p.montant), 0)
    const totalA = autresCaissesFiltres.value.reduce((sum, item) => sum + Number(item.montant), 0)
    return totalP + totalA
  })

  const ajouterAutreCaisse = async () => {
    if (!newAutreCaisse.value.nom || !newAutreCaisse.value.montant) return
    const success = await ajouterRecord({
      typeRecord: 'ENTREE_CAISSE',
      caisseId: caisseId.value,
      montant: newAutreCaisse.value.montant,
      description: 'Contribution',
      dateStr: newAutreCaisse.value.date || new Date().toISOString().slice(0, 10),
      membreNom: newAutreCaisse.value.nom.trim(),
    })
    if (success) {
      newAutreCaisse.value = { nom: '', groupe: '', montant: '', date: '' }
    }
  }

  return {
    transactions,
    caisses,
    paiements,
    membresCaisse,
    autresCaisses,
    annuaire,
    erreur,
    chargement,
    caisseSelectionnee,
    caisseId,
    filtreActif,
    membreFiltre,
    anneeFiltre,
    newTrans,
    newPaiement,
    newMembreCaisse,
    newAutreCaisse,
    totalEntrees,
    totalSorties,
    ajouterTransaction,
    selectionnerCaisse,
    ajouterPaiement,
    ajouterMembreCaisse,
    creerMembre,
    fetchMembres,
    fetchFinanceData,
    chargerAnnuaire,
    trouverMembreParNom,
    paiementsFiltres,
    membresFiltres,
    activeGroupeId,
    userGroups,
    currentRole,
    currentUser,
    totalMembres,
    autresCaissesFiltres,
    totalAutresCaisses,
    totalCaisseComplet,
    ajouterAutreCaisse,
    filtresPaiement: paiementFilters,
  }
}
