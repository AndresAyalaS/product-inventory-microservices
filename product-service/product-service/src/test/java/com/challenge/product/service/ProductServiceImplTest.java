package com.challenge.product.service;

import com.challenge.product.dto.request.CreateProductRequest;
import com.challenge.product.dto.response.ProductResponse;
import com.challenge.product.entity.ProductEntity;
import com.challenge.product.exception.ProductNotFoundException;
import com.challenge.product.repository.ProductRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProductServiceImplTest {

    @Mock
    private ProductRepository repository;

    @InjectMocks
    private ProductServiceImpl productService;

    @Test
    void create_shouldSaveAndReturnProduct() {
        CreateProductRequest request = new CreateProductRequest();
        request.setName("Laptop");
        request.setPrice(BigDecimal.valueOf(1500.00));
        request.setDescription("Gaming laptop");

        UUID id = UUID.randomUUID();
        ProductEntity saved = ProductEntity.builder()
                .id(id).name("Laptop")
                .price(BigDecimal.valueOf(1500.00))
                .description("Gaming laptop").build();

        when(repository.save(any(ProductEntity.class))).thenReturn(saved);

        ProductResponse response = productService.create(request);

        assertThat(response.getId()).isEqualTo(id);
        assertThat(response.getName()).isEqualTo("Laptop");
        assertThat(response.getPrice()).isEqualByComparingTo(BigDecimal.valueOf(1500.00));
        verify(repository, times(1)).save(any(ProductEntity.class));
    }

    @Test
    void getById_shouldReturnProduct_whenFound() {
        UUID id = UUID.randomUUID();
        ProductEntity entity = ProductEntity.builder()
                .id(id).name("Mouse").price(BigDecimal.valueOf(29.99)).build();

        when(repository.findById(id)).thenReturn(Optional.of(entity));

        ProductResponse response = productService.getById(id);

        assertThat(response.getId()).isEqualTo(id);
        assertThat(response.getName()).isEqualTo("Mouse");
    }

    @Test
    void getById_shouldThrowProductNotFoundException_whenNotFound() {
        UUID id = UUID.randomUUID();
        when(repository.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.getById(id))
                .isInstanceOf(ProductNotFoundException.class)
                .hasMessageContaining(id.toString());
    }

    @Test
    void getAll_shouldReturnAllProducts() {
        List<ProductEntity> entities = List.of(
                ProductEntity.builder().id(UUID.randomUUID()).name("A").price(BigDecimal.ONE).build(),
                ProductEntity.builder().id(UUID.randomUUID()).name("B").price(BigDecimal.TEN).build()
        );
        when(repository.findAll()).thenReturn(entities);

        List<ProductResponse> result = productService.getAll();

        assertThat(result).hasSize(2);
        assertThat(result.get(0).getName()).isEqualTo("A");
        assertThat(result.get(1).getName()).isEqualTo("B");
    }

    @Test
    void create_shouldPersistDescriptionAsNull_whenNotProvided() {
        CreateProductRequest request = new CreateProductRequest();
        request.setName("Keyboard");
        request.setPrice(BigDecimal.valueOf(80.00));

        UUID id = UUID.randomUUID();
        ProductEntity saved = ProductEntity.builder()
                .id(id).name("Keyboard").price(BigDecimal.valueOf(80.00)).build();
        when(repository.save(any(ProductEntity.class))).thenReturn(saved);

        ProductResponse response = productService.create(request);

        assertThat(response.getDescription()).isNull();
    }
}
