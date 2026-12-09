# Документация разработчика: Дашборд компаний и ролевое управление (`:features:companies`)

Данный документ описывает архитектуру, ролевую модель, навигацию, REST API-контракты и UX-правила функциональности **дашборда мониторинга и управления компаниями (`companies-dashboard`)** в **CONTROL** (Kotlin Multiplatform: Android & Kotlin/Wasm).

---

## 1. Архитектурный обзор и границы модулей

Функциональность дашборда выделена в самостоятельный фича-модуль **`:features:companies`** (подключён в [settings.gradle.kts](../settings.gradle.kts) и [shared/build.gradle.kts](../shared/build.gradle.kts)) по схеме Clean Architecture + MVVM без зависимостей на другие `:features:*` модули.

```mermaid
flowchart LR
    Shared[":shared / :webApp\n(AppNavHost, CompanyEntryRoute,\nAppScaffold, VendorRouteGuard)"]
    Companies[":features:companies\n(Dashboard, Create/Edit/Freeze/Unfreeze)"]
    Users[":features:users\n(max_employees, EMPLOYEE_LIMIT_REACHED)"]
    Devices[":features:devices\n(DeviceStatus.WARNING)"]
    CoreUI[":core:ui\n(CalendarDateCodec, TimezoneCatalog,\nAmberDatePickerDialog, ObserveScreenVisibility)"]
    CoreAccess[":core:access\n(GlobalPermission, GlobalPermissionRequirement,\ncanOpenCompaniesDashboard)"]
    CoreNetwork[":core:network\n(SafeRequest, /vendor/ 403 isolation)"]

    Shared --> Companies
    Shared --> Users
    Shared --> Devices
    Companies --> CoreUI
    Companies --> CoreAccess
    Companies --> CoreNetwork
    Users --> CoreUI
    Users --> CoreAccess
    Users --> CoreNetwork
    Devices --> CoreUI
    Devices --> CoreAccess
    Devices --> CoreNetwork
```

Общие кросс-фичевые примитивы вынесены в `:core:ui`, чтобы `:features:companies`, `:features:users` и `:features:devices` не дублировали код и не зависели друг от друга.

---

## 2. Изменения в базовых модулях (`:core:network`, `:core:access`, `:core:ui`)

### 2.1. Изоляция `403` на `/vendor/`-маршрутах в `:core:network`

В [SafeRequest.kt](../core/network/src/commonMain/kotlin/studio/acmenra/control/core/network/client/SafeRequest.kt) добавлено регулярное выражение `VENDOR_ENDPOINT_REGEX = Regex("^(?:.*?/api/v\\d+)?/vendor(?:/.*)?$")`:
- При разборе `403` для любых `/vendor/...`-запросов (например, `/api/v1/vendor/companies/dashboard`, `/api/v1/vendor/companies/{companyId}`, `/api/v1/vendor/companies/{companyId}/freeze`) `parseErrorDetails` не извлекает `companyId` ни из сегмента пути `companies/([^/]+)`, ни из поля `company_id` в JSON-теле.
- Благодаря этому `AccessInvalidationCoordinator` всегда обрабатывает такой `403` как **глобальную** инвалидацию (`accessManager.refreshGlobalContext(force = true)`), не сбрасывая текущий активный тенант.

### 2.2. Гранулярные глобальные права и подрядчики в `:core:access`

В [Permission.kt](../core/access/src/commonMain/kotlin/studio/acmenra/control/core/access/domain/model/Permission.kt) устаревшее право `COMPANIES_MANAGE` удалено и заменено на три отдельных права:

