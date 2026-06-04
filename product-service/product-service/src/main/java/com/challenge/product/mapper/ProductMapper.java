package com.challenge.product.mapper;

import com.challenge.product.dto.response.ProductResponse;
import com.challenge.product.entity.ProductEntity;

public class ProductMapper {

    private ProductMapper() {}

    public static ProductResponse toResponse(ProductEntity product) {
        return ProductResponse.builder()
                .id(product.getId())
                .name(product.getName())
                .price(product.getPrice())
                .description(product.getDescription())
                .build();
    }
}