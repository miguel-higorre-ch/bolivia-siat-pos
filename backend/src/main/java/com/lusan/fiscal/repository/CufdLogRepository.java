package com.lusan.fiscal.repository;

import com.lusan.fiscal.entity.CufdLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface CufdLogRepository extends JpaRepository<CufdLog, Long> {
    Optional<CufdLog> findFirstByActivoTrueOrderByCreatedAtDesc();

    @Modifying
    @Query("UPDATE CufdLog c SET c.activo = false WHERE c.activo = true")
    void deactivateAll();
}
