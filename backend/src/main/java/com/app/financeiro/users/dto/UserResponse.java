package com.app.financeiro.users.dto;

import com.app.financeiro.users.model.AccountStatus;
import com.app.financeiro.users.model.TaxRegime;
import com.app.financeiro.users.model.User;

public record UserResponse(
    String id,
    String name,
    String email,
    TaxRegime taxRegime,
    AccountStatus accountStatus,
    String planCode
) {
    public static UserResponse from(User user) {
        return new UserResponse(
            user.getId(), user.getName(), user.getEmail(),
            user.getTaxRegime(), user.getAccountStatus(), user.getPlanCode()
        );
    }
}
