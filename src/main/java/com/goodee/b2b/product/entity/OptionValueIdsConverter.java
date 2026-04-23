package com.goodee.b2b.product.entity;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

import java.util.List;
import java.util.Map;

@Converter
public class OptionValueIdsConverter
        implements AttributeConverter<List<Long>, String> {

    private static final ObjectMapper mapper = new ObjectMapper();

    @Override
    public String convertToDatabaseColumn(List<Long> ids) {
        try {
            if (ids == null || ids.isEmpty()) {
                return "[]";
            }
            return mapper.writeValueAsString(ids);
        } catch (Exception e) {
            throw new RuntimeException("combination 변환 실패", e);
        }
    }

    @Override
    public List<Long> convertToEntityAttribute(String json) {
        try {
            if (json == null || json.isBlank()) {
                return List.of();
            }

            String actual = json;
            if (actual.startsWith("\"")) {
                actual = mapper.readValue(actual, String.class);
            }

            return mapper.readValue(actual, new TypeReference<List<Long>>() {});
        } catch (Exception e) {
            throw new RuntimeException("combination 파싱 실패", e);
        }
    }
}