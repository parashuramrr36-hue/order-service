package com.vc.ecom.order.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.vc.ecom.order.entity.SagaStepLog;

public interface SagaStepLogRepository
        extends JpaRepository<SagaStepLog, Long> {

    List<SagaStepLog> findByOrderIdOrderByIdAsc(Long orderId);
}