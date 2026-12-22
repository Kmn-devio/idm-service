package com.example.idm.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.idm.dto.ProductRequest;
import com.example.idm.dto.ProductResponse;
import com.example.idm.exception.ProductAlreadyExistsException;
import com.example.idm.exception.ProductNotFoundException;
import com.example.idm.model.Product;
import com.example.idm.repository.ProductRepository;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DuplicateKeyException;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;
import reactor.test.publisher.PublisherProbe;

@ExtendWith(MockitoExtension.class)
class ProductServiceImplTest {

    private static final Product LAPTOP = new Product(1L, "Laptop", "Gaming laptop", new BigDecimal("1500.00"), 10);
    private static final Product MOUSE = new Product(2L, "Mouse", "Wireless mouse", new BigDecimal("25.50"), 50);
    private static final ProductResponse LAPTOP_RESPONSE =
            new ProductResponse(1L, "Laptop", "Gaming laptop", new BigDecimal("1500.00"), 10);
    private static final ProductResponse MOUSE_RESPONSE =
            new ProductResponse(2L, "Mouse", "Wireless mouse", new BigDecimal("25.50"), 50);
    private static final ProductRequest LAPTOP_REQUEST =
            new ProductRequest("Laptop", "Gaming laptop", new BigDecimal("1500.00"), 10);

    @Mock
    private ProductRepository productRepository;

    @InjectMocks
    private ProductServiceImpl productService;

    @Test
    void findAllReturnsAllProductsWhenNameIsNull() {
        when(productRepository.findAll()).thenReturn(Flux.just(LAPTOP, MOUSE));

        StepVerifier.create(productService.findAll(null))
                .expectNext(LAPTOP_RESPONSE, MOUSE_RESPONSE)
                .verifyComplete();

        verify(productRepository, never()).findByNameContainingIgnoreCase(any());
    }

    @Test
    void findAllFiltersByNameWhenNameIsGiven() {
        when(productRepository.findByNameContainingIgnoreCase("lap")).thenReturn(Flux.just(LAPTOP));

        StepVerifier.create(productService.findAll("lap"))
                .expectNext(LAPTOP_RESPONSE)
                .verifyComplete();

        verify(productRepository, never()).findAll();
    }

    @Test
    void findAllReturnsAllProductsWhenNameIsBlank() {
        when(productRepository.findAll()).thenReturn(Flux.just(LAPTOP, MOUSE));

        StepVerifier.create(productService.findAll("   "))
                .expectNext(LAPTOP_RESPONSE, MOUSE_RESPONSE)
                .verifyComplete();

        verify(productRepository, never()).findByNameContainingIgnoreCase(any());
    }

    @Test
    void findByIdReturnsProductWhenItExists() {
        when(productRepository.findById(1L)).thenReturn(Mono.just(LAPTOP));

        StepVerifier.create(productService.findById(1L))
                .expectNext(LAPTOP_RESPONSE)
                .verifyComplete();
    }

    @Test
    void findByIdFailsWhenProductDoesNotExist() {
        when(productRepository.findById(99L)).thenReturn(Mono.empty());

        StepVerifier.create(productService.findById(99L))
                .verifyErrorSatisfies(error -> assertThat(error)
                        .isInstanceOf(ProductNotFoundException.class)
                        .hasMessage("Product with id 99 not found"));
    }

    @Test
    void createSavesProductWithoutId() {
        when(productRepository.save(any(Product.class))).thenReturn(Mono.just(LAPTOP));

        StepVerifier.create(productService.create(LAPTOP_REQUEST))
                .expectNext(LAPTOP_RESPONSE)
                .verifyComplete();

        verify(productRepository).save(new Product(null, "Laptop", "Gaming laptop", new BigDecimal("1500.00"), 10));
    }

    @Test
    void createFailsWhenNameAlreadyExists() {
        when(productRepository.save(any(Product.class)))
                .thenReturn(Mono.error(new DuplicateKeyException("duplicate name")));

        StepVerifier.create(productService.create(LAPTOP_REQUEST))
                .verifyErrorSatisfies(error -> assertThat(error)
                        .isInstanceOf(ProductAlreadyExistsException.class)
                        .hasMessage("Product with name Laptop already exists"));
    }

    @Test
    void updateSavesProductWithGivenId() {
        ProductRequest request = new ProductRequest("Laptop Pro", "Updated laptop", new BigDecimal("1700.00"), 5);
        Product updatedProduct = new Product(1L, "Laptop Pro", "Updated laptop", new BigDecimal("1700.00"), 5);
        when(productRepository.findById(1L)).thenReturn(Mono.just(LAPTOP));
        when(productRepository.save(any(Product.class))).thenReturn(Mono.just(updatedProduct));

        StepVerifier.create(productService.update(1L, request))
                .expectNext(new ProductResponse(1L, "Laptop Pro", "Updated laptop", new BigDecimal("1700.00"), 5))
                .verifyComplete();

        verify(productRepository).save(updatedProduct);
    }

    @Test
    void updateFailsWhenProductDoesNotExist() {
        when(productRepository.findById(99L)).thenReturn(Mono.empty());

        StepVerifier.create(productService.update(99L, LAPTOP_REQUEST))
                .verifyErrorSatisfies(error -> assertThat(error)
                        .isInstanceOf(ProductNotFoundException.class)
                        .hasMessage("Product with id 99 not found"));

        verify(productRepository, never()).save(any(Product.class));
    }

    @Test
    void updateFailsWhenNameAlreadyExists() {
        when(productRepository.findById(2L)).thenReturn(Mono.just(MOUSE));
        when(productRepository.save(any(Product.class)))
                .thenReturn(Mono.error(new DuplicateKeyException("duplicate name")));

        StepVerifier.create(productService.update(2L, LAPTOP_REQUEST))
                .verifyErrorSatisfies(error -> assertThat(error)
                        .isInstanceOf(ProductAlreadyExistsException.class)
                        .hasMessage("Product with name Laptop already exists"));
    }

    @Test
    void deleteRemovesProductWhenItExists() {
        PublisherProbe<Void> deleteProbe = PublisherProbe.empty();
        when(productRepository.findById(1L)).thenReturn(Mono.just(LAPTOP));
        when(productRepository.delete(LAPTOP)).thenReturn(deleteProbe.mono());

        StepVerifier.create(productService.delete(1L))
                .verifyComplete();

        // The delete Mono must be subscribed, otherwise nothing is deleted
        deleteProbe.assertWasSubscribed();
    }

    @Test
    void deleteFailsWhenProductDoesNotExist() {
        when(productRepository.findById(99L)).thenReturn(Mono.empty());

        StepVerifier.create(productService.delete(99L))
                .verifyErrorSatisfies(error -> assertThat(error)
                        .isInstanceOf(ProductNotFoundException.class)
                        .hasMessage("Product with id 99 not found"));

        verify(productRepository, never()).delete(any(Product.class));
    }
}
