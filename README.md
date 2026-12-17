# InfSec Lab 1 — Защищённый REST API с интеграцией в CI/CD

Лабораторная работа №1 по дисциплине "Информационная безопасность"

---

## Стек технологий

* **Язык и платформа:** Java 21, Spring Boot 4.2.0
* **Безопасность:** Spring Security, JJWT (0.13.0), BCrypt
* **Работа с БД:** Spring Data JPA / Hibernate ORM, PostgreSQL 16
* **Валидация:** Jakarta Bean Validation
* **Сборка и тестирование:** Maven, JUnit 5
* **CI/CD и Security-сканеры:** GitHub Actions, SpotBugs + Find Security Bugs, GitHub CodeQL, OWASP Dependency-Check, Aqua Trivy

---

## Запуск проекта локально

### 1. Подготовка переменных окружения
Создайте файл `.env` в корне проекта на основе шаблона `.env.example` (файл `.env` исключён из Git через `.gitignore`):

```properties
POSTGRES_DB=infsec_db
POSTGRES_USER=infsec_user
POSTGRES_PASSWORD=your_strong_password
POSTGRES_HOST=localhost
POSTGRES_PORT=5432
JWT_SECRET=<base64_256bit_secret>
JWT_EXPIRATION_MS=3600000
```

Сгенерировать надёжный 256-битный секрет для `JWT_SECRET` можно командой:
```bash
openssl rand -base64 32
```

### 2. Запуск PostgreSQL и приложения
```bash
./mvnw spring-boot:run
```
Приложение будет доступно по адресу `http://localhost:8080`.

---

## Описание API и примеры вызова

### Эндпоинты

| Метод | URL | Доступ | Описание |
|---|---|---|---|
| `POST` | `/auth/register` | Публичный | Регистрация нового пользователя (роль `ROLE_USER`) и выдача JWT |
| `POST` | `/auth/login` | Публичный | Аутентификация пользователя по логину и паролю, выдача JWT |
| `GET` | `/api/data` | Требуется JWT | Получение списка записей (поддерживает необязательный поиск `?query=...`) |
| `POST` | `/api/data` | Требуется JWT | Создание новой записи от имени текущего пользователя |
| `DELETE` | `/api/data/{id}` | Требуется JWT | Удаление записи (доступно только автору записи или `ROLE_ADMIN`) |

### Примеры тестирования через `curl`

**1. Проверка, что доступ к защищённому эндпоинту без токена запрещён (`401 Unauthorized`):**
```bash
curl -i http://localhost:8080/api/data
```
Ожидаемый ответ:
```json
{"status":401,"error":"Unauthorized: valid JWT token is required"}
```

**2. Регистрация пользователя (`201 Created`):**
```bash
curl -X POST http://localhost:8080/auth/register \
  -H "Content-Type: application/json" \
  -d '{"username": "alice", "password": "StrongPassword123"}'
```

**3. Аутентификация и получение JWT (`200 OK`):**
```bash
curl -X POST http://localhost:8080/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username": "alice", "password": "StrongPassword123"}'
```
Ответ:
```json
{
  "message": "Login successful",
  "username": "alice",
  "role": "ROLE_USER",
  "token": "<JWT_TOKEN>"
}
```

**4. Создание записи с JWT (`201 Created`):**
```bash
TOKEN="<JWT_TOKEN>"

curl -X POST http://localhost:8080/api/data \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"title": "Test note", "content": "<script>alert(1)</script>"}'
```

**5. Получение данных с JWT (`200 OK`) — проверка экранирования XSS:**
```bash
curl -H "Authorization: Bearer $TOKEN" \
  "http://localhost:8080/api/data?query=Test"
```
Ответ:
```json
[
  {
    "id": 1,
    "title": "Test note",
    "content": "&lt;script&gt;alert(1)&lt;/script&gt;",
    "author": "alice",
    "createdAt": "2026-12-17T12:00:00Z"
  }
]
```

**6. Удаление записи (`204 No Content` для владельца/админа, `403 Forbidden` для чужого пользователя):**
```bash
curl -i -X DELETE http://localhost:8080/api/data/1 \
  -H "Authorization: Bearer $TOKEN"
```

---

## Реализованные меры защиты

### 1. Защита от SQL-инъекций (OWASP A03:2021 — Injection)
* Для взаимодействия с PostgreSQL используется **Spring Data JPA / Hibernate ORM** (`UserRepository`, `DataItemRepository`).
* Все запросы к базе данных выполняются через Spring Data derived query methods (`findByUsername`, `existsByUsername`, `findAllByOrderByCreatedAtDesc`, `findByTitleContainingIgnoreCaseOrderByCreatedAtDesc`, `findWithAuthorById`), которые под капотом формируют параметризованные SQL-запросы (`PreparedStatement`).
* Ручная конкатенация пользовательского ввода в SQL/JPQL-строках полностью отсутствует.

### 2. Защита от XSS (OWASP A03:2021 — Injection)
* В методе `DataItemService.toResponse(...)` все возвращаемые пользовательские поля (`title`, `content`, `author.username`) принудительно экранируются встроенным механизмом Spring `HtmlUtils.htmlEscape(...)`.
* Потенциально опасные символы (`<`, `>`, `"`, `'`, `&`) преобразуются в безопасные HTML-сущности (`&lt;`, `&gt;` и т.д.).
* Дополнительно входные DTO (`AuthRequest`, `DataItemRequest`) валидируются аннотациями `@NotBlank` и `@Size`.

