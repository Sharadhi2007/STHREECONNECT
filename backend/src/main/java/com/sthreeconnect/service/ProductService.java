package com.sthreeconnect.service;

import com.sthreeconnect.dto.ProductDtos.ProductRequest;
import com.sthreeconnect.dto.ProductDtos.ProductResponse;
import com.sthreeconnect.entity.*;
import com.sthreeconnect.exception.ForbiddenException;
import com.sthreeconnect.exception.ResourceNotFoundException;
import com.sthreeconnect.repository.ProductCategoryRepository;
import com.sthreeconnect.repository.ProductRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ProductService {

    private final ProductRepository productRepository;
    private final ProductCategoryRepository categoryRepository;
    private final GroupAccessService groupAccessService;

    public ProductService(ProductRepository productRepository,
                          ProductCategoryRepository categoryRepository,
                          GroupAccessService groupAccessService) {
        this.productRepository = productRepository;
        this.categoryRepository = categoryRepository;
        this.groupAccessService = groupAccessService;
    }

    @Transactional(readOnly = true)
    public List<ProductCategory> getAllCategories() {
        return categoryRepository.findAll();
    }

    @Transactional(readOnly = true)
    public List<ProductResponse> searchMarketplace(boolean onlyAvailable, Long categoryId, Long groupId, String search) {
        String normalizedSearch = (search != null && !search.isBlank()) ? search.trim() : null;
        return productRepository.searchMarketplace(onlyAvailable, categoryId, groupId, normalizedSearch)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public ProductResponse getProduct(Long id) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found"));
        return toResponse(product);
    }

    @Transactional(readOnly = true)
    public List<ProductResponse> getGroupProducts(User user) {
        ShgGroup group = groupAccessService.requireApprovedGroup(user);
        return productRepository.findByGroupIdOrderByCreatedAtDesc(group.getId())
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public ProductResponse createProduct(User user, ProductRequest req) {
        ShgGroup group = groupAccessService.requireApprovedGroup(user);
        ProductCategory category = categoryRepository.findById(req.getCategoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Product category not found"));

        Product product = new Product();
        product.setGroup(group);
        product.setCreatedBy(user);
        product.setCategory(category);
        applyFields(product, req);

        product = productRepository.save(product);
        return toResponse(product);
    }

    @Transactional
    public ProductResponse updateProduct(User user, Long id, ProductRequest req) {
        ShgGroup group = groupAccessService.requireApprovedGroup(user);
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found"));

        verifyProductWriteAccess(user, group, product);

        ProductCategory category = categoryRepository.findById(req.getCategoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Product category not found"));
        product.setCategory(category);
        applyFields(product, req);

        product = productRepository.save(product);
        return toResponse(product);
    }

    @Transactional
    public void deleteProduct(User user, Long id) {
        ShgGroup group = groupAccessService.requireApprovedGroup(user);
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found"));

        verifyProductWriteAccess(user, group, product);
        productRepository.delete(product);
    }

    private void verifyProductWriteAccess(User user, ShgGroup group, Product product) {
        if (!product.getGroup().getId().equals(group.getId())) {
            throw new ForbiddenException("You cannot modify a product belonging to another SHG group");
        }
        if (user.getRole() == Role.SHG_MEMBER && !product.getCreatedBy().getId().equals(user.getId())) {
            throw new ForbiddenException("Members can only edit or delete products they added");
        }
    }

    private void applyFields(Product product, ProductRequest req) {
        product.setName(req.getName().trim());
        product.setDescription(req.getDescription().trim());
        product.setPrice(req.getPrice());
        product.setAvailableQuantity(req.getAvailableQuantity());
        boolean available = req.getIsAvailable() != null ? req.getIsAvailable() : true;
        product.setIsAvailable(available && req.getAvailableQuantity() > 0);
        if (req.getImageUrl() != null && !req.getImageUrl().isBlank()) {
            product.setImageUrl(req.getImageUrl().trim());
        } else if (product.getImageUrl() == null || product.getImageUrl().isBlank()) {
            product.setImageUrl("/images/product-placeholder.svg");
        }
    }

    private ProductResponse toResponse(Product p) {
        ProductResponse dto = new ProductResponse();
        dto.setId(p.getId());
        dto.setName(p.getName());
        dto.setDescription(p.getDescription());
        dto.setPrice(p.getPrice());
        dto.setAvailableQuantity(p.getAvailableQuantity());
        dto.setIsAvailable(p.getIsAvailable());
        dto.setImageUrl(p.getImageUrl());
        dto.setCategoryId(p.getCategory().getId());
        dto.setCategoryName(p.getCategory().getName());
        dto.setGroupId(p.getGroup().getId());
        dto.setGroupName(p.getGroup().getName());
        dto.setGroupLocation(p.getGroup().getLocation());
        dto.setCreatedById(p.getCreatedBy().getId());
        dto.setCreatedByName(p.getCreatedBy().getFullName());
        dto.setCreatedAt(p.getCreatedAt());
        return dto;
    }
}
