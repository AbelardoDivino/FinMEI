package com.app.financeiro.subscriptions.controller;

import com.app.financeiro.shared.api.ApiResponse;
import com.app.financeiro.subscriptions.dto.SubscriptionResponse;
import com.app.financeiro.subscriptions.service.SubscriptionService;
import com.app.financeiro.users.service.WorkspaceResolver;
import com.app.financeiro.users.service.UserService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/subscriptions")
public class SubscriptionController {

    private final SubscriptionService service;
    private final WorkspaceResolver workspaceResolver;
    private final UserService userService;
    private final String notificationUrl;

    public SubscriptionController(
        SubscriptionService service,
        WorkspaceResolver workspaceResolver,
        UserService userService,
        @Value("${app.api-public-url:http://localhost:8081}") String apiPublicUrl
    ) {
        this.service = service;
        this.workspaceResolver = workspaceResolver;
        this.userService = userService;
        this.notificationUrl = apiPublicUrl + "/api/v1/payments/webhooks/mercadopago";
    }

    @GetMapping("/me")
    public ApiResponse<SubscriptionResponse> me(@AuthenticationPrincipal String userId) {
        return ApiResponse.ok(service.current(workspaceResolver.resolve(userId)));
    }

    @PostMapping("/checkout")
    public ApiResponse<SubscriptionService.Checkout> checkout(
        @AuthenticationPrincipal String userId,
        @Valid @RequestBody CheckoutRequest request
    ) {
        String workspaceId = workspaceResolver.resolve(userId);
        String email = userService.me(userId).email();
        return ApiResponse.ok(service.checkout(userId, workspaceId, email, request.planCode(), notificationUrl),
            "Checkout iniciado — aguardando confirmação do provedor");
    }

    @PostMapping("/cancel")
    public ApiResponse<SubscriptionResponse> cancel(@AuthenticationPrincipal String userId) {
        return ApiResponse.ok(service.cancel(workspaceResolver.resolve(userId)), "Cancelamento registrado");
    }

    public record CheckoutRequest(@jakarta.validation.constraints.NotBlank String planCode) {
    }
}
