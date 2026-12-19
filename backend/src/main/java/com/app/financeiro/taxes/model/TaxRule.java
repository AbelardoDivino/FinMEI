package com.app.financeiro.taxes.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Regra tributária configurável e versionada. Nenhuma alíquota oficial é inventada: o seed
 * ilustrativo tem taxa 0 e origem explicitamente não validada.
 */
@Document(collection = "tax_rules")
public class TaxRule {

    @Id
    private String id;
    private String code;
    private String description;
    private BigDecimal rate;
    private String source;
    private String version;
    private LocalDate effectiveFrom;
    private LocalDate effectiveTo;
    private boolean active = true;

    public TaxRule() {
    }

    public TaxRule(String code, String description, BigDecimal rate, String source,
                   String version, LocalDate effectiveFrom) {
        this.code = code;
        this.description = description;
        this.rate = rate;
        this.source = source;
        this.version = version;
        this.effectiveFrom = effectiveFrom;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public BigDecimal getRate() { return rate; }
    public void setRate(BigDecimal rate) { this.rate = rate; }
    public String getSource() { return source; }
    public void setSource(String source) { this.source = source; }
    public String getVersion() { return version; }
    public void setVersion(String version) { this.version = version; }
    public LocalDate getEffectiveFrom() { return effectiveFrom; }
    public void setEffectiveFrom(LocalDate effectiveFrom) { this.effectiveFrom = effectiveFrom; }
    public LocalDate getEffectiveTo() { return effectiveTo; }
    public void setEffectiveTo(LocalDate effectiveTo) { this.effectiveTo = effectiveTo; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}
