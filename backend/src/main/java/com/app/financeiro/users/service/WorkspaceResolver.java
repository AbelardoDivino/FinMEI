package com.app.financeiro.users.service;

import com.app.financeiro.users.model.User;
import com.app.financeiro.users.repository.UserRepository;
import org.springframework.stereotype.Service;

/**
 * Resolve o workspace do usuário autenticado. Usuários de equipe compartilham o mesmo workspace;
 * usuários comuns operam no próprio id. Nenhum workspace vem do cliente.
 */
@Service
public class WorkspaceResolver {

    private final UserRepository userRepository;

    public WorkspaceResolver(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public String resolve(String userId) {
        return userRepository.findById(userId)
            .map(User::getWorkspaceId)
            .filter(id -> id != null && !id.isBlank())
            .orElse(userId);
    }
}
