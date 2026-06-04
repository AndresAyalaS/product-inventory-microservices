package com.challenge.product.service;

import com.challenge.product.dto.request.CreateProductRequest;
import com.challenge.product.dto.response.ProductResponse;
import com.challenge.product.entity.ProductEntity;
import com.challenge.product.exception.ProductNotFoundException;
import com.challenge.product.mapper.ProductMapper;
import com.challenge.product.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ProductServiceImpl implements IProductService {

    private final ProductRepository repository;

    @Override
        @Transactional
    public ProductResponse create(CreateProductRequest request) {

        ProductEntity product = ProductEntity.builder()
                .name(request.getName())
                .price(request.getPrice())
                .description(request.getDescription())
                .build();

        return ProductMapper.toResponse(
                repository.save(product)
        );
    }

    @Override
        @Transactional(readOnly = true)
    public ProductResponse getById(UUID id) {

        ProductEntity product = repository.findById(id)
                .orElseThrow(() ->
                        new ProductNotFoundException(
                                "Product not found with id: " + id
                        ));

        return ProductMapper.toResponse(product);
    }

    @Override
        @Transactional(readOnly = true)
    public List<ProductResponse> getAll() {

        return repository.findAll()
                .stream()
                .map(ProductMapper::toResponse)
                .toList();
    }
}