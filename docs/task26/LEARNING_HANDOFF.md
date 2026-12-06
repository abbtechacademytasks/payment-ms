# Разбор Task 26

Task 26 реализован агентом по просьбе пользователя. Для первого разбора взять уже работающий `POST /api/payments` на демо-счету Аны. Запрос несёт `Authorization: Bearer …` и JSON с номером счёта, суммой и валютой.

```text
Client ── POST /api/payments + JWT ──► payment-ms
payment-ms ── GET /api/accounts/by-number/{number} + тот же JWT ──► account-ms
payment-ms ◄── 200 + account ID, status, currency ── account-ms
payment-ms ── INSERT payment с account ID ──► paymentdb
Client ◄── 201 + payment ── payment-ms
```

1. **Feign client.** Открыть `AccountClient`. Найти, как Java-метод и `@GetMapping` превращаются в исходящий HTTP-запрос. У каждого сервиса своя база. В `paymentdb` сохраняется внешний `accountId` без JPA-связи между базами.
2. **RequestInterceptor.** В `AccountClientConfig` проследить, откуда приходит текущий `HttpServletRequest` и куда попадают `Authorization` и `X-Request-Id`. Сравнить запрос с заданным ID и запрос без него. Конфигурация подключена только к этому клиенту.
3. **Security.** На стороне Account проследить, как JWT-фильтр получает email из подписанного токена и как определяется доступ пользователя или администратора к счёту.
4. **ErrorDecoder.** Отправить платёж с отсутствующим счётом. Проследить `404 + message` → исключение клиента → JSON ошибки Payment. Затем сравнить с остановленным контейнером, когда HTTP-ответа от Account вообще нет.
5. **Тесты.** Сопоставить unit test декодера, WireMock-тест реального Feign-клиента и сквозной запуск двух контейнеров. Каждый уровень отвечает на разные вопросы о том же запросе.

Точки для повторения предыдущих заданий сохраняются в учебной памяти. Task 24 начинается с `revokeSession`, Task 25 с `SalaryServiceTests`.
