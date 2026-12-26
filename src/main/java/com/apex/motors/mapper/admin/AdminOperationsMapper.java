package com.apex.motors.mapper.admin;

import com.apex.motors.dto.admin.AdminQuery;
import com.apex.motors.entity.SalesOrder;
import com.apex.motors.vo.admin.AdminView.*;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apache.ibatis.annotations.*;
import java.util.List;
import java.time.LocalDateTime;

public interface AdminOperationsMapper {
    String USERS = "SELECT id,username,display_name,role,status,created_at,phone,email FROM `user`";
    @Select(USERS + " WHERE id=#{id}")
    UserRow user(long id);

    @Select("""
        <script>
        """ + USERS + """
        WHERE (username LIKE #{key} ESCAPE '!' OR display_name LIKE #{key} ESCAPE '!')
        <if test="f.status != ''">AND status=#{f.status}</if>
        ORDER BY created_at DESC,id DESC
        </script>
        """)
    Page<UserRow> users(Page<UserRow> page, @Param("f") AdminQuery f, @Param("key") String key);

    @Update("UPDATE `user` SET status=#{next} WHERE id=#{id} AND role='CUSTOMER' AND status=#{old}")
    int changeUser(@Param("id") long id, @Param("old") String old, @Param("next") String next);

    String ORDERS = """
        SELECT o.order_no,u.username,o.status,o.total_amount,o.created_at,
        (SELECT GROUP_CONCAT(i.car_name_snapshot ORDER BY i.id SEPARATOR ' / ')
         FROM sales_order_item i WHERE i.order_id=o.id) AS cars
        FROM sales_order o LEFT JOIN `user` u ON u.id=o.user_id
        """;
    String FILTER = """
        <if test="f.userId != null">AND o.user_id=#{f.userId}</if>
        <choose>
          <when test="f.status == 'SETTLED'">AND EXISTS(SELECT 1 FROM payment p WHERE p.order_id=o.id AND p.status='SUCCESS')</when>
          <when test="f.status != ''">AND o.status=#{f.status}</when>
        </choose>
        <if test="f.from != null">AND o.created_at &gt;= #{f.from}</if>
        <if test="f.to != null">AND o.created_at &lt; DATE_ADD(#{f.to},INTERVAL 1 DAY)</if>
        """;

    @Select("""
        <script>
        """ + ORDERS + """
        WHERE (o.order_no LIKE #{key} ESCAPE '!' OR u.username LIKE #{key} ESCAPE '!'
           OR EXISTS(SELECT 1 FROM sales_order_item i WHERE i.order_id=o.id AND i.car_name_snapshot LIKE #{key} ESCAPE '!'))
        <if test="f.carId != null">AND EXISTS(SELECT 1 FROM sales_order_item i WHERE i.order_id=o.id AND i.car_id=#{f.carId})</if>
        """ + FILTER + """
        ORDER BY o.created_at DESC,o.id DESC
        </script>
        """)
    Page<OrderRow> orders(Page<OrderRow> page, @Param("f") AdminQuery f, @Param("key") String key);

    @Select("SELECT user_id FROM sales_order WHERE order_no=#{number}")
    Long owner(String number);

    @Update("""
        UPDATE sales_order SET status=#{target},completed_at=CASE WHEN #{target}='COMPLETED' THEN #{time} ELSE NULL END
        WHERE id=#{id} AND status=#{expected}
        """)
    int deliver(@Param("id") long id, @Param("expected") String expected, @Param("target") String target,
                @Param("time") LocalDateTime time);

    String BOOKINGS = """
        SELECT a.appointment_no,u.username,c.name,a.appointment_time,a.status,a.contact_name,
               a.contact_phone,a.store_name,a.admin_remark,a.processed_at
        FROM appointment a LEFT JOIN `user` u ON u.id=a.user_id LEFT JOIN car c ON c.id=a.car_id
        """;

    @Select("""
        <script>
        """ + BOOKINGS + """
        WHERE (a.appointment_no LIKE #{key} ESCAPE '!' OR u.username LIKE #{key} ESCAPE '!' OR c.name LIKE #{key} ESCAPE '!')
        <if test="f.userId != null">AND a.user_id=#{f.userId}</if>
        <if test="f.carId != null">AND a.car_id=#{f.carId}</if>
        <if test="f.status != ''">AND a.status=#{f.status}</if>
        <if test="f.from != null">AND a.appointment_time &gt;= #{f.from}</if>
        <if test="f.to != null">AND a.appointment_time &lt; DATE_ADD(#{f.to},INTERVAL 1 DAY)</if>
        ORDER BY a.created_at DESC,a.id DESC
        </script>
        """)
    Page<Booking> bookings(Page<Booking> page, @Param("f") AdminQuery f, @Param("key") String key);

