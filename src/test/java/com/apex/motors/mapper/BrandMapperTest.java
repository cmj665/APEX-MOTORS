package com.apex.motors.mapper;

import com.apex.motors.entity.Brand;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

// 不指定 @ActiveProfiles，沿用 application.yaml 的 default: dev 与本地 application-dev.yaml 数据源
@SpringBootTest
class BrandMapperTest {

    @Autowired
    BrandMapper brandMapper;

    @Test
    void selectListReadsSixBrandsWithCamelCaseMapping() {
        List<Brand> brands = brandMapper.selectList(null);

        for (Brand b : brands) {
            System.out.printf("id=%d | code=%s | name=%s | nameEn=%s | sortOrder=%s | status=%s | logoPath=%s | officialUrl=%s | createdAt=%s | updatedAt=%s%n",
                    b.id, b.code, b.name, b.nameEn, b.sortOrder, b.status, b.logoPath, b.officialUrl, b.createdAt, b.updatedAt);
        }

        assertThat(brands).hasSize(6);
        assertThat(brands).extracting(b -> b.code)
                .containsExactlyInAnyOrder("ferrari", "lamborghini", "maserati", "mclaren", "porsche", "bugatti");
        assertThat(brands).allSatisfy(b -> {
            assertThat(b.id).isNotNull();
            assertThat(b.name).isNotBlank();
            assertThat(b.status).isEqualTo("ENABLED");
            assertThat(b.sortOrder).isNotNull();
            assertThat(b.createdAt).isNotNull();
            assertThat(b.updatedAt).isNotNull();
        });

        Map<String, Brand> byCode = brands.stream().collect(Collectors.toMap(b -> b.code, Function.identity()));
        assertThat(byCode.get("ferrari"))
                .extracting(b -> b.id, b -> b.name, b -> b.nameEn, b -> b.officialUrl, b -> b.logoPath,
                        b -> b.sortOrder, b -> b.status)
                .containsExactly(1L, "法拉利", "Ferrari", "https://www.ferrari.com", "images/brands/ferrari.svg", 1, "ENABLED");
        assertThat(byCode.get("ferrari").description).startsWith("意大利超跑制造商");
        assertThat(byCode.get("bugatti"))
                .extracting(b -> b.id, b -> b.name, b -> b.nameEn, b -> b.sortOrder)
                .containsExactly(6L, "布加迪", "Bugatti", 6);
    }
}
