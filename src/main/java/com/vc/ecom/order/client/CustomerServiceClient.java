
package com.vc.ecom.order.client;

import org.springframework.web.client.RestClient;

import com.vc.ecom.order.client.dto.CustomerDto;
import com.vc.ecom.order.client.dto.WalletDebitRequest;
import com.vc.ecom.order.client.dto.WalletRefundRequest;
import com.vc.ecom.order.client.dto.WalletTransactionDto;

import lombok.extern.slf4j.Slf4j;

@Slf4j
public class CustomerServiceClient {

    private static final String SERVICE = "customer-service";

    private final RestClient restClient;

    public CustomerServiceClient(RestClient restClient) {
        this.restClient = restClient;
    }

    public CustomerDto getCustomer(Long customerId) {

        return RemoteCalls.execute(SERVICE, "getCustomer", () ->
                restClient.get()
                        .uri("/api/customers/{id}", customerId)
                        .retrieve()
                        .body(CustomerDto.class));
    }

    public WalletTransactionDto debit(
            Long customerId,
            WalletDebitRequest request) {

        return RemoteCalls.execute(SERVICE, "debit", () ->
                restClient.post()
                        .uri("/api/customers/{id}/wallet/debit", customerId)
                        .body(request)
                        .retrieve()
                        .body(WalletTransactionDto.class));
    }

    public void refund(
            Long customerId,
            WalletRefundRequest request) {

        try {

            RemoteCalls.execute(SERVICE, "refund", () ->
                    restClient.post()
                            .uri("/api/customers/{id}/wallet/refund", customerId)
                            .body(request)
                            .retrieve()
                            .toBodilessEntity());

        } catch (RemoteServiceException ex) {

            if (ex.getHttpStatus() == 404) {

                log.info(
                        "Customer {} not found, nothing to refund for order {}",
                        customerId,
                        request.referenceId());

                return;
            }

            throw ex;
        }
    }
}
	