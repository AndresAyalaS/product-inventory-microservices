package com.challenge.inventory.jsonapi;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class JsonApiResponse<T> {
    private JsonApiResource<T> data;
}
