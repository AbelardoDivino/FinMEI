package com.app.financeiro.users.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Document(collection = "users")
public class User {

    @Id
    private String id;

    /** E-mail normalizado (minúsculas, sem espaços). Índice único. */
    @Indexed(unique = true)
    private String email;

    private String name;
    private String passwordHash;
    private TaxRegime taxRegime = TaxRegime.NAO_INFORMADO;
    private AccountStatus accountStatus = AccountStatus.ACTIVE;

    /** Plano contratado. Todo usuário começa no Premium; Plus habilita equipe. */
    private String planCode = "PREMIUM_MONTHLY";

    /** Workspace cujos dados o usuário pode operar. Por padrão, o próprio id. */
    private String workspaceId;

    /** Identificador estável da conta Google (sub). Nulo para cadastros por senha. */
    @Indexed(unique = true, sparse = true)
    private String googleSub;

    private Instant createdAt;

    public User() {
    }

    public User(String name, String email, String passwordHash, TaxRegime taxRegime) {
        this.name = name;
        this.email = email;
        this.passwordHash = passwordHash;
        this.taxRegime = taxRegime == null ? TaxRegime.NAO_INFORMADO : taxRegime;
        this.accountStatus = AccountStatus.ACTIVE;
        this.createdAt = Instant.now();
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public TaxRegime getTaxRegime() {
        return taxRegime;
    }

    public void setTaxRegime(TaxRegime taxRegime) {
        this.taxRegime = taxRegime;
    }

    public AccountStatus getAccountStatus() {
        return accountStatus;
    }

    public void setAccountStatus(AccountStatus accountStatus) {
        this.accountStatus = accountStatus;
    }

    public String getPlanCode() {
        return planCode;
    }

    public void setPlanCode(String planCode) {
        this.planCode = planCode;
    }

    public String getWorkspaceId() {
        return workspaceId;
    }

    public void setWorkspaceId(String workspaceId) {
        this.workspaceId = workspaceId;
    }

    public String getGoogleSub() {
        return googleSub;
    }

    public void setGoogleSub(String googleSub) {
        this.googleSub = googleSub;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}
