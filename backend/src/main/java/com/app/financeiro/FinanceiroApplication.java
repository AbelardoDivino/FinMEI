package com.app.financeiro;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Monólito modular. Os pacotes de domínio (auth, users, transactions, ...)
 * serão adicionados nas fases seguintes, sempre com separação por domínio.
 */
@SpringBootApplication
public class FinanceiroApplication {

    public static void main(String[] args) {
        SpringApplication.run(FinanceiroApplication.class, args);
    }
}
