package com.challenge.inventory.dto.response;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.util.UUID;

@Data
@Builder
public class InventoryDetailResponse {

    private UUID inventoryId;
    private UUID productId;
    private Integer quantity;
    private String productName;
    private BigDecimal productPrice;
    private String productDescription;
}
