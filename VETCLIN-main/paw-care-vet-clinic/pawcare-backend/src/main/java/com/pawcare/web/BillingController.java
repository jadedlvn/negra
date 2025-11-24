package com.pawcare.web;

import com.pawcare.entity.BillingRecord;
import com.pawcare.service.BillingService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/billing")
public class BillingController {

    private final BillingService billingService;

    public BillingController(BillingService billingService) {
        this.billingService = billingService;
    }

    @GetMapping
    public List<BillingRecord> list() {
        return billingService.listAll();
    }

    @GetMapping("/{id}")
    public BillingRecord get(@PathVariable Long id) {
        return billingService.get(id);
    }

    @PostMapping
    public BillingRecord create(@RequestBody BillingRecord record) {
        return billingService.create(record);
    }

    @PostMapping("/{id}/pay")
    public BillingRecord markPaid(@PathVariable Long id) {
        return billingService.markPaid(id);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        billingService.delete(id);
        return ResponseEntity.noContent().build();
    }
}

