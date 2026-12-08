/*
 * Copyright (c) 2024 ModCore Inc. All rights reserved.
 *
 * This code is part of ModCore Inc.'s Essential Mod repository and is protected
 * under copyright registration # TX0009138511. For the full license, see:
 * https://github.com/EssentialGG/Essential/blob/main/LICENSE
 *
 * You may not use, copy, reproduce, modify, sell, license, distribute,
 * commercialize, or otherwise exploit, or create derivative works based
 * upon, this file or any other in this repository, all of which is reserved by Essential.
 */
@file:UseSerializers(UuidAsStringSerializer::class, InstantAsSecondsAndNanosSerializer::class)
package gg.essential.gui.account

import gg.essential.minecraftauth.exception.AuthenticationException
import gg.essential.minecraftauth.microsoft.MicrosoftAuthenticationService
import gg.essential.minecraftauth.microsoft.response.MicrosoftAccessTokenResponse
import gg.essential.minecraftauth.minecraft.MinecraftAuthenticationService
import gg.essential.minecraftauth.xbox.XboxLiveAuthenticationService
import gg.essential.util.InstantAsSecondsAndNanosSerializer
import gg.essential.util.UUIDUtil
import gg.essential.util.UuidAsStringSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.UseSerializers
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.JsonTransformingSerializer
import kotlinx.serialization.json.buildJsonObject
import java.time.Duration
import java.time.Instant
import java.util.UUID

@Serializable
class MicrosoftUserAuthentication(
    @Serializable(LegacyTokenSerializer::class)
    private var accessToken: Token,
    @Serializable(LegacyTokenSerializer::class)
    private var refreshToken: Token,
    private var xblToken: Token? = null,
    private var xstsToken: Token? = null,
    private var uhs: String? = null,
    private var mcToken: Token? = null,
    private var profile: GameProfile? = null,
) {
    val expiryTime: Instant
        get() = refreshToken.expires

    class OAuthData(
        val codeVerifier: String,
        val redirectUri: String,
        val code: String,
    )

    suspend fun logIn(forceRefresh: Boolean = false): Pair<GameProfile, String> {
        if (forceRefresh) {
            mcToken = null
        }
        val profile = acquireGameProfile()
        val token = acquireMCToken()
        return Pair(profile, token)
    }

    suspend fun refreshRefreshToken() {
        acquireAccessToken(true)
    }

    private suspend fun acquireAccessToken(forceRefresh: Boolean): String {
        if (!forceRefresh) {
            accessToken.ifValid { return it }
        }

        val response = MicrosoftAuthenticationService.refreshAccessToken(refreshToken.value)
        refreshToken = response.refreshToken()
        accessToken = response.accessToken()

        return response.accessToken
    }

    // https://wiki.vg/Microsoft_Authentication_Scheme#Authenticate_with_XBL
    private suspend fun acquireXBLToken(retry: Boolean = true): String {
        xblToken.ifValid { return it }

        val accessToken = acquireAccessToken(false)

        val response = try {
            XboxLiveAuthenticationService.authenticateWithXboxLive(accessToken)
        } catch (e: AuthenticationException.InvalidCredentials) {
            if (retry) {
                acquireAccessToken(true)
                return this.acquireXBLToken(false)
            } else {
                throw e
            }
        }

        val expires = Instant.parse(response.notAfter)
        this.xblToken = Token(response.token, expires)

        return response.token
    }

    private suspend fun acquireXSTSToken(retry: Boolean = true): Pair<String, String> {
        xstsToken.ifValid { return Pair(it, uhs!!) }

        val xblToken = acquireXBLToken()

        val (response, userHash) = try {
            XboxLiveAuthenticationService.authenticateWithXSTS(xblToken)
        } catch (e: AuthenticationException.InvalidCredentials) {
            if (retry) {
                this.xblToken = null
                return this.acquireXSTSToken(false)
            } else {
                throw e
            }
        }

        val expires = Instant.parse(response.notAfter)

        this.uhs = userHash
        this.xstsToken = Token(response.token, expires)

        return response.token to userHash
    }

    private suspend fun acquireMCToken(retry: Boolean = true): String {
        mcToken.ifValid { return it }

        val (xstsToken, uhs) = acquireXSTSToken()

        val response = try {
            MinecraftAuthenticationService.authenticateWithXbox(xstsToken, uhs)
        } catch (e: AuthenticationException.InvalidCredentials) {
            if (retry) {
                this.xstsToken = null
                return this.acquireMCToken(false)
            } else {
                throw e
            }
        }

        val token = response.accessToken
        val expiresIn = response.expiresIn

        mcToken = Token(token, Instant.now() + Duration.ofSeconds(expiresIn))

        // Since we have a new access token for Minecraft, the profile might be different.
        profile = null

        return token
    }

    private suspend fun acquireGameProfile(): GameProfile {
        // We acquire the token before checking the cache so that we regularly refresh the profile.
        val token = acquireMCToken()
        profile?.let { return it }

        val response = MinecraftAuthenticationService.getProfile(token)
        val profile = GameProfile(UUIDUtil.formatWithDashes(response.id), response.name)

        this.profile = profile
        return profile
    }

    @Serializable
    data class Token(val value: String, val expires: Instant) {
        val expired: Boolean
            get() = expires.isBefore(Instant.now())
    }

    private inline fun Token?.ifValid(block: (token: String) -> Unit) {
        if (this != null && !this.expired) {
            block(value)
        }
    }

    private class LegacyTokenSerializer : JsonTransformingSerializer<Token>(Token.serializer()) {
        override fun transformDeserialize(element: JsonElement): JsonElement {
            if (element is JsonNull || element is JsonPrimitive) {
                return buildJsonObject {
                    put("value", if (element is JsonNull) JsonPrimitive("") else element)
                    put("expires", Json.encodeToJsonElement(InstantAsSecondsAndNanosSerializer, Instant.EPOCH))
                }
            }
            return element
        }
    }

    @Serializable
    data class GameProfile(val id: UUID, val name: String)

    companion object {
        suspend fun createFromOAuth(oAuthData: OAuthData): MicrosoftUserAuthentication {
            val response = MicrosoftAuthenticationService.exchangeCodeForAccessToken(oAuthData.code, oAuthData.codeVerifier, oAuthData.redirectUri)
            return MicrosoftUserAuthentication(response.accessToken(), response.refreshToken())
        }

        // Refresh tokens last 90 days https://docs.microsoft.com/en-us/azure/active-directory/develop/refresh-tokens
        private fun MicrosoftAccessTokenResponse.refreshToken() = Token(refreshToken, Instant.now() + Duration.ofDays(90))
        private fun MicrosoftAccessTokenResponse.accessToken() = Token(accessToken, Instant.now() + Duration.ofSeconds(expiresIn))
    }
}
