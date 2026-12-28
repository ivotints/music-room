package com.musicroom.android.data.remote

import android.content.Context
import android.os.Build
import android.provider.Settings

class DevicesRepository(
    private val context: Context,
    private val api: DevicesApi,
) {
    suspend fun list(): List<DeviceResponse> = api.listDevices()

    suspend fun registerCurrentDevice(): DeviceResponse =
        api.registerDevice(
            DeviceRegisterRequest(
                clientDeviceId = currentClientDeviceId(),
                name = "${Build.MANUFACTURER} ${Build.MODEL}".trim(),
                platform = "Android",
                appVersion = appVersion(),
            ),
        )

    suspend fun update(
        id: String,
        name: String,
        appVersion: String?,
    ): DeviceResponse =
        api.updateDevice(
            id,
            DeviceUpdateRequest(
                name = name.trim().ifBlank { null },
                platform = "Android",
                appVersion = appVersion?.trim()?.ifBlank { null },
            ),
        )

    suspend fun delete(id: String) {
        api.deleteDevice(id)
    }

    private fun currentClientDeviceId(): String =
        Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ANDROID_ID,
        ).orEmpty().ifBlank { Build.ID }

    private fun appVersion(): String =
        context.packageManager
            .getPackageInfo(context.packageName, 0)
            .versionName
            .orEmpty()
}
