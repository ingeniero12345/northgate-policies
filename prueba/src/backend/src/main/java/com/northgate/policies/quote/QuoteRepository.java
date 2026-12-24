package com.northgate.policies.quote;

import com.northgate.policies.common.Page;
import com.northgate.policies.rating.BusinessType;
import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

@Repository
public class QuoteRepository {

    /** The status is derived here and nowhere else, so filters and details always agree. */
    private static final String QUOTES = """
            (SELECT q.*, p.policy_number,
                    CASE WHEN p.id IS NOT NULL THEN 'ISSUED'
                         WHEN q.review_status = 'REJECTED' THEN 'REJECTED'
                         WHEN q.valid_until < :today THEN 'EXPIRED'
                         WHEN q.review_status = 'PENDING' THEN 'PENDING_REVIEW'
                         ELSE 'READY' END AS status
             FROM quote q LEFT JOIN policy p ON p.quote_id = q.id) quotes
            """;

    private final JdbcClient jdbc;

    QuoteRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    long insert(String businessName, BusinessType type, BigDecimal insuredValue, LocalDate startDate,
            BigDecimal annualPremium, LocalDate validUntil, String createdBy, Instant createdAt,
            String reviewReason) {
        var key = new GeneratedKeyHolder();
        jdbc.sql("""
                INSERT INTO quote (business_name, business_type, insured_value, start_date, annual_premium,
                                   valid_until, created_by, created_at, review_status, review_reason)
                VALUES (:name, :type, :value, :start, :premium, :validUntil, :by, :at, :reviewStatus, :reviewReason)
                """)
                .param("name", businessName)
                .param("type", type.name())
                .param("value", insuredValue)
                .param("start", startDate)
                .param("premium", annualPremium)
                .param("validUntil", validUntil)
                .param("by", createdBy)
                .param("at", createdAt.atOffset(ZoneOffset.UTC))
                .param("reviewStatus", reviewReason == null ? "NOT_REQUIRED" : "PENDING")
                .param("reviewReason", reviewReason)
                .update(key, "id");
        return key.getKey().longValue();
    }

    /** Serializes concurrent decisions on one quote until the transaction ends. */
    public void lock(long id) {
        jdbc.sql("SELECT id FROM quote WHERE id = :id FOR UPDATE").param("id", id).query(Long.class).optional();
    }

    public Optional<Quote> find(long id, LocalDate today) {
        return jdbc.sql("SELECT * FROM " + QUOTES + " WHERE id = :id")
                .param("today", today).param("id", id)
                .query(QuoteRepository::map).optional();
    }

    Page<Quote> list(QuoteStatus status, Page.Request page, LocalDate today) {
        String from = " FROM " + QUOTES + (status == null ? "" : " WHERE status = '" + status.name() + "'");
        long total = jdbc.sql("SELECT COUNT(*)" + from).param("today", today).query(Long.class).single();
        var items = jdbc.sql("SELECT *" + from + " ORDER BY id DESC LIMIT :size OFFSET :offset")
                .param("today", today).param("size", page.size()).param("offset", page.offset())
                .query(QuoteRepository::map).list();
        return new Page<>(items, page.page(), page.size(), total);
    }

    void recordReview(long id, boolean approved, String reviewer, Instant at, String comment) {
        jdbc.sql("""
                UPDATE quote SET review_status = :status, reviewed_by = :by, reviewed_at = :at, review_comment = :comment
                WHERE id = :id
                """)
                .param("status", approved ? "APPROVED" : "REJECTED")
                .param("by", reviewer)
                .param("at", at.atOffset(ZoneOffset.UTC))
                .param("comment", comment)
                .param("id", id)
                .update();
    }

    private static Quote map(ResultSet rs, int row) throws SQLException {
        var reviewedAt = rs.getObject("reviewed_at", OffsetDateTime.class);
        return new Quote(rs.getLong("id"), rs.getString("business_name"),
                BusinessType.valueOf(rs.getString("business_type")), rs.getBigDecimal("insured_value"),
                rs.getObject("start_date", LocalDate.class), rs.getBigDecimal("annual_premium"),
                QuoteStatus.valueOf(rs.getString("status")), rs.getString("created_by"),
                rs.getObject("created_at", OffsetDateTime.class).toInstant(),
                rs.getObject("valid_until", LocalDate.class), rs.getString("review_reason"),
                rs.getString("reviewed_by"), reviewedAt == null ? null : reviewedAt.toInstant(),
                rs.getString("review_comment"), rs.getString("policy_number"));
    }
}
