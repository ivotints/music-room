package com.musicroom

import com.musicroom.common.config.SecurityConfig
import com.musicroom.common.web.HealthController
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest
import org.springframework.context.annotation.Import
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get

@WebMvcTest(HealthController::class)
@Import(SecurityConfig::class)
class HealthControllerTest(
    @Autowired private val mockMvc: MockMvc,
) {
    @Test
    fun `GET health returns 200 ok`() {
        mockMvc.get("/api/v1/health") {
            header("X-Platform", "Android")
            header("X-Device", "Pixel 8")
            header("X-App-Version", "0.1.0")
        }.andExpect {
            status { isOk() }
            jsonPath("$.status") { value("ok") }
            jsonPath("$.service") { value("music-room-backend") }
            jsonPath("$.timestamp") { exists() }
        }
    }
}
