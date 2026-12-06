package ru.app.spring.paymentservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class PaymentServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(PaymentServiceApplication.class, args);
    }

    //CREATE UNIQUE INDEX uq_payments_active_order
    //    ON payments (order_id)
    //    WHERE status IN ('PENDING', 'SUCCEEDED', 'REFUNDING');
}
