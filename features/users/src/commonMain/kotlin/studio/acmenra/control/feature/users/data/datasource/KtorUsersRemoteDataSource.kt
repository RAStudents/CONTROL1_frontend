package studio.acmenra.control.feature.users.data.datasource

import io.ktor.client.HttpClient
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.patch
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.encodeURLPathPart
import studio.acmenra.control.core.network.client.SkipAccessInvalidationCodesAttributeKey
import studio.acmenra.control.core.network.client.safeRequest
import studio.acmenra.control.core.network.model.NetworkResult
import studio.acmenra.control.feature.users.data.model.CompanyMemberDto
import studio.acmenra.control.feature.users.data.model.CompanyMemberMutationResponseDto
import studio.acmenra.control.feature.users.data.model.CompanyUsersResponseDto
import studio.acmenra.control.feature.users.data.model.CreateCompanyMemberRequestDto
import studio.acmenra.control.feature.users.data.model.CreateGlobalMembershipRequestDto
import studio.acmenra.control.feature.users.data.model.CreateGlobalUserRequestDto
import studio.acmenra.control.feature.users.data.model.CreateSupportGrantRequestDto
import studio.acmenra.control.feature.users.data.model.FreezeAccountRequestDto
import studio.acmenra.control.feature.users.data.model.GlobalMembershipDto
import studio.acmenra.control.feature.users.data.model.GlobalSupportGrantDto
import studio.acmenra.control.feature.users.data.model.GlobalUsersPageResponseDto
import studio.acmenra.control.feature.users.data.model.TransferMembershipRequestDto
import studio.acmenra.control.feature.users.data.model.UpdateCompanyMemberRequestDto
import studio.acmenra.control.feature.users.data.model.UpdateGlobalUserRequestDto
import studio.acmenra.control.feature.users.data.model.UpdateSupportGrantRequestDto
import studio.acmenra.control.feature.users.data.model.UserAccountDto
import studio.acmenra.control.feature.users.data.model.UserHistoryPageResponseDto
import studio.acmenra.control.feature.users.data.model.VendorCompaniesResponseDto
import studio.acmenra.control.feature.users.domain.model.GlobalUsersQuery

