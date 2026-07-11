package com.tuni3d.common.converter;

import com.tuni3d.common.enums.AdminRole;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

@Converter(autoApply = true)
public class AdminRoleConverter implements AttributeConverter<AdminRole, String> {

    @Override
    public String convertToDatabaseColumn(AdminRole attribute) {
        return attribute == null ? null : attribute.name().toLowerCase();
    }

    @Override
    public AdminRole convertToEntityAttribute(String dbData) {
        return dbData == null ? null : AdminRole.valueOf(dbData.toUpperCase());
    }
}
