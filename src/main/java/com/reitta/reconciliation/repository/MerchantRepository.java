package com.reitta.reconciliation.repository;

import com.reitta.reconciliation.entity.Merchant;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface MerchantRepository extends JpaRepository<Merchant, Long> {
    Optional<Merchant> findByRuc(String ruc);
    Optional<Merchant> findByRucAndActiveTrue(String ruc);
    boolean existsByRucAndActiveTrue(String ruc);
}