| Право (`GlobalPermission`) | Назначение | Входит в `COMPANY_DASHBOARD_PERMISSIONS` |
| :--- | :--- | :---: |
| `COMPANIES_MONITOR` | Просмотр дашборда и переход в доступные компании (вендор/подрядчик) | Да |
| `COMPANIES_CREATE` | Создание новых компаний (`POST /api/v1/vendor/companies`) | Да |
| `COMPANIES_UPDATE` | Изменение параметров компаний (`PATCH /api/v1/vendor/companies/{id}`) | Да |
| `COMPANIES_FREEZE` | Заморозка/разморозка компаний и право `allow_billing_override` у `SupportGrant` | Да |
| `GLOBAL_USERS_MANAGE` | Управление пользователями платформы (`GlobalUsersRoute`) | Нет |

Ключевые обновления в моделях и домене `:core:access`:
- **`GlobalUserContext`** ([AccessModels.kt](../core/access/src/commonMain/kotlin/studio/acmenra/control/core/access/domain/model/AccessModels.kt)):
  - `canOpenCompaniesDashboard`: `canBrowseAllCompanies || globalPermissions.any { it in GlobalPermission.COMPANY_DASHBOARD_PERMISSIONS }` — разрешает открыть дашборд как вендору, так и подрядчику (`COMPANIES_MONITOR` при `canBrowseAllCompanies = false`).
  - `hasSwitchTargets`: `hasMultipleCompanies || canOpenCompaniesDashboard || (GLOBAL_USERS_MANAGE in globalPermissions && memberCompanies.isNotEmpty())` — используется в [TenantContextCoordinator.kt](../core/access/src/commonMain/kotlin/studio/acmenra/control/core/access/domain/TenantContextCoordinator.kt) для `canSwitchCompany` на экранах `Restricted` / `Error`, чтобы подрядчик с 0–1 компанией в `member_companies` всегда мог вернуться к списку компаний.
- **`AccessManager`** ([AccessManager.kt](../core/access/src/commonMain/kotlin/studio/acmenra/control/core/access/domain/AccessManager.kt)): переводит в `GlobalAccessState.Ready` при пустом `member_companies`, если установлен `canBrowseAllCompanies` или любое право из `{COMPANIES_MONITOR, COMPANIES_CREATE, COMPANIES_UPDATE, COMPANIES_FREEZE, GLOBAL_USERS_MANAGE}`.
- **`TenantAccessValidator`** ([TenantAccessValidator.kt](../core/access/src/commonMain/kotlin/studio/acmenra/control/core/access/domain/TenantAccessValidator.kt)): считает `AccessOrigin.VENDOR_GLOBAL` легитимным, если у субъекта `canBrowseAllCompanies == true` или есть любое право из `COMPANY_DASHBOARD_PERMISSIONS`.
- **`GlobalPermissionRequirement`** ([AccessState.kt](../core/access/src/commonMain/kotlin/studio/acmenra/control/core/access/domain/model/AccessState.kt)): `Single`, `AllOf`, `AnyOf` с проверкой `isSatisfiedBy(permissions)`.

### 2.3. Общие утилиты, тема и ресурсы в `:core:ui`

