package com.apex.motors.service;

import com.apex.motors.entity.Car;
import com.apex.motors.entity.GarageItem;
import com.apex.motors.mapper.CarMapper;
import com.apex.motors.mapper.GarageItemMapper;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.util.List;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class ShoppingServiceTest {
    private final CarMapper cars = mock(CarMapper.class);
    private final GarageItemMapper items = mock(GarageItemMapper.class);
    private final CartService cart = new CartService(items, cars);

    @Test
    void exactTotalsAndUnavailableLines() {
        when(items.rows(1)).thenReturn(List.of(
            new GarageItemMapper.Row(1, 2, "A", "a", new BigDecimal("12.34"), 2, 3, 1, true),
            new GarageItemMapper.Row(2, 3, "B", "b", new BigDecimal("0.01"), 0, 1, 0, true),
            new GarageItemMapper.Row(3, 4, "C", "c", new BigDecimal("10.25"), 2, 2, 0, false)));
        var view = cart.view(1);
        assertThat(view.lines()).extracting(line -> line.warning()).containsExactly("库存不足", "售罄", "已下架");
        assertThat(view.lines().getFirst().subtotal()).isEqualByComparingTo("37.02");
        assertThat(view.total()).isEqualByComparingTo("57.53");
    }

    @Test
    void stockLimitAndMultipleModels() {
        when(items.lockOwner(1)).thenReturn(1L);
        when(items.items(1)).thenReturn(List.of(new GarageItem(1, 1, 1, 1, 0),
            new GarageItem(2, 1, 2, 1, 0), new GarageItem(3, 1, 3, 1, 0),
            new GarageItem(4, 1, 4, 1, 0), new GarageItem(5, 1, 5, 1, 0)));
        var car = new Car();
        car.stock = 1;
        when(cars.visible(1)).thenReturn(car);
        when(cars.visible(6)).thenReturn(car);
        cart.add(1, 6);
        verify(items).insert(1, 6);
        assertThatThrownBy(() -> cart.add(1, 1)).hasMessageContaining("库存不足");
        assertThatThrownBy(() -> cart.change(1, 1, 0, 0)).hasMessageContaining("至少为 1");
        assertThatThrownBy(() -> cart.change(1, 1, 0, 4)).hasMessageContaining("库存不足");
        assertThatThrownBy(() -> cart.remove(1, 1, 1)).hasMessageContaining("已更新");
        verify(items, never()).update(any());
        verify(items, never()).remove(any());
        car.stock = 3;
        var updated = new GarageItem(1, 1, 1, 2, 0);
        when(items.update(updated)).thenReturn(1);
        cart.add(1, 1);
        verify(items).update(updated);
    }

    @Test
    void compareIsOrderedUniqueAndLimitedToThree() {
        var selections = mock(com.apex.motors.mapper.ComparisonMapper.class);
        var users = mock(com.apex.motors.mapper.UserMapper.class);
        var compare = new CompareService(cars, mock(CarService.class), selections, users);
        when(users.lockCustomer(1)).thenReturn(new com.apex.motors.vo.Identity(1, "CUSTOMER"));
        when(cars.visible(anyLong())).thenReturn(new Car());
        when(selections.selected(1)).thenReturn(List.of(2L, 1L, 3L));
        compare.add(1, 1);
        assertThatThrownBy(() -> compare.add(1, 4)).hasMessageContaining("3 款");
        verify(selections, never()).add(anyLong(), anyLong());
        compare.remove(1, 1);
        verify(selections).remove(1, 1);
        when(selections.selected(1)).thenReturn(List.of(2L, 3L));
        compare.add(1, 4);
        verify(selections).add(1, 4);
        compare.clear(1);
        verify(selections).clear(1);
    }
}
