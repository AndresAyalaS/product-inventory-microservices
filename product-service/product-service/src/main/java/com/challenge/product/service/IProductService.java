package com.challenge.product.service;

import com.challenge.product.dto.request.CreateProductRequest;
import com.challenge.product.dto.response.ProductResponse;

import java.util.List;
import java.util.UUID;

public interface IProductService {

    ProductResponse create(CreateProductRequest request);

    ProductResponse getById(UUID id);

    List<ProductResponse> getAll();
}