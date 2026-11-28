package com.example.finance.service;

import com.example.common.model.UserRole;
import com.example.common.security.SecurityContextHelper;
import com.example.common.util.NameMatcher;
import com.example.finance.client.InternalServicesClient;
import com.example.finance.dto.CreateFinanceRecordRequest;
import com.example.finance.dto.FinanceRecordDto;
import com.example.finance.model.FinanceRecord;
import com.example.finance.repository.FinanceRecordRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class FinanceService {

    private static final Logger log = LoggerFactory.getLogger(FinanceService.class);

    private final FinanceRecordRepository financeRecordRepository;
    private final SecurityContextHelper securityHelper;
    private final InternalServicesClient internalClient;

    /**
     * Opérations visibles par l'utilisateur courant.
     *
     * @param nom recherche facultative par nom de membre (insensible aux accents, à la casse et à l'ordre
     *            nom/prénom) — ignorée pour un MEMBRE, qui ne voit de toute façon que ses propres opérations.
     */
    public List<FinanceRecordDto> getRecords(String nom) {
        UserRole role = securityHelper.getCurrentRole();
        if (role == UserRole.ADMIN) {
            throw new AccessDeniedException("Accès refusé aux données financières pour l'ADMIN");
        }

        List<FinanceRecord> records;
        if (role == UserRole.MEMBRE) {
            records = recordsOfCurrentMember();
        } else {
            records = role == UserRole.LEADER
                    ? financeRecordRepository.findAll()
                    // PRESIDENT, TRESORIER, COLLABORATOR : uniquement leurs groupes
                    : financeRecordRepository.findByGroupeIdIn(securityHelper.getCurrentGroupIds());
            if (nom != null && !nom.isBlank()) {
                records = records.stream()
                        .filter(r -> r.getMembreNom() != null && NameMatcher.matches(nom, r.getMembreNom(), ""))
                        .toList();
            }
        }

        return records.stream()
                .sorted(Comparator.comparing(FinanceRecord::getDateOperation).reversed())
                .map(this::toDto)
                .toList();
    }

    /**
     * Un MEMBRE ne voit que ses opérations :
     * 1. celles rattachées à sa fiche membre (lien membre_id, fiable) ;
     * 2. plus, pour l'historique saisi avant ce lien, celles dont le nom correspond exactement à son compte.
     */
    private List<FinanceRecord> recordsOfCurrentMember() {
        String username = securityHelper.getCurrentUsername();
        List<Long> memberIds;
        try {
            memberIds = internalClient.memberIdsOfAccount(username);
        } catch (RuntimeException e) {
            log.error("member-service injoignable pour retrouver la fiche de {} : {}", username, e.getMessage());
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Impossible de retrouver votre fiche membre pour le moment. Réessayez dans quelques instants.");
        }

        Map<Long, FinanceRecord> byId = new LinkedHashMap<>();
        if (!memberIds.isEmpty()) {
            financeRecordRepository.findByMembreIdIn(memberIds).forEach(r -> byId.put(r.getId(), r));
        }
        financeRecordRepository.findByMembreIdIsNullAndMembreNomIgnoreCase(username)
                .forEach(r -> byId.putIfAbsent(r.getId(), r));
        return List.copyOf(byId.values());
    }

    @Transactional
    public FinanceRecordDto addRecord(CreateFinanceRecordRequest request) {
        // L'utilisateur doit avoir accès au groupe ciblé, sauf le LEADER (vue globale)
        if (securityHelper.getCurrentRole() != UserRole.LEADER) {
            securityHelper.requireGroupeAccess(request.getGroupeId());
        }
        if (request.getTypeRecord() == null || request.getMontant() == null || request.getCaisseId() == null) {
            throw new IllegalArgumentException("Type, caisse et montant sont obligatoires.");
        }

        FinanceRecord record = FinanceRecord.builder()
                .typeRecord(request.getTypeRecord())
                .caisseId(request.getCaisseId())
                .montant(request.getMontant())
                .dateOperation(request.getDateOperation() != null ? request.getDateOperation() : java.time.LocalDate.now())
                .description(request.getDescription())
                .motif(request.getMotif())
                .membreNom(request.getMembreNom())
                .membreId(request.getMembreId())
                .membreGroupeId(request.getMembreGroupeId())
                .groupeId(request.getGroupeId())
                .build();

        return toDto(financeRecordRepository.save(record));
    }

    private FinanceRecordDto toDto(FinanceRecord record) {
        return FinanceRecordDto.builder()
                .id(record.getId())
                .typeRecord(record.getTypeRecord())
                .caisseId(record.getCaisseId())
                .montant(record.getMontant())
                .dateOperation(record.getDateOperation())
                .description(record.getDescription())
                .motif(record.getMotif())
                .membreNom(record.getMembreNom())
                .membreId(record.getMembreId())
                .membreGroupeId(record.getMembreGroupeId())
                .groupeId(record.getGroupeId())
                .createdAt(record.getCreatedAt())
                .build();
    }
}
