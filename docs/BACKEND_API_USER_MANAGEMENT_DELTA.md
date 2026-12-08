# Backend API Specification — Дельта `manage-users` (к RFC v2.3.2)

**Назначение:** Спецификация новых серверных эндпоинтов, изменений в существующих ответах и JSON-схем DTO/ошибок для реализации на бэкенде (Rust) под клиент CONTROL KMP (`:features:users`, `:core:access`).
**Базовый контракт:** RFC v2.3.2 (Final Contract Freeze). Все пути приведены относительно базового API URL.

---

## 1. Общие правила протокола

### 1.1. Аутентификация, кодировка и типы данных
- Все маршруты требуют валидной bearer-сессии. Сервер является единственным источником истины по правам и состоянию аккаунта/компании.
- Сегменты пути `{company_id}`, `{user_id}`, `{grant_id}` передаются клиентом через `encodeURLPathPart()`.
- Все JSON-поля — `snake_case`.
- Форматы дат и времени:
  - **Срок членства (`expires_at` в `CreateCompanyMember`, `UpdateCompanyMember`, `InitialMembership`, `CreateGlobalMembership`)**: строка `YYYY-MM-DD` (включительно до конца суток в `business_timezone` компании) либо `null`. Вычисление факта истечения (`is_expired`, `effective_state`) выполняет сервер по `business_timezone`.
  - **Timestamps (`created_at`, `last_login_at`, `granted_at`, `occurred_at`, `restricted_at`, `until_at`, а также `expires_at` у `SupportGrant`)**: строка ISO-8601 UTC (например `2026-12-31T23:59:00Z`) либо `null`.
- Бессрочный `SupportGrant`: сервер обязан возвращать **`"expires_at": null` и явный ключ `"remaining_ttl_sec": null`** (отсутствие ключа `remaining_ttl_sec` трактуется клиентом Fail-Closed как `0L` — истёкший грант).

### 1.2. Идемпотентность (`POST`) и пустые ответы (`DELETE`)
- Заголовок `Idempotency-Key` обязателен (или поддерживается) для неидемпотентных `POST`-операций:
  - `POST /api/v1/companies/{company_id}/users`
  - `POST /api/v1/companies/{company_id}/users/{user_id}/transfer-email`
  - `POST /api/v1/vendor/users`
  - `POST /api/v1/vendor/users/{user_id}/resend-credentials`
  - `POST /api/v1/vendor/users/{user_id}/memberships`
  - `POST /api/v1/vendor/users/{user_id}/memberships/{company_id}/transfer-email`
  - `POST /api/v1/vendor/users/{user_id}/support-grants`
- Повтор с тем же ключом и тем же payload возвращает сохранённый ответ (желательно с `X-Idempotency-Replayed: true`), с другим payload — `422 IDEMPOTENCY_KEY_PAYLOAD_MISMATCH`, в процессе выполнения — `409 IDEMPOTENCY_REQUEST_IN_PROGRESS` (при неопределённом исходе — `409 IDEMPOTENCY_OUTCOME_UNKNOWN`).
- Все `DELETE`-эндпоинты возвращают **`204 No Content`** с пустым телом.

### 1.3. Формат ошибок
Клиент парсит как `error`, так и `error_code`:
```json
{
  "error": "PRIVILEGE_ESCALATION",
  "error_code": "PRIVILEGE_ESCALATION",
  "message": "Cannot grant permissions you do not possess",
  "invalid_fields": []
}
```
Для ответа `403 ACCOUNT_FROZEN` рекомендуется также включать объект `restriction` (см. п. 2.4).

---

## 2. Изменения в существующих контрактах RFC v2.3.2 (`:core:access` и справочники)

### 2.1. `GET /api/v1/auth/context`
- Пользователь с `GLOBAL_USERS_MANAGE` должен успешно получать контекст даже при `member_companies: []` и `can_browse_all_companies: false` (клиент переходит в `GlobalAccessState.Ready` и открывает экран `All users`).

