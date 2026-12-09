
package com.vc.ecom.order.service;

import java.util.List;

import com.vc.ecom.order.dto.CreateOrderRequest;
import com.vc.ecom.order.dto.OrderResponse;
import com.vc.ecom.order.dto.SagaStepLogResponse;
import com.vc.ecom.order.entity.OrderStatus;

public interface OrderService {

    OrderResponse placeOrder(CreateOrderRequest request);

    OrderResponse getOrder(Long orderId);

    List<OrderResponse> getOrders(Long customerId, OrderStatus status);

    List<SagaStepLogResponse> getSagaLog(Long orderId);
}
