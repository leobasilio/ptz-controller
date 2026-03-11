package br.com.leobasilio.ptzapp.onvif

import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.security.MessageDigest
import java.security.SecureRandom
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

object OnvifClient {

    private const val USERNAME = "admin"
    private const val PASSWORD = "admin"
    private const val MEDIA_PATH = "/onvif/media_service"
    private const val PTZ_PATH = "/onvif/ptz_service"

    private val http = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    /**
     * Retrieves the RTSP stream URI for the given camera IP via ONVIF.
     * Returns null on failure so the caller can fall back to a heuristic URL.
     */
    suspend fun getStreamUri(ip: String): String? = withContext(Dispatchers.IO) {
        runCatching {
            val profileToken = fetchFirstProfileToken(ip) ?: "Profile_1"
            fetchStreamUri(ip, profileToken)?.let { injectCredentials(it) }
        }.getOrNull()
    }

    // --- PTZ stubs — to be wired up with gesture controls ---

    suspend fun continuousMove(ip: String, pan: Float, tilt: Float, zoom: Float) {
        withContext(Dispatchers.IO) {
            runCatching {
                val profileToken = fetchFirstProfileToken(ip) ?: "Profile_1"
                val (nonceB64, created, digest) = securityParams()
                val body = """<?xml version="1.0" encoding="UTF-8"?>
<s:Envelope xmlns:s="http://www.w3.org/2003/05/soap-envelope"
    xmlns:wsse="http://docs.oasis-open.org/wss/2004/01/oasis-200401-wss-wssecurity-secext-1.0.xsd"
    xmlns:wsu="http://docs.oasis-open.org/wss/2004/01/oasis-200401-wss-wssecurity-utility-1.0.xsd">
  <s:Header>
    <wsse:Security>
      <wsse:UsernameToken>
        <wsse:Username>$USERNAME</wsse:Username>
        <wsse:Password Type="http://docs.oasis-open.org/wss/2004/01/oasis-200401-wss-username-token-profile-1.0#PasswordDigest">$digest</wsse:Password>
        <wsse:Nonce EncodingType="http://docs.oasis-open.org/wss/2004/01/oasis-200401-wss-soap-message-security-1.0#Base64Binary">$nonceB64</wsse:Nonce>
        <wsu:Created>$created</wsu:Created>
      </wsse:UsernameToken>
    </wsse:Security>
  </s:Header>
  <s:Body>
    <ContinuousMove xmlns="http://www.onvif.org/ver20/ptz/wsdl">
      <ProfileToken>$profileToken</ProfileToken>
      <Velocity>
        <PanTilt xmlns="http://www.onvif.org/ver10/schema" x="$pan" y="$tilt"/>
        <Zoom xmlns="http://www.onvif.org/ver10/schema" x="$zoom"/>
      </Velocity>
    </ContinuousMove>
  </s:Body>
</s:Envelope>"""
                postSoap(ip, PTZ_PATH, body)
            }
        }
    }

    suspend fun stopMove(ip: String) {
        withContext(Dispatchers.IO) {
            runCatching {
                val profileToken = fetchFirstProfileToken(ip) ?: "Profile_1"
                val (nonceB64, created, digest) = securityParams()
                val body = """<?xml version="1.0" encoding="UTF-8"?>
<s:Envelope xmlns:s="http://www.w3.org/2003/05/soap-envelope"
    xmlns:wsse="http://docs.oasis-open.org/wss/2004/01/oasis-200401-wss-wssecurity-secext-1.0.xsd"
    xmlns:wsu="http://docs.oasis-open.org/wss/2004/01/oasis-200401-wss-wssecurity-utility-1.0.xsd">
  <s:Header>
    <wsse:Security>
      <wsse:UsernameToken>
        <wsse:Username>$USERNAME</wsse:Username>
        <wsse:Password Type="http://docs.oasis-open.org/wss/2004/01/oasis-200401-wss-username-token-profile-1.0#PasswordDigest">$digest</wsse:Password>
        <wsse:Nonce EncodingType="http://docs.oasis-open.org/wss/2004/01/oasis-200401-wss-soap-message-security-1.0#Base64Binary">$nonceB64</wsse:Nonce>
        <wsu:Created>$created</wsu:Created>
      </wsse:UsernameToken>
    </wsse:Security>
  </s:Header>
  <s:Body>
    <Stop xmlns="http://www.onvif.org/ver20/ptz/wsdl">
      <ProfileToken>$profileToken</ProfileToken>
      <PanTilt>true</PanTilt>
      <Zoom>true</Zoom>
    </Stop>
  </s:Body>
</s:Envelope>"""
                postSoap(ip, PTZ_PATH, body)
            }
        }
    }

