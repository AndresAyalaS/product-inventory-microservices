package com.challenge.inventory.controller;

import com.challenge.inventory.config.ApiKeyFilter;
import com.challenge.inventory.dto.request.CreateInventoryRequest;
import com.challenge.inventory.dto.request.PurchaseRequest;
import com.challenge.inventory.dto.request.UpdateInventoryRequest;
import com.challenge.inventory.dto.response.InventoryDetailResponse;
import com.challenge.inventory.dto.response.InventoryResponse;
import com.challenge.inventory.dto.response.PurchaseHistoryItemResponse;
import com.challenge.inventory.dto.response.PurchaseResponse;
import com.challenge.inventory.exception.GlobalExceptionHandler;
import com.challenge.inventory.exception.InsufficientInventoryException;
import com.challenge.inventory.exception.InventoryNotFoundException;
import com.challenge.inventory.exception.ProductNotFoundException;
import com.challenge.inventory.service.IInventoryService;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.hamcrest.Matchers.is;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class InventoryControllerTest {

    private MockMvc mockMvc;
    private ObjectMapper objectMapper;
        private static final String API_KEY = "test-key";

    @Mock
    private IInventoryService inventoryService;

    @InjectMocks
    private InventoryController inventoryController;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        objectMapper.registerModule(new JavaTimeModule());

        ApiKeyFilter filter = new ApiKeyFilter();
        ReflectionTestUtils.setField(filter, "apiKey", API_KEY);

        mockMvc = MockMvcBuilders
                .standaloneSetup(inventoryController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .addFilter(filter)
                .build();
    }

    @Test
    void create_shouldReturn201WithJsonApiFormat() throws Exception {
        UUID productId = UUID.randomUUID();
        InventoryResponse inv = InventoryResponse.builder()
                .productId(productId).quantity(50).build();

        when(inventoryService.create(any(CreateInventoryRequest.class))).thenReturn(inv);

        CreateInventoryRequest request = new CreateInventoryRequest();
        request.setProductId(productId);
        request.setQuantity(50);

        mockMvc.perform(post("/api/inventory")
                        .header("X-API-KEY", API_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.type", is("inventory")))
                .andExpect(jsonPath("$.data.attributes.quantity", is(50)));
    }

    @Test
    void getByProductId_shouldReturnDetailedInventory() throws Exception {
        UUID productId = UUID.randomUUID();
        UUID inventoryId = UUID.randomUUID();
        InventoryDetailResponse detail = InventoryDetailResponse.builder()
                .inventoryId(inventoryId)
                .productId(productId)
                .quantity(30)
                .productName("Keyboard")
                .productPrice(BigDecimal.valueOf(85.00))
                .productDescription("Mechanical keyboard")
                .build();

        when(inventoryService.getByProductId(productId)).thenReturn(detail);

        mockMvc.perform(get("/api/inventory/" + productId)
                        .header("X-API-KEY", API_KEY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.type", is("inventory")))
                .andExpect(jsonPath("$.data.id", is(productId.toString())))
                .andExpect(jsonPath("$.data.attributes.productName", is("Keyboard")))
                .andExpect(jsonPath("$.data.attributes.quantity", is(30)));
    }

    @Test
    void getByProductId_shouldReturn404_whenInventoryNotFound() throws Exception {
        UUID productId = UUID.randomUUID();
        when(inventoryService.getByProductId(productId))
                .thenThrow(new InventoryNotFoundException("Inventory not found for product id: " + productId));

        mockMvc.perform(get("/api/inventory/" + productId)
                        .header("X-API-KEY", API_KEY))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errors[0].status", is("404")));
    }

    @Test
    void getByProductId_shouldReturn404_whenProductNotFound() throws Exception {
        UUID productId = UUID.randomUUID();
        when(inventoryService.getByProductId(productId))
                .thenThrow(new ProductNotFoundException("Product not found with id: " + productId));

        mockMvc.perform(get("/api/inventory/" + productId)
                        .header("X-API-KEY", API_KEY))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errors[0].title", is("Not Found")));
    }

    @Test
    void update_shouldReturn200WithUpdatedQuantity() throws Exception {
        UUID productId = UUID.randomUUID();
        InventoryResponse inv = InventoryResponse.builder()
                .productId(productId).quantity(100).build();

        when(inventoryService.update(eq(productId), any(UpdateInventoryRequest.class))).thenReturn(inv);

        UpdateInventoryRequest request = new UpdateInventoryRequest();
        request.setQuantity(100);

        mockMvc.perform(put("/api/inventory/" + productId)
                        .header("X-API-KEY", API_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.attributes.quantity", is(100)));
    }

    @Test
    void purchase_shouldReturn201WithPurchaseDetails() throws Exception {
        UUID productId = UUID.randomUUID();
        UUID purchaseId = UUID.randomUUID();
        PurchaseResponse purchase = PurchaseResponse.builder()
                .id(purchaseId)
                .productId(productId)
                .productName("Monitor")
                .productPrice(BigDecimal.valueOf(300.00))
                .quantity(2)
                .totalAmount(BigDecimal.valueOf(600.00))
                .purchaseDate(LocalDateTime.now())
                .build();

        when(inventoryService.purchase(any(PurchaseRequest.class))).thenReturn(purchase);

        PurchaseRequest request = new PurchaseRequest();
        request.setProductId(productId);
        request.setQuantity(2);

        mockMvc.perform(post("/api/inventory/purchase")
                        .header("X-API-KEY", API_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.type", is("purchases")))
                .andExpect(jsonPath("$.data.id", is(purchaseId.toString())))
                .andExpect(jsonPath("$.data.attributes.productName", is("Monitor")))
                .andExpect(jsonPath("$.data.attributes.quantity", is(2)));
    }

    @Test
    void purchase_shouldReturn422_whenInsufficientInventory() throws Exception {
        UUID productId = UUID.randomUUID();
        when(inventoryService.purchase(any(PurchaseRequest.class)))
                .thenThrow(new InsufficientInventoryException(
                        "Insufficient inventory. Available: 1, requested: 5"));

        PurchaseRequest request = new PurchaseRequest();
        request.setProductId(productId);
        request.setQuantity(5);

        mockMvc.perform(post("/api/inventory/purchase")
                        .header("X-API-KEY", API_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().is(422))
                .andExpect(jsonPath("$.errors[0].status", is("422")))
                .andExpect(jsonPath("$.errors[0].title", is("Unprocessable Entity")));
    }

    @Test
    void getPurchaseHistoryByProductId_shouldReturnJsonApiList() throws Exception {
        UUID productId = UUID.randomUUID();
        UUID purchaseId = UUID.randomUUID();

        PurchaseHistoryItemResponse historyItem = PurchaseHistoryItemResponse.builder()
                .id(purchaseId)
                .productId(productId)
                .quantity(2)
                .purchaseDate(LocalDateTime.now())
                .build();

        when(inventoryService.getPurchaseHistoryByProductId(productId))
                .thenReturn(List.of(historyItem));

        mockMvc.perform(get("/api/inventory/" + productId + "/purchases")
                        .header("X-API-KEY", API_KEY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].type", is("purchases")))
                .andExpect(jsonPath("$.data[0].id", is(purchaseId.toString())))
                .andExpect(jsonPath("$.data[0].attributes.productId", is(productId.toString())))
                .andExpect(jsonPath("$.data[0].attributes.quantity", is(2)));
    }

    @Test
    void purchase_shouldReturn400_whenQuantityIsZero() throws Exception {
        PurchaseRequest request = new PurchaseRequest();
        request.setProductId(UUID.randomUUID());
        request.setQuantity(0);

        mockMvc.perform(post("/api/inventory/purchase")
                                                .header("X-API-KEY", API_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].status", is("400")));
    }

        @Test
        void request_shouldReturn401_whenApiKeyIsMissing() throws Exception {
                mockMvc.perform(get("/api/inventory" + "/" + UUID.randomUUID()))
                                .andExpect(status().isUnauthorized())
                                .andExpect(jsonPath("$.errors[0].status", is("401")));
        }
}

