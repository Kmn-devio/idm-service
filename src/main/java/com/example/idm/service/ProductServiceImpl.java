package com.example.idm.service;

import com.example.idm.dto.ProductRequest;
import com.example.idm.dto.ProductResponse;
import com.example.idm.exception.ProductAlreadyExistsException;
import com.example.idm.exception.ProductNotFoundException;
import com.example.idm.mapper.ProductMapper;
import com.example.idm.model.Product;
import com.example.idm.repository.ProductRepository;
import java.util.Optional;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Service
public class ProductServiceImpl implements ProductService {

    private final ProductRepository productRepository;

    public ProductServiceImpl(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    @Override
    public Flux<ProductResponse> findAll(String name) {
        return Optional.ofNullable(name)
                .filter(value -> !value.isBlank())
                .map(productRepository::findByNameContainingIgnoreCase)
                .orElseGet(productRepository::findAll)
                .map(ProductMapper::toResponse);
    }

    @Override
    public Mono<ProductResponse> findById(Long id) {
        return findExistingProduct(id)
                .map(ProductMapper::toResponse);
    }

    @Override
    public Mono<ProductResponse> create(ProductRequest request) {
        return saveProduct(ProductMapper.toEntity(request));
    }

    @Override
    public Mono<ProductResponse> update(Long id, ProductRequest request) {
        return findExistingProduct(id)
                .flatMap(existingProduct -> saveProduct(ProductMapper.toEntity(id, request)));
    }

    @Override
    public Mono<Void> delete(Long id) {
        return findExistingProduct(id)
                .flatMap(productRepository::delete);
    }

    private Mono<Product> findExistingProduct(Long id) {
        return productRepository.findById(id)
                .switchIfEmpty(Mono.error(new ProductNotFoundException(id)));
    }

    // The unique constraint on the name column detects duplicates, so no extra query is needed.
    private Mono<ProductResponse> saveProduct(Product product) {
        return productRepository.save(product)
                .map(ProductMapper::toResponse)
                .onErrorResume(DuplicateKeyException.class,
                        error -> Mono.error(new ProductAlreadyExistsException(product.name())));
    }
}