- **`CalendarDateCodec`** ([CalendarDateCodec.kt](../core/ui/src/commonMain/kotlin/studio/acmenra/control/core/ui/time/CalendarDateCodec.kt)): парсинг/форматирование `YYYY-MM-DD` (API) и `DD.MM.YYYY` (UI), вычисление `todayIn(timezone, instant)`, `daysUntil`, `toUtcEpochMillis`, валидация `validateEditableDate` (возвращает `CalendarDateValidationResult`).
- **`TimezoneCatalog`** ([TimezoneCatalog.kt](../core/ui/src/commonMain/kotlin/studio/acmenra/control/core/ui/time/TimezoneCatalog.kt)) и **`TimezoneDatabaseInit`** (`androidMain` / `wasmJsMain`): единый каталог IANA-зон с поиском по идентификатору и смещению (`UTC+3`, `+3`, `+03:00`), выбором зоны устройства по умолчанию (fallback — `Europe/Moscow`). На `wasmJs` база зон подключается через `npm("@js-joda/timezone", "2.3.0")` в [core/ui/build.gradle.kts](../core/ui/build.gradle.kts).
- **`AmberDatePickerDialog`**: общий диалог выбора `LocalDate` (`showModeToggle = false`).
- **`ObserveScreenVisibility`** ([ObserveScreenVisibility.kt](../core/ui/src/commonMain/kotlin/studio/acmenra/control/core/ui/components/ObserveScreenVisibility.kt)): `LifecycleResumeEffect` на Android и `visibilitychange` / `focus` / `blur` на WasmJS.
- **Токены и иконки** ([AmberTheme.kt](../core/ui/src/commonMain/kotlin/studio/acmenra/control/core/ui/theme/AmberTheme.kt)):
  - `AmberDimens.CompaniesDialogMaxWidth = 520.dp`, `CompaniesFilterStatusWidth = 196.dp`, `CompaniesCardMinHeight = 148.dp`, `CompaniesZeroCountAlpha = 0.55f`.
  - `AmberBreakpoints.CompaniesTopActionCompact = 600.dp`, `CompaniesTwoColumnMinWidth = 640.dp`, `CompaniesThreeColumnMinWidth = 1040.dp`.
  - Векторные ресурсы: `ic_check`, `ic_ac_unit`, `ic_wb_sunny`, `ic_badge`.

---

## 3. Навигация, гварды и `CompanyEntryRoute` (`:shared`, `:webApp`)

### 3.1. Разделение `canBrowseAll` и `canOpenCompaniesDashboard`

| Компонент | Логика |
| :--- | :--- |
| [TenantAccessResolver.kt](../shared/src/commonMain/kotlin/studio/acmenra/control/navigation/TenantAccessResolver.kt) | `canBrowseAll` возвращает `userContext.canBrowseAllCompanies`; `canOpenCompaniesDashboard` возвращает `userContext.canOpenCompaniesDashboard`; `hasAccess` пропускает в `TenantRouteGuard` при `canBrowseAllCompanies \|\| canOpenCompaniesDashboard \|\| memberCompanies.any { it.id == companyId }` (фактическую проверку доступа к компании подрядчика выполняет сервер в `/companies/{companyId}/access`). |
| [VendorRouteGuard.kt](../shared/src/commonMain/kotlin/studio/acmenra/control/navigation/VendorRouteGuard.kt) | Принимает `GlobalPermissionRequirement`. По умолчанию для дашборда — `AnyOf(COMPANY_DASHBOARD_PERMISSIONS)`, для `GlobalUsersRoute` — `Single(GLOBAL_USERS_MANAGE)`. |
| [AppNavigationItem.kt](../shared/src/commonMain/kotlin/studio/acmenra/control/navigation/AppNavigationItem.kt) | `CompaniesDashboard` защищён `AnyOf(COMPANY_DASHBOARD_PERMISSIONS)`, `GlobalUsers` — `Single(GLOBAL_USERS_MANAGE)`. |
| [AppScaffoldUiState.kt](../shared/src/commonMain/kotlin/studio/acmenra/control/navigation/AppScaffoldUiState.kt) | `isOnVendorDashboard` и `canSwitch` опираются на `canOpenCompaniesDashboard`, благодаря чему подрядчик всегда видит переключатель компаний и пункт «Компании». |
| [DesktopCompanySelector](../shared/src/commonMain/kotlin/studio/acmenra/control/navigation/components/CompanySwitcher.kt) и [CompanySelectionDialog](../shared/src/commonMain/kotlin/studio/acmenra/control/navigation/components/CompanySelectionDialog.kt) | Используют параметр `canOpenCompaniesDashboard` для показа пункта возврата на дашборд. |

### 3.2. Единая точка входа `CompanyEntryRoute` и хэши браузера

Чтобы клик по карточке компании, вход через `CompanySwitcher` и стартовое открытие приложения не упирались в отсутствие `EVENTS_READ`, введён маршрут **`CompanyEntryRoute(val companyId: String? = null)`** ([AppRoute.kt](../shared/src/commonMain/kotlin/studio/acmenra/control/navigation/AppRoute.kt)):

