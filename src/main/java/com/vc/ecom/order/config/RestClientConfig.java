package com.vc.ecom.order.config;

import java.net.http.HttpClient;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import com.vc.ecom.order.client.CorrelationIdInterceptor;
import com.vc.ecom.order.client.CustomerServiceClient;
import com.vc.ecom.order.client.InventoryServiceClient;

@Configuration
public class RestClientConfig {

    @Bean
    CustomerServiceClient customerServiceClient(
            RestClient.Builder builder,
            DownstreamServicesProperties props) {

        return new CustomerServiceClient(
                build(builder, props.customer()));
    }

    @Bean
    InventoryServiceClient inventoryServiceClient(
            RestClient.Builder builder,
            DownstreamServicesProperties props) {

        return new InventoryServiceClient(
                build(builder, props.inventory()));
    }

    private RestClient build(
            RestClient.Builder builder,
            DownstreamServicesProperties.Endpoint endpoint) {

        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(endpoint.connectTimeout())
                .build();

        JdkClientHttpRequestFactory requestFactory =
                new JdkClientHttpRequestFactory(httpClient);

        requestFactory.setReadTimeout(endpoint.readTimeout());

        return builder
                .baseUrl(endpoint.baseUrl())
                .requestFactory(requestFactory)
                .requestInterceptor(new CorrelationIdInterceptor())
                .build();
    }
}