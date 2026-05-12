package com.cts.billingservice.util;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Component
public class TaxCalculator {

    private static final BigDecimal TAX_RATE = new BigDecimal("0.18"); // 18% GST

    public BigDecimal calculateTax(BigDecimal baseAmount) {
        return baseAmount.multiply(TAX_RATE).setScale(2, RoundingMode.HALF_UP);
    }

    public BigDecimal calculateTotal(BigDecimal baseAmount) {
        return baseAmount.add(calculateTax(baseAmount)).setScale(2, RoundingMode.HALF_UP);
    }
}