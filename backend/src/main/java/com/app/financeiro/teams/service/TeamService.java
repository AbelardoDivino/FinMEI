package com.app.financeiro.teams.service;

import com.app.financeiro.shared.audit.AuditService;
import com.app.financeiro.shared.exceptions.DomainException;
import com.app.financeiro.subscriptions.service.PlanService;
import com.app.financeiro.subscriptions.service.SubscriptionService;
import com.app.financeiro.teams.dto.TeamResponse;
import com.app.financeiro.teams.model.Team;
import com.app.financeiro.teams.repository.TeamRepository;
import com.app.financeiro.users.dto.UserResponse;
import com.app.financeiro.users.model.User;
import com.app.financeiro.users.repository.UserRepository;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/** Workspace de equipe do Premium Plus: até 10 contas operando no mesmo conjunto de dados. */
@Service
public class TeamService {

    private static final String PLUS = "PREMIUM_PLUS_MONTHLY";

    private final TeamRepository teamRepository;
    private final UserRepository userRepository;
    private final PlanService planService;
    private final SubscriptionService subscriptionService;
    private final AuditService auditService;

    public TeamService(
        TeamRepository teamRepository,
        UserRepository userRepository,
        PlanService planService,
        SubscriptionService subscriptionService,
        AuditService auditService
    ) {
        this.teamRepository = teamRepository;
        this.userRepository = userRepository;
        this.planService = planService;
        this.subscriptionService = subscriptionService;
        this.auditService = auditService;
    }

    public TeamResponse create(String ownerUserId, String name) {
        User owner = requirePlus(ownerUserId);
        if (teamRepository.findByOwnerId(ownerUserId).isPresent()) {
            throw new DomainException("TEAM_ALREADY_EXISTS", "Este usuário já possui uma equipe");
        }
        Team team = teamRepository.save(new Team(name == null || name.isBlank() ? "Minha equipe" : name.trim(), ownerUserId));
        owner.setWorkspaceId(team.getId());
        userRepository.save(owner);
        auditService.log(ownerUserId, "TEAM_CREATED");
        return toResponse(team);
    }

    /** Retorna vazio quando o usuário não tem equipe (200 com data null, sem 400 no console). */
    public Optional<TeamResponse> getMine(String userId) {
        return teamRepository.findByOwnerId(userId)
            .or(() -> teamRepository.findByMemberIdsContaining(userId))
            .map(this::toResponse);
    }

    public TeamResponse addMember(String ownerUserId, String email) {
        Team team = teamRepository.findByOwnerId(ownerUserId)
            .orElseThrow(() -> new DomainException("TEAM_NOT_FOUND", "Crie uma equipe antes de adicionar contas"));
        requirePlus(ownerUserId);

        int limit = planService.teamAccountLimit(PLUS);
        if (team.getMemberIds().size() >= limit) {
            throw new DomainException("TEAM_LIMIT_REACHED",
                "Limite de " + limit + " contas atingido para o plano Premium Plus");
        }

        String normalized = email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
        User member = userRepository.findByEmail(normalized)
            .orElseThrow(() -> new DomainException("USER_NOT_FOUND", "Usuário não encontrado"));
        if (team.getMemberIds().contains(member.getId())) {
            throw new DomainException("ALREADY_MEMBER", "Este usuário já está na equipe");
        }

        team.setMemberIds(new ArrayList<>(team.getMemberIds()));
        team.getMemberIds().add(member.getId());
        teamRepository.save(team);
        member.setWorkspaceId(team.getId());
        userRepository.save(member);
        auditService.log(ownerUserId, "TEAM_MEMBER_ADDED");
        return toResponse(team);
    }

    public TeamResponse removeMember(String ownerUserId, String memberUserId) {
        Team team = teamRepository.findByOwnerId(ownerUserId)
            .orElseThrow(() -> new DomainException("TEAM_NOT_FOUND", "Equipe não encontrada"));
        if (memberUserId.equals(team.getOwnerId())) {
            throw new DomainException("CANNOT_REMOVE_OWNER", "O dono não pode ser removido");
        }
        User member = userRepository.findById(memberUserId)
            .orElseThrow(() -> new DomainException("USER_NOT_FOUND", "Usuário não encontrado"));
        if (!team.getMemberIds().contains(memberUserId)) return toResponse(team);

        team.setMemberIds(new ArrayList<>(team.getMemberIds()));
        team.getMemberIds().remove(memberUserId);
        teamRepository.save(team);
        member.setWorkspaceId(member.getId());
        userRepository.save(member);
        auditService.log(ownerUserId, "TEAM_MEMBER_REMOVED");
        return toResponse(team);
    }

    private User requirePlus(String userId) {
        User user = userRepository.findById(userId)
            .orElseThrow(DomainException::userNotFound);
        boolean activeSubscription = PLUS.equals(subscriptionService.activePlanCode(userId));
        boolean devPlan = PLUS.equals(user.getPlanCode()); // helper de desenvolvimento
        if (!activeSubscription && !devPlan) {
            throw new DomainException("PLAN_NOT_ALLOWED",
                "Recurso disponível apenas no plano Premium Plus");
        }
        return user;
    }

    private TeamResponse toResponse(Team team) {
        List<UserResponse> members = team.getMemberIds().stream()
            .map(userRepository::findById)
            .filter(java.util.Optional::isPresent)
            .map(java.util.Optional::get)
            .map(UserResponse::from)
            .toList();
        return TeamResponse.of(team, members, planService.teamAccountLimit(PLUS));
    }
}
