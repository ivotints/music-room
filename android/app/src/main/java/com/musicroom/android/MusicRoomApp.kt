package com.musicroom.android

import android.app.Application
import com.musicroom.android.data.local.SettingsStore
import com.musicroom.android.data.remote.networkModule
import com.musicroom.android.ui.auth.AuthViewModel
import com.musicroom.android.ui.delegation.DelegationViewModel
import com.musicroom.android.ui.devices.DevicesViewModel
import com.musicroom.android.ui.friends.FriendsViewModel
import com.musicroom.android.ui.profile.ProfileViewModel
import com.musicroom.android.ui.settings.SettingsViewModel
import com.musicroom.android.ui.vote.TrackVoteViewModel
import com.musicroom.android.ui.player.PlayerViewModel
import com.musicroom.android.ui.playlist.PlaylistViewModel
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

class MusicRoomApp : Application() {
    override fun onCreate() {
        super.onCreate()
        startKoin {
            androidContext(this@MusicRoomApp)
            modules(
                module {
                    singleOf(::SettingsStore)
                    viewModelOf(::AuthViewModel)
                    viewModelOf(::ProfileViewModel)
                    viewModelOf(::FriendsViewModel)
                    viewModelOf(::DevicesViewModel)
                    viewModelOf(::SettingsViewModel)
                    viewModelOf(::PlayerViewModel)
                    viewModelOf(::TrackVoteViewModel)
                    viewModelOf(::PlaylistViewModel)
                    viewModelOf(::DelegationViewModel)
                },
                networkModule
            )
        }
    }
}
