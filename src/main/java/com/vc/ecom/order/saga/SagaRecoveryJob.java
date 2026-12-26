
package com.vc.ecom.order.saga;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.vc.ecom.order.client.CustomerServiceClient;
import com.vc.ecom.order.client.InventoryServiceClient;
import com.vc.ecom.order.client.dto.ReservationItemRequest;
import com.vc.ecom.order.client.dto.WalletRefundRequest;
import com.vc.ecom.order.config.SagaProperties;
import com.vc.ecom.order.entity.Order;
import com.vc.ecom.order.entity.OrderItem;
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

        Instant cutoff = Instant.now()
                .minus(sagaProperties.recovery().stuckAfter());

        List<Order> candidates = new ArrayList<>(
                orderRepository
                        .findTop50ByStatusInAndUpdatedAtBeforeOrderByUpdatedAtAsc(
                                IN_PROGRESS,
                                cutoff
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

            // Refund only when payment was completed.
            if (order.getStatus() == OrderStatus.PAYMENT_COMPLETED) {
                customerClient.refund(
                        order.getCustomerId(),
                        new WalletRefundRequest(
                                order.getTotalAmount(),
                                order.getId().toString()
                        )
                );
            }

            // Release reserved inventory.
            for (OrderItem item : order.getItems()) {
                inventoryClient.release(
                        new ReservationItemRequest(
                                item.getProductId(),
                                item.getQuantity()
                        )
                );
            }

            stateService.markRecovered(order.getId());

            log.info(
                    "Recovery job: order {} compensated and cancelled",
                    order.getId()
            );

        } catch (RuntimeException ex) {

            log.warn(
                    "Recovery job: order {} could not be compensated: {}",
                    order.getId(),
                    ex.getMessage()
            );
        }
    }
}