1. При `SessionState.Authenticated` без явного hash-маршрута ([App.kt](../shared/src/commonMain/kotlin/studio/acmenra/control/App.kt) и [AppNavHost.kt](../shared/src/commonMain/kotlin/studio/acmenra/control/navigation/AppNavHost.kt)), при клике по карточке компании и при выборе компании в `AppScaffold` вызывается `CompanyEntryRoute`.
2. `CompanyEntryRoute` оборачивается в `TenantRouteGuard(requestedCompanyId = route.cleanCompanyId, requirement = null, ...)`.
   - Если `member_companies` пуст и компания не задана — `TenantGuardDecision` перенаправляет на `CompaniesDashboardRoute` (при `canOpenCompaniesDashboard`) либо `GlobalUsersRoute` (при `GLOBAL_USERS_MANAGE`).
   - Если компания заморожена (`CompanyFrozen`) или доступ к ней отклонён сервером (`TenantAccessDenied`), `TenantRouteGuard` отображает соответствующий экран с активной кнопкой выбора компании.
   - После получения `AuthorizedTenantContext` функция `resolveCompanyEntryRoute` ([NavigationActions.kt](../shared/src/commonMain/kotlin/studio/acmenra/control/navigation/NavigationActions.kt)) выбирает первую доступную вкладку и заменяет `CompanyEntryRoute` (`popUpTo<CompanyEntryRoute> { inclusive = true }`):
     `EVENTS_READ` $\to$ `EventsRoute` $\to$ `DEVICES_READ` $\to$ `DevicesRoute` $\to$ `USERS_READ` $\to$ `CompanyUsersRoute` $\to$ иначе `NoPermissionsScreen` с кнопкой смены компании.
3. **WasmJS Browser History** ([Main.kt](../webApp/src/webMain/kotlin/studio/acmenra/control/Main.kt)):
   - `CompanyEntryRoute` возвращает текущий `window.location.hash`, не перезаписывая адресную строку до завершения редиректа в целевую вкладку.
   - `CompaniesDashboardRoute` отображается как `#companies_dashboard`; при старте/логине поддерживаются все три варианта хэша (`#companies`, `#companies-dashboard`, `#companies_dashboard` через `isCompaniesDashboardHash`).
   - `DevicesRoute` сериализуется через `DevicesQueryRouteCodec.encodeHash`.

---

## 4. Модуль `:features:companies` — домен, данные, polling и диалоги

### 4.1. Приоритетная лестница, цвета и фильтры ([CompaniesDashboardEngine.kt](../features/companies/src/commonMain/kotlin/studio/acmenra/control/feature/companies/domain/model/CompaniesDashboardEngine.kt))

Для каждой компании вычисляется локальная дата `today = CalendarDateCodec.todayIn(company.businessTimezone, snapshot.serverTime)`.
- `isDateExpired = company.expiresAt != null && company.expiresAt < today` (`expiresAt == today` ещё считается действующим сроком).
- `isBillingExpired = company.isBillingExpired || isDateExpired`.
- `hasBillingAlert = isBillingExpired || (company.status == RESTRICTED && company.restriction?.type == RestrictionType.BILLING_DEBT)`.
- `isManuallyFrozenNonBilling = company.status == RESTRICTED && !hasBillingAlert`.
- `isExpiringSoon = daysRemaining in 0 until 7` (`EXPIRING_SOON_DAYS_EXCLUSIVE = 7`).

Порядок приоритета (строго сверху вниз) и палитра `AmberTheme` ([CompaniesDashboardScreen.kt](../features/companies/src/commonMain/kotlin/studio/acmenra/control/feature/companies/presentation/CompaniesDashboardScreen.kt)):

