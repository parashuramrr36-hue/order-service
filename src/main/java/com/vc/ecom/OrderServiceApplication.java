package com.vc.ecom;
import com.vc.ecom.order.config.SagaProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.scheduling.annotation.EnableScheduling;

import com.vc.ecom.order.config.DownstreamServicesProperties;

@SpringBootApplication
@EnableScheduling
@EnableConfigurationProperties({
    DownstreamServicesProperties.class,
    SagaProperties.class
})
public class OrderServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(OrderServiceApplication.class, args);
    }
}