package com.apex.motors.service;

import com.apex.motors.entity.Brand;
import com.apex.motors.service.impl.BrandServiceImpl;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class BrandServiceTest {

    @Autowired
    BrandService brandService;

    @Test
    void listAllReturnsSixBrandsOrderedBySortOrder() {
        List<Brand> brands = brandService.listAll();

        for (Brand b : brands) {
            System.out.printf("id=%d | code=%s | name=%s | nameEn=%s | sortOrder=%s | status=%s | logoPath=%s%n",
                    b.id, b.code, b.name, b.nameEn, b.sortOrder, b.status, b.logoPath);
        }

        assertThat(brandService).isInstanceOf(BrandServiceImpl.class);
        assertThat(brands).hasSize(6);
        assertThat(brands).extracting(b -> b.code)
                .containsExactly("ferrari", "lamborghini", "maserati", "mclaren", "porsche", "bugatti");
        assertThat(brands).extracting(b -> b.sortOrder)
                .containsExactly(1, 2, 3, 4, 5, 6);
        assertThat(brands).allSatisfy(b -> {
            assertThat(b.id).isNotNull();
            assertThat(b.name).isNotBlank();
            assertThat(b.status).isEqualTo("ENABLED");
            assertThat(b.createdAt).isNotNull();
            assertThat(b.updatedAt).isNotNull();
        });

        Brand ferrari = brands.get(0);
        assertThat(ferrari)
                .extracting(b -> b.id, b -> b.name, b -> b.nameEn, b -> b.officialUrl, b -> b.logoPath, b -> b.status)
                .containsExactly(1L, "法拉利", "Ferrari", "https://www.ferrari.com", "images/brands/ferrari.svg", "ENABLED");
        assertThat(ferrari.description).startsWith("意大利超跑制造商");
    }
}
