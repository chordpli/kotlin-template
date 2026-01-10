package com.template.service.web

import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import java.time.Instant

data class HealthResponse(
    val status: String = "UP",
    val timestamp: Instant = Instant.now(),
    val version: String = "1.0.0",
)

@RestController
@RequestMapping("/api/v1/health")
@Tag(name = "Health", description = "Health check endpoints")
class HealthController {
    @GetMapping
    @Operation(summary = "Health check")
    fun health(): HealthResponse = HealthResponse()
}
