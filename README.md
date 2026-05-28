# CodeBattle

Платформа для соревновательного программирования в реальном времени. Два игрока получают одну задачу, таймер и редактор кода - побеждает тот, кто решит первым.

## Стек

- **Backend**: Java 17, Spring Boot 3.4.5
- **БД**: PostgreSQL + Flyway (миграции V1-V5) + Spring Data JPA
- **Безопасность**: Spring Security, BCrypt, роли USER / ADMIN
- **Реалтайм**: WebSocket (STOMP over SockJS)
- **Выполнение кода**: Docker (изолированный контейнер)
- **Frontend**: Thymeleaf + Tailwind CSS
- **API**: REST + Swagger UI + интеграция с Codeforces API
- **Тесты**: JUnit 5 + Mockito (54 теста)

## Возможности

- Регистрация и вход, два уровня доступа (пользователь и администратор)
- Создание лобби с инвайт-кодом, выбор задачи и лимита времени
- Арена: редактор кода, запуск на примере, отправка на все тест-кейсы
- Таймер синхронизирован с сервером, результаты приходят через WebSocket
- Таблица лидеров, рейтинг и статистика побед
- Подсказки задач с Codeforces при создании (кешируются на 1 час)
- Админ-панель: управление задачами и пользователями, активные сессии

## Запуск

### Через Docker (рекомендуется)

**Требования**: Docker, Docker Compose

1. Собрать образ для sandbox-выполнения кода:
```bash
docker build -t codebattle-runner:latest ./docker/runner
```

2. Запустить всё одной командой:
```bash
docker-compose up --build
```

Приложение запустится на `http://localhost:8080`.
Flyway автоматически применит миграции и создаст все таблицы.
При первом старте создаётся администратор: `admin` / `admin`.

### Локально (без Docker)

**Требования**: JDK 17+, PostgreSQL, Docker (для выполнения кода)

1. Создать базу данных:
```sql
CREATE DATABASE "CodeBattle";
```

2. Собрать Docker-образ для запуска кода:
```bash
docker build -t codebattle-runner:latest ./docker/runner
```

3. Задать переменные окружения (или оставить дефолты `postgres`/`postgres`):
```bash
export DB_URL=jdbc:postgresql://localhost:5432/CodeBattle
export DB_USERNAME=postgres
export DB_PASSWORD=your_password
```

4. Запустить:
```bash
./gradlew bootRun
```

## API

Swagger UI: `http://localhost:8080/swagger-ui.html`

| Метод | URL | Описание |
|-------|-----|----------|
| GET | `/api/leaderboard` | Топ-10 игроков по рейтингу |
| GET | `/api/tasks` | Список задач |
| GET | `/api/tasks/{id}` | Задача по ID |
| GET | `/api/tasks/search?difficulty=EASY&title=...` | Поиск задач |
| GET | `/api/codeforces/problems?difficulty=MEDIUM` | Задачи с Codeforces |

Также в корне проекта: `codebattle-api.http` (IDEA) и `codebattle.postman_collection.json` (Postman).
