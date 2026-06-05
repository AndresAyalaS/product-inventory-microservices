package com.challenge.inventory.service;

import com.challenge.inventory.client.ProductClient;
import com.challenge.inventory.client.dto.ProductClientResponse;
import com.challenge.inventory.dto.request.CreateInventoryRequest;
import com.challenge.inventory.dto.request.PurchaseRequest;
import com.challenge.inventory.dto.request.UpdateInventoryRequest;
import com.challenge.inventory.dto.response.InventoryDetailResponse;
import com.challenge.inventory.dto.response.InventoryResponse;
import com.challenge.inventory.dto.response.PurchaseResponse;
import com.challenge.inventory.entity.InventoryEntity;
import com.challenge.inventory.entity.PurchaseEntity;
import com.challenge.inventory.exception.InsufficientInventoryException;
import com.challenge.inventory.exception.InventoryNotFoundException;
import com.challenge.inventory.exception.ProductNotFoundException;
import com.challenge.inventory.exception.ProductServiceCommunicationException;
import feign.FeignException;
import feign.Request;
import com.challenge.inventory.repository.InventoryRepository;
import com.challenge.inventory.repository.PurchaseRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Collections;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class InventoryServiceImplTest {

    @Mock
    private InventoryRepository inventoryRepository;
    @Mock
    private PurchaseRepository purchaseRepository;
    @Mock
    private ProductClient productClient;

    @InjectMocks
    private InventoryServiceImpl inventoryService;

    private final UUID productId = UUID.randomUUID();
    private final String apiKey = "secret123";

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(inventoryService, "apiKey", apiKey);
    }

    private ProductClientResponse buildProductResponse(String name, BigDecimal price) {
        ProductClientResponse.ProductAttributes attrs = new ProductClientResponse.ProductAttributes();
        attrs.setName(name);
        attrs.setPrice(price);
        attrs.setDescription("desc");

        ProductClientResponse.ProductData data = new ProductClientResponse.ProductData();
        data.setId(productId.toString());
        data.setType("products");
        data.setAttributes(attrs);

        ProductClientResponse response = new ProductClientResponse();
        response.setData(data);
        return response;
    }

    @Test
    void create_shouldSaveInventory_whenProductExists() {
        when(productClient.getProduct(productId, apiKey))
                .thenReturn(buildProductResponse("TV", BigDecimal.valueOf(500)));

        InventoryEntity saved = InventoryEntity.builder()
                .id(UUID.randomUUID()).productId(productId).quantity(10).build();
        when(inventoryRepository.save(any())).thenReturn(saved);

        CreateInventoryRequest request = new CreateInventoryRequest();
        request.setProductId(productId);
        request.setQuantity(10);

        InventoryResponse result = inventoryService.create(request);

        assertThat(result.getProductId()).isEqualTo(productId);
        assertThat(result.getQuantity()).isEqualTo(10);
    }

    @Test
    void create_shouldThrowProductNotFoundException_whenProductNotFound() {
        when(productClient.getProduct(productId, apiKey))
                                .thenThrow(feignNotFound());

        CreateInventoryRequest request = new CreateInventoryRequest();
        request.setProductId(productId);
        request.setQuantity(5);

        assertThatThrownBy(() -> inventoryService.create(request))
                .isInstanceOf(ProductNotFoundException.class);
    }

    @Test
    void getByProductId_shouldReturnDetailedInventory() {
        InventoryEntity entity = InventoryEntity.builder()
                .id(UUID.randomUUID()).productId(productId).quantity(20).build();
        when(inventoryRepository.findByProductId(productId)).thenReturn(Optional.of(entity));
        when(productClient.getProduct(productId, apiKey))
                .thenReturn(buildProductResponse("Laptop", BigDecimal.valueOf(1200)));

        InventoryDetailResponse result = inventoryService.getByProductId(productId);

        assertThat(result.getQuantity()).isEqualTo(20);
        assertThat(result.getProductName()).isEqualTo("Laptop");
        assertThat(result.getProductPrice()).isEqualByComparingTo(BigDecimal.valueOf(1200));
    }

    @Test
    void getByProductId_shouldThrowInventoryNotFoundException_whenNotFound() {
        when(inventoryRepository.findByProductId(productId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> inventoryService.getByProductId(productId))
                .isInstanceOf(InventoryNotFoundException.class);
    }

    @Test
    void update_shouldUpdateQuantity() {
        InventoryEntity entity = InventoryEntity.builder()
                .id(UUID.randomUUID()).productId(productId).quantity(5).build();
        when(inventoryRepository.findByProductId(productId)).thenReturn(Optional.of(entity));
        when(inventoryRepository.save(any())).thenReturn(entity);

        UpdateInventoryRequest request = new UpdateInventoryRequest();
        request.setQuantity(50);

        InventoryResponse result = inventoryService.update(productId, request);

        assertThat(result.getQuantity()).isEqualTo(50);
    }

    @Test
    void purchase_shouldDeductStockAndSavePurchase() {
        InventoryEntity entity = InventoryEntity.builder()
                .id(UUID.randomUUID()).productId(productId).quantity(15).build();
        when(inventoryRepository.findByProductIdForUpdate(productId)).thenReturn(Optional.of(entity));
        when(productClient.getProduct(productId, apiKey))
                .thenReturn(buildProductResponse("Monitor", BigDecimal.valueOf(300)));

        UUID purchaseId = UUID.randomUUID();
        PurchaseEntity savedPurchase = PurchaseEntity.builder()
                .id(purchaseId).productId(productId).quantity(3)
                .purchaseDate(LocalDateTime.now()).build();
        when(purchaseRepository.save(any())).thenReturn(savedPurchase);
        when(inventoryRepository.save(any())).thenReturn(entity);

        PurchaseRequest request = new PurchaseRequest();
        request.setProductId(productId);
        request.setQuantity(3);

        PurchaseResponse result = inventoryService.purchase(request);

        assertThat(result.getQuantity()).isEqualTo(3);
        assertThat(result.getProductName()).isEqualTo("Monitor");
        assertThat(result.getTotalAmount()).isEqualByComparingTo(BigDecimal.valueOf(900));
        assertThat(entity.getQuantity()).isEqualTo(12);
    }

    @Test
    void purchase_shouldThrowInsufficientInventoryException_whenStockNotEnough() {
        InventoryEntity entity = InventoryEntity.builder()
                .id(UUID.randomUUID()).productId(productId).quantity(2).build();
        when(inventoryRepository.findByProductIdForUpdate(productId)).thenReturn(Optional.of(entity));
        when(productClient.getProduct(productId, apiKey))
                .thenReturn(buildProductResponse("TV", BigDecimal.valueOf(500)));

        PurchaseRequest request = new PurchaseRequest();
        request.setProductId(productId);
        request.setQuantity(10);

        assertThatThrownBy(() -> inventoryService.purchase(request))
                .isInstanceOf(InsufficientInventoryException.class)
                .hasMessageContaining("2");
    }

    @Test
    void purchase_shouldThrowProductNotFoundException_whenProductServiceFails() {
        when(productClient.getProduct(productId, apiKey))
                                .thenThrow(feignNotFound());

        PurchaseRequest request = new PurchaseRequest();
        request.setProductId(productId);
        request.setQuantity(1);

        assertThatThrownBy(() -> inventoryService.purchase(request))
                .isInstanceOf(ProductNotFoundException.class);
    }

    @Test
    void purchase_shouldThrowInventoryNotFoundException_whenInventoryNotFound() {
        when(productClient.getProduct(productId, apiKey))
                .thenReturn(buildProductResponse("Keyboard", BigDecimal.valueOf(75)));
        when(inventoryRepository.findByProductIdForUpdate(productId)).thenReturn(Optional.empty());

        PurchaseRequest request = new PurchaseRequest();
        request.setProductId(productId);
        request.setQuantity(5);

        assertThatThrownBy(() -> inventoryService.purchase(request))
                .isInstanceOf(InventoryNotFoundException.class)
                .hasMessageContaining("Inventory not found for product id");
    }

    @Test
    void purchase_shouldThrowProductServiceCommunicationException_whenProductServiceUnavailable() {
        when(productClient.getProduct(productId, apiKey))
                .thenThrow(feignInternalServerError());

        PurchaseRequest request = new PurchaseRequest();
        request.setProductId(productId);
        request.setQuantity(1);

        assertThatThrownBy(() -> inventoryService.purchase(request))
                .isInstanceOf(ProductServiceCommunicationException.class)
                .hasMessageContaining("unavailable");
    }

    @Test
    void getPurchaseHistoryByProductId_shouldReturnMappedHistoryItems() {
        PurchaseEntity first = PurchaseEntity.builder()
                .id(UUID.randomUUID())
                .productId(productId)
                .quantity(2)
                .purchaseDate(LocalDateTime.now().minusHours(1))
                .build();
        PurchaseEntity second = PurchaseEntity.builder()
                .id(UUID.randomUUID())
                .productId(productId)
                .quantity(1)
                .purchaseDate(LocalDateTime.now())
                .build();

        when(purchaseRepository.findByProductIdOrderByPurchaseDateDesc(productId))
                .thenReturn(List.of(second, first));

        var result = inventoryService.getPurchaseHistoryByProductId(productId);

        assertThat(result).hasSize(2);
        assertThat(result.get(0).getId()).isEqualTo(second.getId());
        assertThat(result.get(0).getProductId()).isEqualTo(productId);
        assertThat(result.get(0).getQuantity()).isEqualTo(1);
        assertThat(result.get(1).getId()).isEqualTo(first.getId());
    }

    private FeignException.NotFound feignNotFound() {
        return new FeignException.NotFound(
                "not found",
                Request.create(
                        Request.HttpMethod.GET,
                        "/api/products/" + productId,
                        Collections.emptyMap(),
                        null,
                        StandardCharsets.UTF_8,
                        null
                ),
                null,
                Collections.emptyMap()
        );
    }

    private FeignException feignInternalServerError() {
        return FeignException.errorStatus(
                "ProductClient#getProduct",
                feign.Response.builder()
                        .status(500)
                        .reason("Internal Server Error")
                        .request(
                                Request.create(
                                        Request.HttpMethod.GET,
                                        "/api/products/" + productId,
                                        Collections.emptyMap(),
                                        null,
                                        StandardCharsets.UTF_8,
                                        null
                                )
                        )
                        .headers(Collections.emptyMap())
                        .build()
        );
    }
}
