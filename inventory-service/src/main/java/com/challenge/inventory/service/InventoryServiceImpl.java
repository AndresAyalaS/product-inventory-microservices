package com.challenge.inventory.service;

import com.challenge.inventory.client.ProductClient;
import com.challenge.inventory.client.dto.ProductClientResponse;
import com.challenge.inventory.dto.request.CreateInventoryRequest;
import com.challenge.inventory.dto.request.PurchaseRequest;
import com.challenge.inventory.dto.request.UpdateInventoryRequest;
import com.challenge.inventory.dto.response.InventoryDetailResponse;
import com.challenge.inventory.dto.response.InventoryResponse;
import com.challenge.inventory.dto.response.PurchaseHistoryItemResponse;
import com.challenge.inventory.dto.response.PurchaseResponse;
import com.challenge.inventory.entity.InventoryEntity;
import com.challenge.inventory.entity.PurchaseEntity;
import com.challenge.inventory.exception.InsufficientInventoryException;
import com.challenge.inventory.exception.InventoryNotFoundException;
import com.challenge.inventory.exception.ProductNotFoundException;
import com.challenge.inventory.exception.ProductServiceCommunicationException;
import com.challenge.inventory.repository.InventoryRepository;
import com.challenge.inventory.repository.PurchaseRepository;
import feign.FeignException;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class InventoryServiceImpl implements IInventoryService {

    private final InventoryRepository inventoryRepository;
    private final PurchaseRepository purchaseRepository;
    private final ProductClient productClient;

    @Value("${api.key}")
    private String apiKey;

    @Override
    public InventoryResponse create(CreateInventoryRequest request) {
        fetchProductData(request.getProductId());

        InventoryEntity inventory = InventoryEntity.builder()
                .productId(request.getProductId())
                .quantity(request.getQuantity())
                .build();

        inventoryRepository.save(inventory);
        return mapToResponse(inventory);
    }

    @Override
    public InventoryDetailResponse getByProductId(UUID productId) {
        InventoryEntity inventory = inventoryRepository.findByProductId(productId)
                .orElseThrow(() -> new InventoryNotFoundException(
                        "Inventory not found for product id: " + productId));

        ProductClientResponse.ProductData productData = fetchProductData(productId);

        return InventoryDetailResponse.builder()
                .inventoryId(inventory.getId())
                .productId(inventory.getProductId())
                .quantity(inventory.getQuantity())
                .productName(productData.getAttributes().getName())
                .productPrice(productData.getAttributes().getPrice())
                .productDescription(productData.getAttributes().getDescription())
                .build();
    }

    @Override
    public InventoryResponse update(UUID productId, UpdateInventoryRequest request) {
        InventoryEntity inventory = inventoryRepository.findByProductId(productId)
                .orElseThrow(() -> new InventoryNotFoundException(
                        "Inventory not found for product id: " + productId));

        inventory.setQuantity(request.getQuantity());
        inventoryRepository.save(inventory);
        return mapToResponse(inventory);
    }

    @Override
    @Transactional
    public PurchaseResponse purchase(PurchaseRequest request) {
        ProductClientResponse.ProductData productData = fetchProductData(request.getProductId());

        InventoryEntity inventory = inventoryRepository.findByProductIdForUpdate(request.getProductId())
                .orElseThrow(() -> new InventoryNotFoundException(
                        "Inventory not found for product id: " + request.getProductId()));

        if (inventory.getQuantity() < request.getQuantity()) {
            throw new InsufficientInventoryException(
                    "Insufficient inventory. Available: " + inventory.getQuantity()
                            + ", requested: " + request.getQuantity());
        }

        inventory.setQuantity(inventory.getQuantity() - request.getQuantity());
        inventoryRepository.save(inventory);

        BigDecimal totalAmount = productData.getAttributes().getPrice()
                .multiply(BigDecimal.valueOf(request.getQuantity()));

        PurchaseEntity purchase = PurchaseEntity.builder()
                .productId(request.getProductId())
                .quantity(request.getQuantity())
                .purchaseDate(LocalDateTime.now())
                .build();
        purchaseRepository.save(purchase);

        return PurchaseResponse.builder()
                .id(purchase.getId())
                .productId(request.getProductId())
                .productName(productData.getAttributes().getName())
                .productPrice(productData.getAttributes().getPrice())
                .quantity(request.getQuantity())
                .totalAmount(totalAmount)
                .purchaseDate(purchase.getPurchaseDate())
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public List<PurchaseHistoryItemResponse> getPurchaseHistoryByProductId(UUID productId) {
        return purchaseRepository.findByProductIdOrderByPurchaseDateDesc(productId)
                .stream()
                .map(this::mapToPurchaseHistoryItemResponse)
                .toList();
    }

    private InventoryResponse mapToResponse(InventoryEntity inventory) {
        return InventoryResponse.builder()
                .productId(inventory.getProductId())
                .quantity(inventory.getQuantity())
                .build();
    }

    private PurchaseHistoryItemResponse mapToPurchaseHistoryItemResponse(PurchaseEntity purchase) {
        return PurchaseHistoryItemResponse.builder()
                .id(purchase.getId())
                .productId(purchase.getProductId())
                .quantity(purchase.getQuantity())
                .purchaseDate(purchase.getPurchaseDate())
                .build();
    }

    private ProductClientResponse.ProductData fetchProductData(UUID productId) {
        try {
            ProductClientResponse response = productClient.getProduct(productId, apiKey);
            if (response == null || response.getData() == null || response.getData().getAttributes() == null) {
                throw new ProductServiceCommunicationException("Invalid response from product service");
            }
            return response.getData();
        } catch (FeignException.NotFound ex) {
            throw new ProductNotFoundException("Product not found with id: " + productId);
        } catch (FeignException ex) {
            throw new ProductServiceCommunicationException("Product service is unavailable");
        }
    }
}
