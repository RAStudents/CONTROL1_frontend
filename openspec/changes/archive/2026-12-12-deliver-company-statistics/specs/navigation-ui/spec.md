## MODIFIED Requirements

### Requirement: Типобезопасная маршрутизация и синхронизация с URL Hash на Web
`AppNavHost` SHALL поддерживать маршруты `LoginRoute`, `CompaniesDashboardRoute`, `EventsRoute`, `DevicesRoute`, `CompanyUsersRoute`, `AuditRoute` (тенантные маршруты), `StatisticsRoute` с необязательной компанией и `GlobalUsersRoute`, определяя стартовый маршрут по строгому приоритету на основе `urlHash`, `GlobalAccessState` и (для тенантных маршрутов) загруженного `TenantContextState`, и синхронизируя маршруты с URL hash на Web.

#### Scenario: Выбор стартового экрана при запуске приложения
- **WHEN** `SessionManager.sessionState` равен `Authenticated`
- **THEN** `AppContent` выбирает стартовый маршрут в строгом приоритете: (1) валидный `urlHash` (`#companies_dashboard`, `#companies-dashboard`, `#companies`, `#global-users`, `#events`, `#devices`, `#company-users`, `#audit`, `#statistics`) с проверкой guard; (2) при наличии `defaultCompanyId` / `member_companies` открывается контекст компании с переходом на первую доступную по `effectiveTenantPermissions` вкладку (`EventsRoute` при `EVENTS_READ`, иначе `DevicesRoute` при `DEVICES_READ`, иначе `CompanyUsersRoute` при `USERS_READ`, иначе `AuditRoute` при `AUDIT_READ`, иначе `StatisticsRoute` при `REPORTS_READ`); (3) при пустом `member_companies` — `CompaniesDashboardRoute` при наличии любого глобального права на компании (`COMPANIES_MONITOR`, `COMPANIES_CREATE`, `COMPANIES_UPDATE`, `COMPANIES_FREEZE`) или `canBrowseAllCompanies`, иначе `GlobalUsersRoute` при `GLOBAL_USERS_MANAGE`; для неаутентифицированной сессии открывается `LoginRoute`

#### Scenario: Восстановление экрана устройств при обновлении страницы в Web
- **WHEN** пользователь обновляет страницу браузера (F5) с URL hash `#devices` (с параметрами `companyId` и опциональным `healthFilter`)
- **THEN** `AppNavHost` восстанавливает `DevicesRoute(companyId, healthFilter)` с проверкой доступа через `TenantRouteGuard`

#### Scenario: Переход на экран устройств через навигационную панель
- **WHEN** пользователь с правом `DEVICES_READ` выбирает пункт «Устройства» в навигационной панели
- **THEN** `AppNavHost` открывает `DevicesRoute(companyId)` с защитой через `TenantRouteGuard`

#### Scenario: Восстановление экрана пользователей компании при обновлении страницы в Web
- **WHEN** пользователь обновляет страницу браузера (F5) с URL hash `#company-users` (с параметрами `companyId` и опциональным `userId`)
- **THEN** `AppNavHost` восстанавливает `CompanyUsersRoute(companyId, userId)` с проверкой доступа `TenantPermission.USERS_READ` через `TenantRouteGuard`

#### Scenario: Переход на экран пользователей компании через навигационную панель
- **WHEN** пользователь с правом `USERS_READ` выбирает пункт «Пользователи компании» в навигационной панели
- **THEN** `AppNavHost` открывает `CompanyUsersRoute(companyId)` с защитой через `TenantRouteGuard`

#### Scenario: Восстановление экрана аудита при обновлении страницы в Web
- **WHEN** пользователь обновляет страницу браузера с URL hash `#audit` и аргументом `companyId`
- **THEN** приложение восстанавливает маршрут аудита указанной компании с проверкой эффективного `AUDIT_READ` до загрузки записей

#### Scenario: Восстановление статистики на Web

