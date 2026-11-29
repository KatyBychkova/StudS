# StudSys — учебная платформа

Учебный проект на Java 17 и Spring Boot 3.5: PostgreSQL, Hibernate/JPA, Spring Data JPA, REST API, простой веб-интерфейс и JWT. Реализованы 15 сущностей и все 15 критериев из задания; результаты проверки и ограничения среды описаны в [VERIFICATION.md](VERIFICATION.md).

## Где находится проект

В исходном архиве две вложенные папки `StudSys-master`. Все команды ниже выполняются из внутренней папки — той, где лежат `build.gradle.kts`, `gradlew.bat` и этот README.

## Быстрый запуск

Требуются Docker Desktop с запущенным движком Linux containers и Docker Compose.

```powershell
docker compose up --build
```

- Интерфейс: [http://localhost:8080/](http://localhost:8080/).
- Swagger UI: [http://localhost:8080/swagger-ui.html](http://localhost:8080/swagger-ui.html).
- OpenAPI: [http://localhost:8080/v3/api-docs](http://localhost:8080/v3/api-docs).

Compose запускает PostgreSQL 16 и приложение с профилем `dev`. Hibernate создаёт/обновляет схему. На пустой БД `DemoDataInitializer` создаёт данные для всех 15 сущностей: 4 пользователей, профили, категорию, теги, курс, 2 модуля, 3 урока, задание, решение, запись на курс, тест с вариантами, результат и отзыв. Если пользователи уже существуют, инициализатор пропускает наполнение; существующие данные не меняются.

Демо-пароль у всех пользователей: `password`.

| Роль | Email |
|---|---|
| ADMIN | admin@studsys.local |
| TEACHER | teacher@studsys.local |
| STUDENT | student@studsys.local |
| STUDENT | maria@studsys.local |

Студент Alex уже записан на демо-курс и сдал работу. Для проверки новой записи и сдачи используйте Maria.

```powershell
docker compose down
# Следующая команда также удаляет данные демо-БД:
docker compose down -v
```

Для изменения параметров Compose скопируйте `.env.example` в `.env`. Файл `.env` исключён из Git.

## Локальный запуск без Docker

Установите JDK 17 и PostgreSQL 16 или новее. Gradle скачивается через wrapper, отдельная установка не нужна.

Создайте пользователя и БД из psql под администратором PostgreSQL:

```sql
CREATE ROLE studsys LOGIN PASSWORD 'your_password';
CREATE DATABASE studsys OWNER studsys;
```

Windows PowerShell:

```powershell
$env:DB_URL='jdbc:postgresql://localhost:5432/studsys'
$env:DB_USERNAME='studsys'
$env:DB_PASSWORD='your_password'
$env:APP_JWT_SECRET='replace-with-a-random-secret-at-least-32-bytes'
.\gradlew.bat bootRun
```

Linux/macOS:

```bash
export DB_URL=jdbc:postgresql://localhost:5432/studsys
export DB_USERNAME=studsys
export DB_PASSWORD=your_password
export APP_JWT_SECRET=replace-with-a-random-secret-at-least-32-bytes
./gradlew bootRun
```

Готовый JAR:

```powershell
.\gradlew.bat clean check bootJar
java -jar build/libs/StudSys-0.0.1-SNAPSHOT.jar
```

### Конфигурация

| Профиль/файл | Назначение |
|---|---|
| application.yml | Общие параметры; `open-in-view=false`; порт и срок жизни JWT |
| application-dev.yml | PostgreSQL, `ddl-auto=update`, учебные значения по умолчанию; демо-данные |
| application-prod.yml | PostgreSQL; URL, логин, пароль и JWT-секрет обязательны через окружение; демо-данных нет |
| src/test/resources/application-test.yml | Изолированная тестовая БД, `ddl-auto=create-drop`, пул из 3 соединений |

Переменные: `SPRING_PROFILES_ACTIVE` (по умолчанию `dev`), `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `APP_JWT_SECRET` (не менее 32 байт), `APP_JWT_ACCESS_TTL` (`PT15M`), `APP_JWT_REFRESH_TTL` (`P7D`), `SERVER_PORT` (`8080`). В prod дополнительно доступен `DDL_AUTO` (по умолчанию `update`). Пароли и подключения не зашиты в Java-код. Значения `studsys/studsys` в dev и Compose служат только для локального учебного запуска.

## Проверка через интерфейс

1. Войдите как teacher: создайте курс, модуль, урок и домашнее задание. Категория Programming уже существует в dev. Преподаватель управляет своими курсами, ADMIN — любыми.
2. Войдите как Maria: выберите курс, запишитесь и отправьте текст решения.
3. Войдите как teacher: откройте решения задания и выставьте оценку с комментарием.
4. Создайте тест в модуле, откройте его, добавьте вопрос и варианты (один правильный для SINGLE_CHOICE).
5. Студент проходит тест, видит балл и свои результаты. Для проверки готового демо-теста запишитесь на демо-курс.

Интерфейс охватывает основные учебные сценарии. Все операции редактирования/удаления и дополнительные справочники доступны в Swagger. Сначала выполните `/api/auth/login`, затем вставьте `accessToken` в кнопку **Authorize**. JWT хранится интерфейсом в памяти вкладки; после обновления страницы нужно войти повторно.

## REST API

Все `/api/**`, кроме `/api/auth/**`, требуют `Authorization: Bearer <accessToken>`. Публичная регистрация создаёт только STUDENT. TEACHER и ADMIN создаются администратором через `/api/users`; демо-учётные записи появляются в dev.

| Метод и путь | Операция |
|---|---|
| POST /api/auth/register | `{name,email,password,role?}`; role только STUDENT |
| POST /api/auth/login | `{email,password}` → accessToken и refreshToken |
| POST /api/auth/refresh | `{refreshToken}` → новая пара токенов; access token здесь не принимается |
| GET /api/users/me | Текущий пользователь |
| GET/POST /api/users | Список/создание пользователей, ADMIN |
| GET/PUT/DELETE /api/users/{id} | Чтение своего пользователя или ADMIN; изменение/удаление ADMIN |
| GET/PUT/DELETE /api/users/{id}/profile | Свой профиль или ADMIN; PUT создаёт либо обновляет |
| GET/POST /api/categories, /api/tags | Список/создание справочников |
| GET/PUT/DELETE /api/categories/{id}, /api/tags/{id} | CRUD справочников |
| GET/POST /api/courses | Список/создание курсов; фильтр `?category=Programming` |
| GET/PUT/DELETE /api/courses/{id} | CRUD курса; GET включает модули, уроки, теги |
| PUT /api/courses/{id}/tags | `{tagIds:[1,2]}`; полная замена тегов, пустой массив очищает |
| POST /api/courses/{id}/modules | Добавить модуль `{title,orderIndex}` |
| GET/PUT/DELETE /api/modules/{id} | Работа с модулем |
| POST /api/modules/{id}/lessons | Добавить урок `{title,content,videoUrl?}` |
| GET/PUT/DELETE /api/lessons/{id} | Работа с уроком |
| POST /api/enrollments | Запись `{userId,courseId}` |
| DELETE /api/enrollments?userId=3&courseId=1 | Отписка |
| GET /api/enrollments/course/{id} | Список записей на свой курс для преподавателя/ADMIN |
| GET /api/enrollments/student/{id} | Список своих курсов для студента/ADMIN |
| POST /api/assignments | Создать задание `{lessonId,title,description,dueDate?,maxScore}` |
| GET/PUT/DELETE /api/assignments/{id} | Работа с заданием; PUT `{title,description,dueDate?,maxScore}`, привязка к уроку сохраняется |
| GET /api/assignments/lesson/{id} | Задания урока |
| POST /api/assignments/{id}/submit | Сдача `{studentId,content}` |
| GET /api/assignments/{id}/submissions | Решения задания для его преподавателя/ADMIN |
| GET /api/assignments/student/{id}/submissions | Свои решения для студента/ADMIN |
| GET/DELETE /api/submissions/{id} | Чтение решения; удаление преподавателем курса/ADMIN |
| PUT /api/submissions/{id}/grade | Оценка `{score,feedback?}` |
| POST /api/quizzes | Тест `{moduleId,title,timeLimitSeconds?}` |
| GET/PUT/DELETE /api/quizzes/{id} | Тест; PUT `{title,timeLimitSeconds?}` |
| POST /api/quizzes/{id}/questions | Вопрос `{text,type}` |
| GET/PUT/DELETE /api/quizzes/questions/{id} | CRUD вопроса; PUT `{text,type}` |
| POST /api/quizzes/questions/{id}/options | Вариант `{text,correct}` |
| GET/PUT/DELETE /api/quizzes/options/{id} | CRUD варианта; PUT `{text,correct}` |
| POST /api/quizzes/{id}/attempts | Прохождение теста `{studentId,answers}` |
| GET /api/quizzes/{id}/results | Результаты теста для преподавателя курса/ADMIN |
| GET /api/quizzes/student/{id}/results | Свои результаты для студента/ADMIN |
| POST/GET /api/courses/{id}/reviews | Создать `{studentId,rating,comment?}` / прочитать отзывы |
| GET/PUT/DELETE /api/reviews/{id} | Отзыв; автор/ADMIN меняет `{rating,comment?}` и удаляет |

Пример входа в PowerShell:

```powershell
$auth = Invoke-RestMethod -Method Post -Uri http://localhost:8080/api/auth/login -ContentType application/json -Body '{"email":"student@studsys.local","password":"password"}'
$headers = @{ Authorization = "Bearer $($auth.accessToken)" }
Invoke-RestMethod http://localhost:8080/api/courses -Headers $headers
```

Пример тела прохождения теста (используйте реальные ID из GET /api/quizzes/{id}):

```json
{"studentId":3,"answers":{"1":[2],"2":[5,6]}}
```

Ключи `answers` — ID вопросов, массивы — ID выбранных вариантов. SINGLE_CHOICE принимает не больше одного ответа; MULTIPLE_CHOICE засчитывается при точном совпадении множеств. Пропущенный вопрос даёт 0. Итог — округлённый процент верных вопросов, 0–100. Чужие вопросы/варианты, null-выборы и некорректно настроенные вопросы отклоняются. Студент не получает поле `correct`. Тест требует записи на курс, повторные прохождения разрешены. `timeLimitSeconds` хранит настройку теста; таймер и принудительное ограничение времени в этом учебном варианте не реализованы.

Повторная запись на курс, повторное решение одного задания, повторный отзыв и дублирующиеся email запрещены. Сдать работу можно до дедлайна, оценка должна быть от 0 до maxScore. Нельзя уменьшить maxScore ниже уже выставленной оценки. Студент действует только от своего имени; изменять контент и оценивать может преподаватель соответствующего курса или ADMIN.

Создание возвращает 201, чтение/обновление — 200, удаление — 204. Ошибки обрабатываются централизованно: 400 (валидация/формат), 401 (нет доступа по токену/неверный вход), 403 (нет прав), 404 (нет объекта), 409 (уникальность/конфликт правил). Формат: `timestamp,status,error,message,path,fieldErrors`.

## ORM-модель и каскады

Ровно 15 JPA-сущностей; BaseEntity — mapped superclass, Role и остальные enum не считаются сущностями.

| Сущность | Связи и назначение |
|---|---|
| User | Роли STUDENT/TEACHER/ADMIN; курсы преподавателя, записи, решения, результаты и отзывы |
| Profile | OneToOne с User |
| Category | OneToMany с Course |
| Course | ManyToOne к преподавателю/категории; модули, записи, отзывы; ManyToMany с Tag |
| ModuleEntity | ManyToOne к Course; уроки; OneToOne с Quiz |
| Lesson | ManyToOne к модулю; задания |
| Enrollment | Студент—курс, дата и статус; UNIQUE(user_id,course_id) |
| Assignment | Урок, дедлайн, maxScore; решения |
| Submission | Задание—студент, текст, оценка, комментарий; UNIQUE(assignment_id,student_id) |
| Quiz | Модуль, вопросы, результаты |
| Question | Тест, SINGLE_CHOICE/MULTIPLE_CHOICE, варианты |
| AnswerOption | Вопрос, текст, признак правильности |
| QuizSubmission | Тест—студент, дата и вычисленный результат |
| CourseReview | Курс—студент, оценка 1–5; UNIQUE(course_id,student_id) |
| Tag | ManyToMany через course_tag |

Все коллекции явно LAZY. `open-in-view=false`: DTO получают данные, загруженные в сервисной транзакции. Полная структура курса использует JOIN FETCH и загрузку уроков внутри транзакции; несколько List-коллекций не загружаются одним join. Модули упорядочены по orderIndex и id. Отдельные тесты показывают LazyInitializationException вне транзакции и успешную загрузку внутри неё. У ленивых обратных OneToOne Hibernate может выполнять дополнительный запрос для определения наличия связи.

Удаление курса каскадно удаляет модули, уроки, задания, решения, тесты, варианты, результаты, записи и отзывы. Пользователи, категории и теги сохраняются. Удаление студента удаляет его профиль и учебную историю, но сохраняет контент курсов. Преподавателя с курсами и используемую категорию удалить нельзя (409). При удалении тега удаляются только строки course_tag. Результат теста рассчитывается сервером, ручное редактирование балла API не предоставляет. Операции репозиториев доступны для всех 15 сущностей.

## Тестирование и автоматизация

Без внешней БД, на H2 в режиме PostgreSQL:

```powershell
.\gradlew.bat clean check bootJar
```

`check` выполняет JUnit, интеграционные тесты с контекстом Spring, Checkstyle и проверку JaCoCo: минимум 50% инструкций. Тесты API выполняются без общей тестовой транзакции, чтобы обнаруживать ошибки lazy loading после возврата из сервисов.

Тот же набор на PostgreSQL — используйте отдельную тестовую БД: профиль test создаёт и удаляет таблицы (`create-drop`).

```powershell
$env:TEST_DB_URL='jdbc:postgresql://localhost:5432/studsys_test'
$env:TEST_DB_USERNAME='studsys_test'
$env:TEST_DB_PASSWORD='test_password'
.\gradlew.bat clean check bootJar
# Чтобы вернуться к H2:
Remove-Item Env:TEST_DB_URL, Env:TEST_DB_USERNAME, Env:TEST_DB_PASSWORD
```

Результаты:

- `build/reports/tests/test/index.html` — JUnit;
- `build/reports/jacoco/test/html/index.html` — покрытие;
- `build/reports/checkstyle/main.html` и `test.html` — проверка кода;
- `verification/` — сохранённые результаты локальной проверки.

CI `.github/workflows/ci.yml` запускает полный check и сборку JAR на H2 и PostgreSQL 16, публикует отчёты, затем проверяет Compose и собирает Docker-образ. Публичная публикация/деплой не выполняются автоматически. Для сдачи нужно разместить эту внутреннюю папку проекта в своём репозитории и отправить ссылку через форму учебной платформы.

## Архитектура

`controller` → валидируемые `dto` → транзакционный `service` → Spring Data `repository` → JPA `entity`. `mapper` формирует ответы, `error` обрабатывает исключения, `security` проверяет JWT и владельца данных, `config` содержит настройки и dev-наполнение. Статический интерфейс находится в `src/main/resources/static`; он обращается к тому же REST API и не требует Node.js для запуска. Правила Checkstyle лежат в `config/checkstyle`, сборка — в Gradle wrapper.
