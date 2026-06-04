package com.challenge.inventory.dto.response;

import lombok.Builder;
import lombok.Data;

import java.util.UUID;

@Data
@Builder
public class InventoryResponse {

    private UUID productId;
    private Integer quantity;
}
