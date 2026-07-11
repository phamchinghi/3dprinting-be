package com.tuni3d.common.converter;

import com.tuni3d.common.enums.UserProvider;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

@Converter(autoApply = true)
public class UserProviderConverter implements AttributeConverter<UserProvider, String> {

    @Override
    public String convertToDatabaseColumn(UserProvider attribute) {
        return attribute == null ? null : attribute.name().toLowerCase();
    }

    @Override
    public UserProvider convertToEntityAttribute(String dbData) {
        return dbData == null ? null : UserProvider.valueOf(dbData.toUpperCase());
    }
}
