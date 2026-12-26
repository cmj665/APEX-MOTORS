package com.apex.motors.controller;

import com.apex.motors.entity.Brand;
import com.apex.motors.service.BrandService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.web.servlet.ModelAndView;

import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@SpringBootTest
@AutoConfigureMockMvc
class BrandControllerTest {

    @Autowired
    MockMvc mockMvc;

    @MockitoSpyBean
    BrandService brandService;

    @Test
    void getBrandsRendersBrandListViewWithSixBrandsFromDatabase() throws Exception {
        MvcResult result = mockMvc.perform(get("/brands"))
                .andExpect(status().isOk())
                .andExpect(view().name("brand/list"))
                .andExpect(content().contentTypeCompatibleWith(MediaType.TEXT_HTML))
                .andExpect(content().string(containsString("品牌展厅")))
                .andExpect(model().attributeExists("brands"))
                .andExpect(model().attribute("brands", hasSize(6)))
                .andReturn();

        ModelAndView mav = result.getModelAndView();
        assertThat(mav).isNotNull();
        assertThat(mav.getViewName()).isEqualTo("brand/list");
        @SuppressWarnings("unchecked")
        List<Brand> brands = (List<Brand>) mav.getModel().get("brands");
        assertThat(brands).extracting(b -> b.code)
                .containsExactly("ferrari", "lamborghini", "maserati", "mclaren", "porsche", "bugatti");

        String html = result.getResponse().getContentAsString(StandardCharsets.UTF_8);
        System.out.println(html);

        // 模板已真实执行：不存在未解析的 Thymeleaf 属性，每张卡片由一个品牌渲染
        assertThat(html).doesNotContain("th:each").doesNotContain("th:text").doesNotContain("th:src").doesNotContain("th:if");
        assertThat(html.split("class=\"card\"", -1).length - 1).isEqualTo(6);

        int lastIndex = -1;
        for (Brand brand : brands) {
            int index = html.indexOf(brand.name);
            assertThat(index).as("品牌 %s 应按 Service 返回顺序渲染", brand.name).isGreaterThan(lastIndex);
            lastIndex = index;
            assertThat(html).contains("class=\"card\" href=\"/cars?brandId=" + brand.id + "\"")
                    .contains(brand.nameEn).contains(brand.description)
                    .contains("src=\"/" + brand.logoPath + "\"")
                    .contains("alt=\"" + brand.name + " 品牌标识\"");
        }
        assertThat(html).contains("marque / brand showroom".toUpperCase());
        assertThat(html).contains("法拉利").contains("意大利超跑制造商，以中后置 V8/V12 跑车与赛道技术闻名");
        assertThat(html).contains("href=\"/store.css\"");
        verify(brandService).listAll();
    }

    @Test
    void serverErrorPageRendersWithoutExposingExceptionDetails() throws Exception {
        mockMvc.perform(get("/error").accept(MediaType.TEXT_HTML)
                .requestAttr(jakarta.servlet.RequestDispatcher.ERROR_STATUS_CODE, 500)
                .requestAttr(jakarta.servlet.RequestDispatcher.ERROR_MESSAGE, "database exception details"))
            .andExpect(status().isInternalServerError())
            .andExpect(content().string(org.hamcrest.Matchers.containsString("服务暂时不可用")))
            .andExpect(content().string(org.hamcrest.Matchers.not(
                org.hamcrest.Matchers.containsString("database exception details"))));
    }

    @Test
    void getBrandsReturnsServiceUnavailableWhenDatabaseFails() throws Exception {
        doThrow(new DataAccessResourceFailureException("模拟数据库连接失败")).when(brandService).listAll();

        mockMvc.perform(get("/brands"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(view().name("problem"))
                .andExpect(model().attribute("message", "数据库暂不可用"))
                .andExpect(content().string(containsString("数据库暂不可用")));
    }
}