### 2.2. `GET /api/v1/vendor/companies` (допуск для `GLOBAL_USERS_MANAGE`)
- В связи с разделением `COMPANIES_MANAGE` на три отдельных глобальных права (`COMPANIES_CREATE`, `COMPANIES_UPDATE`, `COMPANIES_FREEZE`), эндпоинт должен быть доступен при наличии любого из прав `COMPANIES_MONITOR`, `COMPANIES_CREATE`, `COMPANIES_UPDATE`, `COMPANIES_FREEZE`, а также **`GlobalPermission.GLOBAL_USERS_MANAGE`**, чтобы селектор компаний в форме создания аккаунта, добавления членства и выдачи `SupportGrant` работал без выдачи лишних прав на мониторинг/управление компаниями.
- Клиент вызывает с параметрами:
  `GET /api/v1/vendor/companies?status=ALL&sort=NAME_ASC&limit=100` (плюс опциональный `search`).
- При ответе `403 PERMISSION_DENIED` на этот запрос клиент не сбрасывает глобальную сессию и безопасно деградирует к `member_companies` из `GET /api/v1/auth/context` (однако `403 ACCOUNT_FROZEN` по-прежнему блокирует сессию).
- Ответ (`VendorCompaniesResponse`):
```json
{
  "items": [
    {
      "id": "comp_1",
      "name": "Амбер Логистика",
      "status": "ACTIVE"
    }
  ]
}
```

### 2.3. `GET /api/v1/companies/{company_id}/access` (бессрочные гранты)
- В `support_grant` при бессрочном гранте:
  - `"expires_at": null`
  - `"remaining_ttl_sec": null` (ключ должен присутствовать явно).

### 2.4. `RestrictionType` и тело ошибки `403 ACCOUNT_FROZEN`
- Enum `RestrictionType` расширяется значениями `SECURITY_COMPROMISE` и `OTHER`:
  - Для **заморозки компании**: `BILLING_DEBT`, `MAINTENANCE`, `ADMIN_BLOCKED`, `TERMS_VIOLATION`, `SECURITY_COMPROMISE`, `OTHER`.
  - Для **глобальной заморозки аккаунта**: `ADMIN_BLOCKED`, `TERMS_VIOLATION`, `SECURITY_COMPROMISE`, `OTHER`.
- При `403 ACCOUNT_FROZEN`:
```json
{
  "error": "ACCOUNT_FROZEN",
  "error_code": "ACCOUNT_FROZEN",
  "message": "Account is frozen",
  "restriction": {
    "type": "SECURITY_COMPROMISE",
    "reason": "Подозрение на компрометацию учётной записи",
    "restricted_at": "2026-12-04T10:00:00Z",
    "until_at": null,
    "support_contact": "security@control.studio"
  }
}
```

---

## 3. Справочник Enum и разрешений

| Enum | Допустимые значения |
|---|---|
| `GlobalPermission` | `COMPANIES_MONITOR`, `COMPANIES_CREATE`, `COMPANIES_UPDATE`, `COMPANIES_FREEZE`, `GLOBAL_USERS_MANAGE` *(три права `COMPANIES_CREATE` / `COMPANIES_UPDATE` / `COMPANIES_FREEZE` заменяют устаревшее `COMPANIES_MANAGE`)* |
| `TenantPermission` | `EVENTS_READ`, `EVENTS_REVIEW`, `DEVICES_READ`, `DEVICES_CREATE`, `DEVICES_UPDATE`, `DEVICES_DELETE`, `REPORTS_READ`, `REPORTS_EXPORT`, `DICTIONARIES_READ`, `DICTIONARIES_MANAGE`, `AUDIT_READ`, `USERS_READ`, `USERS_MANAGE` |
| `SupportPermission` | `DEVICE_DIAGNOSTICS`, `DEVICE_RESTART`, `TOKEN_ROTATE` |
| `SupportMode` | `READ_ONLY_SUPPORT`, `ENGINEERING_SUPPORT` |
| `SupportGrantStatus` | `ACTIVE`, `EXPIRED`, `REVOKED` |
| `AccessOrigin` | `DIRECT_MEMBERSHIP`, `VENDOR_GLOBAL`, `SUPPORT_GRANT` |
| `CompanyStatus` | `ACTIVE`, `RESTRICTED` |
| `AccountStatus` | `ACTIVE`, `FROZEN` |
| `MembershipManualState` | `ACTIVE`, `SUSPENDED` |
| `DerivedMembershipState` | `ACTIVE`, `SUSPENDED`, `EXPIRED` |
| `MembershipCreationOutcome` | `CREATED_NEW`, `ATTACHED_EXISTING` |
| `RestrictionType` | `BILLING_DEBT`, `MAINTENANCE`, `ADMIN_BLOCKED`, `TERMS_VIOLATION`, `SECURITY_COMPROMISE`, `OTHER` |

