package com.challenge.inventory.jsonapi;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class JsonApiErrorResponse {
    private List<JsonApiError> errors;
}
