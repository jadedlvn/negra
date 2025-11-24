package com.pawcare.service;

import com.pawcare.entity.BillingRecord;
import com.pawcare.entity.Sale;
import com.pawcare.repository.SaleRepository;
import com.pawcare.util.MoneyUtils;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;

@Service
public class SalesService {

    private final SaleRepository saleRepository;
    private final List<SseEmitter> emitters = new CopyOnWriteArrayList<>();

    public SalesService(SaleRepository saleRepository) {
        this.saleRepository = saleRepository;
    }

    public Sale recordSale(BillingRecord billingRecord, String source, String note) {
        Sale sale = new Sale();
        sale.setAmount(billingRecord.getAmount());
        sale.setBillingId(billingRecord.getId());
        sale.setPetId(billingRecord.getPetId());
        sale.setPetName(billingRecord.getPetName());
        sale.setSource(source);
        sale.setNote(note);
        Sale saved = saleRepository.save(sale);
        broadcast(saved);
        return saved;
    }

    public List<Sale> listSales() {
        return saleRepository.findAll();
    }

    public List<SalesPoint> summary(int days) {
        LocalDate today = LocalDate.now();
        LocalDate start = today.minusDays(days - 1L);
        List<Object[]> raw = saleRepository.sumTotalsBetween(
                start.atStartOfDay(),
                today.atTime(23, 59, 59));
        Map<LocalDate, BigDecimal> totals = new HashMap<>();
        for (Object[] row : raw) {
            LocalDate day = toLocalDate(row[0]);
            BigDecimal sum = (BigDecimal) row[1];
            totals.put(day, MoneyUtils.normalize(sum));
        }
        List<SalesPoint> points = new ArrayList<>();
        for (int i = 0; i < days; i++) {
            LocalDate day = start.plusDays(i);
            points.add(new SalesPoint(day, totals.getOrDefault(day, BigDecimal.ZERO)));
        }
        return points;
    }

    private LocalDate toLocalDate(Object raw) {
        if (raw instanceof LocalDate date) {
            return date;
        }
        if (raw instanceof java.sql.Date sqlDate) {
            return sqlDate.toLocalDate();
        }
        return LocalDate.parse(raw.toString());
    }

    public SseEmitter subscribe() {
        SseEmitter emitter = new SseEmitter(0L);
        emitters.add(emitter);
        emitter.onCompletion(() -> emitters.remove(emitter));
        emitter.onTimeout(() -> emitters.remove(emitter));
        return emitter;
    }

    private void broadcast(Sale sale) {
        Iterator<SseEmitter> iterator = emitters.iterator();
        while (iterator.hasNext()) {
            SseEmitter emitter = iterator.next();
            try {
                emitter.send(SseEmitter.event()
                        .name("sale")
                        .data(sale));
            } catch (IOException e) {
                emitter.completeWithError(e);
                iterator.remove();
            }
        }
    }

    public record SalesPoint(LocalDate date, BigDecimal total) {}
}

