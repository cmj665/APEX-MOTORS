package com.apex.motors.service;

import com.apex.motors.dto.CheckoutForm;
import com.apex.motors.entity.SalesOrder;
import com.apex.motors.mapper.*;
import com.apex.motors.vo.*;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.util.List;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class OrderServiceTest {
    private final OrderMapper orders = mock(OrderMapper.class);
    private final StockMapper stock = mock(StockMapper.class);
    private final OrderService service = new OrderService(mock(CartService.class), mock(GarageItemMapper.class), orders, stock);

    @Test
    void rejectsInvalidTokenAndContact() {
        var confirmation = new Checkout(1, "token", new CartView(List.of(), BigDecimal.ZERO));
        var form = new CheckoutForm("token", "李明", "13800000000", "");
        assertThatThrownBy(() -> service.create(2, confirmation, form)).hasMessageContaining("失效");
        assertThatThrownBy(() -> service.create(1, confirmation, new CheckoutForm("bad", "李明", "123", "")))
            .hasMessageContaining("失效");
        assertThatThrownBy(() -> service.create(1, confirmation, new CheckoutForm("token", "李明", "abc", "")))
            .hasMessageContaining("电话");
        verifyNoInteractions(orders, stock);
    }

    @Test
    void terminalStatesRejectPaymentAndCancellation() {
        for (String status : List.of("CANCELLED", "PAID", "PROCESSING", "COMPLETED")) {
            when(orders.lock(1, "SO")).thenReturn(new SalesOrder(1, "SO", 1, status, BigDecimal.TEN,
                "李明", "13800000000", "", null, null, null, null));
            assertThatThrownBy(() -> service.pay(1, "SO", true)).hasMessageContaining("仅待支付");
            assertThatThrownBy(() -> service.cancel(1, "SO")).hasMessageContaining("仅待支付");
        }
        verify(orders, never()).insertPayment(anyLong(), any());
        verifyNoInteractions(stock);
    }
}
