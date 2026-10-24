package org.example.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;

public class Payment {
    public static final String CASH = "CASH";

    public static final String UNPAID = "UNPAID";
    public static final String PAID = "PAID";
    public static final String FAILED = "FAILED";

    private final String method;
    private final BigDecimal amountDue;
    private final BigDecimal amountTendered;
    private final BigDecimal changeAmount;
    private final String status;

    public Payment(
            String method,
            BigDecimal amountDue,
            BigDecimal amountTendered,
            BigDecimal changeAmount,
            String status
    ) {
        this.method = method;
        this.amountDue = amountDue.setScale(2, RoundingMode.HALF_UP);
        this.amountTendered = amountTendered.setScale(2, RoundingMode.HALF_UP);
        this.changeAmount = changeAmount.setScale(2, RoundingMode.HALF_UP);
        this.status = status;
    }

    public String getMethod() {
        return method;
    }

    public BigDecimal getAmountDue() {
        return amountDue;
    }

    public BigDecimal getAmountTendered() {
        return amountTendered;
    }

    public BigDecimal getChangeAmount() {
        return changeAmount;
    }

    public String getStatus() {
        return status;
    }
}
