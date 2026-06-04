package com.challenge.inventory.jsonapi;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class JsonApiResource<T> {
    private String type;
    private String id;
    private T attributes;
}