### Матрица зависимостей `TenantPermission` (сервер обязан валидировать / нормализовать)
- `EVENTS_REVIEW` → требует `EVENTS_READ`
- `DEVICES_CREATE` / `DEVICES_UPDATE` / `DEVICES_DELETE` → требуют `DEVICES_READ`
- `REPORTS_EXPORT` → требует `REPORTS_READ` и `EVENTS_READ`
- `DICTIONARIES_MANAGE` → требует `DICTIONARIES_READ`
- `USERS_MANAGE` → требует `USERS_READ`

---

## 4. Эндпоинты управления в рамках компании (Tenant Scope)

### 4.1. `GET /api/v1/companies/{company_id}/users`
- **Права:** `TenantPermission.USERS_READ` (или вендорный доступ, если разрешён по политике компании).
- **Описание:** Возвращает полный список участников компании, `business_timezone` и активные `SupportGrant` этой компании.
- **Response `200 OK` (`CompanyUsersResponseDto`):**
```json
{
  "company_id": "comp_1",
  "business_timezone": "Europe/Moscow",
  "members": [
    {
      "user_id": "usr_admin_1",
      "email": "ivanov@amber.ru",
      "full_name": "Иван Иванов",
      "position": "Директор по безопасности",
      "account_status": "ACTIVE",
      "last_login_at": "2026-12-03T14:20:00Z",
      "manual_state": "ACTIVE",
      "effective_state": "ACTIVE",
      "is_expired": false,
      "expires_at": null,
      "tenant_permissions": [
        "EVENTS_READ", "EVENTS_REVIEW",
        "DEVICES_READ", "DEVICES_CREATE", "DEVICES_UPDATE", "DEVICES_DELETE",
        "REPORTS_READ", "REPORTS_EXPORT",
        "DICTIONARIES_READ", "DICTIONARIES_MANAGE",
        "AUDIT_READ", "USERS_READ", "USERS_MANAGE"
      ],
      "active_origins": ["DIRECT_MEMBERSHIP"],
      "permission_sources": {
        "USERS_READ": ["DIRECT_MEMBERSHIP"],
        "USERS_MANAGE": ["DIRECT_MEMBERSHIP"]
      }
    }
  ],
  "active_support_grants": [
    {
      "grant_id": "grant_1",
      "user_id": "usr_engineer",
      "email": "support.eng@control.studio",
      "mode": "ENGINEERING_SUPPORT",
      "support_permissions": ["DEVICE_DIAGNOSTICS", "DEVICE_RESTART", "TOKEN_ROTATE"],
      "ticket_reference": "SUP-1042",
      "allow_billing_override": false,
      "granted_by_user_id": "usr_vendor",
      "granted_by_email": "root@control.studio",
      "granted_at": "2026-12-03T10:00:00Z",
      "expires_at": null,
      "remaining_ttl_sec": null
    }
  ]
}
```
> Примечание: в `permission_sources` ключи могут быть строками из `TenantPermission`, `SupportPermission` и `GlobalPermission`. `expires_at` в `members[]` — `LocalDate` (`YYYY-MM-DD`) или `null`; `expires_at` в `active_support_grants[]` — ISO-8601 UTC или `null`.

### 4.2. `POST /api/v1/companies/{company_id}/users`
- **Права:** `TenantPermission.USERS_MANAGE`.
- **Headers:** `Idempotency-Key: <uuid>`.
- **Описание:** Создаёт новый аккаунт и добавляет членство в компании (`CREATED_NEW`) либо прикрепляет существующий активный аккаунт по нормализованному email (`ATTACHED_EXISTING`).
- **Request (`CreateCompanyMemberRequestDto`):**
```json
{
  "email": "novikov@amber.ru",
  "full_name": "Дмитрий Новиков",
  "position": "Оператор смены",
  "expires_at": "2026-12-31",
  "tenant_permissions": ["EVENTS_READ", "EVENTS_REVIEW", "DEVICES_READ"]
}
```
- **Response `200 OK` / `201 Created` (`CompanyMemberMutationResponseDto`):**
```json
{
  "outcome": "CREATED_NEW",
  "member": { /* CompanyMemberDto */ }
}
```
- **Ошибки:**
  - `403 PRIVILEGE_ESCALATION` — попытка выдать `TenantPermission`, отсутствующее у актёра.
  - `403 ACCOUNT_FROZEN` / `409 ACCOUNT_FROZEN` — существующий аккаунт глобально заморожен.
  - `409 ALREADY_IN_COMPANY` — у пользователя уже есть членство в этой компании.
  - `422 VALIDATION_ERROR` — невалидный email, пустое `full_name`, некорректный `expires_at` или нарушение зависимостей прав.