| Приоритет | Группа (`CompanyPriorityLevel`) | Условие | Контейнер карточки | Контент |
| :---: | :--- | :--- | :--- | :--- |
| 0 | `CRITICAL` | `errorCount > 0` | `errorContainer` | `onErrorContainer` |
| 1 | `EXPIRED` | `hasBillingAlert` | `errorContainer` | `onErrorContainer` |
| 2 | `WARNING` | `warningCount > 0` | `primaryContainer` | `onPrimaryContainer` |
| 3 | `UNKNOWN` | `unknownCount > 0` | `primaryContainer` | `onPrimaryContainer` |
| 4 | `EXPIRING_SOON` | `isExpiringSoon` ($0..6$ дн.) | `primaryContainer` | `onPrimaryContainer` |
| 5 | `NORMAL` | `status != RESTRICTED` | `surfaceContainerHigh` | `onSurface` |
| 6 | `INACTIVE` | Ручная заморозка без условий 0–4 | `surfaceContainerLow` + рамка `outlineVariant` | `onSurfaceVariant` |

Правила карточки и фильтрации:
- **Внутригрупповая сортировка**: больше проблемных устройств по профилю группы $\to$ более ранняя `expiresAt` (`null` в конце) $\to$ `name.lowercase()` $\to$ `id`.
- **Бейдж «Заморожена»**: показывается всегда при `status == RESTRICTED`, даже если карточка окрашена по более высокому приоритету (`CRITICAL` / `EXPIRING_SOON`).
- **Срок на карточке**: `Истёк: DD.MM.YYYY` — только при `isDateExpired == true`; иначе `до: DD.MM.YYYY` или `Бессрочно`.
- **Счётчики** (`× ERROR`, `⚠ WARNING`, `? UNKNOWN`, `✓ ONLINE_OK`, `👤 active/max`): некликабельные индикаторы; нулевые счётчики устройств приглушены через `LocalContentColor.current.copy(alpha = 0.55f)`.
- **Кнопка действия на карточке**:
  - при `COMPANIES_UPDATE` — карандаш (`EditCompanyDialog`);
  - при `!COMPANIES_UPDATE && COMPANIES_FREEZE` — снежинка (`FreezeCompanyDialog`) для активной компании или солнышко (`UnfreezeConfirmDialog`) для замороженной;
  - при одном `COMPANIES_MONITOR` — кнопка отсутствует.
- **Фильтр «Статус» (`CompanyDashboardStatusFilter`)** работает локально по наличию признака (компания с `ERROR > 0` и сроком через 3 дня попадает и в `CRITICAL`, и в `EXPIRING_SOON`): `EXPIRED` фильтрует `hasBillingAlert`, `INACTIVE` — `isManuallyFrozenNonBilling`.
- **Сетка и TopAppBar**: `LazyVerticalGrid` адаптируется `3` ($\ge 1040\text{dp}$) $\to$ `2` ($\ge 640\text{dp}$) $\to$ `1` ($< 640\text{dp}$) колонок; в `ProvideTopBar` кнопка обновления видна всегда, кнопка `+ Создать` / `+` — только при `COMPANIES_CREATE`.

### 4.2. Polling, защита от гонок и синхронизация ([CompaniesDashboardViewModel.kt](../features/companies/src/commonMain/kotlin/studio/acmenra/control/feature/companies/presentation/CompaniesDashboardViewModel.kt))

- **Периодический опрос**: интервал `10_000 ms` (`DEFAULT_POLL_INTERVAL_MS`), активен только при `isScreenVisible && !hasOpenDialog && canViewDashboard && !stopPollingOn403`.
- **Гонки**: раздельные счётчики `loadGeneration`, `pollGeneration`, `mutationSequence` гарантируют, что более ранний ответ polling не перезапишет результат ручной загрузки или более новой мутации.
- **Ошибки и права**: при `403 PermissionDenied` polling немедленно останавливается; сетевые ошибки фонового опроса дедуплицируются по ключу `Notice`; потеря прав в `ObserveGlobalAccessUseCase` автоматически закрывает недоступные модальные диалоги.
- **Синхронизация**: после любой успешной мутации обновляется локальный снимок, сбрасывается `ETag` в `CompaniesRepositoryImpl`, фоново вызывается `RefreshGlobalAccessUseCase(force = true)`, а если изменённая компания сейчас открыта в `TenantContextCoordinator` — также `RefreshTenantUseCase(force = true)`.

