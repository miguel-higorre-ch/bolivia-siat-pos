package com.lusan.fiscal.repository;
import com.lusan.fiscal.entity.IssuedInvoice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.Optional;
import java.util.List;

@Repository
public interface IssuedInvoiceRepository extends JpaRepository<IssuedInvoice, Long> {
    Optional<IssuedInvoice> findByCuf(String cuf);
    List<IssuedInvoice> findByNitCliente(String nitCliente);
    List<IssuedInvoice> findBySiatStatus(String status);
    long countBySiatStatus(String status);
}
