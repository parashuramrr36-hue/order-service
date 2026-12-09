package com.vc.ecom.order.repository;
import org.springframework.data.jpa.repository.JpaRepository;

import com.vc.ecom.order.entity.OrderItem;
public interface OrderItemRepository extends JpaRepository<OrderItem, Long> {

}
