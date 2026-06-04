package com.challenge.inventory.client.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

import java.math.BigDecimal;
import java.util.UUID;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class ProductClientResponse {

    private ProductData data;

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class ProductData {
        private String type;
        private String id;
        private ProductAttributes attributes;
    }

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class ProductAttributes {
        private UUID id;
        private String name;
        private BigDecimal price;
        private String description;
    }
}
