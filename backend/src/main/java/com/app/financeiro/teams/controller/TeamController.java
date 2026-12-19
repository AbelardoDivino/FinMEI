package com.app.financeiro.teams.controller;

import com.app.financeiro.shared.api.ApiResponse;
import com.app.financeiro.teams.dto.TeamResponse;
import com.app.financeiro.teams.service.TeamService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/teams")
public class TeamController {

    private final TeamService teamService;

    public TeamController(TeamService teamService) {
        this.teamService = teamService;
    }

    @GetMapping("/me")
    public ApiResponse<TeamResponse> mine(@AuthenticationPrincipal String userId) {
        return ApiResponse.ok(teamService.getMine(userId).orElse(null));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<TeamResponse>> create(
        @AuthenticationPrincipal String userId,
        @Valid @RequestBody CreateTeamRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(ApiResponse.ok(teamService.create(userId, request.name()), "Equipe criada"));
    }

    @PostMapping("/members")
    public ApiResponse<TeamResponse> addMember(
        @AuthenticationPrincipal String userId,
        @Valid @RequestBody AddMemberRequest request
    ) {
        return ApiResponse.ok(teamService.addMember(userId, request.email()), "Conta adicionada à equipe");
    }

    @DeleteMapping("/members/{memberUserId}")
    public ApiResponse<TeamResponse> removeMember(
        @AuthenticationPrincipal String userId,
        @PathVariable String memberUserId
    ) {
        return ApiResponse.ok(teamService.removeMember(userId, memberUserId), "Conta removida da equipe");
    }

    public record CreateTeamRequest(String name) {
    }

    public record AddMemberRequest(@jakarta.validation.constraints.Email String email) {
    }
}
