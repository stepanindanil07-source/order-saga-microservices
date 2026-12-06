# Демонстрация через Swagger

## 0. Подготовка (за 5 минут до показа)

1. Запусти Docker Desktop и дождись, пока кит в меню перестанет мигать.
2. В терминале, в папке проекта, начни с чистых данных, чтобы id были 1, 2, 3:

```bash
docker compose down -v
docker compose up -d --build --wait
```

Команда закончится, когда все сервисы станут `Healthy` (около минуты). Проверить: `docker compose ps`.

3. Открой вкладки в браузере:

| Вкладка   | Адрес                                       |
|-----------|---------------------------------------------|
| Warehouse | http://localhost:8080/swagger-ui/index.html |
| Order     | http://localhost:8081/swagger-ui/index.html |
| Payment   | http://localhost:8082/swagger-ui/index.html |
| Delivery  | http://localhost:8083/swagger-ui/index.html |
| Kafka UI  | http://localhost:8090                       |

В Swagger: раскрой метод → **Try it out** → заполни поля → **Execute**. Ответ появится ниже.

## 1. Склад: товар и остаток (Warehouse, 8080)

**POST /warehouse/products**, заголовок `Idempotency-Key`: `product-1`

```json
{ "name": "Клавиатура", "sku": "kb-001", "price": 1500.00 }
```

Ответ: `id: 1`, `status: DEACTIVATED`. Товар создаётся выключенным.

**PATCH /warehouse/products/{id}/activate**, `id = 1` → `status: ACTIVE`.

**POST /warehouse/stocks/{id}**, `id = 1`:

```json
{ "quantity": 10 }
```

Ответ: `quantity 10, reserved 0, available 10`.

## 2. Заказ (Order, 8081)

**POST /orders**, заголовок `Idempotency-Key`: `order-1`

```json
{ "customerId": 1, "items": [ { "productId": 1, "quantity": 2 } ] }
```

Ответ `201`: `status: CREATED`, `totalAmount: 3000.00`. Цену Order взял со склада.

Подожди 10–15 секунд и выполни **GET /orders/{id}**, `id = 1` → `status: RESERVED`.
Что произошло: Order отправил `ORDER_CREATED` в Kafka, склад зарезервировал товар и ответил `STOCK_RESERVED`.

Покажи на складе **GET /warehouse/stocks/{id}** → `reserved 2, available 8`.

Повтори тот же **POST /orders** с тем же ключом `order-1` → вернётся тот же заказ, второго не будет (идемпотентность).

## 3. Оплата

На оплату есть 5 минут после `RESERVED`, потом неоплаченный заказ отменится автоматически.


**POST /orders/{id}/pay**, `id = 1`, заголовок `Idempotency-Key`: `pay-1` → `status: PAYMENT_PENDING`.

Через 10–15 секунд **GET /orders/1** → `PAID`.

В Payment (8082): **GET /payments/by-order/{orderId}**, `orderId = 1` → платёж `SUCCEEDED` на 3000.

На складе **GET /warehouse/stocks/1** → `quantity 8, reserved 0, available 8`: после оплаты резерв списан окончательно.

## 4. Доставка (Delivery, 8083)

**GET /shipments**, `orderId = 1` → отправление `CREATED`, затем `DISPATCHED`, затем `DELIVERED` (по 10 секунд на шаг).
В поле `history` видна вся история статусов.

**GET /orders/1** в Order → `SHIPPED`, потом `DELIVERED`.

## 5. Ошибки и бизнес-правила (по желанию)

| Что сделать                                                      | Что увидеть                                     |
|------------------------------------------------------------------|-------------------------------------------------|
| **PATCH /orders/1/cancel** у доставленного заказа                | `409`: отменить после передачи курьеру нельзя   |
| **GET /orders/999**                                              | `404`                                           |
| **POST /orders** с `"quantity": 0`                               | `400`: ошибка валидации                         |
| Создать второй товар, не активировать, заказать его              | `409`: товар не активен                         |
| Создать товар с ценой `100.99`, активировать, пополнить, заказать и оплатить | платёж `FAILED` (тестовый шлюз отклоняет копейки `.99`), заказ возвращается в `RESERVED` |
| Заказ на 2 шт., дождаться `RESERVED`, затем **PATCH /orders/{id}/cancel** | `CANCELLING`, через ~10 с `CANCELLED`, на складе резерв снят |
| Оставить заказ в `RESERVED` и не оплачивать | через 5 минут он отменится сам, резерв вернётся на склад |

## 6. Kafka UI (http://localhost:8090)

Topics → `order-events` → Messages: видны события `ORDER_CREATED`, `ORDER_PAID` с телом в JSON.
Так же `warehouse-events`, `payment-events`, `delivery-events`.

## Если что-то пошло не так

- Сервис не отвечает: `docker compose ps` — все должны быть `healthy`. Логи: `docker compose logs order-service`.
- Порт занят: `POSTGRES_PORT=5440 KAFKA_PORT=9094 docker compose up -d --wait`.
- Всё сломалось: `docker compose down -v && docker compose up -d --build --wait`.
- Запасной вариант без Swagger: `./scripts/smoke.sh` проходит весь путь сам и печатает каждый шаг.