    @Select(BOOKINGS + " WHERE a.appointment_no=#{number}")
    Booking booking(String number);

    @Update("""
        UPDATE appointment SET status=#{target},admin_remark=#{remark},processed_at=#{time}
        WHERE appointment_no=#{number} AND status='PENDING_REVIEW'
        """)
    int review(@Param("number") String number, @Param("target") String target,
               @Param("remark") String remark, @Param("time") LocalDateTime time);

    @Select("""
        <script>
        SELECT c.name,l.change_qty,l.change_type,l.ref_order_no,l.remark,u.username,l.stock_before,l.stock_after,l.created_at
        FROM stock_log l LEFT JOIN car c ON c.id=l.car_id LEFT JOIN `user` u ON u.id=l.operator_id
        WHERE (c.name LIKE #{key} ESCAPE '!' OR l.ref_order_no LIKE #{key} ESCAPE '!' OR u.username LIKE #{key} ESCAPE '!')
        <if test="f.carId != null">AND l.car_id=#{f.carId}</if>
        ORDER BY l.created_at DESC,l.id DESC
        </script>
        """)
    Page<Movement> ledger(Page<Movement> page, @Param("f") AdminQuery f, @Param("key") String key);

    @Update("""
        UPDATE car SET stock=stock+#{delta},version=version+1
        WHERE id=#{id} AND stock+#{delta} BETWEEN 0 AND 2147483647
        """)
    int adjust(@Param("id") long id, @Param("delta") int delta);

    @Insert("""
        INSERT INTO stock_log(car_id,change_qty,change_type,operator_id,remark,stock_before,stock_after)
        VALUES(#{id},#{delta},#{type},#{admin},#{reason},#{before},#{after})
        """)
    void movement(@Param("id") long id, @Param("delta") int delta, @Param("type") String type,
                  @Param("admin") long admin, @Param("reason") String reason,
                  @Param("before") int before, @Param("after") int after);

    @Select("""
        SELECT COUNT(*),COUNT(CASE WHEN status='ON_SALE' THEN 1 END),COUNT(CASE WHEN status='OFF_SALE' THEN 1 END),
        (SELECT COUNT(*) FROM `user` WHERE role='CUSTOMER'),(SELECT COUNT(*) FROM sales_order),
        (SELECT COUNT(*) FROM sales_order WHERE status='PENDING_PAYMENT'),
        (SELECT COALESCE(SUM(amount),0) FROM payment WHERE status='SUCCESS'),
        (SELECT COUNT(*) FROM appointment WHERE status='PENDING_REVIEW') FROM car
        """)
    Counts counts();

    @Select(ORDERS + " ORDER BY o.created_at DESC,o.id DESC LIMIT 5")
    List<OrderRow> recentOrders();

    @Select(BOOKINGS + " ORDER BY a.created_at DESC,a.id DESC LIMIT 5")
    List<Booking> recentBookings();

    @Select("SELECT status, COUNT(*), SUM(total_amount) FROM sales_order GROUP BY status ORDER BY status")
    List<Stat> states();

    @Select("""
        SELECT i.brand_snapshot,SUM(i.quantity),SUM(i.line_amount)
        FROM sales_order_item i JOIN payment p ON p.order_id=i.order_id AND p.status='SUCCESS'
        GROUP BY i.brand_snapshot ORDER BY SUM(i.line_amount) DESC
        """)
    List<Stat> sales();

    @Select("""
        SELECT DATE_FORMAT(paid_at,'%Y-%m-%d'),COUNT(*),SUM(amount)
        FROM payment WHERE status='SUCCESS' AND paid_at>=CURRENT_DATE - INTERVAL 29 DAY
        GROUP BY DATE_FORMAT(paid_at,'%Y-%m-%d') ORDER BY 1
        """)
    List<Stat> trend();

    @Select(AdminCatalogMapper.VEHICLES + " WHERE c.status='ON_SALE' AND c.stock<=2 ORDER BY c.stock,c.id LIMIT 10")
    List<Vehicle> alerts();
}
