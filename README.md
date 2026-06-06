# IoT Device Service

Микросервис для управления IoT-устройствами и обработки телеметрии в реальном времени.

## Стек
- **Java 17** — Records, Sealed interfaces, Switch expressions
- **Spring Boot 3.2** + Spring Data JPA + Spring Integration
- **MQTT** (Eclipse Paho) — подписка на топики `devices/{serial}/telemetry` и `devices/{serial}/status`
- **PostgreSQL** + Hibernate + Flyway
- **Maven**

## Архитектура

```
MQTT Broker
    │
    ▼
MqttMessageHandler          ← парсинг входящих сообщений
    │
    ▼
DeviceService               ← бизнес-логика
    │         │
    ▼         ▼
DeviceRepo  TelemetryRepo   ← JPA репозитории
    │
    ▼
PostgreSQL
    ▲
    │
DeviceController            ← REST API /api/v1/devices
```

## REST API

| Method | Endpoint | Описание |
|--------|----------|----------|
| `POST` | `/api/v1/devices` | Регистрация устройства |
| `GET`  | `/api/v1/devices` | Список всех устройств |
| `GET`  | `/api/v1/devices/{id}` | Получить устройство |
| `GET`  | `/api/v1/devices/{id}/telemetry` | Телеметрия (с пагинацией) |
| `GET`  | `/api/v1/devices/{id}/stats?from=...&to=...` | Статистика за период |

## MQTT Topics

- `devices/{serialNumber}/telemetry` — телеметрия (температура, влажность, RSSI)
- `devices/{serialNumber}/status` — онлайн/оффлайн статус

### Пример payload телеметрии
```json
{
  "serialNumber": "SN-001",
  "temperature": 22.5,
  "humidity": 60.0,
  "signalStrength": -70,
  "recordedAt": "2024-01-15T10:30:00Z"
}
```

## Запуск

```bash
# Поднять PostgreSQL и MQTT брокер
docker-compose up -d

# Собрать и запустить
mvn spring-boot:run
```

## Тесты

```bash
mvn test
```