    // --- Private helpers ---

    private fun fetchFirstProfileToken(ip: String): String? {
        val (nonceB64, created, digest) = securityParams()
        val body = soapEnvelope(nonceB64, created, digest, """<GetProfiles xmlns="http://www.onvif.org/ver10/media/wsdl"/>""")
        val response = postSoap(ip, MEDIA_PATH, body) ?: return null
        return Regex("""token="([^"]+)"""").find(response)?.groupValues?.get(1)
    }

    private fun fetchStreamUri(ip: String, profileToken: String): String? {
        val (nonceB64, created, digest) = securityParams()
        val body = soapEnvelope(
            nonceB64, created, digest, """
            <GetStreamUri xmlns="http://www.onvif.org/ver10/media/wsdl">
              <StreamSetup>
                <Stream xmlns="http://www.onvif.org/ver10/schema">RTP-Unicast</Stream>
                <Transport xmlns="http://www.onvif.org/ver10/schema">
                  <Protocol>RTSP</Protocol>
                </Transport>
              </StreamSetup>
              <ProfileToken>$profileToken</ProfileToken>
            </GetStreamUri>"""
        )
        val response = postSoap(ip, MEDIA_PATH, body) ?: return null
        val start = response.indexOf("rtsp://").takeIf { it >= 0 } ?: return null
        val end = response.indexOf('<', start).takeIf { it > start } ?: return null
        return response.substring(start, end).trim()
    }

    private fun soapEnvelope(nonceB64: String, created: String, digest: String, bodyContent: String): String =
        """<?xml version="1.0" encoding="UTF-8"?>
<s:Envelope xmlns:s="http://www.w3.org/2003/05/soap-envelope"
    xmlns:wsse="http://docs.oasis-open.org/wss/2004/01/oasis-200401-wss-wssecurity-secext-1.0.xsd"
    xmlns:wsu="http://docs.oasis-open.org/wss/2004/01/oasis-200401-wss-wssecurity-utility-1.0.xsd">
  <s:Header>
    <wsse:Security>
      <wsse:UsernameToken>
        <wsse:Username>$USERNAME</wsse:Username>
        <wsse:Password Type="http://docs.oasis-open.org/wss/2004/01/oasis-200401-wss-username-token-profile-1.0#PasswordDigest">$digest</wsse:Password>
        <wsse:Nonce EncodingType="http://docs.oasis-open.org/wss/2004/01/oasis-200401-wss-soap-message-security-1.0#Base64Binary">$nonceB64</wsse:Nonce>
        <wsu:Created>$created</wsu:Created>
      </wsse:UsernameToken>
    </wsse:Security>
  </s:Header>
  <s:Body>$bodyContent</s:Body>
</s:Envelope>"""

    private fun postSoap(ip: String, path: String, body: String): String? =
        runCatching {
            val request = Request.Builder()
                .url("http://$ip$path")
                .post(body.toRequestBody("application/soap+xml; charset=utf-8".toMediaType()))
                .build()
            http.newCall(request).execute().use { response ->
                if (response.isSuccessful) response.body?.string() else null
            }
        }.getOrNull()

    /** Returns (nonceB64, created, passwordDigest) */
    private fun securityParams(): Triple<String, String, String> {
        val nonce = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val nonceB64 = Base64.encodeToString(nonce, Base64.NO_WRAP)
        val created = utcTimestamp()
        val sha1 = MessageDigest.getInstance("SHA-1").apply {
            update(nonce)
            update(created.toByteArray(Charsets.UTF_8))
            update(PASSWORD.toByteArray(Charsets.UTF_8))
        }
        val digest = Base64.encodeToString(sha1.digest(), Base64.NO_WRAP)
        return Triple(nonceB64, created, digest)
    }

    private fun utcTimestamp(): String =
        SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
            .apply { timeZone = TimeZone.getTimeZone("UTC") }
            .format(Date())

    private fun injectCredentials(uri: String): String =
        if ('@' in uri) uri
        else uri.replaceFirst("rtsp://", "rtsp://$USERNAME:$PASSWORD@")
}
