package com.northgate.policies;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/** The acceptance criteria, exercised through HTTP against the real database. */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:api;DB_CLOSE_DELAY=-1;LOCK_TIMEOUT=5000")
@AutoConfigureMockMvc
class ApiTest {

    static final LocalDate TODAY = LocalDate.of(2027, 1, 1);

    static class MovableClock extends Clock {
        private LocalDate date = TODAY;

        void moveTo(LocalDate date) {
            this.date = date;
        }

        @Override
        public ZoneId getZone() {
            return ZoneId.of("Europe/Madrid");
        }

        @Override
        public Clock withZone(ZoneId zone) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Instant instant() {
            return date.atTime(12, 0).atZone(getZone()).toInstant();
        }
    }

    @TestConfiguration
    static class Config {
        @Bean
        @Primary
        MovableClock testClock() {
            return new MovableClock();
        }
    }

    @Autowired MockMvc mvc;
    @Autowired MovableClock clock;
    @Autowired JdbcClient jdbc;

    @BeforeEach
    void resetDate() {
        clock.moveTo(TODAY);
    }

    // R01

    @Test
    void createsAQuote() throws Exception {
        quote("Bar Luna", "RESTAURANT", "100000", TODAY)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.annualPremium").value(340.00))
                .andExpect(jsonPath("$.status").value("READY"))
                .andExpect(jsonPath("$.validUntil").value("2027-01-31"))
                .andExpect(jsonPath("$.reviewReason").value(nullValue()));
    }

    @ParameterizedTest
    @CsvSource({"9999.99,400", "10000,201", "2000000,201", "2000000.01,400", "10000.001,400"})
    void limitsTheInsuredValue(String value, int expected) throws Exception {
        quote("Limits", "OFFICE", value, TODAY).andExpect(status().is(expected));
    }

    @ParameterizedTest
    @CsvSource({"-1,400", "0,201", "60,201", "61,400"})
    void limitsTheStartDate(int days, int expected) throws Exception {
        quote("Dates", "OFFICE", "100000", TODAY.plusDays(days)).andExpect(status().is(expected));
    }

    // R02

    @Test
    void issuesAPolicyWithThePremiumOfTheQuote() throws Exception {
        long id = quoteId("Issue", "OFFICE", "200000", TODAY.plusDays(10));
        send("/api/quotes/" + id + "/issue", "ana", "")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.startDate").value("2027-01-11"))
                .andExpect(jsonPath("$.endDate").value("2028-01-10"))
                .andExpect(jsonPath("$.premiumInForce").value(240.00))
                .andExpect(jsonPath("$.versions", hasSize(1)))
                .andExpect(jsonPath("$.movements", hasSize(1)))
                .andExpect(jsonPath("$.movements[0].type").value("ISSUE"))
                .andExpect(jsonPath("$.movements[0].amount").value(240.00))
                .andExpect(jsonPath("$.movements[0].recordedBy").value("ana"))
                .andExpect(jsonPath("$.movements[0].reason").value("Issued from quote " + id));
        expectError(send("/api/quotes/" + id + "/issue", "ana", ""), 409, "QUOTE_ALREADY_ISSUED");
    }

    @Test
    void aQuoteIsValidForThirtyDays() throws Exception {
        long lastDay = quoteId("Last day", "OFFICE", "200000", TODAY.plusDays(40));
        long expired = quoteId("Expired", "OFFICE", "200000", TODAY.plusDays(40));
        clock.moveTo(TODAY.plusDays(30));
        send("/api/quotes/" + lastDay + "/issue", "ana", "").andExpect(status().isCreated());
        clock.moveTo(TODAY.plusDays(31));
        expectError(send("/api/quotes/" + expired + "/issue", "ana", ""), 409, "QUOTE_EXPIRED");
    }

    @Test
    void doesNotCoverDaysAlreadyPast() throws Exception {
        long id = quoteId("Past", "OFFICE", "200000", TODAY);
        clock.moveTo(TODAY.plusDays(1));
        expectError(send("/api/quotes/" + id + "/issue", "ana", ""), 409, "QUOTE_START_DATE_PASSED");
    }

