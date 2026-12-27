package com.fashion.backend.modules.product.repository;

import com.fashion.backend.modules.product.entity.ProductVariant;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ProductVariantRepository extends JpaRepository<ProductVariant, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select v from ProductVariant v where v.id = :id")
    Optional<ProductVariant> findByIdForUpdate(@Param("id") Long id);

    // FOR UPDATE also conflicts with the foreign-key check for a new cart/order item.
    @Query(value = "select * from product_variants where id = :id for update", nativeQuery = true)
    Optional<ProductVariant> lockForDeletion(@Param("id") Long id);

    interface VariantUsage {
        Long getId();
        boolean getOrdered();
        boolean getInCart();
    }

    @Query("""
            select v.id as id,
                   exists(select o.id from OrderItem o where o.productVariant = v) as ordered,
                   exists(select c.id from CartItem c where c.productVariant = v) as inCart
            from ProductVariant v where v.id in :ids
            """)
    List<VariantUsage> findUsage(@Param("ids") List<Long> ids);

    Optional<ProductVariant> findBySku(String sku);
    List<ProductVariant> findByProductId(Long productId);
    Optional<ProductVariant> findByProductIdAndSizeIdAndColorId(Long productId, Long sizeId, Long colorId);
}
