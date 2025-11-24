package com.pawcare.web;

import com.pawcare.entity.Sale;
import com.pawcare.service.SalesService;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;

@RestController
@RequestMapping("/api/sales")
public class SalesController {

    private final SalesService salesService;

    public SalesController(SalesService salesService) {
        this.salesService = salesService;
    }

    @GetMapping
    public List<Sale> list() {
        return salesService.listSales();
    }

    @GetMapping("/summary")
    public List<SalesService.SalesPoint> summary(@RequestParam(defaultValue = "7") int days) {
        int safeDays = Math.max(1, Math.min(days, 90));
        return salesService.summary(safeDays);
    }

    @GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter stream() {
        return salesService.subscribe();
    }
}

