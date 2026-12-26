package com.apex.motors.dto.admin;

import java.math.BigDecimal;
import org.springframework.web.multipart.MultipartFile;

public final class CatalogForms {
    private CatalogForms() {}

    public record BrandForm(String code, String name, String nameEn, String country, String description,
                            int sortOrder, MultipartFile logo) {}
    public record CategoryForm(String code, String name, long parentId, int sortOrder) {}
    public record CarForm(String sku, String name, long brandId, long categoryId, BigDecimal price,
                          String powerType, String summary, String description, int sortOrder, Boolean recommended,
                          Integer maxPowerPs, Integer maxPowerKw, Integer maxTorqueNm, Integer topSpeedKmh,
                          BigDecimal acceleration0100, String driveType, Integer seats, Integer version) {}
    public record ImageForm(MultipartFile file, String altText, String viewType, String sourceType, String sourceUrl,
                            String author, String license, int sortOrder, Boolean cover, int version) {}
    public record SpecForm(String groupName, String specKey, String specLabel, String specValue,
                           String unit, String remarks, int sortOrder, int version) {}
    public record Adjustment(int change, String reason) {}
}
