package com.challenge.product.controller;

import com.challenge.product.dto.request.CreateProductRequest;
import com.challenge.product.dto.response.ProductResponse;
import com.challenge.product.jsonapi.JsonApiListResponse;
import com.challenge.product.jsonapi.JsonApiResource;
import com.challenge.product.jsonapi.JsonApiResponse;
import com.challenge.product.service.IProductService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/products")
@RequiredArgsConstructor
@Tag(name = "Products", description = "Product management endpoints")
public class ProductController {

    private final IProductService productService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a new product")
    public JsonApiResponse<ProductResponse> create(
            @Valid @RequestBody CreateProductRequest request) {

        ProductResponse product = productService.create(request);
        return new JsonApiResponse<>(new JsonApiResource<>(
                "products", product.getId().toString(), product));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a product by ID")
    public JsonApiResponse<ProductResponse> getById(
            @PathVariable UUID id) {

        ProductResponse product = productService.getById(id);
        return new JsonApiResponse<>(new JsonApiResource<>(
                "products", product.getId().toString(), product));
    }

    @GetMapping
    @Operation(summary = "List all products")
    public JsonApiListResponse<ProductResponse> getAll() {

        List<JsonApiResource<ProductResponse>> resources = productService.getAll()
                .stream()
                .map(p -> new JsonApiResource<>("products", p.getId().toString(), p))
                .toList();
        return new JsonApiListResponse<>(resources);
    }
}