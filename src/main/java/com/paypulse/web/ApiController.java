package com.paypulse.web;

import com.paypulse.domain.AuthorizationResult;
import com.paypulse.domain.Dispute;
import com.paypulse.domain.PaymentRequest;
import com.paypulse.service.DisputeService;
import com.paypulse.service.MerchantAnalytics;
import com.paypulse.service.PaymentService;
import com.paypulse.store.LedgerRepository;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class ApiController {

    private final PaymentService payments;
    private final LedgerRepository ledger;
    private final MerchantAnalytics analytics;
    private final DisputeService disputes;

    public ApiController(PaymentService payments, LedgerRepository ledger,
                         MerchantAnalytics analytics, DisputeService disputes) {
        this.payments = payments;
        this.ledger = ledger;
        this.analytics = analytics;
        this.disputes = disputes;
    }

    @PostMapping("/payments/authorize")
    public AuthorizationResult authorize(@RequestBody PaymentRequest request) {
        if (request.idempotencyKey() == null || request.idempotencyKey().isBlank()) {
            throw new IllegalArgumentException("idempotencyKey is required");
        }
        return payments.authorize(request);
    }

    @GetMapping("/ledger/recent")
    public List<AuthorizationResult> recent() {
        return ledger.recent(50);
    }

    @GetMapping("/analytics/merchants")
    public Map<String, Map<String, Object>> merchants() {
        return analytics.snapshot();
    }

    @PostMapping("/disputes")
    public Dispute openDispute(@RequestBody Map<String, String> body) {
        return disputes.open(body.get("idempotencyKey"), body.get("reason"));
    }

    @PostMapping("/disputes/{id}/resolve")
    public Dispute resolve(@PathVariable long id, @RequestBody Map<String, String> body) {
        return disputes.resolve(id, body.get("outcome"));
    }

    @GetMapping("/disputes")
    public List<Dispute> listDisputes() {
        return disputes.list();
    }

    @ExceptionHandler({IllegalArgumentException.class, IllegalStateException.class})
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Map<String, String> badRequest(RuntimeException e) {
        return Map.of("error", e.getMessage());
    }
}
