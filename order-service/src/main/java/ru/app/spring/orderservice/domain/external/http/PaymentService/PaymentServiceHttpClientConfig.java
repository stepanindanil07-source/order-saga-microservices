package ru.app.spring.orderservice.domain.external.http.PaymentService;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.support.RestClientAdapter;
import org.springframework.web.service.invoker.HttpServiceProxyFactory;

import java.time.Duration;

@Configuration
public class PaymentServiceHttpClientConfig {

    @Value("${paymentService.url}")
    private String paymentServiceUrl;

    @Bean
    RestClient paymentServiceRestClient(RestClient.Builder builder) {
        var requestFactory = new SimpleClientHttpRequestFactory();

        requestFactory.setConnectTimeout(Duration.ofSeconds(1));
        requestFactory.setReadTimeout(Duration.ofSeconds(2));

        return builder
                .baseUrl(paymentServiceUrl)
                .requestFactory(requestFactory)
                .build();
    }

    @Bean
    PaymentServiceHttpClient paymentServiceHttpClient(
            @Qualifier("paymentServiceRestClient") RestClient restClient) {
        HttpServiceProxyFactory factory = HttpServiceProxyFactory.builder()
                .exchangeAdapter(RestClientAdapter.create(restClient))
                .build();

        return factory.createClient(PaymentServiceHttpClient.class);
    }
}
