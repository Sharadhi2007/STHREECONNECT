package com.sthreeconnect.repository;

import com.sthreeconnect.entity.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface ProductRepository extends JpaRepository<Product, Long> {
    List<Product> findByGroupIdOrderByCreatedAtDesc(Long groupId);
    List<Product> findByCreatedByIdOrderByCreatedAtDesc(Long userId);
    long countByGroupIdAndIsAvailableTrue(Long groupId);

    @Query("""
        SELECT p FROM Product p
        JOIN FETCH p.group g
        JOIN FETCH p.category c
        WHERE (:onlyAvailable = false OR p.isAvailable = true)
          AND (:categoryId IS NULL OR c.id = :categoryId)
          AND (:groupId IS NULL OR g.id = :groupId)
          AND (:search IS NULL OR LOWER(p.name) LIKE LOWER(CONCAT('%', :search, '%'))
               OR LOWER(p.description) LIKE LOWER(CONCAT('%', :search, '%'))
               OR LOWER(g.name) LIKE LOWER(CONCAT('%', :search, '%')))
        ORDER BY p.createdAt DESC
    """)
    List<Product> searchMarketplace(
            @Param("onlyAvailable") boolean onlyAvailable,
            @Param("categoryId") Long categoryId,
            @Param("groupId") Long groupId,
            @Param("search") String search
    );
}
