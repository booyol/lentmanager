package com.lentmanager.server.routes

import com.lentmanager.server.dto.AssignPaymentRequest
import com.lentmanager.server.dto.ErrorResponse
import com.lentmanager.server.dto.ManualEntryRequest
import com.lentmanager.server.repository.PaymentRepository
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.call
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import io.ktor.server.routing.patch
import io.ktor.server.routing.post
import io.ktor.server.routing.route

fun Route.paymentRoutes() {
    route("/payments") {
        get("/monthly-totals") {
            val yearMonth = call.request.queryParameters["yearMonth"]
                ?: return@get call.respond(HttpStatusCode.BadRequest, ErrorResponse("yearMonth 파라미터가 필요합니다"))
            call.respond(PaymentRepository.monthlyTotals(yearMonth))
        }
        get("/pending-review") {
            call.respond(PaymentRepository.pendingReview())
        }
        get("/unmatched") {
            call.respond(PaymentRepository.unmatched())
        }
        get("/unit/{unitId}") {
            val unitId = call.parameters["unitId"]?.toLongOrNull()
                ?: return@get call.respond(HttpStatusCode.BadRequest, ErrorResponse("잘못된 unitId"))
            call.respond(PaymentRepository.historyForUnit(unitId))
        }
        patch("/{id}/assign") {
            val id = call.parameters["id"]?.toLongOrNull()
                ?: return@patch call.respond(HttpStatusCode.BadRequest, ErrorResponse("잘못된 id"))
            val request = call.receive<AssignPaymentRequest>()
            val updated = PaymentRepository.assign(id, request.unitId)
                ?: return@patch call.respond(HttpStatusCode.NotFound, ErrorResponse("입금 내역을 찾을 수 없습니다"))
            call.respond(updated)
        }
        post("/manual-entry") {
            val request = call.receive<ManualEntryRequest>()
            call.respond(HttpStatusCode.Created, PaymentRepository.manualEntry(request))
        }
    }
}
