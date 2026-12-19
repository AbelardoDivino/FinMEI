package com.app.financeiro.auth.controller;

import com.app.financeiro.auth.dto.AuthResponse;
import com.app.financeiro.auth.security.CookieService;
import com.app.financeiro.auth.service.AuthService;
import com.app.financeiro.shared.api.GlobalExceptionHandler;
import com.app.financeiro.shared.exceptions.DomainException;
import com.app.financeiro.users.dto.UserResponse;
import com.app.financeiro.users.service.UserService;
import com.app.financeiro.users.model.AccountStatus;
import com.app.financeiro.users.model.TaxRegime;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

    @Mock private AuthService authService;
    @Mock private CookieService cookieService;
    @Mock private UserService userService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
            .standaloneSetup(new AuthController(authService, cookieService, userService))
            .setControllerAdvice(new GlobalExceptionHandler())
            .build();
    }

    @Test
    void registerComEmailInvalidoRetorna400ComCodigoDeValidacao() throws Exception {
        mockMvc.perform(post("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"name":"Maria","email":"invalido","password":"senha12345","taxRegime":"MEI"}
                    """))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.success").value(false))
            .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));
    }

    @Test
    void loginValidoRetornaEnvelopeDeSucesso() throws Exception {
        var user = new UserResponse("u1", "Maria", "maria@teste.com", TaxRegime.MEI,
            AccountStatus.ACTIVE, "PREMIUM_MONTHLY");
        when(authService.login(any(), any())).thenReturn(new AuthResponse(user, 900L));

        mockMvc.perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"email":"maria@teste.com","password":"senha12345"}
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.success").value(true))
            .andExpect(jsonPath("$.data.user.email").value("maria@teste.com"))
            .andExpect(jsonPath("$.data.expiresInSeconds").value(900));
    }

    @Test
    void sessaoAnonimaRetorna200ComDataNull() throws Exception {
        when(authService.refresh(any(), any())).thenThrow(DomainException.invalidToken());
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                .get("/api/v1/auth/session"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.success").value(true))
            .andExpect(jsonPath("$.data").isEmpty());
    }

    @Test
    void logoutSempreRetornaSucessoMesmoSemCookie() throws Exception {
        mockMvc.perform(post("/api/v1/auth/logout"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.success").value(true));
    }
}
