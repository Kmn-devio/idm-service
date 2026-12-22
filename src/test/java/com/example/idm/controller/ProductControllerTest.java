package com.example.idm.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.idm.dto.ProductRequest;
import com.example.idm.dto.ProductResponse;
import com.example.idm.exception.ProductAlreadyExistsException;
import com.example.idm.exception.ProductNotFoundException;
import com.example.idm.service.ProductService;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.WebFluxTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@WebFluxTest(ProductController.class)
class ProductControllerTest {

    private static final ProductRequest LAPTOP_REQUEST =
            new ProductRequest("Laptop", "Gaming laptop", new BigDecimal("1500.00"), 10);
    private static final ProductResponse LAPTOP_RESPONSE =
            new ProductResponse(1L, "Laptop", "Gaming laptop", new BigDecimal("1500.00"), 10);
    private static final ProductResponse MOUSE_RESPONSE =
            new ProductResponse(2L, "Mouse", "Wireless mouse", new BigDecimal("25.50"), 50);

    @Autowired
    private WebTestClient webTestClient;

    @MockitoBean
    private ProductService productService;

    @Test
    void findAllReturnsProducts() {
        when(productService.findAll(null)).thenReturn(Flux.just(LAPTOP_RESPONSE, MOUSE_RESPONSE));

        webTestClient.get().uri("/api/products")
                .exchange()
                .expectStatus().isOk()
                .expectBodyList(ProductResponse.class)
                .isEqualTo(List.of(LAPTOP_RESPONSE, MOUSE_RESPONSE));
    }

    @Test
    void findAllSendsNameFilterToService() {
        when(productService.findAll("lap")).thenReturn(Flux.just(LAPTOP_RESPONSE));

        webTestClient.get().uri("/api/products?name=lap")
                .exchange()
                .expectStatus().isOk()
                .expectBodyList(ProductResponse.class)
                .isEqualTo(List.of(LAPTOP_RESPONSE));
    }

    @Test
    void findByIdReturnsProduct() {
        when(productService.findById(1L)).thenReturn(Mono.just(LAPTOP_RESPONSE));

        webTestClient.get().uri("/api/products/{id}", 1L)
                .exchange()
                .expectStatus().isOk()
                .expectBody(ProductResponse.class)
                .isEqualTo(LAPTOP_RESPONSE);
    }

    @Test
    void findByIdReturnsNotFoundWithErrorBody() {
        when(productService.findById(99L)).thenReturn(Mono.error(new ProductNotFoundException(99L)));

        webTestClient.get().uri("/api/products/{id}", 99L)
                .exchange()
                .expectStatus().isNotFound()
                .expectBody()
                .jsonPath("$.timestamp").isNotEmpty()
                .jsonPath("$.status").isEqualTo(404)
                .jsonPath("$.error").isEqualTo("Not Found")
                .jsonPath("$.message").isEqualTo("Product with id 99 not found")
                .jsonPath("$.path").isEqualTo("/api/products/99");
    }

    @Test
    void findByIdReturnsBadRequestWhenIdIsNotANumber() {
        webTestClient.get().uri("/api/products/abc")
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody()
                .jsonPath("$.status").isEqualTo(400)
                .jsonPath("$.error").isEqualTo("Bad Request")
                .jsonPath("$.path").isEqualTo("/api/products/abc");

        verify(productService, never()).findById(any());
    }

    @Test
    void createReturnsCreatedWithLocation() {
        when(productService.create(LAPTOP_REQUEST)).thenReturn(Mono.just(LAPTOP_RESPONSE));

        webTestClient.post().uri("/api/products")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(LAPTOP_REQUEST)
                .exchange()
                .expectStatus().isCreated()
                .expectHeader().location("/api/products/1")
                .expectBody(ProductResponse.class)
                .isEqualTo(LAPTOP_RESPONSE);
    }

    @Test
    void createReturnsBadRequestWithFieldMessages() {
        ProductRequest invalidRequest = new ProductRequest(" ", null, new BigDecimal("-1"), -5);

        webTestClient.post().uri("/api/products")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(invalidRequest)
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody()
                .jsonPath("$.status").isEqualTo(400)
                .jsonPath("$.error").isEqualTo("Bad Request")
                .jsonPath("$.message")
                .isEqualTo("name is required, price must be greater than 0, stock must be 0 or greater")
                .jsonPath("$.path").isEqualTo("/api/products");

        verify(productService, never()).create(any());
    }

    @Test
    void createReturnsBadRequestWhenJsonIsInvalid() {
        webTestClient.post().uri("/api/products")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"name\":")
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody()
                .jsonPath("$.status").isEqualTo(400)
                .jsonPath("$.message").isEqualTo("Failed to read HTTP message");

        verify(productService, never()).create(any());
    }

    @Test
    void createReturnsUnsupportedMediaTypeWhenBodyIsNotJson() {
        webTestClient.post().uri("/api/products")
                .contentType(MediaType.TEXT_PLAIN)
                .bodyValue("name=Laptop")
                .exchange()
                .expectStatus().isEqualTo(HttpStatus.UNSUPPORTED_MEDIA_TYPE)
                .expectBody()
                .jsonPath("$.status").isEqualTo(415)
                .jsonPath("$.error").isEqualTo("Unsupported Media Type")
                .jsonPath("$.message").isEqualTo("Content type must be application/json")
                .jsonPath("$.path").isEqualTo("/api/products");

        verify(productService, never()).create(any());
    }

    @Test
    void createReturnsConflictWhenNameAlreadyExists() {
        when(productService.create(LAPTOP_REQUEST))
                .thenReturn(Mono.error(new ProductAlreadyExistsException("Laptop")));

        webTestClient.post().uri("/api/products")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(LAPTOP_REQUEST)
                .exchange()
                .expectStatus().isEqualTo(HttpStatus.CONFLICT)
                .expectBody()
                .jsonPath("$.status").isEqualTo(409)
                .jsonPath("$.error").isEqualTo("Conflict")
                .jsonPath("$.message").isEqualTo("Product with name Laptop already exists")
                .jsonPath("$.path").isEqualTo("/api/products");
    }

    @Test
    void updateReturnsUpdatedProduct() {
        ProductRequest request = new ProductRequest("Laptop Pro", "Updated laptop", new BigDecimal("1700.00"), 5);
        ProductResponse response =
                new ProductResponse(1L, "Laptop Pro", "Updated laptop", new BigDecimal("1700.00"), 5);
        when(productService.update(1L, request)).thenReturn(Mono.just(response));

        webTestClient.put().uri("/api/products/{id}", 1L)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(request)
                .exchange()
                .expectStatus().isOk()
                .expectBody(ProductResponse.class)
                .isEqualTo(response);
    }

    @Test
    void deleteReturnsNoContent() {
        when(productService.delete(1L)).thenReturn(Mono.empty());

        webTestClient.delete().uri("/api/products/{id}", 1L)
                .exchange()
                .expectStatus().isNoContent()
                .expectBody().isEmpty();
    }

    @Test
    void unexpectedErrorReturnsGenericMessage() {
        when(productService.findAll(null)).thenReturn(Flux.error(new IllegalStateException("connection refused")));

        webTestClient.get().uri("/api/products")
                .exchange()
                .expectStatus().isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR)
                .expectBody()
                .jsonPath("$.status").isEqualTo(500)
                .jsonPath("$.error").isEqualTo("Internal Server Error")
                .jsonPath("$.message").isEqualTo("Unexpected error");
    }
}