    @Test
    void simultaneousIssuesCreateOnePolicy() throws Exception {
        long id = quoteId("Race", "OFFICE", "200000", TODAY);
        Callable<Integer> issue = () -> send("/api/quotes/" + id + "/issue", "ana", "")
                .andReturn().getResponse().getStatus();
        var pool = Executors.newFixedThreadPool(8);
        try {
            var statuses = new java.util.ArrayList<Integer>();
            for (var result : pool.invokeAll(java.util.Collections.nCopies(8, issue))) {
                statuses.add(result.get());
            }
            assertThat(statuses).containsOnlyOnce(201).containsOnly(201, 409);
        } finally {
            pool.shutdown();
        }
        assertThat(jdbc.sql("SELECT COUNT(*) FROM policy WHERE quote_id = " + id).query(Long.class).single())
                .isEqualTo(1);
    }

    // R03, R05

    @Test
    void endorsementChargesTheDaysRemaining() throws Exception {
        String policy = policy("Endorse", "OFFICE", "200000", TODAY); // 240.00
        LocalDate date = LocalDate.of(2027, 9, 23);                   // 100 days left
        endorse(policy, "300000", date)                               // 360.00
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.versions", hasSize(2)))
                .andExpect(jsonPath("$.movements[1].type").value("ENDORSEMENT"))
                .andExpect(jsonPath("$.movements[1].amount").value(32.88))
                .andExpect(jsonPath("$.premiumInForce").value(240.00)); // not yet effective
        endorse(policy, "200000", date).andExpect(jsonPath("$.movements[2].amount").value(-32.88));
        endorse(policy, "300000", date);
        clock.moveTo(date);
        mvc.perform(get("/api/policies/" + policy))
                .andExpect(jsonPath("$.premiumInForce").value(360.00))
                .andExpect(jsonPath("$.insuredValue").value(300000.00));
    }

    @Test
    void recordsAMovementEvenWhenTheMinimumPremiumMakesItZero() throws Exception {
        String policy = policy("Minimum", "OFFICE", "10000", TODAY);
        endorse(policy, "20000", TODAY).andExpect(jsonPath("$.movements[1].amount").value(0.00));
    }

    @Test
    void rejectsInvalidEndorsements() throws Exception {
        String policy = policy("Rules", "OFFICE", "200000", TODAY.plusDays(10));
        expectError(endorse(policy, "300000", TODAY.plusDays(9)), 422, "EFFECTIVE_DATE_OUT_OF_RANGE");
        expectError(endorse(policy, "300000", LocalDate.of(2028, 1, 11)), 422, "EFFECTIVE_DATE_OUT_OF_RANGE");
        expectError(endorse(policy, "200000.00", TODAY.plusDays(10)), 422, "INSURED_VALUE_UNCHANGED");
        endorse(policy, "300000", TODAY.plusDays(50)).andExpect(status().isCreated());
        expectError(endorse(policy, "400000", TODAY.plusDays(49)), 422, "CHANGE_OUT_OF_ORDER");
        clock.moveTo(TODAY.plusDays(60));
        expectError(endorse(policy, "400000", TODAY.plusDays(59)), 422, "EFFECTIVE_DATE_OUT_OF_RANGE");
        clock.moveTo(LocalDate.of(2028, 1, 11));
        expectError(endorse(policy, "400000", LocalDate.of(2028, 1, 11)), 409, "POLICY_EXPIRED");
    }

    // R04

