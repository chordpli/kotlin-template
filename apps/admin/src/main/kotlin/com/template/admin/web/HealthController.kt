package com.template.admin.web

import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import java.time.Instant

data class AdminHealthResponse(
    val status: String = "UP",
    val timestamp: Instant = Instant.now(),
    val version: String = "1.0.0",
    val service: String = "admin",
)

@RestController
@RequestMapping("/admin/v1/health")
@Tag(name = "Admin Health", description = "Admin health check endpoints")
class HealthController {
    @GetMapping
    @Operation(summary = "Admin health check")
    fun health(): AdminHealthResponse = AdminHealthResponse()
}