### 4.3. `PATCH /api/v1/companies/{company_id}/users/{user_id}`
- **Права:** `TenantPermission.USERS_MANAGE`.
- **Описание:** Частичное обновление членства. Переданные `null` поля не меняются (кроме сброса срока через `clear_expires_at: true`).
- **Request (`UpdateCompanyMemberRequestDto`):**
```json
{
  "full_name": "Дмитрий Новиков",
  "position": "Старший оператор",
  "expires_at": null,
  "clear_expires_at": true,
  "tenant_permissions": ["EVENTS_READ", "DEVICES_READ"]
}
```
- **Response `200 OK`:** `CompanyMemberDto`.
- **Ограничения и ошибки:**
  - **Самомодификация (`actor == user_id`):** разрешено менять **только** `full_name` и `position`. Если переданы `tenant_permissions != null`, `expires_at != null` или `clear_expires_at == true` → **`403 SELF_MODIFICATION_FORBIDDEN`**.
  - **Срок в прошлом при редактировании:** `expires_at` интерпретируется как включительная календарная дата (`YYYY-MM-DD`, истекает в `00:00` следующего дня в `business_timezone` компании). Если членство **уже истекло**, обновление `full_name`, `position` или `tenant_permissions` с неизменённой датой `expires_at` (либо без передачи нового `expires_at` / при `expires_at == null` без `clear_expires_at: true`) **должно разрешаться** без требования продлевать срок. Новая/изменённая дата раньше сегодняшнего дня в `business_timezone` отклоняется с `422 VALIDATION_ERROR`.
  - **Последний администратор:** если обновление снимает `USERS_MANAGE` или ограничивает срок (`expires_at != null`) у последнего активного, незамороженного, бессрочного администратора компании → **`409 STATE_CONFLICT`**.
  - `403 PRIVILEGE_ESCALATION` — попытка выдать право сверх прав актёра (при редактировании уже выданные целевому пользователю права вне прав актёра и их базовые пререквизиты могут сохраняться).

### 4.4. `POST /api/v1/companies/{company_id}/users/{user_id}/transfer-email`
- **Права:** `TenantPermission.USERS_MANAGE`.
- **Headers:** `Idempotency-Key: <uuid>`.
- **Описание:** Атомарно переносит членство (включая `full_name`, `position`, `expires_at`, `tenant_permissions`, `manual_state`) на `target_email` (создаёт аккаунт, если email новый, или прикрепляет существующий активный аккаунт).
- **Request (`TransferMembershipRequestDto`):**
```json
{
  "target_email": "new.owner@amber.ru"
}
```
- **Response `200 OK`:** `CompanyMemberDto` (для нового целевого аккаунта).
- **Инварианты и ошибки:**
  - Для себя (`actor == user_id`) → `403 SELF_MODIFICATION_FORBIDDEN`.
  - Передача **приостановленного** членства (`manual_state == SUSPENDED`) **запрещена** → **`409 STATE_CONFLICT`** (исходное членство не активируется и не изменяется).
  - Должен поддерживаться атомарный перенос **последнего активного бессрочного администратора** на активный `target_email` (даже если `last_login_at == null` у получателя), при ошибке предусловий исходное членство не изменяется.
  - Целевой аккаунт глобально заморожен → `403` / `409 ACCOUNT_FROZEN`.
  - У целевого аккаунта уже есть членство в компании → `409 ALREADY_IN_COMPANY`.
  - `target_email` (после `trim().lowercase()`) совпадает с текущим email пользователя → `422 VALIDATION_ERROR`.

### 4.5. `POST /api/v1/companies/{company_id}/users/{user_id}/suspend` и `/resume`
- **Права:** `TenantPermission.USERS_MANAGE`.
- **Body:** пустое тело.
- **Response `200 OK`:** `CompanyMemberDto` (обновлённые `manual_state` и `effective_state`).
- **Ограничения и ошибки:**
  - Не отзывает `SUPPORT_GRANT` или `VENDOR_GLOBAL` у того же пользователя.
  - `suspend` для собственного членства (`actor == user_id`) → `403 SELF_MODIFICATION_FORBIDDEN`.
  - `suspend` последнего активного бессрочного администратора компании → `409 STATE_CONFLICT`.

