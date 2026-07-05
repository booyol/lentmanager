package com.lentmanager.server.routes

import com.lentmanager.server.dto.ErrorResponse
import com.lentmanager.server.dto.UnitDto
import com.lentmanager.server.repository.UnitRepository
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.call
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.delete
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.put
import io.ktor.server.routing.route

fun Route.unitRoutes() {
    route("/units") {
        get {
            call.respond(UnitRepository.findAll())
        }
        post {
            val dto = call.receive<UnitDto>()
            call.respond(HttpStatusCode.Created, UnitRepository.create(dto))
        }
        put("/{id}") {
            val id = call.parameters["id"]?.toLongOrNull()
                ?: return@put call.respond(HttpStatusCode.BadRequest, ErrorResponse("잘못된 id"))
            val dto = call.receive<UnitDto>()
            val updated = UnitRepository.update(id, dto)
                ?: return@put call.respond(HttpStatusCode.NotFound, ErrorResponse("세대를 찾을 수 없습니다"))
            call.respond(updated)
        }
        delete("/{id}") {
            val id = call.parameters["id"]?.toLongOrNull()
                ?: return@delete call.respond(HttpStatusCode.BadRequest, ErrorResponse("잘못된 id"))
            if (!UnitRepository.delete(id)) {
                return@delete call.respond(HttpStatusCode.NotFound, ErrorResponse("세대를 찾을 수 없습니다"))
            }
            call.respond(HttpStatusCode.NoContent)
        }
    }
}
