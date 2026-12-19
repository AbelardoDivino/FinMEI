package com.app.financeiro.subscriptions.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.math.BigDecimal;
import java.util.List;

/** Catálogo de planos centralizado no backend — o frontend nunca define preço ou limite. */
@Document(collection = "plans")
public class Plan {

    @Id
    private String code;

    private String name;
    private BigDecimal amount;
    private String currency = "BRL";
    private String interval;
    private List<String> features;
    private int teamAccountLimit;
    private boolean active = true;

    public Plan() {
    }

    public Plan(String code, String name, BigDecimal amount, String interval,
                List<String> features, int teamAccountLimit) {
        this.code = code;
        this.name = name;
        this.amount = amount;
        this.interval = interval;
        this.features = features;
        this.teamAccountLimit = teamAccountLimit;
    }

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }
    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }
    public String getInterval() { return interval; }
    public void setInterval(String interval) { this.interval = interval; }
    public List<String> getFeatures() { return features; }
    public void setFeatures(List<String> features) { this.features = features; }
    public int getTeamAccountLimit() { return teamAccountLimit; }
    public void setTeamAccountLimit(int teamAccountLimit) { this.teamAccountLimit = teamAccountLimit; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}
