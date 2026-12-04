package com.sthreeconnect.controller;

import com.sthreeconnect.dto.ProductDtos.ProductRequest;
import com.sthreeconnect.dto.ProductDtos.ProductResponse;
import com.sthreeconnect.entity.ProductCategory;
import com.sthreeconnect.entity.User;
import com.sthreeconnect.security.SecurityUtils;
import com.sthreeconnect.service.FileStorageService;
import com.sthreeconnect.service.ProductService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class ProductController {

    private final ProductService productService;
    private final FileStorageService fileStorageService;
    private final SecurityUtils securityUtils;

    public ProductController(ProductService productService,
                             FileStorageService fileStorageService,
                             SecurityUtils securityUtils) {
        this.productService = productService;
        this.fileStorageService = fileStorageService;
        this.securityUtils = securityUtils;
    }

    @GetMapping("/categories")
    public List<ProductCategory> getCategories() {
        return productService.getAllCategories();
    }

    @GetMapping("/products")
    public List<ProductResponse> searchProducts(
            @RequestParam(defaultValue = "true") boolean onlyAvailable,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) Long groupId,
            @RequestParam(required = false) String search) {
        return productService.searchMarketplace(onlyAvailable, categoryId, groupId, search);
    }

    @GetMapping("/products/{id}")
    public ProductResponse getProduct(@PathVariable Long id) {
        return productService.getProduct(id);
    }

    @GetMapping("/products/my-group")
    public List<ProductResponse> getGroupProducts() {
        User user = securityUtils.getCurrentUser();
        return productService.getGroupProducts(user);
    }

    @PostMapping("/products/upload-image")
    public Map<String, String> uploadImage(@RequestParam("file") MultipartFile file) {
        String imageUrl = fileStorageService.storeProductImage(file);
        return Map.of("imageUrl", imageUrl);
    }

    @PostMapping("/products")
    public ResponseEntity<ProductResponse> createProduct(@Valid @RequestBody ProductRequest req) {
        User user = securityUtils.getCurrentUser();
        return ResponseEntity.status(HttpStatus.CREATED).body(productService.createProduct(user, req));
    }

    @PutMapping("/products/{id}")
    public ProductResponse updateProduct(@PathVariable Long id, @Valid @RequestBody ProductRequest req) {
        User user = securityUtils.getCurrentUser();
        return productService.updateProduct(user, id, req);
    }

    @DeleteMapping("/products/{id}")
    public Map<String, String> deleteProduct(@PathVariable Long id) {
        User user = securityUtils.getCurrentUser();
        productService.deleteProduct(user, id);
        return Map.of("message", "Product deleted successfully");
    }
}