### 4.6. `DELETE /api/v1/companies/{company_id}/users/{user_id}`
- **Права:** `TenantPermission.USERS_MANAGE`.
- **Response:** **`204 No Content`** (пустое тело).
- **Ограничения и ошибки:**
  - Не отзывает `SUPPORT_GRANT` или `VENDOR_GLOBAL`.
  - Удаление собственного членства (`actor == user_id`) → `403 SELF_MODIFICATION_FORBIDDEN`.
  - Удаление последнего активного бессрочного администратора компании → `409 STATE_CONFLICT`.

### 4.7. `GET /api/v1/companies/{company_id}/users/{user_id}/history`
- **Права:** **оба** права `TenantPermission.USERS_READ` **и** `TenantPermission.AUDIT_READ`.
- **Query:** `limit` (по умолчанию `50`, `1..100`), `cursor` (опционально).
- **Описание:** Возвращает только события управления данным `{user_id}` в рамках `{company_id}` (без утечки общего аудита компании).
- **Response `200 OK` (`UserHistoryPageResponseDto`):**
```json
{
  "items": [
    {
      "event_id": "hist_1",
      "occurred_at": "2026-12-01T12:00:00Z",
      "action": "MEMBERSHIP_CREATED",
      "actor_user_id": "usr_admin_1",
      "actor_email": "ivanov@amber.ru",
      "company_id": "comp_1",
      "company_name": "Амбер Логистика",
      "target_user_id": "usr_pending",
      "summary": "Создано членство пользователя в компании",
      "changed_fields": {
        "role": "OPERATOR",
        "expires_at": "2026-12-31"
      }
    }
  ],
  "next_cursor": null,
  "has_more": false
}
```

---

## 5. Эндпоинты глобального управления (Vendor Scope)

Все маршруты ниже требуют `GlobalPermission.GLOBAL_USERS_MANAGE` (дополнительные ограничения для `allow_billing_override` указаны отдельно).

### 5.1. `GET /api/v1/vendor/users`
- **Query параметры:**
  - `search` — опциональная строка поиска по `email`, `admin_note`, локальным `full_name` членств и `company_name`.
  - `account_status`: `ALL` (default) | `ACTIVE` | `FROZEN`
  - `first_login`: `ALL` (default) | `PENDING` (`last_login_at IS NULL`) | `LOGGED_IN` (`last_login_at IS NOT NULL`)
  - `scope`: `ALL` (default) | `GLOBAL_ADMIN` (`global_permissions` не пуст) | `NO_COMPANIES` (0 членств) | `HAS_SUPPORT_GRANT` (есть активный `SupportGrant`)
  - `sort`: `EMAIL_ASC` (default) | `CREATED_DESC` | `LAST_LOGIN_DESC` (с nulls-last и детерминированным tie-breaker по `user_id`)
  - `limit`: `1..100` (по умолчанию `50`)
  - `cursor`: непрозрачный HMAC-курсор (аналогично `GET /api/v1/vendor/companies` в RFC v2.3.2; при несовпадении фильтров/подписи/TTL → `422 INVALID_PAGINATION_CURSOR`).
- **Response `200 OK` (`GlobalUsersPageResponseDto`):**
```json
{
  "items": [
    {
      "user_id": "usr_vendor",
      "email": "root@control.studio",
      "account_status": "ACTIVE",
      "last_login_at": "2026-12-04T08:00:00Z",
      "global_permissions": ["COMPANIES_MONITOR", "COMPANIES_CREATE", "COMPANIES_UPDATE", "COMPANIES_FREEZE", "GLOBAL_USERS_MANAGE"],
      "admin_note": "Платформенный администратор",
      "created_at": "2026-12-01T09:00:00Z",
      "membership_count": 2,
      "company_names_summary": ["Амбер Логистика", "Северная Кухня"],
      "has_active_support_grant": false
    }
  ],
  "next_cursor": "eyJ...",
  "has_more": true
}
```

