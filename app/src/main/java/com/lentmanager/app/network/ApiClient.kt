package com.lentmanager.app.network

import com.lentmanager.app.network.dto.AssignPaymentRequest
import com.lentmanager.app.network.dto.LoginRequest
import com.lentmanager.app.network.dto.LoginResponse
import com.lentmanager.app.network.dto.ManualEntryRequest
import com.lentmanager.app.network.dto.PaymentRecordDto
import com.lentmanager.app.network.dto.SmsIngestRequest
import com.lentmanager.app.network.dto.SmsIngestResponse
import com.lentmanager.app.network.dto.UnitDto
import com.lentmanager.app.network.dto.UnitMonthlyTotalDto
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.client.plugins.logging.Logging
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.request
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.flow.first
import kotlinx.serialization.json.Json

/**
 * 서버 REST API 클라이언트. docs/API.md와 1:1로 맞춘다.
 * 파싱/매칭 로직은 여기 없다 — 전부 서버에서 실행되고 이 클래스는 결과만 받아온다.
 */
class ApiClient(private val tokenStore: TokenStore) {

    private val http = HttpClient(OkHttp) {
        expectSuccess = false
        install(ContentNegotiation) {
            json(Json { ignoreUnknownKeys = true })
        }
        install(Logging) { level = LogLevel.INFO }
    }

    suspend fun login(serverUrl: String, username: String, password: String): LoginResponse {
        val normalized = serverUrl.trimEnd('/')
        val response = http.post("$normalized/api/auth/login") {
            contentType(ContentType.Application.Json)
            setBody(LoginRequest(username, password))
        }
        if (!response.status.isSuccess()) throw ApiException(response.status.value, response.bodyAsText())
        return response.body()
    }

    suspend fun getUnits(): List<UnitDto> = get("/api/units")
    suspend fun createUnit(dto: UnitDto): UnitDto = send(HttpMethod.Post, "/api/units", dto)
    suspend fun updateUnit(id: Long, dto: UnitDto): UnitDto = send(HttpMethod.Put, "/api/units/$id", dto)
    suspend fun deleteUnit(id: Long) = sendNoContent(HttpMethod.Delete, "/api/units/$id")

    suspend fun monthlyTotals(yearMonth: String): List<UnitMonthlyTotalDto> =
        get("/api/payments/monthly-totals?yearMonth=$yearMonth")

    suspend fun pendingReview(): List<PaymentRecordDto> = get("/api/payments/pending-review")
    suspend fun unmatched(): List<PaymentRecordDto> = get("/api/payments/unmatched")
    suspend fun unitHistory(unitId: Long): List<PaymentRecordDto> = get("/api/payments/unit/$unitId")

    suspend fun assignPayment(id: Long, unitId: Long): PaymentRecordDto =
        send(HttpMethod.Patch, "/api/payments/$id/assign", AssignPaymentRequest(unitId))

    suspend fun manualEntry(request: ManualEntryRequest): PaymentRecordDto =
        send(HttpMethod.Post, "/api/payments/manual-entry", request)

    suspend fun ingestSms(request: SmsIngestRequest): SmsIngestResponse =
        send(HttpMethod.Post, "/api/sms/ingest", request)

    private suspend fun baseUrl(): String =
        tokenStore.serverUrlFlow.first()?.trimEnd('/') ?: throw NotLoggedInException()

    private suspend fun authHeader(): String? = tokenStore.tokenFlow.first()?.let { "Bearer $it" }

    private suspend inline fun <reified T> get(path: String): T = send(HttpMethod.Get, path, null)

    private suspend inline fun <reified T> send(method: HttpMethod, path: String, body: Any?): T {
        val url = "${baseUrl()}$path"
        val token = authHeader()
        val response = http.request(url) {
            this.method = method
            token?.let { header(HttpHeaders.Authorization, it) }
            if (body != null) {
                contentType(ContentType.Application.Json)
                setBody(body)
            }
        }
        if (!response.status.isSuccess()) throw ApiException(response.status.value, response.bodyAsText())
        return response.body()
    }

    private suspend fun sendNoContent(method: HttpMethod, path: String) {
        val url = "${baseUrl()}$path"
        val token = authHeader()
        val response = http.request(url) {
            this.method = method
            token?.let { header(HttpHeaders.Authorization, it) }
        }
        if (!response.status.isSuccess()) throw ApiException(response.status.value, response.bodyAsText())
    }
}
