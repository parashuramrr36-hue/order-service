
package com.vc.ecom.order.saga;

import java.math.BigDecimal;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

import org.springframework.stereotype.Component;

import com.vc.ecom.order.client.CustomerServiceClient;
import com.vc.ecom.order.client.InventoryServiceClient;
import com.vc.ecom.order.client.dto.*;
import com.vc.ecom.order.dto.CreateOrderRequest;
import com.vc.ecom.order.dto.OrderResponse;
import com.vc.ecom.order.entity.SagaStep;
import com.vc.ecom.order.exception.ApiException;
import com.vc.ecom.order.exception.ErrorCode;
import com.vc.ecom.order.exception.OrderProcessingException;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
@RequiredArgsConstructor
public class OrderSagaOrchestrator {

    private final OrderStateService stateService;
    private final CustomerServiceClient customerClient;
    private final InventoryServiceClient inventoryClient;

    public OrderResponse placeOrder(CreateOrderRequest request) {

        Long orderId = stateService.createPendingOrder(request);
        Long customerId = request.customerId();

        Deque<CompensatingAction> compensations = new ArrayDeque<>();

        SagaStep currentStep = SagaStep.VALIDATE_CUSTOMER;

        log.info("Saga started for order {}", orderId);

        try {

            // Step 1: Validate customer
            CustomerDto customer = customerClient.getCustomer(customerId);

            if (!customer.isActive()) {
                throw new ApiException(
                        ErrorCode.CUSTOMER_INACTIVE,
                        "Customer " + customerId + " is inactive");
            }

            stateService.logSuccess(orderId, currentStep, null);

            // Step 2: Reserve inventory
            currentStep = SagaStep.RESERVE_INVENTORY;

            compensations.push(new CompensatingAction(
                    currentStep,
                    () -> inventoryClient.release(orderId)));

            ReservationDto reservation = inventoryClient.reserve(
                    new ReserveStockRequest(
                            orderId,
                            toReservationItems(request)));

            BigDecimal total =
                    stateService.markInventoryReserved(orderId, reservation);

            // Step 3: Debit wallet
            currentStep = SagaStep.DEBIT_WALLET;

            compensations.push(new CompensatingAction(
                    currentStep,
                    () -> customerClient.refund(
                            customerId,
                            new WalletRefundRequest(orderId))));

            customerClient.debit(
                    customerId,
                    new WalletDebitRequest(orderId, total));

            stateService.markPaymentCompleted(orderId);

            // Step 4: Confirm inventory
            currentStep = SagaStep.CONFIRM_INVENTORY;

            inventoryClient.confirm(orderId);

            OrderResponse confirmed =
                    stateService.markConfirmed(orderId);

            log.info("Saga completed for order {}", orderId);

            return confirmed;

        } catch (RuntimeException ex) {

            SagaFailure failure = SagaFailure.from(ex);

            log.warn(
                    "Saga for order {} failed at {}: [{}] {}",
                    orderId,
                    currentStep,
                    failure.errorCode(),
                    failure.message());

            stateService.logFailure(
                    orderId,
                    currentStep,
                    failure.message());

            boolean compensated =
                    compensate(orderId, compensations);

            stateService.markFailed(
                    orderId,
                    failure.reason(),
                    compensated);

            throw new OrderProcessingException(
                    orderId,
                    currentStep,
                    failure.status(),
                    failure.errorCode(),
                    failure.message());
        }
    }

    private boolean compensate(
            Long orderId,
            Deque<CompensatingAction> compensations) {

        boolean allSucceeded = true;

        while (!compensations.isEmpty()) {

            CompensatingAction compensation =
                    compensations.pop();

            try {

                compensation.action().run();

                stateService.logCompensation(
                        orderId,
                        compensation.step(),
                        true,
                        null);

            } catch (RuntimeException ex) {

                allSucceeded = false;

                log.error(
                        "Compensation {} failed for order {}: {}",
                        compensation.step(),
                        orderId,
                        ex.getMessage());

                stateService.logCompensation(
                        orderId,
                        compensation.step(),
                        false,
                        ex.getMessage());
            }
        }

        return allSucceeded;
    }

    private List<ReservationItemRequest> toReservationItems(
            CreateOrderRequest request) {

        return request.items().stream()
                .map(item -> new ReservationItemRequest(
                        item.productId(),
                        item.quantity()))
                .toList();
    }
}
