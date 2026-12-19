package com.app.financeiro.teams.service;

import com.app.financeiro.shared.audit.AuditService;
import com.app.financeiro.subscriptions.service.SubscriptionService;
import com.app.financeiro.shared.exceptions.DomainException;
import com.app.financeiro.subscriptions.service.PlanService;
import com.app.financeiro.teams.dto.TeamResponse;
import com.app.financeiro.teams.model.Team;
import com.app.financeiro.teams.repository.TeamRepository;
import com.app.financeiro.users.model.User;
import com.app.financeiro.users.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TeamServiceTest {

    @Mock private TeamRepository teamRepository;
    @Mock private UserRepository userRepository;
    @Mock private PlanService planService;
    @Mock private SubscriptionService subscriptionService;
    @Mock private AuditService auditService;

    private TeamService service;

    @BeforeEach
    void setUp() {
        service = new TeamService(teamRepository, userRepository, planService,
            subscriptionService, auditService);
    }

    private User user(String id, String email, String plan) {
        User user = new User("Nome", email, "hash", null);
        user.setId(id);
        user.setWorkspaceId(id);
        user.setPlanCode(plan);
        return user;
    }

    @Test
    void planoComumNaoPodeCriarEquipe() {
        when(userRepository.findById("u1")).thenReturn(Optional.of(user("u1", "a@teste.com", "PREMIUM_MONTHLY")));

        DomainException ex = assertThrows(DomainException.class, () -> service.create("u1", "Equipe"));
        assertEquals("PLAN_NOT_ALLOWED", ex.getCode());
        verify(teamRepository, never()).save(any());
    }

    @Test
    void premiumPlusCriaEquipeEWorkspaceDoDono() {
        User owner = user("owner", "owner@teste.com", "PREMIUM_PLUS_MONTHLY");
        when(userRepository.findById("owner")).thenReturn(Optional.of(owner));
        when(teamRepository.findByOwnerId("owner")).thenReturn(Optional.empty());
        when(teamRepository.save(any(Team.class))).thenAnswer(inv -> {
            Team team = inv.getArgument(0);
            team.setId("team1");
            return team;
        });
        when(planService.teamAccountLimit("PREMIUM_PLUS_MONTHLY")).thenReturn(10);
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        TeamResponse result = service.create("owner", "Empresa");

        assertEquals("Empresa", result.name());
        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(saved.capture());
        assertEquals("team1", saved.getValue().getWorkspaceId());
    }

    @Test
    void limiteDe10ContasERespeitado() {
        User owner = user("owner", "owner@teste.com", "PREMIUM_PLUS_MONTHLY");
        Team team = new Team("Empresa", "owner");
        team.setId("team1");
        team.setMemberIds(new ArrayList<>(java.util.stream.IntStream.range(0, 10)
            .mapToObj(i -> "m" + i).toList()));
        when(teamRepository.findByOwnerId("owner")).thenReturn(Optional.of(team));
        when(userRepository.findById("owner")).thenReturn(Optional.of(owner));
        when(planService.teamAccountLimit("PREMIUM_PLUS_MONTHLY")).thenReturn(10);

        DomainException ex = assertThrows(DomainException.class,
            () -> service.addMember("owner", "novo@teste.com"));
        assertEquals("TEAM_LIMIT_REACHED", ex.getCode());
        verify(teamRepository, never()).save(any());
    }

    @Test
    void membroPassaAOperarNoWorkspaceDaEquipe() {
        User owner = user("owner", "owner@teste.com", "PREMIUM_PLUS_MONTHLY");
        User member = user("m1", "membro@teste.com", "PREMIUM_MONTHLY");
        Team team = new Team("Empresa", "owner");
        team.setId("team1");
        when(teamRepository.findByOwnerId("owner")).thenReturn(Optional.of(team));
        when(userRepository.findById("owner")).thenReturn(Optional.of(owner));
        when(userRepository.findByEmail("membro@teste.com")).thenReturn(Optional.of(member));
        when(userRepository.findById("m1")).thenReturn(Optional.of(member));
        when(planService.teamAccountLimit("PREMIUM_PLUS_MONTHLY")).thenReturn(10);
        when(teamRepository.save(any(Team.class))).thenAnswer(inv -> inv.getArgument(0));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        TeamResponse result = service.addMember("owner", "membro@teste.com");

        assertEquals(2, result.members().size());
        assertEquals("team1", member.getWorkspaceId());
    }
}