### 4.3. Диалоги и оркестрация `PATCH` / `/freeze` / `/unfreeze` ([CompaniesDialogs.kt](../features/companies/src/commonMain/kotlin/studio/acmenra/control/feature/companies/presentation/CompaniesDialogs.kt))

- **`CreateCompanyDialog` (`COMPANIES_CREATE`)**: название, `businessTimezone`, email + ФИО + опциональная должность ответственного администратора, лимит сотрудников ($\ge 1$), тумблер «Бессрочно» (по умолчанию выкл.) + дата ($\ge$ сегодня в выбранной `businessTimezone`). Переключатель «Активна» отсутствует. Каждая открытая форма использует свежий `Uuid`-ключ `Idempotency-Key`; при `409 ACCOUNT_FROZEN` ошибка отображается на поле email.
- **`EditCompanyDialog` (`COMPANIES_UPDATE`)**: редактирует название, `businessTimezone`, `maxEmployees` ($\ge 1$, допустимо ниже `activeEmployeesCount`), срок действия (неизменённая дата в прошлом допускается только без попытки активировать компанию).
  - При наличии `COMPANIES_FREEZE` отображается переключатель «Активна»: выключение раскрывает выбор причины (`MAINTENANCE`, `ADMIN_BLOCKED`, `BILLING_DEBT`, `TERMS_VIOLATION`) + обязательный `reason` + опциональные `untilAt` и `supportContact`.
  - Включение «Активна» при просроченной дате (`isDateExpired`) блокируется, пока дата не продлена на $\ge$ сегодня или не включено «Бессрочно».
  - **Порядок сохранения**: сначала `PATCH` (если изменились параметры компании), затем `/freeze` или `/unfreeze` — причём `/unfreeze` **не вызывается**, если исходно просрочка `isDateExpired` была снята самим `PATCH` (сервер снимает `BILLING_DEBT` автоматически). Если `PATCH` успешен, а `/freeze`/`/unfreeze` упал, параметры карточки в снимке и `initial*`-значения в диалоге обновляются, а ошибка остаётся в диалоге.
- **`FreezeCompanyDialog` / `UnfreezeConfirmDialog` (сценарий `!COMPANIES_UPDATE && COMPANIES_FREEZE`)**: если дата компании истекла (`isDateExpired == true`), `UnfreezeConfirmDialog` сразу блокирует разморозку с подсказкой о необходимости продлить срок через `COMPANIES_UPDATE`.

---

## 5. Синхронные изменения в `:features:devices` и `:features:users`

- **`:features:devices`**:
  - В [DeviceModels.kt](../features/devices/src/commonMain/kotlin/studio/acmenra/control/feature/devices/domain/model/DeviceModels.kt) добавлен `DeviceStatus.WARNING(1)` (`ERROR(0)`, `WARNING(1)`, `UNKNOWN(2)`, `ONLINE_OK(3)`).
  - [DevicesDtoMapper.kt](../features/devices/src/commonMain/kotlin/studio/acmenra/control/feature/devices/data/mapper/DevicesDtoMapper.kt), [DevicesListFilterAndSort.kt](../features/devices/src/commonMain/kotlin/studio/acmenra/control/feature/devices/domain/model/DevicesListFilterAndSort.kt) и [DevicesScreen.kt](../features/devices/src/commonMain/kotlin/studio/acmenra/control/feature/devices/presentation/DevicesScreen.kt) поддерживают `WARNING` (`primaryContainer` / `onPrimaryContainer` / `ic_warning`), а жизненный цикл переключён на `ObserveScreenVisibility` из `:core:ui`.
