
package com.vc.ecom.order.saga;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.vc.ecom.order.client.CustomerServiceClient;
import com.vc.ecom.order.client.InventoryServiceClient;
import com.vc.ecom.order.client.dto.WalletRefundRequest;
import com.vc.ecom.order.config.SagaProperties;
import com.vc.ecom.order.entity.Order;
import com.vc.ecom.order.entity.OrderStatus;
import com.vc.ecom.order.repository.OrderRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
@RequiredArgsConstructor
public class SagaRecoveryJob {

    private static final List<OrderStatus> IN_PROGRESS =
            List.of(
                    OrderStatus.PENDING,
                    OrderStatus.INVENTORY_RESERVED,
                    OrderStatus.PAYMENT_COMPLETED
            );

    private final OrderRepository orderRepository;
    private final OrderStateService stateService;
    private final CustomerServiceClient customerClient;
    private final InventoryServiceClient inventoryClient;
    private final SagaProperties sagaProperties;

    @Scheduled(
            fixedDelayString = "${saga.recovery.fixed-delay-ms:60000}",
            initialDelay = 30000
    )
    public void recover() {

        Instant now = Instant.now();

        List<Order> candidates = new ArrayList<>(
                orderRepository
                        .findTop50ByStatusInAndUpdatedAtBeforeOrderByUpdatedAtAsc(
                                List.of(OrderStatus.COMPENSATION_FAILED),
                                now
                        )
        );

        candidates.addAll(
                orderRepository
                        .findTop50ByStatusInAndUpdatedAtBeforeOrderByUpdatedAtAsc(
                                IN_PROGRESS,
                                now.minus(sagaProperties.recovery().stuckAfter())
                        )
        );

        if (!candidates.isEmpty()) {
            log.info(
                    "Recovery job: {} order(s) to compensate",
                    candidates.size()
            );
        }

        candidates.forEach(this::compensate);
    }

    private void compensate(Order order) {

        try {

            customerClient.refund(
                    order.getCustomerId(),
                    new WalletRefundRequest(order.getId())
            );

            inventoryClient.release(order.getId());

            stateService.markRecovered(order.getId());

            log.info(
                    "Recovery job: order {} compensated and cancelled",
                    order.getId()
            );

        } catch (RuntimeException ex) {

            log.warn(
                    "Recovery job: order {} still cannot be compensated: {}",
                    order.getId(),
                    ex.getMessage()
            );
        }
    }
}
