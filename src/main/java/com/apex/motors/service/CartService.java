package com.apex.motors.service;

import com.apex.motors.entity.GarageItem;
import com.apex.motors.mapper.CarMapper;
import com.apex.motors.mapper.GarageItemMapper;
import com.apex.motors.vo.CartView;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.util.List;
import static org.springframework.http.HttpStatus.*;

@Service
public class CartService {
    private final GarageItemMapper items;
    private final CarMapper cars;

    public CartService(GarageItemMapper items, CarMapper cars) {
        this.items = items;
        this.cars = cars;
    }

    public CartView view(long userId) {
        var lines = items.rows(userId).stream().map(this::line).toList();
        var total = lines.stream().map(CartView.Line::subtotal)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        return new CartView(lines, total);
    }

    private CartView.Line line(GarageItemMapper.Row row) {
        String warning = null;
        if (row.name() == null) warning = "车型已删除";
        else if (!row.available()) warning = "已下架";
        else if (row.stock() == 0) warning = "售罄";
        else if (row.stock() < row.quantity()) warning = "库存不足";
        var subtotal = row.price() == null ? BigDecimal.ZERO
            : row.price().multiply(BigDecimal.valueOf(row.quantity()));
        return new CartView.Line(row.id(), row.carId(), row.name(), row.cover(), row.price(),
            row.stock(), row.quantity(), row.version(), row.available(), warning, subtotal);
    }

    @Transactional
    public void add(long userId, long carId) {
        if (carId <= 0) throw new IllegalArgumentException();
        var current = lockedItems(userId);
        for (var item : current) {
            if (item.carId() == carId) {
                update(item, item.quantity() + 1);
                return;
            }
        }
        if (current.size() >= 5) throw new ShoppingException(CONFLICT, "购车清单最多 5 款车型");
        validateStock(carId, 1);
        items.insert(userId, carId);
    }

    @Transactional
    public void change(long userId, long itemId, int version, int quantity) {
        update(ownedItem(userId, itemId, version), quantity);
    }

    @Transactional
    public void remove(long userId, long itemId, int version) {
        if (items.remove(ownedItem(userId, itemId, version)) != 1) stale();
    }

    private List<GarageItem> lockedItems(long userId) {
        if (items.lockOwner(userId) == null) throw new ShoppingException(FORBIDDEN, "账号不可用");
        return items.items(userId);
    }

    private GarageItem ownedItem(long userId, long itemId, int version) {
        if (itemId <= 0 || version < 0) throw new IllegalArgumentException();
        var item = lockedItems(userId).stream().filter(i -> i.id() == itemId).findFirst()
            .orElseThrow(() -> new ShoppingException(NOT_FOUND, "清单条目不存在"));
        if (item.version() != version) stale();
        return item;
    }

    private void update(GarageItem item, int quantity) {
        validateStock(item.carId(), quantity);
        var changed = new GarageItem(item.id(), item.userId(), item.carId(), quantity, item.version());
        if (items.update(changed) != 1) stale();
    }

    private void validateStock(long carId, int quantity) {
        if (quantity < 1 || quantity > 3) throw new ShoppingException(BAD_REQUEST, "每款车型限购 1 至 3 辆");
        var car = cars.visible(carId);
        if (car == null) throw new ShoppingException(NOT_FOUND, "车型不存在或已下架");
        if (car.stock < quantity) throw new ShoppingException(CONFLICT, "库存不足，当前库存 " + car.stock + " 辆");
    }

    private void stale() {
        throw new ShoppingException(CONFLICT, "清单已更新，请重新查看后再操作");
    }
}
