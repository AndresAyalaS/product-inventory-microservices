package com.challenge.product.controller;

import com.challenge.product.config.ApiKeyFilter;
import com.challenge.product.dto.request.CreateProductRequest;
import com.challenge.product.dto.response.ProductResponse;
import com.challenge.product.exception.GlobalExceptionHandler;
import com.challenge.product.exception.ProductNotFoundException;
import com.challenge.product.service.IProductService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.hamcrest.Matchers.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class ProductControllerTest {

    private MockMvc mockMvc;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private static final String API_KEY = "test-key";

    @Mock
    private IProductService productService;

    @InjectMocks
    private ProductController productController;

    @BeforeEach
    void setUp() {
        ApiKeyFilter filter = new ApiKeyFilter();
        ReflectionTestUtils.setField(filter, "apiKey", API_KEY);

        mockMvc = MockMvcBuilders
                .standaloneSetup(productController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .addFilter(filter)
                .build();
    }

    @Test
    void create_shouldReturn201WithJsonApiFormat() throws Exception {
        UUID id = UUID.randomUUID();
        ProductResponse product = ProductResponse.builder()
                .id(id).name("Laptop").price(BigDecimal.valueOf(999.99))
                .description("Fast laptop").build();

        when(productService.create(any(CreateProductRequest.class))).thenReturn(product);

        CreateProductRequest request = new CreateProductRequest();
        request.setName("Laptop");
        request.setPrice(BigDecimal.valueOf(999.99));
        request.setDescription("Fast laptop");

        mockMvc.perform(post("/api/products")
                        .header("X-API-KEY", API_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.type", is("products")))
                .andExpect(jsonPath("$.data.id", is(id.toString())))
                .andExpect(jsonPath("$.data.attributes.name", is("Laptop")));
    }

    @Test
    void create_shouldReturn400_whenNameIsBlank() throws Exception {
        CreateProductRequest request = new CreateProductRequest();
        request.setPrice(BigDecimal.valueOf(10.0));

        mockMvc.perform(post("/api/products")
                        .header("X-API-KEY", API_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].status", is("400")));
    }

    @Test
    void getById_shouldReturn200WithJsonApiFormat() throws Exception {
        UUID id = UUID.randomUUID();
        ProductResponse product = ProductResponse.builder()
                .id(id).name("Mouse").price(BigDecimal.valueOf(25.00)).build();

        when(productService.getById(id)).thenReturn(product);

        mockMvc.perform(get("/api/products/" + id)
                        .header("X-API-KEY", API_KEY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.type", is("products")))
                .andExpect(jsonPath("$.data.id", is(id.toString())))
                .andExpect(jsonPath("$.data.attributes.name", is("Mouse")));
    }

    @Test
    void getById_shouldReturn404_whenProductNotFound() throws Exception {
        UUID id = UUID.randomUUID();
        when(productService.getById(id))
                .thenThrow(new ProductNotFoundException("Product not found with id: " + id));

        mockMvc.perform(get("/api/products/" + id)
                        .header("X-API-KEY", API_KEY))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errors[0].status", is("404")))
                .andExpect(jsonPath("$.errors[0].title", is("Not Found")));
    }

    @Test
    void getAll_shouldReturnListInJsonApiFormat() throws Exception {
        List<ProductResponse> products = List.of(
                ProductResponse.builder().id(UUID.randomUUID()).name("A").price(BigDecimal.ONE).build(),
                ProductResponse.builder().id(UUID.randomUUID()).name("B").price(BigDecimal.TEN).build()
        );
        when(productService.getAll()).thenReturn(products);

        mockMvc.perform(get("/api/products")
                        .header("X-API-KEY", API_KEY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(2)))
                .andExpect(jsonPath("$.data[0].type", is("products")))
                .andExpect(jsonPath("$.data[1].attributes.name", is("B")));
    }

    @Test
    void request_shouldReturn401_whenApiKeyIsMissing() throws Exception {
        mockMvc.perform(get("/api/products"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void request_shouldReturn401_whenApiKeyIsWrong() throws Exception {
        mockMvc.perform(get("/api/products")
                        .header("X-API-KEY", "wrong-key"))
                .andExpect(status().isUnauthorized());
    }

        @Test
        void create_shouldReturnMultipleErrors_whenMultipleFieldsAreInvalid() throws Exception {
                // request with both name blank and price null -> expects 2 errors
                String body = "{}";

                mockMvc.perform(post("/api/products")
                                                .header("X-API-KEY", API_KEY)
                                                .contentType(MediaType.APPLICATION_JSON)
                                                .content(body))
                                .andExpect(status().isBadRequest())
                                .andExpect(jsonPath("$.errors", hasSize(greaterThan(1))));
        }
}

