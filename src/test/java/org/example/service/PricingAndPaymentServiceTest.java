package org.example.service;

import org.example.strategy.PricingStrategy;
import org.example.strategy.DiscountStrategy;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import org.example.domain.DeliveryAddress;
import org.example.domain.MenuItem;
import org.example.domain.Order;
import org.example.domain.OrderItem;
import org.example.domain.Payment;
import org.example.domain.Restaurant;
import org.example.domain.User;
import org.example.strategy.DistanceBasedDeliveryCostStrategy;
import org.example.strategy.ExpressDeliveryPricingStrategy;
import org.example.strategy.FixedAmountDiscountStrategy;
import org.example.strategy.NoDiscountStrategy;
import org.example.strategy.NormalPricingStrategy;
import org.example.strategy.PeakHourPricingStrategy;
import org.example.strategy.PercentageDiscountStrategy;
import org.example.strategy.PromotionalPricingStrategy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PricingAndPaymentServiceTest {

    private User customer;
    private MenuItem burger;
    private Restaurant restaurant;
    private OrderService orderService;

    @BeforeEach
    void setUp() {
        customer = new User("customer1", "demo123", User.CUSTOMER);
        burger = new MenuItem("Classic Burger", new BigDecimal("10.00"), true);
        restaurant = new Restaurant("Open Kitchen", true, List.of(burger));
        orderService = new OrderService();
    }

    private Order createOrderAtDistance(double distanceKm, int quantity) {
        return orderService.placeOrder(
                customer,
                restaurant,
                new DeliveryAddress("45 River Road", "DEFAULT", distanceKm),
                List.of(new OrderItem(burger, quantity))
        );
    }

    @Test
    void calculatesDistanceBasedDeliveryCostDisplaysFeeAndIncludesInFinalBill() {
        Order order = createOrderAtDistance(6.0, 2);
        PricingService pricingService = new PricingService(
                new DistanceBasedDeliveryCostStrategy(new BigDecimal("2.00"), new BigDecimal("0.50")),
                new NormalPricingStrategy()
        );

        BigDecimal finalBill = pricingService.calculateFinalBill(order);

        assertEquals(new BigDecimal("20.00"), order.getTotal());
        assertEquals(new BigDecimal("5.00"), order.getDeliveryFee());
        assertEquals(new BigDecimal("25.00"), finalBill);
        assertEquals(new BigDecimal("25.00"), order.getFinalBill());
        assertEquals("Delivery Fee: $5.00", pricingService.formatDeliveryFee(order));
        assertTrue(pricingService.formatBillSummary(order).contains("Delivery Fee: $5.00"));
        assertTrue(pricingService.formatBillSummary(order).contains("Final Bill: $25.00"));
    }

    @Test
    void appliesPeakHourPricingUsingMockedTimeService() {
        Order peakOrder = createOrderAtDistance(6.0, 2);
        TimeService timeService = mock(TimeService.class);
        when(timeService.now()).thenReturn(LocalDateTime.of(2026, 10, 24, 19, 30));

        PricingService pricingService = new PricingService(
                new DistanceBasedDeliveryCostStrategy(new BigDecimal("2.00"), new BigDecimal("0.50")),
                new PeakHourPricingStrategy(timeService, new BigDecimal("1.20"))
        );

        BigDecimal peakFinalBill = pricingService.calculateFinalBill(peakOrder);
        assertEquals(new BigDecimal("30.00"), peakFinalBill);

        Order offPeakOrder = createOrderAtDistance(6.0, 2);
        when(timeService.now()).thenReturn(LocalDateTime.of(2026, 10, 24, 15, 0));

        BigDecimal offPeakFinalBill = pricingService.calculateFinalBill(offPeakOrder);
        assertEquals(new BigDecimal("25.00"), offPeakFinalBill);

        assertThrows(
                IllegalArgumentException.class,
                () -> new PeakHourPricingStrategy(null, new BigDecimal("1.20"))
        );
    }

    @Test
    void appliesExpressDeliveryPricingStrategy() {
        Order order = createOrderAtDistance(4.0, 1);
        PricingService pricingService = new PricingService(
                new DistanceBasedDeliveryCostStrategy(new BigDecimal("2.00"), new BigDecimal("0.50")),
                new ExpressDeliveryPricingStrategy(new BigDecimal("4.50"))
        );

        BigDecimal finalBill = pricingService.calculateFinalBill(order);

        assertEquals(new BigDecimal("4.00"), order.getDeliveryFee());
        assertEquals(new BigDecimal("18.50"), finalBill);
    }

    @Test
    void appliesPromotionalPricingWithPercentageFixedAndZeroDiscounts() {
        Order promoOrder = createOrderAtDistance(6.0, 2);
        PricingService pricingService = new PricingService(
                new DistanceBasedDeliveryCostStrategy(new BigDecimal("2.00"), new BigDecimal("0.50")),
                new PromotionalPricingStrategy(new PercentageDiscountStrategy(new BigDecimal("10")))
        );

        BigDecimal percentageDiscountedBill = pricingService.calculateFinalBill(promoOrder);
        assertEquals(new BigDecimal("2.50"), promoOrder.getDiscountAmount());
        assertEquals(new BigDecimal("22.50"), percentageDiscountedBill);

        pricingService.setPricingStrategy(
                new PromotionalPricingStrategy(new FixedAmountDiscountStrategy(new BigDecimal("7.00")))
        );
        BigDecimal fixedDiscountedBill = pricingService.calculateFinalBill(promoOrder);
        assertEquals(new BigDecimal("7.00"), promoOrder.getDiscountAmount());
        assertEquals(new BigDecimal("18.00"), fixedDiscountedBill);

        pricingService.setPricingStrategy(
                new PromotionalPricingStrategy(new NoDiscountStrategy())
        );
        BigDecimal noDiscountBill = pricingService.calculateFinalBill(promoOrder);
        assertEquals(new BigDecimal("0.00"), promoOrder.getDiscountAmount());
        assertEquals(new BigDecimal("25.00"), noDiscountBill);
    }

    @Test
    void processesValidCashPaymentAndRecordsPaidStatusAndChange() {
        Order order = createOrderAtDistance(4.0, 2);
        PricingService pricingService = new PricingService();
        pricingService.calculateFinalBill(order);

        CashPaymentService cashPaymentService = new CashPaymentService();
        assertEquals(Payment.UNPAID, order.getPaymentStatus());

        Payment payment = cashPaymentService.processPayment(order, Payment.CASH, new BigDecimal("30.00"));

        assertEquals(Payment.PAID, payment.getStatus());
        assertEquals(Payment.PAID, order.getPaymentStatus());
        assertSame(payment, order.getPayment());
        assertEquals(new BigDecimal("24.00"), payment.getAmountDue());
        assertEquals(new BigDecimal("6.00"), payment.getChangeAmount());
    }

    @Test
    void rejectsInvalidPaymentsAndRecordsFailedStatus() {
        Order order = createOrderAtDistance(4.0, 2);
        new PricingService().calculateFinalBill(order);
        CashPaymentService cashPaymentService = new CashPaymentService();

        assertThrows(
                IllegalArgumentException.class,
                () -> cashPaymentService.processPayment(order, Payment.CASH, new BigDecimal("10.00"))
        );
        assertEquals(Payment.FAILED, order.getPaymentStatus());

        assertThrows(
                IllegalArgumentException.class,
                () -> cashPaymentService.processPayment(order, "CREDIT_CARD", new BigDecimal("30.00"))
        );
        assertEquals(Payment.FAILED, order.getPaymentStatus());

        assertThrows(
                IllegalArgumentException.class,
                () -> cashPaymentService.processPayment(order, Payment.CASH, BigDecimal.ZERO)
        );
        assertEquals(Payment.FAILED, order.getPaymentStatus());
    }

    @Test
    void rejectsPaymentForCancelledOrder() {
        Order order = createOrderAtDistance(2.0, 1);
        orderService.cancelOrder(order);
        CashPaymentService cashPaymentService = new CashPaymentService();

        assertThrows(
                IllegalStateException.class,
                () -> cashPaymentService.processPayment(order, Payment.CASH, new BigDecimal("20.00"))
        );
        assertEquals(Payment.FAILED, order.getPaymentStatus());
    }

    @Test
    void delegatesOrderPaymentToMockedPaymentService() {
        PaymentService mockPaymentService = mock(PaymentService.class);
        OrderService serviceWithMockPayment = new OrderService(mockPaymentService);
        Order order = serviceWithMockPayment.placeOrder(
                customer,
                restaurant,
                new DeliveryAddress("45 River Road", "DEFAULT", 2.0),
                List.of(new OrderItem(burger, 1))
        );

        Payment expectedPayment = new Payment(
                Payment.CASH,
                new BigDecimal("10.00"),
                new BigDecimal("15.00"),
                new BigDecimal("5.00"),
                Payment.PAID
        );
        when(mockPaymentService.processPayment(order, Payment.CASH, new BigDecimal("15.00")))
                .thenReturn(expectedPayment);

        Payment actual = serviceWithMockPayment.payOrder(order, Payment.CASH, new BigDecimal("15.00"));

        assertSame(expectedPayment, actual);
        verify(mockPaymentService).processPayment(order, Payment.CASH, new BigDecimal("15.00"));
    }

    @Test
    void pricingServiceKeepsInjectedStrategiesAndRejectsMissingOnes() {
        PricingStrategy express = new ExpressDeliveryPricingStrategy();
        PricingService pricingService = new PricingService(express);

        assertSame(express, pricingService.getPricingStrategy());
        assertEquals(DistanceBasedDeliveryCostStrategy.class,
                pricingService.getDeliveryCostStrategy().getClass());
        assertThrows(IllegalArgumentException.class, () -> pricingService.setPricingStrategy(null));
        assertThrows(IllegalArgumentException.class, () -> pricingService.setDeliveryCostStrategy(null));
        assertThrows(IllegalArgumentException.class, () -> pricingService.calculateDeliveryFee(null));
        assertThrows(IllegalArgumentException.class, () -> pricingService.formatDeliveryFee(null));
        assertThrows(IllegalArgumentException.class, () -> pricingService.formatBillSummary(null));
    }

    @Test
    void deliveryCostStrategyRejectsInvalidRatesAndMissingOrder() {
        BigDecimal negative = new BigDecimal("-1");
        BigDecimal valid = BigDecimal.ONE;
        DistanceBasedDeliveryCostStrategy strategy = new DistanceBasedDeliveryCostStrategy();

        assertThrows(IllegalArgumentException.class, () -> new DistanceBasedDeliveryCostStrategy(null, valid));
        assertThrows(IllegalArgumentException.class, () -> new DistanceBasedDeliveryCostStrategy(negative, valid));
        assertThrows(IllegalArgumentException.class, () -> new DistanceBasedDeliveryCostStrategy(valid, null));
        assertThrows(IllegalArgumentException.class, () -> new DistanceBasedDeliveryCostStrategy(valid, negative));
        assertThrows(IllegalArgumentException.class, () -> strategy.calculateDeliveryCost(null));
    }

    @Test
    void pricingStrategiesRejectInvalidAmounts() {
        PricingStrategy normal = new NormalPricingStrategy();
        BigDecimal negative = new BigDecimal("-1");
        BigDecimal valid = BigDecimal.ONE;

        assertThrows(IllegalArgumentException.class, () -> normal.calculateFinalPrice(null, valid));
        assertThrows(IllegalArgumentException.class, () -> normal.calculateFinalPrice(negative, valid));
        assertThrows(IllegalArgumentException.class, () -> normal.calculateFinalPrice(valid, null));
        assertThrows(IllegalArgumentException.class, () -> normal.calculateFinalPrice(valid, negative));
    }

    @Test
    void expressAndPromotionalStrategiesRejectInvalidConfiguration() {
        BigDecimal negative = new BigDecimal("-1");

        assertThrows(IllegalArgumentException.class, () -> new ExpressDeliveryPricingStrategy(null));
        assertThrows(IllegalArgumentException.class, () -> new ExpressDeliveryPricingStrategy(BigDecimal.ZERO));
        assertThrows(IllegalArgumentException.class, () -> new ExpressDeliveryPricingStrategy(negative));
        assertThrows(IllegalArgumentException.class, () -> new PromotionalPricingStrategy(null));

        DiscountStrategy discount = new NoDiscountStrategy();
        assertSame(discount, new PromotionalPricingStrategy(discount).getDiscountStrategy());
    }

    @Test
    void discountStrategiesRejectInvalidValues() {
        BigDecimal negative = new BigDecimal("-1");
        BigDecimal overHundred = new BigDecimal("101");
        DiscountStrategy fixed = new FixedAmountDiscountStrategy(BigDecimal.ONE);
        DiscountStrategy percentage = new PercentageDiscountStrategy(BigDecimal.TEN);

        assertThrows(IllegalArgumentException.class, () -> new FixedAmountDiscountStrategy(null));
        assertThrows(IllegalArgumentException.class, () -> new FixedAmountDiscountStrategy(negative));
        assertThrows(IllegalArgumentException.class, () -> new PercentageDiscountStrategy(null));
        assertThrows(IllegalArgumentException.class, () -> new PercentageDiscountStrategy(negative));
        assertThrows(IllegalArgumentException.class, () -> new PercentageDiscountStrategy(overHundred));
        assertThrows(IllegalArgumentException.class, () -> fixed.calculateDiscount(null));
        assertThrows(IllegalArgumentException.class, () -> fixed.calculateDiscount(negative));
        assertThrows(IllegalArgumentException.class, () -> percentage.calculateDiscount(null));
        assertThrows(IllegalArgumentException.class, () -> percentage.calculateDiscount(negative));
    }

    @Test
    void peakHourPricingAppliesOnlyInsidePeakWindows() {
        TimeService timeService = mock(TimeService.class);
        PeakHourPricingStrategy strategy = new PeakHourPricingStrategy(timeService, new BigDecimal("2.00"));
        int[] hours = {11, 12, 13, 14, 17, 18, 20, 21};
        String[] expected = {"10.00", "20.00", "20.00", "10.00", "10.00", "20.00", "20.00", "10.00"};

        for (int i = 0; i < hours.length; i++) {
            when(timeService.now()).thenReturn(LocalDateTime.of(2026, 10, 24, hours[i], 0));
            assertEquals(new BigDecimal(expected[i]),
                    strategy.calculateFinalPrice(BigDecimal.TEN, BigDecimal.ZERO), "hour " + hours[i]);
        }
    }

    @Test
    void peakHourPricingRejectsInvalidMultiplier() {
        BigDecimal belowOne = new BigDecimal("0.50");

        assertThrows(IllegalArgumentException.class, () -> new PeakHourPricingStrategy((BigDecimal) null));
        assertThrows(IllegalArgumentException.class, () -> new PeakHourPricingStrategy(belowOne));
    }

    @Test
    void cashPaymentRejectsMissingOrderMethodAndAmount() {
        Order order = createOrderAtDistance(2.0, 1);
        CashPaymentService cashPaymentService = new CashPaymentService();
        BigDecimal enough = new BigDecimal("50.00");

        assertThrows(IllegalArgumentException.class,
                () -> cashPaymentService.processPayment(null, Payment.CASH, enough));
        assertThrows(IllegalArgumentException.class,
                () -> cashPaymentService.processPayment(order, null, enough));
        assertThrows(IllegalArgumentException.class,
                () -> cashPaymentService.processPayment(order, Payment.CASH, null));
        assertEquals(Payment.FAILED, order.getPaymentStatus());
    }
}
