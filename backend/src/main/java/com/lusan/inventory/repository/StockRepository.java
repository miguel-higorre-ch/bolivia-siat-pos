package com.lusan.inventory.repository;

import com.lusan.inventory.entity.StockItem;
import jakarta.persistence.LockModeType;
import jakarta.persistence.QueryHint;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface StockRepository extends JpaRepository<StockItem, Long> {
    Optional<StockItem> findBySkuIdAndLocationId(String skuId, Long locationId);
    Optional<StockItem> findByCodigoBarra(String codigoBarra);
    List<StockItem> findByCategoriaIgnoreCase(String categoria);
    List<StockItem> findByLocationId(Long locationId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @QueryHints(@QueryHint(name = "jakarta.persistence.lock.timeout", value = "-2"))
    @Query("SELECT s FROM StockItem s WHERE s.skuId = :skuId AND s.locationId = :locationId")
    Optional<StockItem> findForUpdate(@Param("skuId") String skuId, @Param("locationId") Long locationId);

    @Modifying
    @Query("UPDATE StockItem s SET s.cantidad = s.cantidad - :qty " +
           "WHERE s.skuId = :skuId AND s.locationId = :locationId AND s.cantidad >= :qty")
    int decrementIfSufficient(@Param("skuId") String skuId,
                              @Param("locationId") Long locationId,
                              @Param("qty") int qty);
}
