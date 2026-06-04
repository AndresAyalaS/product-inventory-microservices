package com.challenge.product.jsonapi;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class JsonApiListResponse<T> {
    private List<JsonApiResource<T>> data;
}
