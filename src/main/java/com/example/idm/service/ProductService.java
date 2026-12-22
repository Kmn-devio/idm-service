package com.example.idm.service;

import com.example.idm.dto.ProductRequest;
import com.example.idm.dto.ProductResponse;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public interface ProductService {

    Flux<ProductResponse> findAll(String name);

    Mono<ProductResponse> findById(Long id);

    Mono<ProductResponse> create(ProductRequest request);

    Mono<ProductResponse> update(Long id, ProductRequest request);

    Mono<Void> delete(Long id);
}