### 3. Защита от Broken Authentication (OWASP A07:2021)
* **Хэширование паролей:** в `SecurityConfig` настроен `BCryptPasswordEncoder`. Пароли никогда не хранятся в открытом виде — в БД записывается только salted BCrypt-хэш (`AuthService`).
* **JWT-аутентификация (`JwtService`, `JwtAuthenticationFilter`):**
  * После успешного входа/регистрации выдаётся JWT-токен, подписанный алгоритмом HMAC-SHA (`Keys.hmacShaKeyFor`) с 256-битным секретным ключом `JWT_SECRET` и ограниченным сроком действия (`exp`, по умолчанию 1 час).
  * В `Payload` токена содержатся `sub` (`username`), `role`, `iat` и `exp`.
  * Фильтр `JwtAuthenticationFilter` (наследник `OncePerRequestFilter`) перехватывает каждый запрос, извлекает токен из заголовка `Authorization: Bearer <token>`, проверяет криптографическую подпись и срок действия через `JwtService.parseClaims(token)` и помещает объект аутентификации в `SecurityContextHolder`.
  * При невалидном, подделанном или просроченном токене контекст очищается и возвращается `401 Unauthorized`.
* **Stateless-архитектура:** в `SecurityConfig` включён режим `SessionCreationPolicy.STATELESS`, серверные сессии и cookies не используются; автоконфигурация дефолтного пользователя в памяти (`UserDetailsServiceAutoConfiguration`) отключена.
* **Защита от перебора/раскрытия учётных данных:** при ошибке входа возвращается единое сообщение `"Invalid username or password"` без уточнения, существует ли логин.

### 4. Защита от Broken Access Control (OWASP A01:2021) и утечки данных
* Маршруты `/api/**` закрыты требованием `.authenticated()`.
* В эндпоинте `DELETE /api/data/{id}` реализована проверка прав владения (защита от IDOR / BOLA): удалить запись может только её автор или пользователь с ролью `ROLE_ADMIN`, иначе возвращается `403 Forbidden`.
* `GlobalExceptionHandler` возвращает структурированный JSON (`ErrorResponse`) без раскрытия stack trace и внутренних деталей сервера.
* Чувствительные параметры (`POSTGRES_PASSWORD`, `JWT_SECRET`) вынесены в переменные окружения и не хранятся в коде; `spring.jpa.open-in-view` отключён.

---

## CI/CD Security Pipeline (SAST & SCA)

В файле `.github/workflows/ci.yml` настроен автоматический пайплайн безопасности, который запускается при каждом `push` в ветку `main`, создании `pull_request` в `main`, а также вручную (`workflow_dispatch`).

Пайплайн разделён на **5 параллельных job'ов**:
1. **`build-and-test`** — поднимает тестовый контейнер `postgres:16-alpine` и запускает тесты (`./mvnw test`).
2. **`sast-spotbugs` (SAST)** — компилирует проект и запускает `SpotBugs` с плагином `Find Security Bugs` (`./mvnw compile spotbugs:check`), сохраняет отчёт `target/spotbugs.xml` в артефакты и формирует Summary.
3. **`sast-codeql` (SAST)** — выполняет анализ кода с помощью GitHub CodeQL (`queries: security-extended`, `build-mode: manual`), отправляет результаты во вкладку **Security → Code scanning**, сохраняет `java.sarif` в артефакты и формирует Summary.
4. **`sca-dependency-check` (SCA)** — проверяет сторонние Maven-зависимости на известные уязвимости (NVD / CISA KEV) через `OWASP Dependency-Check`, кеширует базу NVD, загружает `dependency-check-report.json` в артефакты и формирует Summary.
5. **`sca-trivy` (SCA)** — разрешает граф Maven-зависимостей и запускает `Trivy` (`v0.77.0`, `exit-code: '1'` для `CRITICAL,HIGH` с доступным исправлением), сохраняет `trivy-report.json` в артефакты и формирует Summary.

### Результаты проверок SAST и SCA

По результатам запуска CI/CD pipeline:
* **SAST (SpotBugs + Find Security Bugs):** найдено **0** проблем (`Issues found: 0`).
* **SAST (CodeQL):** найдено **1** оповещение (`Alerts found: 1`) — правило `java/spring-disabled-csrf-protection` в `SecurityConfig.java`. Оно было проанализировано и классифицировано как **False Positive**, так как приложение является полностью stateless REST API (`SessionCreationPolicy.STATELESS`), не использует cookies для аутентификации и принимает JWT исключительно через заголовок `Authorization: Bearer`.
* **SCA (OWASP Dependency-Check):** просканирована **51** зависимость, найдено **0** известных уязвимостей (`Known vulnerabilities found: 0`).
* **SCA (Trivy):** найдено **0** критических/высоких уязвимостей с фиксом, **0** утечек секретов и **0** ошибок конфигурации.

#### Скриншот сводки отчётов из раздела Actions:

![SAST and SCA Summary Report](docs/screenshots/actions-summary.png)

* **Ссылка на последний успешный запуск pipeline:** [CI/CD Security Pipeline Run](https://github.com/3epa/infsec-lab1/actions)
