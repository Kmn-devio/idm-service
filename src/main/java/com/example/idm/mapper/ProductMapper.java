package com.example.idm.mapper;

import com.example.idm.dto.ProductRequest;
import com.example.idm.dto.ProductResponse;
import com.example.idm.model.Product;

public final class ProductMapper {

    private ProductMapper() {
    }

    public static Product toEntity(ProductRequest request) {
        return toEntity(null, request);
    }

    public static Product toEntity(Long id, ProductRequest request) {
        return new Product(id, request.name(), request.description(), request.price(), request.stock());
    }

    public static ProductResponse toResponse(Product product) {
        return new ProductResponse(product.id(), product.name(), product.description(), product.price(),
                product.stock());
    }
}