- **WHEN** пользователь открывает `#statistics?companyId=A` или `#statistics`
- **THEN** после проверки доступа первый маршрут выбирает компанию A при действующем REPORTS_READ, второй выбирает все разрешённые компании. Явно запрошенная недоступная компания не расширяет выборку на другие компании.

### Requirement: Открытие компании с дашборда на первую доступную вкладку
Вход с дашборда, через `CompanySwitcher` и при старте по умолчанию SHALL использовать `TenantRouteGuard`. При смене компании из аудита предпочтителен доступный `AuditRoute`. Иначе SHALL открываться первая доступная вкладка в порядке `EventsRoute` → `DevicesRoute` → `CompanyUsersRoute` → `AuditRoute` → `StatisticsRoute`. При ограничении SHALL отображаться `CompanyFrozenScreen` или `NoPermissionsScreen` с возможностью возврата на дашборд.

#### Scenario: Открытие компании, доступной подрядчику или оператору без EVENTS_READ
- **GIVEN** пользователь открывает компанию с `CompaniesDashboardRoute` либо через `CompanySwitcher` вне открытого аудита
- **WHEN** `TenantContextCoordinator` загружает права выбранной компании и обнаруживает `DEVICES_READ` без `EVENTS_READ`
- **THEN** пользователь автоматически попадает на `DevicesRoute` этой компании без экрана отказа на `EventsRoute`

#### Scenario: Открытие замороженной компании с дашборда без billing override
- **GIVEN** пользователь (включая подрядчика с `COMPANIES_MONITOR`, `can_browse_all_companies = false` и пустым `member_companies`) без `SupportGrant(allow_billing_override)` нажимает на карточку замороженной компании
- **WHEN** `TenantRouteGuard` проверяет доступ к выбранной компании
- **THEN** отображается `CompanyFrozenScreen` с доступной кнопкой переключения компании / возврата на дашборд

#### Scenario: Аудит является единственной доступной вкладкой
- **GIVEN** доступны записи аудита компании по `AUDIT_READ`, а права на «События», «Устройства» и «Сотрудники» отсутствуют
- **WHEN** приложение выбирает стартовую вкладку этой компании
- **THEN** открывается «Аудит» в контексте этой компании

#### Scenario: Переключение компании из открытого аудита
- **GIVEN** пользователь переключается на новую компанию из открытого аудита
- **WHEN** разрешены и `EVENTS_READ`, и `AUDIT_READ`
- **THEN** открывается аудит новой компании

#### Scenario: Переключение из аудита в компанию без AUDIT_READ
- **GIVEN** пользователь переключается на новую компанию из открытого аудита
- **WHEN** в новой компании отсутствует `AUDIT_READ`
- **THEN** открывается первая доступная вкладка по общему порядку или штатный экран ограничения

#### Scenario: Статистика является единственной доступной вкладкой

- **WHEN** у пользователя выбранной активной компании из прав на разделы есть только REPORTS_READ
- **THEN** при входе открывается статистика этой компании.

## ADDED Requirements

### Requirement: Два входа в статистику

Навигация SHALL предлагать статистику из компании при REPORTS_READ этой компании и из переключателя компаний при доступе к статистике хотя бы одной компании. Для каждого входа разрешённый набор компаний можно менять прямо на экране.

#### Scenario: Общий переключатель компаний на экране статистики

- **WHEN** пользователь открывает переключатель компаний в верхней панели статистики
- **THEN** доступны обычные действия навигации между компаниями. Компании в выборке меняются через фильтр внутри экрана статистики.

#### Scenario: Начальная выборка и её изменение

- **GIVEN** статистика доступна по компаниям A и B, а по C доступа нет
- **WHEN** пользователь входит из A
- **THEN** выбрана только A и можно добавить B. При входе из переключателя выбраны A и B и можно оставить одну. C отсутствует в обоих наборах фильтров.

#### Scenario: Нет прав на статистику

- **WHEN** ни одна компания не предоставляет REPORTS_READ
- **THEN** навигация скрывает вход в статистику, прямой маршрут не раскрывает данные.
