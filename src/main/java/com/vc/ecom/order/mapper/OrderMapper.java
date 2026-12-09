
package com.vc.ecom.order.mapper;

import java.util.List;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.AfterMapping;
import org.mapstruct.MappingTarget;

import com.vc.ecom.order.dto.CreateOrderRequest;
import com.vc.ecom.order.dto.OrderItemRequest;
import com.vc.ecom.order.dto.OrderItemResponse;
import com.vc.ecom.order.dto.OrderResponse;
import com.vc.ecom.order.dto.SagaStepLogResponse;
import com.vc.ecom.order.entity.Order;
import com.vc.ecom.order.entity.OrderItem;
import com.vc.ecom.order.entity.SagaStepLog;

@Mapper(componentModel = "spring")
public interface OrderMapper {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "status", constant = "PENDING")
    @Mapping(target = "totalAmount", ignore = true)
    @Mapping(target = "failureReason", ignore = true)
    @Mapping(target = "items", source = "items")
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "version", ignore = true)
    Order toEntity(CreateOrderRequest request);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "order", ignore = true)
    @Mapping(target = "sku", ignore = true)
    @Mapping(target = "productName", ignore = true)
    @Mapping(target = "unitPrice", ignore = true)
    @Mapping(target = "lineTotal", ignore = true)
    @Mapping(target = "quantity", source = "quantity")
    OrderItem toEntity(OrderItemRequest request);

    OrderResponse toResponse(Order order);

    @Mapping(target = "quantity", source = "quantity")

    OrderItemResponse toResponse(OrderItem item);

    SagaStepLogResponse toResponse(SagaStepLog log);

    List<OrderResponse> toResponseList(List<Order> orders);

    List<SagaStepLogResponse> toLogResponseList(
            List<SagaStepLog> logs);
    @AfterMapping
    default void linkOrderItems(@MappingTarget Order order) {

        if (order.getItems() != null) {

            for (OrderItem item : order.getItems()) {
                item.setOrder(order);
            }
        }
    }
}
