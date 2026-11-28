package com.example.member.controller;

import com.example.common.internal.InternalApiGuard;
import com.example.member.dto.MemberSummaryDto;
import com.example.member.service.MemberService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * API interne (non exposée par Nginx, protégée par le jeton INTERNAL_API_TOKEN),
 * utilisée par le finance-service.
 */
@RestController
@RequestMapping("/internal/members")
@RequiredArgsConstructor
public class InternalMemberController {

    private final MemberService memberService;
    private final InternalApiGuard internalApiGuard;

    /** Fiches membres rattachées à un compte : permet à un MEMBRE de retrouver ses paiements. */
    @GetMapping("/ids")
    public List<Long> memberIdsOfAccount(@RequestParam String username,
                                         @RequestHeader(value = InternalApiGuard.HEADER, required = false) String token) {
        internalApiGuard.verify(token);
        return memberService.findMemberIdsByUsername(username);
    }

    /** Effectifs par groupe : alimente le rapport mensuel. */
    @GetMapping("/summary")
    public List<MemberSummaryDto> summary(@RequestHeader(value = InternalApiGuard.HEADER, required = false) String token) {
        internalApiGuard.verify(token);
        return memberService.getMembersSummaryInternal();
    }
}
