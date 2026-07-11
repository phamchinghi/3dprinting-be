package com.tuni3d.common.converter;

import com.tuni3d.common.enums.ProductBadge;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

@Converter(autoApply = true)
public class ProductBadgeConverter implements AttributeConverter<ProductBadge, String> {

    @Override
    public String convertToDatabaseColumn(ProductBadge attribute) {
        return attribute == null ? null : attribute.name().toLowerCase();
    }

    @Override
    public ProductBadge convertToEntityAttribute(String dbData) {
        return dbData == null ? null : ProductBadge.valueOf(dbData.toUpperCase());
    }
}
