package com.example.mclauncher.auth

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject

data class DeviceCode(
    val userCode: String,
    val deviceCode: String,
    val verificationUri: String,
    val intervalSec: Int,
    val expiresInSec: Int
)

data class MinecraftProfile(val id: String, val name: String, val accessToken: String)

/**
 * Official Microsoft -> Xbox Live -> XSTS -> Minecraft login using the device-code flow
 * (works well on phones: the user opens a link and types a short code).
 *
 * You must register your own Azure app (public client, "consumers" audience) and pass its
 * client ID. Minecraft services access for new apps may need Mojang's approval.
 */
class MicrosoftAuth(
    private val clientId: String,
    private val http: OkHttpClient = OkHttpClient()
) {
    private val jsonType = "application/json".toMediaType()
    private val base = "https://login.microsoftonline.com/consumers/oauth2/v2.0"

    suspend fun requestDeviceCode(): DeviceCode = withContext(Dispatchers.IO) {
        val form = FormBody.Builder()
            .add("client_id", clientId)
            .add("scope", "XboxLive.signin offline_access")
            .build()
        val o = send(Request.Builder().url("$base/devicecode").post(form).build())
        DeviceCode(
            o.getString("user_code"), o.getString("device_code"),
            o.getString("verification_uri"), o.optInt("interval", 5), o.getInt("expires_in")
        )
    }

    suspend fun pollForLogin(dc: DeviceCode): MinecraftProfile = withContext(Dispatchers.IO) {
        val deadline = System.currentTimeMillis() + dc.expiresInSec * 1000L
        var msToken: String? = null
        while (msToken == null && System.currentTimeMillis() < deadline) {
            delay(dc.intervalSec * 1000L)
            val form = FormBody.Builder()
                .add("grant_type", "urn:ietf:params:oauth:grant-type:device_code")
                .add("client_id", clientId)
                .add("device_code", dc.deviceCode)
                .build()
            val o = send(Request.Builder().url("$base/token").post(form).build())
            when {
                o.has("access_token") -> msToken = o.getString("access_token")
                o.optString("error") in listOf("authorization_pending", "slow_down") -> Unit
                else -> error(o.optString("error_description", "Login failed"))
            }
        }
        val token = msToken ?: error("Login timed out")
        xboxToMinecraft(token)
    }

    private fun xboxToMinecraft(msToken: String): MinecraftProfile {
        // 1. Xbox Live user token
        val xbl = postJson(
            "https://user.auth.xboxlive.com/user/authenticate",
            JSONObject()
                .put("Properties", JSONObject()
                    .put("AuthMethod", "RPS")
                    .put("SiteName", "user.auth.xboxlive.com")
                    .put("RpsTicket", "d=$msToken"))
                .put("RelyingParty", "http://auth.xboxlive.com")
                .put("TokenType", "JWT")
        )
        val xblToken = xbl.getString("Token")
        val uhs = xbl.getJSONObject("DisplayClaims").getJSONArray("xui").getJSONObject(0).getString("uhs")

        // 2. XSTS token for Minecraft services
        val xsts = postJson(
            "https://xsts.auth.xboxlive.com/xsts/authorize",
            JSONObject()
                .put("Properties", JSONObject()
                    .put("SandboxId", "RETAIL")
                    .put("UserTokens", JSONArray().put(xblToken)))
                .put("RelyingParty", "rp://api.minecraftservices.com/")
                .put("TokenType", "JWT")
        )
        val xstsToken = xsts.getString("Token")

        // 3. Minecraft access token
        val mc = postJson(
            "https://api.minecraftservices.com/authentication/login_with_xbox",
            JSONObject().put("identityToken", "XBL3.0 x=$uhs;$xstsToken")
        )
        val accessToken = mc.getString("access_token")

        // 4. Profile (fails with 404 if the account does not own Java Edition)
        val profile = send(
            Request.Builder()
                .url("https://api.minecraftservices.com/minecraft/profile")
                .header("Authorization", "Bearer $accessToken")
                .build()
        )
        check(profile.has("id")) { "This account does not own Minecraft: Java Edition." }
        return MinecraftProfile(profile.getString("id"), profile.getString("name"), accessToken)
    }

    private fun postJson(url: String, body: JSONObject): JSONObject {
        val rb: RequestBody = body.toString().toRequestBody(jsonType)
        return send(Request.Builder().url(url).header("Accept", "application/json").post(rb).build())
    }

    private fun send(req: Request): JSONObject =
        http.newCall(req).execute().use { r -> JSONObject(r.body?.string().orEmpty().ifBlank { "{}" }) }
}
