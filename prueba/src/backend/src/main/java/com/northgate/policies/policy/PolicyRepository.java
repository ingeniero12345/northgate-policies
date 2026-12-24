package com.northgate.policies.policy;

import com.northgate.policies.common.Page;
import com.northgate.policies.policy.Policy.Movement;
import com.northgate.policies.policy.Policy.MovementType;
import com.northgate.policies.policy.Policy.Version;
import com.northgate.policies.quote.Quote;
import com.northgate.policies.rating.BusinessType;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

@Repository
class PolicyRepository {

    /** The status is derived here and nowhere else, so filters and details always agree. */
    private static final String POLICIES = """
            (SELECT p.*, CASE WHEN p.cancelled_from IS NOT NULL THEN 'CANCELLED'
                              WHEN p.end_date < :today THEN 'EXPIRED'
                              ELSE 'ACTIVE' END AS status
             FROM policy p) policies
            """;

    private final JdbcClient jdbc;

    PolicyRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** Creates the policy row and returns its number. */
    String insert(Quote quote, Term term) {
        long sequence = jdbc.sql("SELECT NEXT VALUE FOR policy_number_seq").query(Long.class).single();
        String policyNumber = String.format(Locale.ROOT, "NC-%06d", sequence);
        jdbc.sql("""
                INSERT INTO policy (policy_number, quote_id, business_name, business_type, start_date, end_date)
                VALUES (:number, :quoteId, :name, :type, :start, :end)
                """)
                .param("number", policyNumber)
                .param("quoteId", quote.id())
                .param("name", quote.businessName())
                .param("type", quote.businessType().name())
                .param("start", term.start())
                .param("end", term.end())
                .update(new GeneratedKeyHolder(), "id");
        return policyNumber;
    }

    void addVersion(String policyNumber, Version version) {
        jdbc.sql("""
                INSERT INTO policy_version (policy_id, number, effective_date, insured_value, annual_premium)
                VALUES ((SELECT id FROM policy WHERE policy_number = :policy), :number, :date, :value, :premium)
                """)
                .param("policy", policyNumber)
                .param("number", version.number())
                .param("date", version.effectiveDate())
                .param("value", version.insuredValue())
                .param("premium", version.annualPremium())
                .update();
    }

    void addMovement(String policyNumber, MovementType type, LocalDate effectiveDate, BigDecimal amount,
            String recordedBy, Instant recordedAt, String reason) {
        jdbc.sql("""
                INSERT INTO premium_movement (policy_id, type, effective_date, amount, recorded_by, recorded_at, reason)
                VALUES ((SELECT id FROM policy WHERE policy_number = :policy), :type, :date, :amount, :by, :at, :reason)
                """)
                .param("policy", policyNumber)
                .param("type", type.name())
                .param("date", effectiveDate)
                .param("amount", amount)
                .param("by", recordedBy)
                .param("at", recordedAt.atOffset(ZoneOffset.UTC))
                .param("reason", reason)
                .update();
    }

    void cancel(String policyNumber, LocalDate from) {
        jdbc.sql("UPDATE policy SET cancelled_from = :from WHERE policy_number = :policy")
                .param("from", from).param("policy", policyNumber).update();
    }

    /** Serializes concurrent changes to one policy until the transaction ends. */
    void lock(String policyNumber) {
        jdbc.sql("SELECT id FROM policy WHERE policy_number = :policy FOR UPDATE")
                .param("policy", policyNumber).query(Long.class).optional();
    }

    Optional<Policy> find(String policyNumber, LocalDate today) {
        return jdbc.sql("SELECT * FROM " + POLICIES + " WHERE policy_number = :policy")
                .param("today", today).param("policy", policyNumber)
                .query((rs, row) -> new Policy(rs.getLong("id"), rs.getString("policy_number"),
                        rs.getLong("quote_id"), rs.getString("business_name"),
                        BusinessType.valueOf(rs.getString("business_type")),
                        PolicyStatus.valueOf(rs.getString("status")),
                        new Term(rs.getObject("start_date", LocalDate.class), rs.getObject("end_date", LocalDate.class)),
                        rs.getObject("cancelled_from", LocalDate.class),
                        versions(rs.getLong("id")), movements(rs.getLong("id"))))
                .optional();
    }

    Page<PolicySummary> search(String text, PolicyStatus status, Page.Request page, LocalDate today) {
        Map<String, Object> params = new HashMap<>(Map.of("today", today));
        String from = " FROM " + POLICIES + " WHERE 1 = 1";
        if (text != null && !text.isBlank()) {
            from += " AND (LOWER(policy_number) LIKE :text ESCAPE '!' OR LOWER(business_name) LIKE :text ESCAPE '!')";
            params.put("text", "%" + text.strip().toLowerCase(Locale.ROOT).replaceAll("([!%_])", "!$1") + "%");
        }
        if (status != null) {
            from += " AND status = :status";
            params.put("status", status.name());
        }
        long total = jdbc.sql("SELECT COUNT(*)" + from).params(params).query(Long.class).single();
        params.put("size", page.size());
        params.put("offset", page.offset());
        var items = jdbc.sql("SELECT *" + from + " ORDER BY id DESC LIMIT :size OFFSET :offset").params(params)
                .query((rs, row) -> new PolicySummary(rs.getString("policy_number"), rs.getString("business_name"),
                        BusinessType.valueOf(rs.getString("business_type")),
                        PolicyStatus.valueOf(rs.getString("status")),
                        rs.getObject("start_date", LocalDate.class), rs.getObject("end_date", LocalDate.class)))
                .list();
        return new Page<>(items, page.page(), page.size(), total);
    }

    private List<Version> versions(long policyId) {
        return jdbc.sql("SELECT * FROM policy_version WHERE policy_id = :id ORDER BY number").param("id", policyId)
                .query((rs, row) -> new Version(rs.getInt("number"), rs.getObject("effective_date", LocalDate.class),
                        rs.getBigDecimal("insured_value"), rs.getBigDecimal("annual_premium")))
                .list();
    }

    private List<Movement> movements(long policyId) {
        return jdbc.sql("SELECT * FROM premium_movement WHERE policy_id = :id ORDER BY id").param("id", policyId)
                .query((rs, row) -> new Movement(rs.getLong("id"), MovementType.valueOf(rs.getString("type")),
                        rs.getObject("effective_date", LocalDate.class), rs.getBigDecimal("amount"),
                        rs.getString("recorded_by"), rs.getObject("recorded_at", OffsetDateTime.class).toInstant(),
                        rs.getString("reason")))
                .list();
    }
}
