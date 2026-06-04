package com.challenge.inventory.client;

import com.challenge.inventory.client.dto.ProductClientResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@FeignClient(
        name = "product-service",
        url = "${product.service.url}"
)
public interface ProductClient {
    @GetMapping("/api/products/{id}")
    ProductClientResponse getProduct(
            @PathVariable UUID id,
            @RequestHeader("X-API-KEY") String apiKey
    );
}
