package studio.acmenra.control.core.access.domain

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import studio.acmenra.control.core.access.domain.model.GlobalAccessState
import studio.acmenra.control.core.access.domain.model.TenantContextState
import studio.acmenra.control.core.network.auth.AccessInvalidationListener
import studio.acmenra.control.core.network.auth.SessionManager
import studio.acmenra.control.core.network.auth.SessionState
import studio.acmenra.control.core.network.model.NetworkResult

class AccessInvalidationCoordinator(
    private val accessManager: AccessManager,
    private val tenantCoordinator: TenantContextCoordinator,
    private val sessionManager: SessionManager,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
) : AccessInvalidationListener {
    private val targetMutex = Mutex()
    private val inProgressTargets = mutableMapOf<String, Any>()
    private val pendingRetryTargets = mutableMapOf<String, Pair<String?, String?>>()

    private val auditChecks = mutableMapOf<Pair<String, Long>, Deferred<TenantContextState?>>()

    suspend fun beginAuditRevalidation(
        companyId: String,
        errorCode: String?,
    ): Deferred<TenantContextState?> =
        targetMutex.withLock {
            val revision = sessionManager.currentRevision()
            val key = companyId to revision
            auditChecks[key]?.takeIf { it.isActive }?.let { return@withLock it }
            val result =
                scope.async {
                    if (sessionManager.currentRevision() != revision ||
                        sessionManager.sessionState.value !is SessionState.Authenticated
                    ) {
                        return@async null
                    }
                    if (errorCode == "ACCOUNT_FROZEN") {
                        val global = accessManager.refreshGlobalContext(force = true)
                        val restricted = accessManager.globalState.value as? GlobalAccessState.Restricted.AccountFrozen
                        if (restricted != null) {
                            return@async TenantContextState.Restricted.CompanyFrozen(
                                companyId = companyId,
                                companyName = null,
                                restriction = restricted.restriction,
                                canSwitchCompany = false,
                            )
                        }
                        if (global is NetworkResult.Failure) {
                            return@async TenantContextState.Error(companyId, global.error, canSwitchCompany = false)
                        }
                    }
                    if (sessionManager.currentRevision() != revision) return@async null
                    tenantCoordinator.refreshTenant(targetCompanyId = companyId, force = true)
                }
            auditChecks[key] = result
            result.invokeOnCompletion {
                scope.launch {
                    targetMutex.withLock {
                        if (auditChecks[key] === result) auditChecks.remove(key)
                    }
                }
            }
            result
        }

    override suspend fun onAccessInvalidated(
        errorCode: String?,
        companyId: String?,
    ) {
        onAccessInvalidatedAsync(errorCode, companyId)
    }

    fun onAccessInvalidatedAsync(
        errorCode: String?,
        companyId: String?,
    ): Job =
        scope.launch {
            processInvalidation(errorCode, companyId)
        }

    suspend fun processInvalidation(
        errorCode: String?,
        companyId: String?,
    ) {
        if (errorCode in NON_INVALIDATING_403_CODES) {
            return
        }
        val targetKey = targetKey(errorCode, companyId)
        val ownerToken = Any()
        val acquired =
            targetMutex.withLock {
                if (inProgressTargets.containsKey(targetKey)) {
                    pendingRetryTargets[targetKey] = errorCode to companyId
                    false
                } else {
                    inProgressTargets[targetKey] = ownerToken
                    true
                }
            }

        if (!acquired) {
            return
        }

        try {
            var currentErrorCode = errorCode
            var currentCompanyId = companyId
            while (true) {
                executeInvalidation(currentErrorCode, currentCompanyId)

                val next =
                    targetMutex.withLock {
                        pendingRetryTargets.remove(targetKey)
                    }

                if (next != null) {
                    currentErrorCode = next.first
                    currentCompanyId = next.second
                } else {
                    break
                }
            }
        } finally {
            withContext(NonCancellable) {
                val pendingToRecover =
                    targetMutex.withLock {
                        if (inProgressTargets[targetKey] === ownerToken) {
                            inProgressTargets.remove(targetKey)
                            pendingRetryTargets.remove(targetKey)
                        } else {
                            null
                        }
                    }
                if (pendingToRecover != null) {
                    scope.launch {
                        processInvalidation(pendingToRecover.first, pendingToRecover.second)
                    }
                }
            }
        }
    }

    private suspend fun executeInvalidation(
        errorCode: String?,
        companyId: String?,
    ) {
        if (sessionManager.sessionState.value !is SessionState.Authenticated) {
            return
        }
        when {
            errorCode == "ACCOUNT_FROZEN" -> {
                accessManager.refreshGlobalContext(force = true)
            }

            companyId == null && errorCode in GLOBAL_PERMISSION_403_CODES -> {
                accessManager.refreshGlobalContext(force = true)
            }

            else -> {
                tenantCoordinator.refreshTenant(targetCompanyId = companyId, force = true)
            }
        }
    }

    private fun targetKey(
        errorCode: String?,
        companyId: String?,
    ): String {
        if (errorCode == "ACCOUNT_FROZEN" || (companyId == null && errorCode in GLOBAL_PERMISSION_403_CODES)) {
            return "global"
        }
        val activeCompanyId =
            when (val s = tenantCoordinator.tenantState.value) {
                is TenantContextState.Authorized -> s.context.companyId
                is TenantContextState.Restricted -> s.companyId
                is TenantContextState.Error -> s.companyId
                is TenantContextState.Loading -> s.requestedCompanyId
                is TenantContextState.NotSelected -> null
            }
        val resolvedCompany = companyId ?: activeCompanyId ?: "current"
        return "company:$resolvedCompany"
    }

    companion object {
        private val NON_INVALIDATING_403_CODES =
            setOf("SELF_MODIFICATION_FORBIDDEN", "PRIVILEGE_ESCALATION")
        private val GLOBAL_PERMISSION_403_CODES =
            setOf("PERMISSION_DENIED", "ACCESS_DENIED")
    }
}
