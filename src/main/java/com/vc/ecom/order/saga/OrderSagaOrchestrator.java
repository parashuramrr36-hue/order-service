
package com.vc.ecom.order.saga;

import java.math.BigDecimal;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

import org.springframework.stereotype.Component;

import com.vc.ecom.order.client.CustomerServiceClient;
import com.vc.ecom.order.client.InventoryServiceClient;
import com.vc.ecom.order.client.dto.CustomerDto;
import com.vc.ecom.order.client.dto.InventoryProductDto;
import com.vc.ecom.order.client.dto.ReservationDto;
import com.vc.ecom.order.client.dto.ReservationItemDto;
import com.vc.ecom.order.client.dto.ReservationItemRequest;
import com.vc.ecom.order.client.dto.WalletDebitRequest;
import com.vc.ecom.order.client.dto.WalletRefundRequest;
import com.vc.ecom.order.dto.CreateOrderRequest;
import com.vc.ecom.order.dto.OrderItemRequest;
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

        List<ReservationItemRequest> reservedItems = new ArrayList<>();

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

            BigDecimal total = BigDecimal.ZERO;

            List<ReservationItemDto> reservationItems = new ArrayList<>();

            for (OrderItemRequest item : request.items()) {

                ReservationItemRequest reservationRequest =
                        new ReservationItemRequest(
                                item.productId(),
                                item.quantity());

                inventoryClient.reserve(reservationRequest);

                reservedItems.add(reservationRequest);

                // Register compensation immediately after successful reservation
                compensations.push(new CompensatingAction(
                        SagaStep.RESERVE_INVENTORY,
                        () -> inventoryClient.release(reservationRequest)));

                InventoryProductDto product =
                        inventoryClient.getProduct(item.productId());

                BigDecimal lineTotal =
                        product.price().multiply(
                                BigDecimal.valueOf(item.quantity()));

                total = total.add(lineTotal);

                reservationItems.add(
                        new ReservationItemDto(
                                item.productId(),
                                product.sku(),
                                product.name(),
                                item.quantity(),
                                product.price(),
                                lineTotal));
            }

            stateService.markInventoryReserved(
                    orderId,
                    new ReservationDto(
                            null,
                            orderId,
                            "RESERVED",
                            reservationItems,
                            total,
                            null));

            // Step 3: Debit wallet
            currentStep = SagaStep.DEBIT_WALLET;

            String referenceId = orderId.toString();

            // Keep a final copy for the compensation lambda
            final BigDecimal refundAmount = total;

            customerClient.debit(
                    customerId,
                    new WalletDebitRequest(total, referenceId));

            // Register refund only after successful debit
            compensations.push(new CompensatingAction(
                    SagaStep.DEBIT_WALLET,
                    () -> customerClient.refund(
                            customerId,
                            new WalletRefundRequest(refundAmount, referenceId))));

            stateService.markPaymentCompleted(orderId);

            // Step 4: Confirm inventory
            currentStep = SagaStep.CONFIRM_INVENTORY;

            for (ReservationItemRequest item : reservedItems) {
                inventoryClient.confirm(item);
            }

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

            CompensatingAction compensation = compensations.pop();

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
}
