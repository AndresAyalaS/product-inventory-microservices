package com.challenge.inventory.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.UUID;

@Data
public class CreateInventoryRequest {
    @NotNull
    private UUID productId;

    @NotNull
    @Min(0)
    private Integer quantity;
}
