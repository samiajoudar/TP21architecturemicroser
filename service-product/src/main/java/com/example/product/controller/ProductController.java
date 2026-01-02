package com.example.product.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/products")
public class ProductController {

    @GetMapping("/info")
    public ResponseEntity<Map<String, String>> getProductInfo() {
        Map<String, String> info = new HashMap<>();
        info.put("service", "Service Product");
        info.put("port", "8082");
        info.put("status", "UP");
        return ResponseEntity.ok(info);
    }

    @GetMapping("/list")
    public ResponseEntity<Map<String, Object>> getProducts() {
        Map<String, Object> response = new HashMap<>();
        response.put("products", java.util.Arrays.asList(
            Map.of("id", 1, "name", "Product 1", "price", 100),
            Map.of("id", 2, "name", "Product 2", "price", 200),
            Map.of("id", 3, "name", "Product 3", "price", 300)
        ));
        return ResponseEntity.ok(response);
    }
}

