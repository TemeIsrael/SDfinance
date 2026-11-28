package com.example.event.service;

import com.example.common.exception.NotFoundException;
import com.example.common.model.UserRole;
import com.example.common.security.SecurityContextHelper;
import com.example.event.dto.*;
import com.example.event.model.*;
import com.example.event.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Dépenses rattachées à un événement.
 *
 * Droits (alignés sur la matrice du frontend, utils/permissions.js) :
 * - consultation : PRESIDENT et TRESORIER de son groupe, LEADER pour tous les groupes ;
 * - création / modification / suppression : PRESIDENT du groupe de l'événement uniquement.
 */
@Service
@RequiredArgsConstructor
public class ExpenseService {

    private final ExpenseRepository expenseRepository;
    private final EventRepository eventRepository;
    private final SecurityContextHelper securityHelper;

    public List<ExpenseDto> getByEventId(Long eventId) {
        UserRole role = securityHelper.getCurrentRole();
        if (role != UserRole.PRESIDENT && role != UserRole.TRESORIER_CAISSIER && role != UserRole.LEADER) {
            throw new AccessDeniedException("Accès refusé aux dépenses des événements");
        }
        Event event = findEvent(eventId);
        securityHelper.requireGroupeAccess(event.getGroupeId());
        return expenseRepository.findByEventId(eventId).stream().map(this::toDto).toList();
    }

    @Transactional
    public ExpenseDto create(Long eventId, CreateExpenseRequest request) {
        Event event = findEventForWrite(eventId);
        validate(request.getDescription(), request.getAmount());
        Expense expense = Expense.builder()
                .event(event)
                .description(request.getDescription().trim())
                .amount(request.getAmount())
                .date(request.getDate() != null ? request.getDate() : LocalDateTime.now())
                .build();
        return toDto(expenseRepository.save(expense));
    }

    @Transactional
    public ExpenseDto update(Long eventId, Long expenseId, UpdateExpenseRequest request) {
        findEventForWrite(eventId);
        Expense expense = findExpenseOfEvent(eventId, expenseId);
        validate(request.getDescription(), request.getAmount());
        expense.setDescription(request.getDescription().trim());
        expense.setAmount(request.getAmount());
        if (request.getDate() != null) {
            expense.setDate(request.getDate());
        }
        return toDto(expenseRepository.save(expense));
    }

    @Transactional
    public void delete(Long eventId, Long expenseId) {
        findEventForWrite(eventId);
        expenseRepository.delete(findExpenseOfEvent(eventId, expenseId));
    }

    // ------------------------------------------------------------------

    private Event findEvent(Long eventId) {
        return eventRepository.findById(eventId)
                .orElseThrow(() -> new NotFoundException("Événement introuvable : " + eventId));
    }

    /** Seul le président du groupe de l'événement peut en modifier les dépenses. */
    private Event findEventForWrite(Long eventId) {
        securityHelper.requireRole(UserRole.PRESIDENT);
        Event event = findEvent(eventId);
        securityHelper.requireGroupeAccess(event.getGroupeId());
        return event;
    }

    private Expense findExpenseOfEvent(Long eventId, Long expenseId) {
        Expense expense = expenseRepository.findById(expenseId)
                .orElseThrow(() -> new NotFoundException("Dépense introuvable : " + expenseId));
        if (!expense.getEvent().getId().equals(eventId)) {
            throw new IllegalArgumentException("Cette dépense n'appartient pas à l'événement " + eventId + ".");
        }
        return expense;
    }

    private static void validate(String description, BigDecimal amount) {
        if (description == null || description.isBlank()) {
            throw new IllegalArgumentException("La description de la dépense est obligatoire.");
        }
        if (amount == null || amount.signum() <= 0) {
            throw new IllegalArgumentException("Le montant de la dépense doit être supérieur à zéro.");
        }
    }

    private ExpenseDto toDto(Expense e) {
        ExpenseDto dto = new ExpenseDto();
        dto.setId(e.getId());
        dto.setDescription(e.getDescription());
        dto.setAmount(e.getAmount());
        dto.setDate(e.getDate());
        return dto;
    }
}
