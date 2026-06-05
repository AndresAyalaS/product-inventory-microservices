package com.challenge.inventory.controller;

import com.challenge.inventory.dto.request.CreateInventoryRequest;
import com.challenge.inventory.dto.request.PurchaseRequest;
import com.challenge.inventory.dto.request.UpdateInventoryRequest;
import com.challenge.inventory.dto.response.InventoryDetailResponse;
import com.challenge.inventory.dto.response.InventoryResponse;
import com.challenge.inventory.dto.response.PurchaseHistoryItemResponse;
import com.challenge.inventory.dto.response.PurchaseResponse;
import com.challenge.inventory.jsonapi.JsonApiListResponse;
import com.challenge.inventory.jsonapi.JsonApiResource;
import com.challenge.inventory.jsonapi.JsonApiResponse;
import com.challenge.inventory.service.IInventoryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/inventory")
@RequiredArgsConstructor
@Tag(name = "Inventory", description = "Inventory management and purchase endpoints")
public class InventoryController {

    private final IInventoryService inventoryService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Register inventory for a product")
    public JsonApiResponse<InventoryResponse> create(
            @Valid @RequestBody CreateInventoryRequest request) {

        InventoryResponse inv = inventoryService.create(request);
        return new JsonApiResponse<>(new JsonApiResource<>(
                "inventory", inv.getProductId().toString(), inv));
    }

    @GetMapping("/{productId}")
    @Operation(summary = "Get inventory and product details by product ID")
    public JsonApiResponse<InventoryDetailResponse> getByProductId(
            @PathVariable UUID productId) {

        InventoryDetailResponse inv = inventoryService.getByProductId(productId);
        return new JsonApiResponse<>(new JsonApiResource<>(
                "inventory", inv.getProductId().toString(), inv));
    }

    @PutMapping("/{productId}")
    @Operation(summary = "Update inventory quantity for a product")
    public JsonApiResponse<InventoryResponse> update(
            @PathVariable UUID productId,
            @Valid @RequestBody UpdateInventoryRequest request) {

        InventoryResponse inv = inventoryService.update(productId, request);
        return new JsonApiResponse<>(new JsonApiResource<>(
                "inventory", inv.getProductId().toString(), inv));
    }

    @PostMapping("/purchase")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Purchase a product - verifies availability and deducts stock")
    public JsonApiResponse<PurchaseResponse> purchase(
            @Valid @RequestBody PurchaseRequest request) {

        PurchaseResponse purchase = inventoryService.purchase(request);
        return new JsonApiResponse<>(new JsonApiResource<>(
                "purchases", purchase.getId().toString(), purchase));
    }

    @GetMapping("/{productId}/purchases")
    @Operation(summary = "Get purchase history by product ID")
    public JsonApiListResponse<PurchaseHistoryItemResponse> getPurchaseHistoryByProductId(
            @PathVariable UUID productId) {

        List<PurchaseHistoryItemResponse> purchases = inventoryService.getPurchaseHistoryByProductId(productId);
        List<JsonApiResource<PurchaseHistoryItemResponse>> data = purchases.stream()
                .map(purchase -> new JsonApiResource<>("purchases", purchase.getId().toString(), purchase))
                .toList();

        return new JsonApiListResponse<>(data);
    }
}

