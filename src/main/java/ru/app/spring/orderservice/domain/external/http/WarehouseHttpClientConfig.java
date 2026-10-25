package ru.app.spring.orderservice.domain.external.http;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.support.RestClientAdapter;
import org.springframework.web.service.invoker.HttpServiceProxyFactory;

@Configuration
public class WarehouseHttpClientConfig {

    @Value("${warehouseService.url}")
    private String warehouseserviceUrl;

    @Bean
    RestClient warehouseRestClient(RestClient.Builder builder) {
        return builder
                .baseUrl(warehouseserviceUrl)
                .build();
    }

    @Bean
    WarehouseHttpClient warehouseHttpClient(RestClient restClient) {
        HttpServiceProxyFactory factory = HttpServiceProxyFactory.builder()
                .exchangeAdapter(RestClientAdapter.create(restClient))
                .build();

        return factory.createClient(WarehouseHttpClient.class);
    }
}
