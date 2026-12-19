package com.app.financeiro.mei.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.math.BigDecimal;
import java.time.Instant;

/** Snapshot do limite aplicável ao exercício — origem e versão ficam registradas. */
@Document(collection = "mei_profiles")
public class MeiProfile {

    @Id
    private String id;

    @Indexed
    private String workspaceId;

    private int taxYear;
    private BigDecimal annualLimit;
    private String source;
    private String version;
    private Instant createdAt = Instant.now();

    public MeiProfile() {
    }

    public MeiProfile(String workspaceId, int taxYear, BigDecimal annualLimit, String source, String version) {
        this.workspaceId = workspaceId;
        this.taxYear = taxYear;
        this.annualLimit = annualLimit;
        this.source = source;
        this.version = version;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getWorkspaceId() { return workspaceId; }
    public void setWorkspaceId(String workspaceId) { this.workspaceId = workspaceId; }
    public int getTaxYear() { return taxYear; }
    public void setTaxYear(int taxYear) { this.taxYear = taxYear; }
    public BigDecimal getAnnualLimit() { return annualLimit; }
    public void setAnnualLimit(BigDecimal annualLimit) { this.annualLimit = annualLimit; }
    public String getSource() { return source; }
    public void setSource(String source) { this.source = source; }
    public String getVersion() { return version; }
    public void setVersion(String version) { this.version = version; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
