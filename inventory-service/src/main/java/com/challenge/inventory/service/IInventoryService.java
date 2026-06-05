package com.challenge.inventory.service;

import com.challenge.inventory.dto.request.CreateInventoryRequest;
import com.challenge.inventory.dto.request.PurchaseRequest;
import com.challenge.inventory.dto.request.UpdateInventoryRequest;
import com.challenge.inventory.dto.response.InventoryDetailResponse;
import com.challenge.inventory.dto.response.InventoryResponse;
import com.challenge.inventory.dto.response.PurchaseHistoryItemResponse;
import com.challenge.inventory.dto.response.PurchaseResponse;

import java.util.List;
import java.util.UUID;

public interface IInventoryService {

    InventoryResponse create(CreateInventoryRequest request);
    InventoryDetailResponse getByProductId(UUID productId);
    InventoryResponse update(UUID productId, UpdateInventoryRequest request);
    PurchaseResponse purchase(PurchaseRequest request);
    List<PurchaseHistoryItemResponse> getPurchaseHistoryByProductId(UUID productId);
}
