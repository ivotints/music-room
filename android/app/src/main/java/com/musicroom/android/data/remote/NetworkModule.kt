package com.musicroom.android.data.remote

import android.content.Context
import com.musicroom.android.data.local.SettingsStore
import com.musicroom.android.data.local.TokenStore
import com.musicroom.android.player.MediaUrlResolver
import com.musicroom.android.player.PlayerRepository
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

private fun retrofit(client: OkHttpClient): Retrofit {
    val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = true
    }
    return Retrofit.Builder()
        .baseUrl("http://localhost/") // Replaced by BaseUrlInterceptor
        .client(client)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()
}

private fun createRetrofit(context: Context, settings: SettingsStore, tokens: TokenStore): Retrofit {
    val plain = OkHttpClient.Builder()
        .addInterceptor(BaseUrlInterceptor(settings))
        .addInterceptor(HeadersInterceptor(context))
        .build()
    val refreshApi = retrofit(plain).create(AuthApi::class.java)

    val authorized = plain.newBuilder()
        .addInterceptor(JwtInterceptor(tokens))
        .authenticator(TokenAuthenticator(tokens, refreshApi))
        .build()
    return retrofit(authorized)
}

val networkModule = module {
    singleOf(::TokenStore)
    single { createRetrofit(androidContext(), get(), get()) }
    single { get<Retrofit>().create(AuthApi::class.java) }
    single { get<Retrofit>().create(ProfileApi::class.java) }
    single { get<Retrofit>().create(FriendsApi::class.java) }
    single { get<Retrofit>().create(DevicesApi::class.java) }
    single { get<Retrofit>().create(TrackVoteApi::class.java) }
    single { get<Retrofit>().create(PlaylistApi::class.java) }
    single { get<Retrofit>().create(DelegationApi::class.java) }
    singleOf(::GoogleSignInManager)
    singleOf(::AuthRepository)
    singleOf(::ProfileRepository)
    singleOf(::FriendsRepository)
    singleOf(::MediaUrlResolver)
    singleOf(::PlayerRepository)
    singleOf(::DevicesRepository)
    singleOf(::TrackVoteRepository)
    singleOf(::PlaylistRepository)
    singleOf(::DelegationRepository)
    single {
        TrackVoteWebSocket(
            settings = get(),
            repository = get(),
            client = OkHttpClient(),
        )
    }
    single {
        PlaylistWebSocket(
            settings = get(),
            playlistRepository = get(),
            ticketRepository = get(),
            client = OkHttpClient(),
        )
    }
    single {
        DelegationWebSocket(
            settings = get(),
            delegationRepository = get(),
            ticketRepository = get(),
            client = OkHttpClient(),
        )
    }
}