class KtorUsersRemoteDataSource(
    private val httpClient: HttpClient,
) : UsersRemoteDataSource {
    override suspend fun getCompanyUsers(companyId: String): NetworkResult<CompanyUsersResponseDto> {
        val cId = companyId.encodeURLPathPart()
        return httpClient.safeRequest {
            get("/api/v1/companies/$cId/users")
        }
    }

    override suspend fun createCompanyMember(
        companyId: String,
        request: CreateCompanyMemberRequestDto,
        idempotencyKey: String,
    ): NetworkResult<CompanyMemberMutationResponseDto> {
        val cId = companyId.encodeURLPathPart()
        return httpClient.safeRequest {
            post("/api/v1/companies/$cId/users") {
                contentType(ContentType.Application.Json)
                header(IDEMPOTENCY_KEY_HEADER, idempotencyKey)
                setBody(request)
            }
        }
    }

    override suspend fun updateCompanyMember(
        companyId: String,
        userId: String,
        request: UpdateCompanyMemberRequestDto,
    ): NetworkResult<CompanyMemberDto> {
        val cId = companyId.encodeURLPathPart()
        val uId = userId.encodeURLPathPart()
        return httpClient.safeRequest {
            patch("/api/v1/companies/$cId/users/$uId") {
                contentType(ContentType.Application.Json)
                setBody(request)
            }
        }
    }

    override suspend fun transferCompanyMembership(
        companyId: String,
        userId: String,
        request: TransferMembershipRequestDto,
        idempotencyKey: String,
    ): NetworkResult<CompanyMemberDto> {
        val cId = companyId.encodeURLPathPart()
        val uId = userId.encodeURLPathPart()
        return httpClient.safeRequest {
            post("/api/v1/companies/$cId/users/$uId/transfer-email") {
                contentType(ContentType.Application.Json)
                header(IDEMPOTENCY_KEY_HEADER, idempotencyKey)
                setBody(request)
            }
        }
    }

    override suspend fun suspendCompanyMember(
        companyId: String,
        userId: String,
    ): NetworkResult<CompanyMemberDto> {
        val cId = companyId.encodeURLPathPart()
        val uId = userId.encodeURLPathPart()
        return httpClient.safeRequest {
            post("/api/v1/companies/$cId/users/$uId/suspend")
        }
    }

    override suspend fun resumeCompanyMember(
        companyId: String,
        userId: String,
    ): NetworkResult<CompanyMemberDto> {
        val cId = companyId.encodeURLPathPart()
        val uId = userId.encodeURLPathPart()
        return httpClient.safeRequest {
            post("/api/v1/companies/$cId/users/$uId/resume")
        }
    }

    override suspend fun deleteCompanyMember(
        companyId: String,
        userId: String,
    ): NetworkResult<Unit> {
        val cId = companyId.encodeURLPathPart()
        val uId = userId.encodeURLPathPart()
        return httpClient.safeRequest {
            delete("/api/v1/companies/$cId/users/$uId")
        }
    }

    override suspend fun getCompanyMemberHistory(
        companyId: String,
        userId: String,
        cursor: String?,
        limit: Int,
    ): NetworkResult<UserHistoryPageResponseDto> {
        val cId = companyId.encodeURLPathPart()
        val uId = userId.encodeURLPathPart()
        return httpClient.safeRequest {
            get("/api/v1/companies/$cId/users/$uId/history") {
                parameter("limit", limit)
                cursor?.takeIf { it.isNotBlank() }?.let { parameter("cursor", it) }
            }
        }
    }

    override suspend fun getVendorCompanies(
        search: String,
        limit: Int,
    ): NetworkResult<VendorCompaniesResponseDto> =
        httpClient.safeRequest {
            get("/api/v1/vendor/companies") {
                attributes.put(SkipAccessInvalidationCodesAttributeKey, setOf("PERMISSION_DENIED"))
                search.trim().takeIf { it.isNotEmpty() }?.let { parameter("search", it) }
                parameter("status", "ALL")
                parameter("sort", "NAME_ASC")
                parameter("limit", limit.coerceIn(1, 100))
            }
        }

    override suspend fun getGlobalUsers(query: GlobalUsersQuery): NetworkResult<GlobalUsersPageResponseDto> =
        httpClient.safeRequest {
            get("/api/v1/vendor/users") {
                query.search
                    .trim()
                    .takeIf { it.isNotEmpty() }
                    ?.let { parameter("search", it) }
                parameter("account_status", query.accountStatus.name)
                parameter("first_login", query.firstLogin.name)
                parameter("scope", query.scope.name)
                parameter("sort", query.sort.name)
                parameter("limit", query.limit.coerceIn(1, 100))
                query.cursor?.takeIf { it.isNotBlank() }?.let { parameter("cursor", it) }
            }
        }

    override suspend fun getGlobalUserDetail(userId: String): NetworkResult<UserAccountDto> {
        val uId = userId.encodeURLPathPart()
        return httpClient.safeRequest {
            get("/api/v1/vendor/users/$uId")
        }
    }

    override suspend fun createGlobalUser(
        request: CreateGlobalUserRequestDto,
        idempotencyKey: String,
    ): NetworkResult<UserAccountDto> =
        httpClient.safeRequest {
            post("/api/v1/vendor/users") {
                contentType(ContentType.Application.Json)
                header(IDEMPOTENCY_KEY_HEADER, idempotencyKey)
                setBody(request)
            }
        }

    override suspend fun updateGlobalUser(
        userId: String,
        request: UpdateGlobalUserRequestDto,
    ): NetworkResult<UserAccountDto> {
        val uId = userId.encodeURLPathPart()
        return httpClient.safeRequest {
            patch("/api/v1/vendor/users/$uId") {
                contentType(ContentType.Application.Json)
                setBody(request)
            }
        }
    }

    override suspend fun resendCredentials(
        userId: String,
        idempotencyKey: String,
    ): NetworkResult<Unit> {
        val uId = userId.encodeURLPathPart()
        return httpClient.safeRequest {
            post("/api/v1/vendor/users/$uId/resend-credentials") {
                header(IDEMPOTENCY_KEY_HEADER, idempotencyKey)
            }
        }
    }

    override suspend fun freezeGlobalUser(
        userId: String,
        request: FreezeAccountRequestDto,
    ): NetworkResult<UserAccountDto> {
        val uId = userId.encodeURLPathPart()
        return httpClient.safeRequest {
            post("/api/v1/vendor/users/$uId/freeze") {
                contentType(ContentType.Application.Json)
                setBody(request)
            }
        }
    }

    override suspend fun unfreezeGlobalUser(userId: String): NetworkResult<UserAccountDto> {
        val uId = userId.encodeURLPathPart()
        return httpClient.safeRequest {
            post("/api/v1/vendor/users/$uId/unfreeze")
        }
    }

    override suspend fun getGlobalUserHistory(
        userId: String,
        cursor: String?,
        limit: Int,
    ): NetworkResult<UserHistoryPageResponseDto> {
        val uId = userId.encodeURLPathPart()
        return httpClient.safeRequest {
            get("/api/v1/vendor/users/$uId/history") {
                parameter("limit", limit)
                cursor?.takeIf { it.isNotBlank() }?.let { parameter("cursor", it) }
            }
        }
    }

    override suspend fun createGlobalMembership(
        userId: String,
        request: CreateGlobalMembershipRequestDto,
        idempotencyKey: String,
    ): NetworkResult<GlobalMembershipDto> {
        val uId = userId.encodeURLPathPart()
        return httpClient.safeRequest {
            post("/api/v1/vendor/users/$uId/memberships") {
                contentType(ContentType.Application.Json)
                header(IDEMPOTENCY_KEY_HEADER, idempotencyKey)
                setBody(request)
            }
        }
    }

    override suspend fun updateGlobalMembership(
        userId: String,
        companyId: String,
        request: UpdateCompanyMemberRequestDto,
    ): NetworkResult<GlobalMembershipDto> {
        val uId = userId.encodeURLPathPart()
        val cId = companyId.encodeURLPathPart()
        return httpClient.safeRequest {
            patch("/api/v1/vendor/users/$uId/memberships/$cId") {
                contentType(ContentType.Application.Json)
                setBody(request)
            }
        }
    }

    override suspend fun transferGlobalMembership(
        userId: String,
        companyId: String,
        request: TransferMembershipRequestDto,
        idempotencyKey: String,
    ): NetworkResult<GlobalMembershipDto> {
        val uId = userId.encodeURLPathPart()
        val cId = companyId.encodeURLPathPart()
        return httpClient.safeRequest {
            post("/api/v1/vendor/users/$uId/memberships/$cId/transfer-email") {
                contentType(ContentType.Application.Json)
                header(IDEMPOTENCY_KEY_HEADER, idempotencyKey)
                setBody(request)
            }
        }
    }

    override suspend fun suspendGlobalMembership(
        userId: String,
        companyId: String,
    ): NetworkResult<GlobalMembershipDto> {
        val uId = userId.encodeURLPathPart()
        val cId = companyId.encodeURLPathPart()
        return httpClient.safeRequest {
            post("/api/v1/vendor/users/$uId/memberships/$cId/suspend")
        }
    }

    override suspend fun resumeGlobalMembership(
        userId: String,
        companyId: String,
    ): NetworkResult<GlobalMembershipDto> {
        val uId = userId.encodeURLPathPart()
        val cId = companyId.encodeURLPathPart()
        return httpClient.safeRequest {
            post("/api/v1/vendor/users/$uId/memberships/$cId/resume")
        }
    }

    override suspend fun deleteGlobalMembership(
        userId: String,
        companyId: String,
    ): NetworkResult<Unit> {
        val uId = userId.encodeURLPathPart()
        val cId = companyId.encodeURLPathPart()
        return httpClient.safeRequest {
            delete("/api/v1/vendor/users/$uId/memberships/$cId")
        }
    }

    override suspend fun createSupportGrant(
        userId: String,
        request: CreateSupportGrantRequestDto,
        idempotencyKey: String,
    ): NetworkResult<GlobalSupportGrantDto> {
        val uId = userId.encodeURLPathPart()
        return httpClient.safeRequest {
            post("/api/v1/vendor/users/$uId/support-grants") {
                contentType(ContentType.Application.Json)
                header(IDEMPOTENCY_KEY_HEADER, idempotencyKey)
                setBody(request)
            }
        }
    }

    override suspend fun updateSupportGrant(
        userId: String,
        grantId: String,
        request: UpdateSupportGrantRequestDto,
    ): NetworkResult<GlobalSupportGrantDto> {
        val uId = userId.encodeURLPathPart()
        val gId = grantId.encodeURLPathPart()
        return httpClient.safeRequest {
            patch("/api/v1/vendor/users/$uId/support-grants/$gId") {
                contentType(ContentType.Application.Json)
                setBody(request)
            }
        }
    }

    override suspend fun revokeSupportGrant(
        userId: String,
        grantId: String,
    ): NetworkResult<Unit> {
        val uId = userId.encodeURLPathPart()
        val gId = grantId.encodeURLPathPart()
        return httpClient.safeRequest {
            delete("/api/v1/vendor/users/$uId/support-grants/$gId")
        }
    }

    companion object {
        private const val IDEMPOTENCY_KEY_HEADER = "Idempotency-Key"
    }
}
