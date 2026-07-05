package com.lentmanager.server.routes

import com.lentmanager.server.dto.SmsIngestRequest
import com.lentmanager.server.dto.SmsIngestResponse
import com.lentmanager.server.matching.MatchingEngine
import com.lentmanager.server.repository.PaymentRepository
import com.lentmanager.server.repository.UnitRepository
import com.lentmanager.server.sms.SmsParserRegistry
import io.ktor.server.application.call
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.post
import io.ktor.server.routing.route

private val parserRegistry = SmsParserRegistry()
private val matchingEngine = MatchingEngine()

/** Android 전용. 원문 SMS를 받아 파싱+매칭+저장까지 전부 여기서 수행 (유일한 사본). */
fun Route.smsRoutes() {
    route("/sms") {
        post("/ingest") {
            val request = call.receive<SmsIngestRequest>()

            if (PaymentRepository.alreadyIngested(request.receivedAt, request.body)) {
                call.respond(SmsIngestResponse(status = "DUPLICATE"))
                return@post
            }

            val parsed = parserRegistry.parse(request.sender, request.body)
            if (parsed == null) {
                call.respond(SmsIngestResponse(status = "IGNORED", reason = "no parser matched"))
                return@post
            }

            val activeUnits = UnitRepository.findActiveCandidates()
            val match = matchingEngine.match(parsed, activeUnits)
            val saved = PaymentRepository.insertFromSms(parsed, request.receivedAt, request.body, match)

            call.respond(
                SmsIngestResponse(
                    status = "PROCESSED",
                    matchStatus = saved.matchStatus,
                    unitId = saved.unitId,
                    note = saved.matchNote,
                ),
            )
        }
    }
}