    @Test
    void cancellationRefundsTheDaysRemaining() throws Exception {
        String policy = policy("Cancel", "OFFICE", "304166.67", TODAY); // 365.00
        LocalDate lastDay = LocalDate.of(2027, 12, 31);
        cancel(policy, lastDay)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("CANCELLED"))
                .andExpect(jsonPath("$.movements[1].amount").value(-1.00))
                .andExpect(jsonPath("$.premiumInForce").value(365.00));
        expectError(cancel(policy, lastDay), 409, "POLICY_CANCELLED");
        expectError(endorse(policy, "400000", lastDay), 409, "POLICY_CANCELLED");
        clock.moveTo(lastDay);
        mvc.perform(get("/api/policies/" + policy)).andExpect(jsonPath("$.premiumInForce").value(0.00));
    }

    @Test
    void cancellingOnTheFirstDayRefundsEverything() throws Exception {
        cancel(policy("Full refund", "OFFICE", "200000", TODAY), TODAY)
                .andExpect(jsonPath("$.movements[1].amount").value(-240.00))
                .andExpect(jsonPath("$.premiumInForce").value(0.00));
    }

    // R06

    @Test
    void searchesFiltersAndPaginates() throws Exception {
        String first = policy("Zeta 100% One", "OFFICE", "200000", TODAY);
        policy("Zeta Two", "OFFICE", "200000", TODAY);
        cancel(policy("Zeta Three", "OFFICE", "200000", TODAY), TODAY);

        mvc.perform(get("/api/policies").param("q", "zETA").param("size", "2"))
                .andExpect(jsonPath("$.total").value(3))
                .andExpect(jsonPath("$.items", hasSize(2)))
                .andExpect(jsonPath("$.items[0].businessName").value("Zeta Three"));
        mvc.perform(get("/api/policies").param("q", "zeta").param("size", "2").param("page", "1"))
                .andExpect(jsonPath("$.items", hasSize(1)));
        mvc.perform(get("/api/policies").param("q", "zeta").param("status", "CANCELLED"))
                .andExpect(jsonPath("$.total").value(1));
        mvc.perform(get("/api/policies").param("q", "0%")).andExpect(jsonPath("$.total").value(1));
        mvc.perform(get("/api/policies").param("q", first.toLowerCase())).andExpect(jsonPath("$.total").value(1));
        clock.moveTo(LocalDate.of(2028, 1, 1));
        mvc.perform(get("/api/policies").param("q", "zeta").param("status", "EXPIRED"))
                .andExpect(jsonPath("$.total").value(2));
    }

    // R07

    @ParameterizedTest
    @CsvSource({"WORKSHOP,400000,READY", "WORKSHOP,400000.01,PENDING_REVIEW", "RESTAURANT,500000.01,PENDING_REVIEW",
            "RETAIL_SHOP,750000.01,PENDING_REVIEW", "OFFICE,1000000,READY", "OFFICE,1000000.01,PENDING_REVIEW"})
    void decidesWhichQuotesNeedReview(String type, String value, String expected) throws Exception {
        quote("Review", type, value, TODAY).andExpect(jsonPath("$.status").value(expected));
    }

    @Test
    void aPendingQuoteNeedsTheApprovalOfAnotherAgent() throws Exception {
        long id = quoteId("Big workshop", "WORKSHOP", "450000", TODAY);
        String approve = "{\"decision\":\"APPROVE\",\"reason\":\"Sprinklers checked\"}";
        expectError(send("/api/quotes/" + id + "/issue", "ana", ""), 409, "QUOTE_REVIEW_PENDING");
        expectError(send("/api/quotes/" + id + "/review", "Ana", approve), 409, "REVIEWER_IS_CREATOR");
        send("/api/quotes/" + id + "/review", "Jos%C3%A9", approve)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("READY"))
                .andExpect(jsonPath("$.reviewedBy").value("José"))
                .andExpect(jsonPath("$.reviewReason").value(containsString("400,000.00")));
        expectError(send("/api/quotes/" + id + "/review", "eva", approve), 409, "QUOTE_NOT_PENDING_REVIEW");
        send("/api/quotes/" + id + "/issue", "ana", "").andExpect(status().isCreated());
    }

    @Test
    void aRejectedQuoteCannotBeIssued() throws Exception {
        long id = quoteId("Rejected", "WORKSHOP", "450000", TODAY);
        send("/api/quotes/" + id + "/review", "eva", "{\"decision\":\"REJECT\",\"reason\":\"No extinguishers\"}")
                .andExpect(jsonPath("$.status").value("REJECTED"));
        expectError(send("/api/quotes/" + id + "/issue", "ana", ""), 409, "QUOTE_REJECTED");
    }

    // NFR1

    @Test
    void theDatabaseRefusesToAlterHistory() throws Exception {
        policy("Immutable", "OFFICE", "200000", TODAY);
        for (String sql : List.of("UPDATE premium_movement SET amount = 0", "DELETE FROM premium_movement",
                "UPDATE policy_version SET annual_premium = 0", "DELETE FROM policy_version")) {
            assertThatThrownBy(() -> jdbc.sql(sql).update()).hasStackTraceContaining("append-only");
        }
    }

    // NFR2

    @Test
    void everyFailureHasTheSameFormat() throws Exception {
        expectError(send("/api/quotes", "ana", "{}"), 400, "VALIDATION_FAILED")
                .andExpect(jsonPath("$.errors", hasSize(4)))
                .andExpect(jsonPath("$.errors[2].field").value("insuredValue"));
        expectError(send("/api/quotes", "ana", "{oops"), 400, "MALFORMED_REQUEST");
        expectError(send("/api/quotes", "", "{}"), 400, "AGENT_REQUIRED");
        expectError(mvc.perform(get("/api/quotes/999999")), 404, "QUOTE_NOT_FOUND");
        expectError(mvc.perform(get("/api/policies/NC-999999")), 404, "POLICY_NOT_FOUND");
        expectError(mvc.perform(get("/api/nothing")), 404, "NOT_FOUND");
        expectError(mvc.perform(delete("/api/quotes")), 405, "HTTP_ERROR");
        expectError(mvc.perform(get("/api/policies").param("status", "LOST")), 400, "VALIDATION_FAILED");
        expectError(mvc.perform(get("/api/policies").param("size", "101")), 400, "VALIDATION_FAILED");
    }

    // Helpers

    private ResultActions send(String path, String agent, String json) throws Exception {
        return mvc.perform(post(path).header("X-Agent", agent).contentType("application/json").content(json));
    }

    private ResultActions quote(String name, String type, String value, LocalDate start) throws Exception {
        return send("/api/quotes", "ana", """
                {"businessName":"%s","businessType":"%s","insuredValue":%s,"startDate":"%s"}
                """.formatted(name, type, value, start));
    }

    private long quoteId(String name, String type, String value, LocalDate start) throws Exception {
        Number id = JsonPath.read(body(quote(name, type, value, start)), "$.id");
        return id.longValue();
    }

    private String policy(String name, String type, String value, LocalDate start) throws Exception {
        return JsonPath.read(body(send("/api/quotes/" + quoteId(name, type, value, start) + "/issue", "ana", "")),
                "$.policyNumber");
    }

    private ResultActions endorse(String policy, String value, LocalDate date) throws Exception {
        return send("/api/policies/" + policy + "/endorsements", "ana", """
                {"insuredValue":%s,"effectiveDate":"%s","reason":"New equipment"}""".formatted(value, date));
    }

    private ResultActions cancel(String policy, LocalDate date) throws Exception {
        return send("/api/policies/" + policy + "/cancellation", "ana", """
                {"effectiveDate":"%s","reason":"Business closed"}""".formatted(date));
    }

    private static String body(ResultActions result) throws Exception {
        return result.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
    }

    private static ResultActions expectError(ResultActions result, int status, String code) throws Exception {
        return result.andExpect(status().is(status))
                .andExpect(content().contentTypeCompatibleWith("application/problem+json"))
                .andExpect(jsonPath("$.code").value(code))
                .andExpect(jsonPath("$.status").value(status))
                .andExpect(jsonPath("$.detail").isNotEmpty());
    }
}
