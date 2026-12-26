package com.apex.motors.mapper;

import com.apex.motors.entity.*;
import org.apache.ibatis.annotations.*;
import java.time.LocalDateTime;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import java.util.List;

public interface OrderMapper {
    String ORDER = """
        SELECT id, order_no, user_id, status, total_amount, contact_name, contact_phone,
               purchase_note, created_at, paid_at, cancelled_at, completed_at
        FROM sales_order WHERE user_id=#{userId}
        """;

    @Select(ORDER + " AND order_no=#{number}")
    SalesOrder find(@Param("userId") long userId, @Param("number") String number);

    @Select(ORDER + " AND order_no=#{number} FOR UPDATE")
    SalesOrder lock(@Param("userId") long userId, @Param("number") String number);

    @Select("""
        <script>
        """ + ORDER + """
        <if test="status != null">AND status=#{status}</if>
        ORDER BY created_at DESC, id DESC
        </script>
        """)
    Page<SalesOrder> history(Page<SalesOrder> page, @Param("userId") long userId, @Param("status") String status);

    @Insert("""
        INSERT INTO sales_order(order_no,user_id,total_amount,contact_name,contact_phone,purchase_note,created_at)
        VALUES(#{orderNo},#{userId},#{totalAmount},#{contactName},#{contactPhone},#{purchaseNote},#{createdAt})
        """)
    void insert(SalesOrder order);

    @Insert("""
        INSERT INTO sales_order_item(order_id,car_id,sku_snapshot,brand_snapshot,car_name_snapshot,
                                     cover_snapshot,unit_price,quantity,line_amount)
        VALUES(#{orderId},#{item.carId},#{item.sku},#{item.brand},#{item.name},
               #{item.cover},#{item.unitPrice},#{item.quantity},#{item.lineAmount})
        """)
    void insertItem(@Param("orderId") long orderId, @Param("item") OrderItem item);

    @Select("""
        SELECT car_id,sku_snapshot,brand_snapshot,car_name_snapshot,cover_snapshot,unit_price,quantity,line_amount
        FROM sales_order_item WHERE order_id=#{orderId} ORDER BY car_id
        """)
    List<OrderItem> items(long orderId);

    @Select("SELECT payment_no, amount, paid_at FROM payment WHERE order_id=#{orderId}")
    Payment payment(long orderId);

    @Insert("""
        INSERT INTO payment(order_id,payment_no,payment_type,amount,status,paid_at)
        VALUES(#{orderId},#{payment.paymentNo},'MOCK',#{payment.amount},'SUCCESS',#{payment.paidAt})
        """)
    void insertPayment(@Param("orderId") long orderId, @Param("payment") Payment payment);

    @Update("""
        UPDATE sales_order SET status='PAID', paid_at=#{time}
        WHERE id=#{id} AND user_id=#{userId} AND status='PENDING_PAYMENT'
        """)
    int markPaid(@Param("id") long id, @Param("userId") long userId, @Param("time") LocalDateTime time);

    @Update("""
        UPDATE sales_order SET status='CANCELLED', cancelled_at=#{time}
        WHERE id=#{id} AND user_id=#{userId} AND status='PENDING_PAYMENT'
        """)
    int cancel(@Param("id") long id, @Param("userId") long userId, @Param("time") LocalDateTime time);
}
