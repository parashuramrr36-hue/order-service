package com.vc.ecom.order.service.impl;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.vc.ecom.order.dto.CreateOrderRequest;
import com.vc.ecom.order.dto.OrderResponse;
import com.vc.ecom.order.dto.SagaStepLogResponse;
import com.vc.ecom.order.entity.Order;
import com.vc.ecom.order.entity.OrderStatus;
import com.vc.ecom.order.exception.ApiException;
import com.vc.ecom.order.exception.ErrorCode;
import com.vc.ecom.order.mapper.OrderMapper;
import com.vc.ecom.order.repository.OrderRepository;
import com.vc.ecom.order.repository.SagaStepLogRepository;
import com.vc.ecom.order.saga.OrderSagaOrchestrator;
import com.vc.ecom.order.service.OrderService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class OrderServiceImpl implements OrderService {

    private final OrderSagaOrchestrator orchestrator;
    private final OrderRepository orderRepository;
    private final SagaStepLogRepository logRepository;
    private final OrderMapper orderMapper;

    @Override
    public OrderResponse placeOrder(CreateOrderRequest request) {
        return orchestrator.placeOrder(request);
    }

    @Override
    @Transactional(readOnly = true)
    public OrderResponse getOrder(Long orderId) {
        return orderMapper.toResponse(findOrder(orderId));
    }

    @Override
    @Transactional(readOnly = true)
    public List<OrderResponse> getOrders(
            Long customerId, OrderStatus status) {

        List<Order> orders;

        if (customerId != null && status != null) {
            orders = orderRepository
                    .findByCustomerIdAndStatusOrderByCreatedAtDesc(
                            customerId, status);

        } else if (customerId != null) {
            orders = orderRepository
                    .findByCustomerIdOrderByCreatedAtDesc(customerId);

        } else if (status != null) {
            orders = orderRepository
                    .findByStatusOrderByCreatedAtDesc(status);

        } else {
            orders = orderRepository
                    .findAllByOrderByCreatedAtDesc();
        }

        return orderMapper.toResponseList(orders);
    }

    @Override
    @Transactional(readOnly = true)
    public List<SagaStepLogResponse> getSagaLog(Long orderId) {

        findOrder(orderId);

        return orderMapper.toLogResponseList(
                logRepository.findByOrderIdOrderByIdAsc(orderId));
    }

    private Order findOrder(Long orderId) {

        return orderRepository.findWithItemsById(orderId)
                .orElseThrow(() -> ApiException.notFound(
                        ErrorCode.ORDER_NOT_FOUND,
                        "Order",
                        orderId));
    }
}