### 5.2. `GET /api/v1/vendor/users/{user_id}`
- **Response `200 OK` (`UserAccountDto`):**
```json
{
  "user_id": "usr_engineer",
  "email": "support.eng@control.studio",
  "account_status": "ACTIVE",
  "admin_note": "Инженер L2 техподдержки",
  "global_permissions": ["COMPANIES_MONITOR"],
  "created_at": "2026-04-20T09:15:00Z",
  "last_login_at": "2026-12-04T07:30:00Z",
  "restriction": null,
  "memberships": [
    {
      "company_id": "comp_1",
      "company_name": "Амбер Логистика",
      "company_status": "ACTIVE",
      "full_name": "Иван Инженер",
      "position": "L2",
      "manual_state": "ACTIVE",
      "effective_state": "ACTIVE",
      "is_expired": false,
      "expires_at": null,
      "business_timezone": "Europe/Moscow",
      "tenant_permissions": ["EVENTS_READ", "DEVICES_READ"]
    }
  ],
  "support_grants": [
    {
      "grant_id": "grant_1",
      "company_id": "comp_1",
      "company_name": "Амбер Логистика",
      "status": "ACTIVE",
      "mode": "ENGINEERING_SUPPORT",
      "support_permissions": ["DEVICE_DIAGNOSTICS", "DEVICE_RESTART", "TOKEN_ROTATE"],
      "ticket_reference": "SUP-1042",
      "allow_billing_override": false,
      "granted_by_user_id": "usr_vendor",
      "granted_at": "2026-12-03T10:00:00Z",
      "expires_at": null,
      "remaining_ttl_sec": null
    }
  ]
}
```
> При `account_status == "FROZEN"` поле `restriction` заполняется объектом `AccessRestrictionDto`. При отсутствии `{user_id}` возвращается **`404 USER_NOT_FOUND`**.

### 5.3. `POST /api/v1/vendor/users`
- **Headers:** `Idempotency-Key: <uuid>`.
- **Описание:** Создаёт новый глобальный аккаунт (дублирование существующего нормализованного email запрещено → `409 STATE_CONFLICT` или `409 ALREADY_IN_COMPANY`), опционально с атомарным начальным членством `initial_membership`.
- **Anti-escalation `GlobalPermission`:** субъект может выдать только те `GlobalPermission`, которыми обладает сам; попытка выдать отсутствующее у актёра глобальное право → **`403 PRIVILEGE_ESCALATION`**. Для `initial_membership` с `GLOBAL_USERS_MANAGE` доступны любые из 13 `TenantPermission` (независимо от личного членства актёра в компании) при соблюдении матрицы зависимостей (`422 VALIDATION_ERROR`).
- **Request (`CreateGlobalUserRequestDto`):**
```json
{
  "email": "new.admin@control.studio",
  "admin_note": "Новый администратор",
  "global_permissions": ["COMPANIES_MONITOR", "COMPANIES_UPDATE"],
  "initial_membership": {
    "company_id": "comp_1",
    "full_name": "Алексей Петров",
    "position": "Куратор",
    "expires_at": null,
    "tenant_permissions": ["USERS_READ", "EVENTS_READ", "DEVICES_READ", "REPORTS_READ", "DICTIONARIES_READ"]
  }
}
```
(`initial_membership` может быть `null`).
- **Response `200 OK` / `201 Created`:** `UserAccountDto`.

### 5.4. `PATCH /api/v1/vendor/users/{user_id}`
- **Request (`UpdateGlobalUserRequestDto`):**
```json
{
  "admin_note": "Обновлённая заметка",
  "global_permissions": ["COMPANIES_MONITOR", "GLOBAL_USERS_MANAGE"]
}
```
- **Response `200 OK`:** `UserAccountDto`.
- **Ограничения:**
  - **Anti-escalation `GlobalPermission`:** субъект вправе выдавать и отзывать только те `GlobalPermission`, которыми владеет сам; попытка добавить или снять отсутствующее у актёра право (присутствующее/отсутствующее у цели) → **`403 PRIVILEGE_ESCALATION`** (при редактировании прочих полей такие права цели сохраняются без изменений).
  - Снятие `GLOBAL_USERS_MANAGE` с собственного аккаунта (`actor == user_id`) → `403 SELF_MODIFICATION_FORBIDDEN`.
  - Снятие `GLOBAL_USERS_MANAGE` с последнего активного глобального администратора → `409 STATE_CONFLICT`.

### 5.5. `POST /api/v1/vendor/users/{user_id}/resend-credentials`
- **Headers:** `Idempotency-Key: <uuid>`.
- **Body:** пустое тело.
- **Условия:** Доступно **только** если `last_login_at == null` и аккаунт не `FROZEN` (при нарушении → `409 STATE_CONFLICT` / `409 ACCOUNT_FROZEN`). При срабатывании cooldown → `429 RATE_LIMITED`.
- **Response:** `200 OK` или `204 No Content`.

