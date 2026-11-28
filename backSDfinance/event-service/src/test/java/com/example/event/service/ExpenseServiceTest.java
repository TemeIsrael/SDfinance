package com.example.event.service;

import com.example.common.model.UserRole;
import com.example.common.security.SecurityContextHelper;
import com.example.event.dto.CreateExpenseRequest;
import com.example.event.model.Event;
import com.example.event.model.Expense;
import com.example.event.repository.EventRepository;
import com.example.event.repository.ExpenseRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ExpenseServiceTest {

    private ExpenseRepository expenses;
    private EventRepository events;
    private SecurityContextHelper security;
    private ExpenseService service;

    private final Event evenementGroupe1 = Event.builder().id(10L).title("Retraite").groupeId(1L).build();

    private static CreateExpenseRequest depense(String description, String montant) {
        CreateExpenseRequest r = new CreateExpenseRequest();
        r.setDescription(description);
        r.setAmount(montant == null ? null : new BigDecimal(montant));
        return r;
    }

    @BeforeEach
    void setUp() {
        expenses = mock(ExpenseRepository.class);
        events = mock(EventRepository.class);
        security = mock(SecurityContextHelper.class);
        service = new ExpenseService(expenses, events, security);
        when(events.findById(10L)).thenReturn(Optional.of(evenementGroupe1));
        when(expenses.save(any(Expense.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    void lePresidentAjouteUneDepenseASonEvenement() {
        when(security.getCurrentRole()).thenReturn(UserRole.PRESIDENT);

        assertThat(service.create(10L, depense("Location de salle", "25000")).getAmount()).isEqualByComparingTo("25000");
        verify(security).requireGroupeAccess(1L);
    }

    @Test
    void unPresidentNePeutPasToucherAuxEvenementsDUnAutreGroupe() {
        doThrow(new AccessDeniedException("groupe")).when(security).requireGroupeAccess(1L);

        assertThatThrownBy(() -> service.create(10L, depense("x", "1"))).isInstanceOf(AccessDeniedException.class);
        verify(expenses, never()).save(any());
    }

    @Test
    void leLeaderConsulteMaisNeModifiePas() {
        when(security.getCurrentRole()).thenReturn(UserRole.LEADER);
        when(expenses.findByEventId(10L)).thenReturn(List.of());
        doThrow(new AccessDeniedException("president")).when(security).requireRole(UserRole.PRESIDENT);

        assertThat(service.getByEventId(10L)).isEmpty();
        assertThatThrownBy(() -> service.create(10L, depense("x", "1"))).isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void leTresorierConsulteLesDepensesDeSonGroupe() {
        when(security.getCurrentRole()).thenReturn(UserRole.TRESORIER_CAISSIER);
        when(expenses.findByEventId(10L)).thenReturn(List.of());

        assertThat(service.getByEventId(10L)).isEmpty();
        verify(security).requireGroupeAccess(1L);
    }

    @Test
    void unMembreNeVoitPasLesDepenses() {
        when(security.getCurrentRole()).thenReturn(UserRole.MEMBRE);
        assertThatThrownBy(() -> service.getByEventId(10L)).isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void refuseUneDepenseSansDescriptionOuAMontantNul() {
        when(security.getCurrentRole()).thenReturn(UserRole.PRESIDENT);

        assertThatThrownBy(() -> service.create(10L, depense(" ", "10"))).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service.create(10L, depense("Repas", "0"))).isInstanceOf(IllegalArgumentException.class);
    }
}
