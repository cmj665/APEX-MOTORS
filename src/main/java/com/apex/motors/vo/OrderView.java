package com.apex.motors.vo;

import com.apex.motors.entity.*;
import java.util.List;

public record OrderView(SalesOrder order, List<OrderItem> items, Payment payment) {
}
