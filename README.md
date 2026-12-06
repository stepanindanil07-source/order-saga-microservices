# order-saga-microservices

Микросервисы для обработки заказа на Spring Boot 4 / Java 25.
Сервисы общаются через Kafka: хореографическая сага с компенсациями,
transactional outbox и inbox (таблица processed events) для идемпотентности.

| Сервис              | Порт | Что делает                                               |
|---------------------|------|----------------------------------------------------------|
| `order-service`     | 8081 | Заказы, статусы, фоновые джобы по таймаутам              |
| `warehouse-service` | 8080 | Товары, остатки, резервирование                          |
| `payment-service`   | 8082 | Платежи (фейковый шлюз), возвраты, история статусов      |

Инфраструктура: Postgres (своя база на каждый сервис), Kafka (KRaft), Kafka UI.

## Запуск

```bash
docker compose up --build
```

Нужен только Docker: сервисы собираются внутри образов.

| Что      | Адрес                                                                                   |
|----------|-----------------------------------------------------------------------------------------|
| Kafka UI | http://localhost:8090                                                                   |
| Swagger  | http://localhost:8081/swagger-ui.html                                                   |
| Postgres | `localhost:5433`, user/pass `postgres`, базы `orders_db`, `payments_db`, `warehouse_db` |
| Kafka    | `localhost:9092`                                                                        |

Если порт занят, его можно переопределить: `POSTGRES_PORT=5440 KAFKA_PORT=9094 docker compose up`.

Остановить: `docker compose down`. Остановить и удалить данные: `docker compose down -v`.

## Запуск сервиса из IDE

Поднять только инфраструктуру, а нужный сервис запускать из IDEA как обычно:

```bash
docker compose up postgres kafka kafka-ui
```

Значения по умолчанию в `application.properties` уже смотрят на `localhost:5433` и `localhost:9092`.
Их можно переопределить переменными окружения `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`,
`KAFKA_BOOTSTRAP_SERVERS`, а для order-service ещё `WAREHOUSE_SERVICE_URL` и `PAYMENT_SERVICE_URL`.

## Пример: провести заказ

```bash
# товар (создаётся деактивированным)
curl -X POST localhost:8080/warehouse/products -H 'Content-Type: application/json' \
  -H 'Idempotency-Key: p-1' -d '{"name":"Keyboard","sku":"kb-001","price":1500.00}'
curl -X PATCH localhost:8080/warehouse/products/1/activate

# остаток
curl -X POST localhost:8080/warehouse/stocks/1 -H 'Content-Type: application/json' -d '{"quantity":10}'

# заказ
curl -X POST localhost:8081/orders -H 'Content-Type: application/json' \
  -H 'Idempotency-Key: o-1' -d '{"customerId":1,"items":[{"productId":1,"quantity":2}]}'
curl localhost:8081/orders/1
```

## Топики Kafka

| Топик              | Пишет     | Читает    |
|--------------------|-----------|-----------|
| `order-events`     | order     | warehouse |
| `warehouse-events` | warehouse | order     |
| `payment-commands` | order     | payment   |
| `payment-events`   | payment   | order     |

## Структура

```
order-service/  payment-service/  warehouse-service/   у каждого свой Dockerfile
infra/postgres/init.sql                                создаёт базы при первом старте
docker-compose.yml
```
