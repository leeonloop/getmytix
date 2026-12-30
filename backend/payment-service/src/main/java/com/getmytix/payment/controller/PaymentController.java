package com.getmytix.payment.controller;

import com.getmytix.payment.dto.PaymentDtos.*;
import com.getmytix.payment.service.PaymentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Login required for everything here - money endpoints are never public. */
@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping
    public ResponseEntity<PaymentResponse> pay(@Valid @RequestBody PaymentRequest req,
                                               Authentication auth) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(paymentService.pay(userId(auth), req));
    }

    @PostMapping("/{id}/refund")
    public PaymentResponse refund(@PathVariable Long id, Authentication auth) {
        return paymentService.refund(userId(auth), id);
    }

    @GetMapping("/my")
    public List<PaymentResponse> my(Authentication auth) {
        return paymentService.myPayments(userId(auth));
    }

    @GetMapping("/{id}")
    public PaymentResponse get(@PathVariable Long id, Authentication auth) {
        return paymentService.get(userId(auth), id);
    }

    private Long userId(Authentication auth) {
        return Long.valueOf(auth.getName());
    }
}
