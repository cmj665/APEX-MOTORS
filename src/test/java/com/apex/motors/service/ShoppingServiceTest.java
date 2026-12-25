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
    void stockLimitAndFiveModels() {
        when(items.lockOwner(1)).thenReturn(1L);
        when(items.items(1)).thenReturn(List.of(new GarageItem(1, 1, 1, 1, 0),
            new GarageItem(2, 1, 2, 1, 0), new GarageItem(3, 1, 3, 1, 0),
            new GarageItem(4, 1, 4, 1, 0), new GarageItem(5, 1, 5, 1, 0)));
        var car = new Car();
        car.stock = 1;
        when(cars.visible(1)).thenReturn(car);
        assertThatThrownBy(() -> cart.add(1, 6)).hasMessageContaining("5 款");
        assertThatThrownBy(() -> cart.add(1, 1)).hasMessageContaining("库存不足");
        assertThatThrownBy(() -> cart.change(1, 1, 0, 0)).hasMessageContaining("1 至 3");
        assertThatThrownBy(() -> cart.change(1, 1, 0, 4)).hasMessageContaining("1 至 3");
        assertThatThrownBy(() -> cart.remove(1, 1, 1)).hasMessageContaining("已更新");
        verify(items, never()).insert(anyLong(), anyLong());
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
        var compare = new CompareService(cars, mock(CarService.class));
        when(cars.visible(anyLong())).thenReturn(new Car());
        compare.add(2);
        compare.add(1);
        compare.add(3);
        compare.add(1);
        assertThatThrownBy(() -> compare.add(4)).hasMessageContaining("3 款");
        assertThat(compare.selected()).containsExactly(2L, 1L, 3L);
        compare.remove(1);
        compare.add(4);
        assertThat(compare.selected()).containsExactly(2L, 3L, 4L);
        compare.clear();
        assertThat(compare.selected()).isEmpty();
    }
}
