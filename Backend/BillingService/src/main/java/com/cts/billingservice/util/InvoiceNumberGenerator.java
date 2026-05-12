package com.cts.billingservice.util;

import com.cts.billingservice.repository.InvoiceRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Year;
import java.util.concurrent.atomic.AtomicLong;

@Component
@RequiredArgsConstructor
public class InvoiceNumberGenerator {

    private final InvoiceRepository invoiceRepository;
    private final AtomicLong counter = new AtomicLong(0);

    // Produces: INV-2026-00001
    public String generate() {
        int year = Year.now().getValue();
        long seq = invoiceRepository.count() + counter.incrementAndGet();
        return String.format("INV-%d-%05d", year, seq);
    }
}