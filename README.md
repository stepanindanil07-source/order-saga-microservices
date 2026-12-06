# order-saga-microservices

[![CI](https://github.com/stepanindanil07-source/order-saga-microservices/actions/workflows/ci.yml/badge.svg)](https://github.com/stepanindanil07-source/order-saga-microservices/actions/workflows/ci.yml)

Четыре микросервиса интернет-магазина: заказ проходит путь от оформления до доставки.
Сервисы не делят базу данных и договариваются через события Kafka (сага с компенсациями).
Каждое событие публикуется через transactional outbox и обрабатывается ровно один раз благодаря inbox.

Стек: Java 25, Spring Boot 4, PostgreSQL 18, Kafka (KRaft), Flyway, Testcontainers, Docker Compose, GitHub Actions.

## Быстрый старт

Нужны только Docker и git.

```bash
cp .env.example .env
docker compose up -d --build --wait
./scripts/smoke.sh
```

`--wait` ждёт, пока все сервисы станут `healthy` (около минуты при первом запуске).
`smoke.sh` проводит заказ через весь путь: товар → остаток → заказ → резерв → оплата → списание → доставка.
Для него нужны `curl` и `jq`.

| Что               | Адрес                                                                      |
|-------------------|----------------------------------------------------------------------------|
| Swagger           | http://localhost:8081/swagger-ui.html (Order); у остальных порты 8080, 8082, 8083 |
| Kafka UI          | http://localhost:8090                                                      |
| Postgres          | `localhost:5433`, базы `orders_db`, `payments_db`, `warehouse_db`, `delivery_db` |

Остановить: `docker compose down`. Удалить данные: `docker compose down -v`.

## Архитектура

```mermaid
flowchart LR
    client([Клиент]) -->|REST| order

    subgraph services[Сервисы]
        order[Order :8081]
        warehouse[Warehouse :8080]
        payment[Payment :8082]
        delivery[Delivery :8083]
    end

    order -. "HTTP: цена и статус товара" .-> warehouse

    order -- order-events --> kafka[(Kafka)]
    order -- payment-commands --> kafka
    kafka -- order-events --> warehouse
    kafka -- order-events --> delivery
    kafka -- payment-commands --> payment
    warehouse -- warehouse-events --> kafka
    payment -- payment-events --> kafka
    delivery -- delivery-events --> kafka
    kafka -- "warehouse / payment / delivery events" --> order

    order --- odb[(orders_db)]
    warehouse --- wdb[(warehouse_db)]
    payment --- pdb[(payments_db)]
    delivery --- ddb[(delivery_db)]
```

| Сервис              | Порт | Отвечает за                                                        | База           |
|---------------------|------|--------------------------------------------------------------------|----------------|
| `order-service`     | 8081 | Заказы, их статусы, таймауты, отмена и возврат денег               | `orders_db`    |
| `warehouse-service` | 8080 | Товары, остатки, резерв и списание                                 | `warehouse_db` |
| `payment-service`   | 8082 | Платежи через тестовый шлюз, возвраты, история статусов платежа    | `payments_db`  |
| `delivery-service`  | 8083 | Отправления: создание, передача курьеру, доставка, история статусов | `delivery_db`  |

### Топики Kafka

Ключ каждого сообщения — `orderId`, поэтому события одного заказа читаются по порядку.

| Топик              | Пишет     | Читают              | События                                                         |
|--------------------|-----------|---------------------|-----------------------------------------------------------------|
| `order-events`     | Order     | Warehouse, Delivery | `ORDER_CREATED`, `ORDER_PAID`, `ORDER_CANCELED`                 |
| `warehouse-events` | Warehouse | Order               | `STOCK_RESERVED`, `STOCK_RESERVATION_FAILED`                    |
| `payment-commands` | Order     | Payment             | `PAYMENT_REQUESTED`, `REFUND_REQUESTED`                         |
| `payment-events`   | Payment   | Order               | `PAYMENT_SUCCEEDED`, `PAYMENT_FAILED`, `PAYMENT_REFUNDED`, `REFUND_FAILED` |
| `delivery-events`  | Delivery  | Order               | `SHIPMENT_CREATED`, `SHIPMENT_DISPATCHED`, `SHIPMENT_DELIVERED`, `SHIPMENT_CANCELLED` |

## Как проходит заказ

```mermaid
sequenceDiagram
    autonumber
    actor C as Клиент
    participant O as Order
    participant W as Warehouse
    participant P as Payment
    participant D as Delivery

    C->>O: POST /orders
    O->>W: HTTP: цена и активность товаров
    O-->>W: ORDER_CREATED
    W-->>O: STOCK_RESERVED (резерв создан)
    C->>O: POST /orders/{id}/pay
    O-->>P: PAYMENT_REQUESTED
    P-->>O: PAYMENT_SUCCEEDED
    O-->>W: ORDER_PAID
    O-->>D: ORDER_PAID
    W->>W: резерв списан со склада
    D-->>O: SHIPMENT_CREATED
    D-->>O: SHIPMENT_DISPATCHED (заказ SHIPPED)
    D-->>O: SHIPMENT_DELIVERED (заказ DELIVERED)
```

Пунктир — асинхронные события через Kafka. Курьера имитирует планировщик в Delivery:
через 10 секунд отправление передаётся курьеру, ещё через 10 — доставлено (настраивается).

### Статусы заказа

```mermaid
stateDiagram-v2
    [*] --> CREATED
    CREATED --> RESERVED: STOCK_RESERVED
    CREATED --> REJECTED: не хватило товара
    CREATED --> CANCELLED: отмена
    RESERVED --> PAYMENT_PENDING: pay
    RESERVED --> CANCELLING: отмена или таймаут
    PAYMENT_PENDING --> PAID: PAYMENT_SUCCEEDED
    PAYMENT_PENDING --> RESERVED: PAYMENT_FAILED
    PAID --> SHIPPED: SHIPMENT_DISPATCHED
    SHIPPED --> DELIVERED: SHIPMENT_DELIVERED
    PAID --> CANCELLING: отмена, возврат денег
    CANCELLING --> CANCELLED: резерв снят или деньги вернулись
    CANCELLING --> REFUND_FAILED: возврат отклонён
    REJECTED --> [*]
    CANCELLED --> [*]
    DELIVERED --> [*]
    REFUND_FAILED --> [*]
```

Статус меняется только условным `UPDATE ... WHERE status = :ожидаемый`. Если событие пришло не по порядку,
оно ничего не ломает: обновление не находит строку, и событие пишется в лог.
Отменить заказ после передачи курьеру (`SHIPPED`, `DELIVERED`) нельзя, API отвечает 409.

## Надёжность

| Проблема                                       | Как решено                                                                       | Где в коде                                  |
|------------------------------------------------|----------------------------------------------------------------------------------|---------------------------------------------|
| Событие потеряется, если Kafka недоступна      | Transactional outbox: событие пишется в БД в одной транзакции со сменой статуса, джоба отправляет его и помечает `SENT` только после подтверждения брокера | `*OutboxPublisherJob`, `*_outbox_events`     |
| Одно событие обработают дважды                 | Inbox: `processed_events` с уникальным `event_id`, `INSERT ... ON CONFLICT DO NOTHING` | `ProcessedEvent*Repository.registerEvent`   |
| Двойной заказ или платёж при повторе запроса   | Заголовок `Idempotency-Key` и уникальный индекс по нему                          | `OrderService.create`, `PaymentService.create` |
| Два покупателя возьмут последний товар         | CHECK `available >= 0` в БД и блокировка строки при `UPDATE` остатка             | `V2__...stock-reserved-available.sql`, тест на 50 потоков |
| Повторное списание или повторная доставка      | Переход статуса только из ожидаемого (`ACTIVE → COMMITTED`, `CREATED → DISPATCHED`), уникальный `order_id` у отправления | `ReservationService.commit`, `ShipmentRepository` |
| Warehouse или Payment не отвечает по HTTP      | Таймауты, retry и circuit breaker (Resilience4j)                                 | `WarehouseGatewayService`, `application.properties` |
| Заказ завис в промежуточном статусе            | Фоновые джобы по таймаутам: снять резерв, спросить статус платежа, довести отмену | `order-service/.../service/job`             |

## Решения

**База на каждый сервис.** У каждого сервиса своя БД, чужие таблицы он не читает. Так сервисы можно менять и
разворачивать независимо. Цена — нельзя сделать JOIN или одну транзакцию на всё, поэтому нужна сага.
Для простого запуска все четыре базы живут в одном контейнере Postgres; в продакшене это были бы отдельные инстансы.

**Outbox вместо «записать в БД, потом отправить в Kafka».** Если упасть между двумя записями, статус изменится, а
событие не уйдёт. С outbox обе записи в одной транзакции. Отклонил Kafka transactions: сложнее и не решают
запись в Postgres. Последствие: доставка «хотя бы один раз», поэтому у получателей inbox.

**Хореография событий вместо центрального оркестратора.** Склад и доставка сами реагируют на `ORDER_PAID`,
Order не командует ими. Меньше связей, новый сервис подключается подпиской на топик. Минус: общую картину
видно только по диаграмме выше.

**Условный UPDATE вместо оптимистичной блокировки.** `UPDATE ... WHERE status = :expected` возвращает 0 или 1 и
сразу показывает, кто выиграл гонку. `@Version` дал бы исключение и повтор всей операции.

**Списанный товар при отмене на склад не возвращается.** После оплаты резерв становится `COMMITTED`, остаток
уменьшен. Если оплаченный заказ отменили, деньги возвращаются, а товар считается отгруженным: возврат товара на
склад — отдельный процесс, которого в проекте нет.

**Доставку отменяем только до передачи курьеру.** `ORDER_CANCELED` отменяет отправление в статусе `CREATED`.
Если курьер уже забрал посылку, отправление продолжает путь, а заказ нельзя отменить через API (409).

**`BigDecimal` для денег.** Сумма заказа считается из цен склада в момент оформления и хранится вместе с ценой
каждой позиции: если цена на складе потом изменится, заказ останется с той, по которой его оформили.

## API

Полный список — в Swagger каждого сервиса. Основное:

| Метод   | Путь                                   | Что делает                                   |
|---------|----------------------------------------|----------------------------------------------|
| `POST`  | `/warehouse/products`                  | Создать товар (создаётся неактивным)          |
| `PATCH` | `/warehouse/products/{id}/activate`    | Активировать товар                           |
| `POST`  | `/warehouse/stocks/{productId}`        | Пополнить остаток                            |
| `POST`  | `/orders`                              | Создать заказ (`Idempotency-Key` обязателен) |
| `POST`  | `/orders/{id}/pay`                     | Оплатить заказ в статусе `RESERVED`          |
| `PATCH` | `/orders/{id}/cancel`                  | Отменить заказ                               |
| `GET`   | `/payments/by-order/{orderId}`         | Платёж по заказу                             |
| `GET`   | `/shipments?orderId={orderId}`         | Отправление и история его статусов           |

```bash
curl -X POST localhost:8081/orders -H 'Content-Type: application/json' -H 'Idempotency-Key: o-1' \
  -d '{"customerId":1,"items":[{"productId":1,"quantity":2}]}'
```

Ошибки приходят в одном формате `{"code", "message", "path", "time"}`:
400 — неверные данные, 404 — не найдено, 409 — действие запрещено в текущем состоянии
(например, заказ неактивного товара или отмена доставленного заказа).

Тестовый платёжный шлюз ведёт себя по копейкам суммы: `.99` — платёж отклонён, `.77` — ответ через 5 секунд,
`.13` — деньги списаны, но шлюз ответил таймаутом, `.66` — возврат отклонён.

## Тесты

```bash
cd warehouse-service && ./mvnw verify
```

Интеграционные тесты поднимают настоящий Postgres через Testcontainers (нужен Docker), H2 не используется.
CI гоняет тесты всех четырёх сервисов и собирает Docker-образы на каждый push.

| Сервис    | Что проверяется                                                                                     |
|-----------|-----------------------------------------------------------------------------------------------------|
| Warehouse | 50 параллельных заказов при остатке 10 — успешны ровно 10, остаток не уходит в минус; повторный заказ не резервирует второй раз; списание после оплаты происходит один раз; списанный товар не возвращается при отмене |
| Delivery  | Одно отправление на заказ даже при повторных событиях; статусы идут только вперёд и пишутся в историю; отмена работает только до передачи курьеру |
| Order     | Сумма заказа из цен склада; заказ неактивного товара отклоняется; события доставки двигают заказ `PAID → SHIPPED → DELIVERED`, дубли пропускаются; валидация запроса |
| Payment   | Правила тестового шлюза: отказ, таймаут после списания, повторная оплата и повторный возврат не списывают дважды |

## Ограничения

- Нет авторизации и пользователей: `customerId` передаётся в запросе как есть.
- Платёжный шлюз и курьер — имитация.
- Нет dead-letter топика: сообщение, которое не удалось обработать за 10 попыток, только пишется в лог.
- Нет возврата товара на склад после отмены оплаченного заказа.
- Метрик и трассировки нет, есть только health-эндпоинты Actuator.

## Структура

```
order-service/  payment-service/  warehouse-service/  delivery-service/   у каждого свой Dockerfile и тесты
infra/postgres/init.sql      создаёт базы при первом старте Postgres
scripts/smoke.sh             сквозная проверка всего пути заказа
docker-compose.yml           вся система одной командой
.github/workflows/ci.yml     тесты и сборка образов
```

Запуск одного сервиса из IDE: `docker compose up -d postgres kafka`, затем запуск из IDEA как обычно.
Настройки по умолчанию уже смотрят на `localhost:5433` и `localhost:9092`.
