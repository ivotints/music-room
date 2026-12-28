package com.musicroom.device

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.mock
import org.mockito.Mockito.`when`
import java.util.UUID

class DeviceServiceTest {
    private lateinit var deviceRepository: DeviceRepository
    private lateinit var deviceService: DeviceService

    @BeforeEach
    fun setUp() {
        deviceRepository = mock(DeviceRepository::class.java)
        deviceService = DeviceService(deviceRepository)
    }

    @Test
    fun `register updates existing client device`() {
        val userId = UUID.randomUUID()
        val existing = DeviceEntity(
            userId = userId,
            clientDeviceId = "android-client",
            name = "Old name",
            platform = "Android",
        )
        `when`(
            deviceRepository.findByUserIdAndClientDeviceId(userId, "android-client"),
        ).thenReturn(existing)
        `when`(deviceRepository.save(any(DeviceEntity::class.java))).thenAnswer { it.arguments[0] }

        val response = deviceService.register(
            userId,
            DeviceRegisterRequest(
                clientDeviceId = "android-client",
                name = "Pixel",
                platform = "Android",
                appVersion = "1.1",
            ),
        )

        assertEquals("Pixel", response.name)
        assertEquals("1.1", response.appVersion)
    }
}
