
package com.vc.ecom.order.saga;
import java.util.UUID;
import java.math.BigDecimal;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.vc.ecom.order.client.dto.ReservationDto;
import com.vc.ecom.order.client.dto.ReservationItemDto;
import com.vc.ecom.order.dto.CreateOrderRequest;
import com.vc.ecom.order.dto.OrderResponse;
import com.vc.ecom.order.entity.*;
import com.vc.ecom.order.exception.ApiException;
import com.vc.ecom.order.exception.ErrorCode;
import com.vc.ecom.order.mapper.OrderMapper;
import com.vc.ecom.order.repository.OrderRepository;
import com.vc.ecom.order.repository.SagaStepLogRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional
public class OrderStateService {

    private final OrderRepository orderRepository;
    private final SagaStepLogRepository logRepository;
    private final OrderMapper orderMapper;

    public Long createPendingOrder(CreateOrderRequest request) {
        return orderRepository.save(
                orderMapper.toEntity(request)
        ).getId();
    }

    public BigDecimal markInventoryReserved(
            Long orderId, ReservationDto reservation) {

        Order order = load(orderId);

        Map<UUID, ReservationItemDto> reserved =
                reservation.items().stream()
                        .collect(Collectors.toMap(
                                ReservationItemDto::productId,
                                Function.identity()
                        ));

        for (OrderItem item : order.getItems()) {

            ReservationItemDto r = reserved.get(item.getProductId());

            if (r == null) {
                throw new IllegalStateException(
                        "Reservation details missing for product: "
                                + item.getProductId()
                );
            }

            item.setSku(r.sku());
            item.setProductName(r.productName());
            item.setUnitPrice(r.unitPrice());

            item.setLineTotal(
                    r.unitPrice().multiply(
                            BigDecimal.valueOf(
                                    item.getQuantity().longValue()
                            )
                    )
            );
        }

        order.setTotalAmount(
                order.getItems().stream()
                        .map(OrderItem::getLineTotal)
                        .reduce(BigDecimal.ZERO, BigDecimal::add)
        );

        order.setStatus(OrderStatus.INVENTORY_RESERVED);

        saveLog(
                orderId,
                SagaStep.RESERVE_INVENTORY,
                SagaAction.EXECUTE,
                SagaStepStatus.SUCCESS,
                "Reservation " + reservation.reservationId()
        );

        return order.getTotalAmount();
    }

    public void markPaymentCompleted(Long orderId) {

        load(orderId).setStatus(OrderStatus.PAYMENT_COMPLETED);

        saveLog(
                orderId,
                SagaStep.DEBIT_WALLET,
                SagaAction.EXECUTE,
                SagaStepStatus.SUCCESS,
                null
        );
    }

    public OrderResponse markConfirmed(Long orderId) {

        Order order = load(orderId);

        order.setStatus(OrderStatus.CONFIRMED);

        saveLog(
                orderId,
                SagaStep.CONFIRM_INVENTORY,
                SagaAction.EXECUTE,
                SagaStepStatus.SUCCESS,
                null
        );

        return orderMapper.toResponse(order);
    }

    public void markFailed(
            Long orderId, String reason, boolean compensated) {

        Order order = load(orderId);

        order.setFailureReason(reason);

        order.setStatus(
                compensated
                        ? OrderStatus.CANCELLED
                        : OrderStatus.COMPENSATION_FAILED
        );
    }

    public void markRecovered(Long orderId) {

        Order order = load(orderId);

        if (order.isFinished()) {
            return;
        }

        if (order.getFailureReason() == null) {
            order.setFailureReason(
                    "[SAGA_TIMEOUT] Saga did not complete; compensated by recovery job"
            );
        }

        order.setStatus(OrderStatus.CANCELLED);

        saveLog(
                orderId,
                SagaStep.RESERVE_INVENTORY,
                SagaAction.COMPENSATE,
                SagaStepStatus.SUCCESS,
                "Recovery job"
        );

        saveLog(
                orderId,
                SagaStep.DEBIT_WALLET,
                SagaAction.COMPENSATE,
                SagaStepStatus.SUCCESS,
                "Recovery job"
        );
    }

    public void logSuccess(
            Long orderId, SagaStep step, String message) {

        saveLog(
                orderId,
                step,
                SagaAction.EXECUTE,
                SagaStepStatus.SUCCESS,
                message
        );
    }

    public void logFailure(
            Long orderId, SagaStep step, String message) {

        saveLog(
                orderId,
                step,
                SagaAction.EXECUTE,
                SagaStepStatus.FAILED,
                message
        );
    }

    public void logCompensation(
            Long orderId,
            SagaStep step,
            boolean success,
            String message) {

        saveLog(
                orderId,
                step,
                SagaAction.COMPENSATE,
                success
                        ? SagaStepStatus.SUCCESS
                        : SagaStepStatus.FAILED,
                message
        );
    }

    private void saveLog(
            Long orderId,
            SagaStep step,
            SagaAction action,
            SagaStepStatus status,
            String message) {

        String trimmed =
                message != null && message.length() > 500
                        ? message.substring(0, 500)
                        : message;

        logRepository.save(
                SagaStepLog.builder()
                        .orderId(orderId)
                        .step(step)
                        .action(action)
                        .status(status)
                        .message(trimmed)
                        .build()
        );
    }

    private Order load(Long orderId) {

        return orderRepository.findWithItemsById(orderId)
                .orElseThrow(() -> ApiException.notFound(
                        ErrorCode.ORDER_NOT_FOUND,
                        "Order",
                        orderId
                ));
    }
}
