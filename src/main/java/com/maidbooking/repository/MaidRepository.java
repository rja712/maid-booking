package com.maidbooking.repository;

import com.maidbooking.model.entity.Maid;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface MaidRepository extends JpaRepository<Maid, String>, JpaSpecificationExecutor<Maid> {
}
