package com.app.financeiro.users.controller;

import com.app.financeiro.shared.api.ApiResponse;
import com.app.financeiro.shared.exceptions.DomainException;
import com.app.financeiro.users.dto.ConsentResponse;
import com.app.financeiro.users.dto.PrivacyRequestResponse;
import com.app.financeiro.users.dto.UpdateUserRequest;
import com.app.financeiro.users.dto.UserResponse;
import com.app.financeiro.users.model.User;
import com.app.financeiro.users.repository.UserRepository;
import com.app.financeiro.users.service.UserService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/users")
public class UserController {

    private final UserService userService;
    private final UserRepository userRepository;
    private final boolean devEntitlementsEnabled;

    public UserController(
        UserService userService,
        UserRepository userRepository,
        @Value("${app.dev-entitlements:false}") boolean devEntitlementsEnabled
    ) {
        this.userService = userService;
        this.userRepository = userRepository;
        this.devEntitlementsEnabled = devEntitlementsEnabled;
    }

    @GetMapping("/me")
    public ApiResponse<UserResponse> me(@AuthenticationPrincipal String userId) {
        return ApiResponse.ok(userService.me(userId));
    }

    @PutMapping("/me")
    public ApiResponse<UserResponse> update(
        @AuthenticationPrincipal String userId,
        @Valid @RequestBody UpdateUserRequest request
    ) {
        return ApiResponse.ok(userService.update(userId, request), "Perfil atualizado");
    }

    @GetMapping("/me/export")
    public ApiResponse<Map<String, Object>> export(@AuthenticationPrincipal String userId) {
        return ApiResponse.ok(userService.exportData(userId));
    }

    @GetMapping("/me/consents")
    public ApiResponse<List<ConsentResponse>> consents(@AuthenticationPrincipal String userId) {
        return ApiResponse.ok(userService.consents(userId));
    }

    @PutMapping("/me/consents")
    public ApiResponse<ConsentResponse> updateConsent(
        @AuthenticationPrincipal String userId,
        @Valid @RequestBody ConsentRequest request
    ) {
        return ApiResponse.ok(userService.updateConsent(userId, request.key(), request.enabled()));
    }

    @GetMapping("/me/privacy-requests")
    public ApiResponse<List<PrivacyRequestResponse>> privacyRequests(@AuthenticationPrincipal String userId) {
        return ApiResponse.ok(userService.privacyRequests(userId));
    }

    @PostMapping("/me/privacy-requests")
    public ApiResponse<PrivacyRequestResponse> createPrivacyRequest(
        @AuthenticationPrincipal String userId,
        @Valid @RequestBody PrivacyRequestRequest request
    ) {
        return ApiResponse.ok(userService.createRequest(userId, request.type()), "Solicitação registrada");
    }

    @DeleteMapping("/me")
    public ApiResponse<UserResponse> requestDeletion(@AuthenticationPrincipal String userId) {
        return ApiResponse.ok(userService.requestDeletion(userId), "Solicitação de exclusão registrada");
    }

    /** Helper EXCLUSIVO DE DESENVOLVIMENTO para testar direitos de plano sem pagamento real. */
    @PostMapping("/dev-plan")
    public ApiResponse<UserResponse> assignPlanForTesting(
        @AuthenticationPrincipal String userId,
        @RequestBody DevPlanRequest request
    ) {
        if (!devEntitlementsEnabled) {
            throw new DomainException("DEV_ENDPOINT_DISABLED", "Endpoint disponível apenas em desenvolvimento");
        }
        User user = userRepository.findById(userId)
            .orElseThrow(DomainException::userNotFound);
        user.setPlanCode(request.planCode());
        return ApiResponse.ok(UserResponse.from(userRepository.save(user)), "Plano alterado (apenas dev)");
    }

    public record DevPlanRequest(String planCode) {
    }

    public record ConsentRequest(@jakarta.validation.constraints.NotBlank String key, boolean enabled) {
    }

    public record PrivacyRequestRequest(@jakarta.validation.constraints.NotBlank String type) {
    }
}