### 5.6. `POST /api/v1/vendor/users/{user_id}/freeze` и `/unfreeze`
- **`freeze` Request (`FreezeAccountRequestDto`):**
```json
{
  "type": "SECURITY_COMPROMISE",
  "reason": "Компрометация токена",
  "until_at": "2026-12-10T00:00:00Z",
  "support_contact": "security@control.studio"
}
```
  - Допустимые `type`: `ADMIN_BLOCKED`, `TERMS_VIOLATION`, `SECURITY_COMPROMISE`, `OTHER`.
  - `reason` обязателен и не пуст (`422 VALIDATION_ERROR`).
  - `until_at` (ISO-8601 UTC) и `support_contact` — опциональны (`null`).
  - Запрещена самоблокировка (`actor == user_id` → `403 SELF_MODIFICATION_FORBIDDEN`) и блокировка последнего активного глобального администратора (`409 STATE_CONFLICT`). При этом глобальная заморозка **единственного администратора компании** (например, при `SECURITY_COMPROMISE`) **разрешена** и имеет приоритет.
  - Эффект: выставляет `account_status = FROZEN`, отзывает активные refresh-токены и сессии пользователя, блокирует все источники доступа (`DIRECT_MEMBERSHIP`, `VENDOR_GLOBAL`, `SUPPORT_GRANT`) без удаления записей.
  - Мутации для `FROZEN`-аккаунта: добавление нового членства (`POST`), передача членства **на** замороженный аккаунт (`transfer-email`) и `resend-credentials` отклоняются (`403`/`409 ACCOUNT_FROZEN`), тогда как управление уже существующими членствами (`suspend`, `DELETE`, `PATCH`) остаётся допустимым с соблюдением общих инвариантов.
- **`unfreeze`:** пустое тело, переводит аккаунт в `ACTIVE`, очищает `restriction`.
- **Response `200 OK` (оба метода):** `UserAccountDto`.

### 5.7. `GET /api/v1/vendor/users/{user_id}/history`
- **Query:** `limit` (`1..100`, по умолчанию `50`), `cursor` (опционально).
- **Response `200 OK`:** `UserHistoryPageResponseDto`.

### 5.8. Управление членствами пользователя в vendor-режиме
| Метод и путь | Request | Response | Примечания |
|---|---|---|---|
| `POST /api/v1/vendor/users/{user_id}/memberships` | `CreateGlobalMembershipRequestDto` (`company_id`, `full_name`, `position?`, `expires_at?`, `tenant_permissions`) + `Idempotency-Key` | `200/201` `GlobalMembershipDto` | Проверка `ACCOUNT_FROZEN`, `ALREADY_IN_COMPANY`, зависимостей прав |
| `PATCH /api/v1/vendor/users/{user_id}/memberships/{company_id}` | `UpdateCompanyMemberRequestDto` | `200` `GlobalMembershipDto` | Неизменённый просроченный `expires_at` допустим; защита последнего админа (`409 STATE_CONFLICT`) |
| `POST /api/v1/vendor/users/{user_id}/memberships/{company_id}/transfer-email` | `TransferMembershipRequestDto` + `Idempotency-Key` | `200` `GlobalMembershipDto` | Запрещён для `SUSPENDED` (`409 STATE_CONFLICT`); атомарный перенос, включая последнего админа |
| `POST /api/v1/vendor/users/{user_id}/memberships/{company_id}/suspend` | пустое тело | `200` `GlobalMembershipDto` | Защита последнего админа компании (`409 STATE_CONFLICT`) |
| `POST /api/v1/vendor/users/{user_id}/memberships/{company_id}/resume` | пустое тело | `200` `GlobalMembershipDto` | — |
| `DELETE /api/v1/vendor/users/{user_id}/memberships/{company_id}` | — | `204 No Content` | Защита последнего админа компании (`409 STATE_CONFLICT`) |

