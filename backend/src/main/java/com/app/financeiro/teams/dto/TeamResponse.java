package com.app.financeiro.teams.dto;

import com.app.financeiro.teams.model.Team;
import com.app.financeiro.users.dto.UserResponse;

import java.util.List;

public record TeamResponse(
    String id,
    String name,
    String ownerId,
    List<UserResponse> members,
    int limit,
    int availableSlots
) {
    public static TeamResponse of(Team team, List<UserResponse> members, int limit) {
        return new TeamResponse(
            team.getId(), team.getName(), team.getOwnerId(), members,
            limit, Math.max(0, limit - members.size())
        );
    }
}
