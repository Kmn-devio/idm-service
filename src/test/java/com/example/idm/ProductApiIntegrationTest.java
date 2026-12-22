package com.example.idm;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.idm.dto.ProductRequest;
import com.example.idm.dto.ProductResponse;
import java.math.BigDecimal;
import java.net.URI;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.reactive.server.EntityExchangeResult;
import org.springframework.test.web.reactive.server.WebTestClient;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ProductApiIntegrationTest {

    @Autowired
    private WebTestClient webTestClient;

    @Test
    void productLifecycleWorksAgainstRealDatabase() {
        ProductRequest keyboard = new ProductRequest("Keyboard", "Mechanical keyboard", new BigDecimal("80.50"), 15);

        EntityExchangeResult<ProductResponse> createResult = webTestClient.post().uri("/api/products")
                .bodyValue(keyboard)
                .exchange()
                .expectStatus().isCreated()
                .expectBody(ProductResponse.class)
                .returnResult();

        ProductResponse created = createResult.getResponseBody();
        assertThat(created).isNotNull();
        assertThat(created.id()).isNotNull();
        String productUri = "/api/products/" + created.id();
        assertThat(createResult.getResponseHeaders().getLocation()).isEqualTo(URI.create(productUri));

        webTestClient.get().uri(productUri)
                .exchange()
                .expectStatus().isOk()
                .expectBody(ProductResponse.class)
                .isEqualTo(created);

        // The unique constraint of H2 raises DuplicateKeyException, which the service turns into 409
        webTestClient.post().uri("/api/products")
                .bodyValue(keyboard)
                .exchange()
                .expectStatus().isEqualTo(HttpStatus.CONFLICT)
                .expectBody()
                .jsonPath("$.message").isEqualTo("Product with name Keyboard already exists");

        webTestClient.get().uri("/api/products?name=KEYB")
                .exchange()
                .expectStatus().isOk()
                .expectBodyList(ProductResponse.class)
                .isEqualTo(List.of(created));

        ProductRequest changes = new ProductRequest("Keyboard Pro", "Wireless keyboard", new BigDecimal("95.00"), 8);
        webTestClient.put().uri(productUri)
                .bodyValue(changes)
                .exchange()
                .expectStatus().isOk()
                .expectBody(ProductResponse.class)
                .isEqualTo(new ProductResponse(created.id(), "Keyboard Pro", "Wireless keyboard",
                        new BigDecimal("95.00"), 8));

        webTestClient.delete().uri(productUri)
                .exchange()
                .expectStatus().isNoContent();

        webTestClient.get().uri(productUri)
                .exchange()
                .expectStatus().isNotFound()
                .expectBody()
                .jsonPath("$.message").isEqualTo("Product with id " + created.id() + " not found");
    }
}
