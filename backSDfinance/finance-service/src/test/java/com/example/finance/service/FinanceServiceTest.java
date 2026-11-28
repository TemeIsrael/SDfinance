package com.example.finance.service;

import com.example.common.model.UserRole;
import com.example.common.security.SecurityContextHelper;
import com.example.finance.client.InternalServicesClient;
import com.example.finance.dto.FinanceRecordDto;
import com.example.finance.model.FinanceRecord;
import com.example.finance.model.FinanceRecord.RecordType;
import com.example.finance.repository.FinanceRecordRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class FinanceServiceTest {

    private FinanceRecordRepository repository;
    private SecurityContextHelper security;
    private InternalServicesClient client;
    private FinanceService service;

    private static FinanceRecord paiement(long id, String nom, Long membreId) {
        return FinanceRecord.builder().id(id).typeRecord(RecordType.PAIEMENT_MEMBRE).caisseId("offrandes")
                .montant(BigDecimal.TEN).description("dime").dateOperation(LocalDate.of(2026, 10, (int) id))
                .membreNom(nom).membreId(membreId).groupeId(1L).build();
    }

    @BeforeEach
    void setUp() {
        repository = mock(FinanceRecordRepository.class);
        security = mock(SecurityContextHelper.class);
        client = mock(InternalServicesClient.class);
        service = new FinanceService(repository, security, client);
    }

    @Test
    void unMembreVoitSesOperationsLieesASaFicheEtSonHistoriqueParNom() {
        when(security.getCurrentRole()).thenReturn(UserRole.MEMBRE);
        when(security.getCurrentUsername()).thenReturn("Jean Dupont");
        when(client.memberIdsOfAccount("Jean Dupont")).thenReturn(List.of(7L));
        // Paiement saisi « Dupont Jean » : retrouvé grâce au lien membre_id, malgré l'ordre inversé
        when(repository.findByMembreIdIn(List.of(7L))).thenReturn(List.of(paiement(1, "Dupont Jean", 7L)));
        // Ancien paiement sans lien : retrouvé par correspondance exacte du nom
        when(repository.findByMembreIdIsNullAndMembreNomIgnoreCase("Jean Dupont")).thenReturn(List.of(paiement(2, "jean dupont", null)));

        List<FinanceRecordDto> result = service.getRecords(null);

        assertThat(result).extracting(FinanceRecordDto::getId).containsExactly(2L, 1L);
        verify(repository, never()).findAll();
        verify(repository, never()).findByGroupeIdIn(any());
    }

    @Test
    void unMembreSansFicheNeVoitQueLesOperationsASonNom() {
        when(security.getCurrentRole()).thenReturn(UserRole.MEMBRE);
        when(security.getCurrentUsername()).thenReturn("Paul Mba");
        when(client.memberIdsOfAccount("Paul Mba")).thenReturn(List.of());
        when(repository.findByMembreIdIsNullAndMembreNomIgnoreCase("Paul Mba")).thenReturn(List.of());

        assertThat(service.getRecords(null)).isEmpty();
        verify(repository, never()).findByMembreIdIn(any());
    }

    @Test
    void siLeServiceDesMembresEstInjoignableOnNExposeRienParErreur() {
        when(security.getCurrentRole()).thenReturn(UserRole.MEMBRE);
        when(security.getCurrentUsername()).thenReturn("Jean Dupont");
        when(client.memberIdsOfAccount(any())).thenThrow(new RuntimeException("connexion refusée"));

        assertThatThrownBy(() -> service.getRecords(null)).isInstanceOf(ResponseStatusException.class);
    }

    @Test
    void leTresorierRetrouveUnePersonneParSonNomDansSesGroupes() {
        when(security.getCurrentRole()).thenReturn(UserRole.TRESORIER_CAISSIER);
        when(security.getCurrentGroupIds()).thenReturn(List.of(1L));
        when(repository.findByGroupeIdIn(List.of(1L))).thenReturn(List.of(
                paiement(1, "Dupont Jean", 7L),
                paiement(2, "Éloïse Ngoma", null),
                paiement(3, null, null)));

        assertThat(service.getRecords("eloise")).extracting(FinanceRecordDto::getId).containsExactly(2L);
        assertThat(service.getRecords("jean dupont")).extracting(FinanceRecordDto::getId).containsExactly(1L);
        assertThat(service.getRecords(null)).hasSize(3);
    }

    @Test
    void lAdminNAccedePasAuxFinances() {
        when(security.getCurrentRole()).thenReturn(UserRole.ADMIN);
        assertThatThrownBy(() -> service.getRecords(null)).isInstanceOf(AccessDeniedException.class);
    }
}