- **`:features:users`**:
  - В [UsersDto.kt](../features/users/src/commonMain/kotlin/studio/acmenra/control/feature/users/data/model/UsersDto.kt) добавлены `active_employees_count` и `max_employees` в `CompanyUsersResponseDto`, `GlobalMembershipDto` и `VendorCompanyPickerDto` (+ `business_timezone`).
  - В [UsersRequestsAndErrors.kt](../features/users/src/commonMain/kotlin/studio/acmenra/control/feature/users/domain/model/UsersRequestsAndErrors.kt) добавлен код `UsersErrorCode.EMPLOYEE_LIMIT_REACHED` (`409`).
  - В `CompanyUsersScreen` выводится индикатор `active/max` и баннер лимита; при `active >= max` блокируются добавление нового сотрудника, `Возобновить` (`SUSPENDED`) и продление `EXPIRED`-членства, но остаются разрешены правка метаданных/прав и `transfer-email` (баланс 0). Аналогичные проверки действуют в `GlobalUsersViewModel`.
  - В `GlobalUsersViewModel` и `UsersSharedComponents` право для `allow_billing_override` заменено на `GlobalPermission.COMPANIES_FREEZE`.

---

## 6. Серверный REST API-контракт (дельта к RFC v2.3.2)

Все маршруты реализованы в [KtorCompaniesRemoteDataSource.kt](../features/companies/src/commonMain/kotlin/studio/acmenra/control/feature/companies/data/datasource/KtorCompaniesRemoteDataSource.kt) и [CompaniesDto.kt](../features/companies/src/commonMain/kotlin/studio/acmenra/control/feature/companies/data/model/CompaniesDto.kt).

| Метод и путь | Право доступа | Заголовки | Назначение |
| :--- | :--- | :--- | :--- |
| `GET /api/v1/vendor/companies/dashboard` | Любое из `COMPANY_DASHBOARD_PERMISSIONS` | `If-None-Match` $\leftrightarrow$ `ETag` | Полный снимок доступных субъекту компаний (`200` / `304 Not Modified`) |
| `POST /api/v1/vendor/companies` | `COMPANIES_CREATE` | `Idempotency-Key` | Создание активной компании + привязка/создание первого бессрочного администратора (все 13 `TenantPermission`) |
| `PATCH /api/v1/vendor/companies/{company_id}` | `COMPANIES_UPDATE` | — | Изменение `name`, `business_timezone`, `max_employees`, `expires_at` / `clear_expires_at` + автоснятие `BILLING_DEBT` при продлении срока |
| `POST /api/v1/vendor/companies/{company_id}/freeze` | `COMPANIES_FREEZE` | — | Ручная заморозка (`type`, `reason`, опциональные `until_at`, `support_contact`) |
| `POST /api/v1/vendor/companies/{company_id}/unfreeze` | `COMPANIES_FREEZE` | — | Ручная разморозка (отклоняется с `409 STATE_CONFLICT`, если срок компании истёк) |

### Основные JSON-схемы (`snake_case`)

<details>
<summary>Схема ответа <code>GET /api/v1/vendor/companies/dashboard</code></summary>

```json
{
  "server_time": "2026-12-09T09:00:00Z",
  "companies": [
    {
      "id": "comp_5",
      "name": "ЗИМ-Строй",
      "business_timezone": "Europe/Moscow",
      "status": "ACTIVE",
      "restriction": null,
      "is_billing_expired": false,
      "expires_at": "2030-12-12",
      "active_employees_count": 20,
      "max_employees": 30,
      "devices_summary": {
        "error_count": 2,
        "warning_count": 1,
        "unknown_count": 3,
        "online_ok_count": 4
      }
    }
  ]
}
```
</details>