### 5.9. Управление `SupportGrant` в vendor-режиме
- **Инварианты:**
  - Максимум **один активный `SupportGrant`** на пару `(user_id, company_id)` — при попытке создать второй → **`409 SUPPORT_GRANT_ALREADY_EXISTS`**.
  - Права `support_permissions` и `mode` соответствуют RFC v2.3.2 (`READ_ONLY_SUPPORT` / `ENGINEERING_SUPPORT`; минимум одно право).
  - Устанавливать или изменять **`allow_billing_override = true` может только субъект с `GlobalPermission.COMPANIES_FREEZE`** *(заменяет устаревшее `COMPANIES_MANAGE`)*. Если у вызывающего только `GLOBAL_USERS_MANAGE` без `COMPANIES_FREEZE` и передан `allow_billing_override = true` (или попытка сменить его при `PATCH`) → `403 PRIVILEGE_ESCALATION` (или `403 PERMISSION_DENIED` для legacy-совместимости).
  - Для бессрочного гранта `expires_at = null` (в ответе возвращается `"expires_at": null, "remaining_ttl_sec": null`).

- **`POST /api/v1/vendor/users/{user_id}/support-grants`** (`Idempotency-Key`):
```json
{
  "company_id": "comp_2",
  "mode": "ENGINEERING_SUPPORT",
  "support_permissions": ["DEVICE_DIAGNOSTICS", "DEVICE_RESTART"],
  "ticket_reference": "SUP-1099",
  "allow_billing_override": false,
  "expires_at": null
}
```
  - **Response `200/201`:** `GlobalSupportGrantDto`.

- **`PATCH /api/v1/vendor/users/{user_id}/support-grants/{grant_id}`**:
```json
{
  "mode": "READ_ONLY_SUPPORT",
  "support_permissions": ["DEVICE_DIAGNOSTICS"],
  "ticket_reference": "SUP-1099",
  "allow_billing_override": false,
  "expires_at": "2026-12-31T23:59:00Z",
  "clear_expires_at": false
}
```
  - Все поля в `PATCH` опциональны; `clear_expires_at: true` сбрасывает срок и делает грант бессрочным.
  - **Response `200 OK`:** `GlobalSupportGrantDto`.

- **`DELETE /api/v1/vendor/users/{user_id}/support-grants/{grant_id}`**
  - Отзывает грант (`status = REVOKED`, `revoked_at = now`).
  - **Response:** **`204 No Content`** (пустое тело).

---

## 6. Сводная матрица ошибок

| HTTP | Код (`error` / `error_code`) | Смысл | Поведение клиента |
|---|:-:|---|---|
| `403` | `PRIVILEGE_ESCALATION` | Попытка выдать право выше собственных | Показ ошибки в форме, **без** сброса сессии/экрана |
| `403` | `SELF_MODIFICATION_FORBIDDEN` | Запрещённое действие над собой | Показ ошибки в диалоге/notice, **без** сброса экрана |
| `403` | `PERMISSION_DENIED` / `COMPANY_ACCESS_DENIED` / `ACCESS_DENIED` | Недостаточно прав на эндпоинт/ресурс | Ошибка + фоновый refresh доступа |
| `403`/`409` | `ACCOUNT_FROZEN` | Аккаунт заморожен (целевой или актёр) | Сообщение в форме или глобальный экран блокировки (если актёр) |
| `404` | `USER_NOT_FOUND` / `COMPANY_NOT_FOUND` | Сущность не найдена | Сообщение об ошибке |
| `409` | `ALREADY_IN_COMPANY` | У пользователя уже есть членство | Подсказка/ошибка в форме |
| `409` | `STATE_CONFLICT` | Нарушение инварианта последнего админа или статуса | Ошибка конфликта состояния |
| `409` | `SUPPORT_GRANT_ALREADY_EXISTS` | Уже есть активный грант для `(user_id, company_id)` | Ошибка в форме `SupportGrant` |
| `409` | `IDEMPOTENCY_REQUEST_IN_PROGRESS` / `IDEMPOTENCY_OUTCOME_UNKNOWN` | Повторный запрос до завершения первого или с неопределённым исходом | Ожидание/ошибка повтора |
| `422` | `VALIDATION_ERROR` / `FILTER_INVALID` | Некорректные поля или фильтры | Ошибка валидации |
| `422` | `INVALID_PAGINATION_CURSOR` | Недействительный/чужой курсор | Сброс курсора и загрузка 1-й страницы |
| `422` | `IDEMPOTENCY_KEY_PAYLOAD_MISMATCH` | Тот же `Idempotency-Key` с другим телом | Перегенерация ключа при правке формы |
| `423` | `RESOURCE_LOCKED` | Конкурентная блокировка ресурса | Сообщение о временной блокировке |
| `429` | `RATE_LIMITED` | Сработал cooldown `resend-credentials` | Сообщение о лимите запросов |
