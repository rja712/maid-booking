package com.maidbooking.repository;

import com.maidbooking.model.entity.Maid;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;

import java.util.Optional;

public interface MaidRepository extends JpaRepository<Maid, Long>, JpaSpecificationExecutor<Maid> {

    boolean existsByGovernmentId(String governmentId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Maid> findWithLockById(Long id);
}
