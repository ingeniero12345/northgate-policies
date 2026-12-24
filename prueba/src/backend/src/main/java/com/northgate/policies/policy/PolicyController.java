package com.northgate.policies.policy;

import com.northgate.policies.common.Agent;
import com.northgate.policies.common.Page;
import com.northgate.policies.rating.BusinessType;
import com.northgate.policies.rating.InsuredValue;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
class PolicyController {

    record Endorse(
            @InsuredValue BigDecimal insuredValue,
            @NotNull(message = "is required") LocalDate effectiveDate,
            @NotBlank(message = "is required") @Size(max = 300, message = "must have at most 300 characters")
            String reason) {
    }

    record Cancel(
            @NotNull(message = "is required") LocalDate effectiveDate,
            @NotBlank(message = "is required") @Size(max = 300, message = "must have at most 300 characters")
            String reason) {
    }

    record PolicyView(String policyNumber, long quoteId, String businessName, BusinessType businessType,
            PolicyStatus status, LocalDate startDate, LocalDate endDate, LocalDate cancelledFrom,
            BigDecimal insuredValue, BigDecimal premiumInForce, List<Policy.Version> versions,
            List<Policy.Movement> movements) {
    }

    private final PolicyService service;
    private final Clock clock;

    PolicyController(PolicyService service, Clock clock) {
        this.service = service;
        this.clock = clock;
    }

    @PostMapping("/quotes/{id}/issue")
    @ResponseStatus(HttpStatus.CREATED)
    PolicyView issue(@PathVariable long id, Agent agent) {
        return view(service.issue(id, agent));
    }

    @GetMapping("/policies")
    Page<PolicySummary> search(@RequestParam(required = false) String q,
            @RequestParam(required = false) PolicyStatus status,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "10") int size) {
        return service.search(q, status, new Page.Request(page, size));
    }

    @GetMapping("/policies/{policyNumber}")
    PolicyView get(@PathVariable String policyNumber) {
        return view(service.get(policyNumber));
    }

    @PostMapping("/policies/{policyNumber}/endorsements")
    @ResponseStatus(HttpStatus.CREATED)
    PolicyView endorse(@PathVariable String policyNumber, Agent agent, @Valid @RequestBody Endorse body) {
        return view(service.endorse(policyNumber, body.insuredValue(), body.effectiveDate(), body.reason(), agent));
    }

    @PostMapping("/policies/{policyNumber}/cancellation")
    @ResponseStatus(HttpStatus.CREATED)
    PolicyView cancel(@PathVariable String policyNumber, Agent agent, @Valid @RequestBody Cancel body) {
        return view(service.cancel(policyNumber, body.effectiveDate(), body.reason(), agent));
    }

    private PolicyView view(Policy p) {
        LocalDate today = LocalDate.now(clock);
        return new PolicyView(p.policyNumber(), p.quoteId(), p.businessName(), p.businessType(), p.status(),
                p.term().start(), p.term().end(), p.cancelledFrom(), p.versionOn(today).insuredValue(),
                p.premiumInForceOn(today), p.versions(), p.movements());
    }
}
