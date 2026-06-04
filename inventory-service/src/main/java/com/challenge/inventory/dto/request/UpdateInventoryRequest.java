package com.challenge.inventory.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class UpdateInventoryRequest {

    @NotNull(message = "quantity is required")
    @Min(value = 0, message = "quantity must be at least 0")
    private Integer quantity;
}
