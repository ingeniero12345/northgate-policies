package com.northgate.policies.quote;

import com.northgate.policies.common.Agent;
import com.northgate.policies.common.Page;
import com.northgate.policies.rating.BusinessType;
import com.northgate.policies.rating.InsuredValue;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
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
@RequestMapping("/api/quotes")
class QuoteController {

    record CreateQuote(
            @NotBlank(message = "is required") @Size(max = 120, message = "must have at most 120 characters")
            String businessName,
            @NotNull(message = "is required") BusinessType businessType,
            @InsuredValue BigDecimal insuredValue,
            @NotNull(message = "is required") LocalDate startDate) {
    }

    enum Decision { APPROVE, REJECT }

    record ReviewQuote(
            @NotNull(message = "is required") Decision decision,
            @NotBlank(message = "is required") @Size(max = 300, message = "must have at most 300 characters")
            String reason) {
    }

    private final QuoteService service;

    QuoteController(QuoteService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    Quote create(Agent agent, @Valid @RequestBody CreateQuote body) {
        return service.create(body.businessName(), body.businessType(), body.insuredValue(), body.startDate(), agent);
    }

    @GetMapping
    Page<Quote> list(@RequestParam(required = false) QuoteStatus status,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "10") int size) {
        return service.list(status, new Page.Request(page, size));
    }

    @GetMapping("/{id}")
    Quote get(@PathVariable long id) {
        return service.get(id);
    }

    @PostMapping("/{id}/review")
    Quote review(@PathVariable long id, Agent agent, @Valid @RequestBody ReviewQuote body) {
        return service.review(id, body.decision() == Decision.APPROVE, body.reason(), agent);
    }
}
