package com.example.finance.repository;

import com.example.common.repository.GroupScopedRepository;
import com.example.finance.model.FinanceRecord;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

@Repository
public interface FinanceRecordRepository extends GroupScopedRepository<FinanceRecord, Long> {

    /** Opérations rattachées à une ou plusieurs fiches membres (lien fiable). */
    List<FinanceRecord> findByMembreIdIn(Collection<Long> membreIds);

    /**
     * Anciennes opérations saisies avant l'introduction du lien membre_id :
     * seule la correspondance exacte du nom permet de les retrouver.
     */
    List<FinanceRecord> findByMembreIdIsNullAndMembreNomIgnoreCase(String membreNom);

    List<FinanceRecord> findByDateOperationBetween(LocalDate debut, LocalDate fin);
}