<details>
<summary>Схемы запросов мутаций (<code>POST</code>, <code>PATCH</code>, <code>freeze</code>)</summary>

```json
// POST /api/v1/vendor/companies
{
  "name": "ООО Вектор",
  "business_timezone": "Europe/Moscow",
  "max_employees": 30,
  "expires_at": "2027-12-08",
  "responsible_email": "lead@vector.ru",
  "responsible_full_name": "Иванов Иван Иванович",
  "responsible_position": "Руководитель ИТ"
}

// PATCH /api/v1/vendor/companies/{company_id}
{
  "name": "ООО Вектор-Склад",
  "business_timezone": "Europe/Moscow",
  "max_employees": 15,
  "expires_at": null,
  "clear_expires_at": true
}

// POST /api/v1/vendor/companies/{company_id}/freeze
{
  "type": "ADMIN_BLOCKED",
  "reason": "Плановая проверка доступа",
  "until_at": "2026-12-20T23:59:59Z",
  "support_contact": "vendor@control.studio"
}
```
</details>

Коды ошибок, обрабатываемые клиентом (`CompaniesErrorCode` / `UsersErrorCode`):
- `403 PERMISSION_DENIED` (на `/vendor/...` запускает глобальный `RefreshGlobalAccessUseCase`, не ломая тенант)
- `404 COMPANY_NOT_FOUND`
- `409 ACCOUNT_FROZEN` (при создании компании на глобально замороженный email ответственного), `STATE_CONFLICT`, `EMPLOYEE_LIMIT_REACHED`, `IDEMPOTENCY_REQUEST_IN_PROGRESS`
- `422 VALIDATION_ERROR` (с массивом `invalid_fields`), `IDEMPOTENCY_KEY_PAYLOAD_MISMATCH`
- `423 RESOURCE_LOCKED`, `429 RATE_LIMITED`

---

## 7. DI, Mock-окружение, сборка и тестирование

### 7.1. DI и автономные моки

- В [AppModule.kt](../shared/src/commonMain/kotlin/studio/acmenra/control/di/AppModule.kt) `createAppModule` принимает параметр `useMockCompanies: Boolean = false`, переключающий `companiesModule` $\leftrightarrow$ `companiesMockEnvironmentModule` (в продакшене `appModule` использует `false`).
- В [MockCompaniesDataStore.kt](../features/companies/src/commonMain/kotlin/studio/acmenra/control/feature/companies/data/datasource/MockCompaniesDataStore.kt) предзагружен набор `comp_1`..`comp_6`, согласованный по ID/лимитам/часовым поясам с `MockUsersDataStore` (без кросс-зависимостей между модулями), просроченная компания `comp_4` (`BILLING_DEBT`) и тестовые замороженные email (`frozen@amber.ru`, `oleg.frozen@amber.ru`) для проверки `409 ACCOUNT_FROZEN`.

### 7.2. Команды проверки и сборки

```bash
# Кодстайл во всех модулях (ktlint_official)
./gradlew ktlintCheck

# Все unit- и браузерные WasmJS-тесты + Android lint
./gradlew check

# Выборочная проверка затронутых модулей
./gradlew :core:network:check :core:access:check :core:ui:check \
          :features:devices:check :features:users:check :features:companies:check :shared:check

# Целевые артефакты Android и Web (WasmJS)
./gradlew :androidApp:assembleDebug :webApp:wasmJsBrowserProductionWebpack
```

> [!WARNING]
> При написании unit-тестов для `CompaniesDashboardViewModel` (и других `ViewModel` с бесконечным polling-циклом в `viewModelScope`) **нельзя** вызывать `advanceUntilIdle()` под `runTest` — планировщик корутин зациклится на тиках опроса. Используйте `runCurrent()`, `advanceTimeBy(pollIntervalMs); runCurrent()` и обязательно вызывайте `viewModel.onScreenVisibilityChanged(false)` + `viewModelStore.clear()` в блоке `finally`.
