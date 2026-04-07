package com.lusan.pos.repository;
import com.lusan.pos.entity.Sale;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
@Repository
public interface SaleRepository extends JpaRepository<Sale, Long> {
    Page<Sale> findByStatus(Sale.SaleStatus status, Pageable pageable);
    long countByStatus(Sale.SaleStatus status);
    Page<Sale> findByNitCliente(String nitCliente, Pageable pageable);
}
