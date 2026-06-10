package com.yun.poke

import android.util.Base64
import android.util.Log
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.cookies.HttpCookies
import io.ktor.client.request.forms.submitForm
import io.ktor.client.request.header
import io.ktor.client.statement.bodyAsText
import io.ktor.http.isSuccess
import io.ktor.http.parameters
import java.io.IOException
import java.net.URLEncoder
import java.util.UUID
import kotlinx.coroutines.CancellationException

class WolRepository {

    private val client = HttpClient(OkHttp) {
        install(HttpCookies) // 로그인 세션 쿠키 유지
        install(HttpTimeout) {
            connectTimeoutMillis = 10_000
            requestTimeoutMillis = 15_000
        }
        expectSuccess = false
    }

    /** 로그인 → WOL 부팅 요청. 성공 시 Result.success(Unit). */
    suspend fun pokePc(id: String, password: String, baseUrl: String = DEFAULT_BASE_URL): Result<Unit> = try {
        Log.i(TAG, "WOL 시퀀스 시작 (baseUrl=$baseUrl)")

        // 브라우저와 동일하게 매 요청마다 랜덤 UUID 생성
        val loginUuid = UUID.randomUUID().toString()

        Log.d(TAG, "1단계 로그인 요청 → $baseUrl/boaform/login (uuid=$loginUuid)")
        val loginResponse = client.submitForm(
            url = "$baseUrl/boaform/login",
            formParameters = parameters {
                // id = Base64(아이디)
                append("id", Base64.encodeToString(id.toByteArray(Charsets.UTF_8), Base64.NO_WRAP))
                // passwd = Base64(URLEncode(비밀번호))
                append("passwd", Base64.encodeToString(
                    URLEncoder.encode(password, "UTF-8").toByteArray(Charsets.UTF_8),
                    Base64.NO_WRAP
                ))
                append("uuid", loginUuid)
            }
        ) {
            // 브라우저가 로그인 전에 세팅하는 쿠키 (서버가 UUID 검증에 사용)
            header("Cookie", "IN0409A558E754=$loginUuid")
        }
        val loginBody = loginResponse.bodyAsText()
        Log.d(TAG, "로그인 응답: HTTP ${loginResponse.status.value}, body=${loginBody.take(500)}")
        check(loginResponse.status.isSuccess()) {
            "로그인 실패 (HTTP ${loginResponse.status.value})"
        }
        check(!isErrorReply(loginBody)) {
            "로그인 실패: 아이디/비밀번호를 확인하세요 (응답: ${loginBody.take(100)})"
        }
        Log.i(TAG, "1단계 로그인 성공")

        Log.d(TAG, "2단계 WOL 부팅 요청 → $baseUrl/boaform/special_wol")
        val wolBody = try {
            val wolResponse = client.submitForm(
                url = "$baseUrl/boaform/special_wol",
                formParameters = parameters {
                    append("common_action", "boot")
                    append("common_query", "0,")
                }
            ) {
                // 서버가 Set-Cookie를 주지 않으므로 로그인 때 쓴 UUID 쿠키를 직접 유지
                header("Cookie", "IN0409A558E754=$loginUuid")
            }
            val body = wolResponse.bodyAsText()
            Log.d(TAG, "WOL 응답: HTTP ${wolResponse.status.value}, body=${body.take(500)}")
            check(wolResponse.status.isSuccess()) {
                "WOL 요청 실패 (HTTP ${wolResponse.status.value})"
            }
            body
        } catch (e: IOException) {
            // 라우터가 HTTP 상태줄 없이 생 텍스트만 보낼 때 OkHttp가 파싱 실패.
            // 예외 메시지의 hex에서 실제 응답을 복원한다.
            val raw = extractRawReply(e) ?: throw e
            Log.w(TAG, "WOL 응답이 비표준 HTTP — 복원된 본문: \"$raw\"")
            raw
        }
        check(!isErrorReply(wolBody)) {
            "WOL 요청 거부됨 (응답: ${wolBody.take(100)})"
        }

        Log.i(TAG, "2단계 WOL 요청 성공 — 시퀀스 완료")
        Result.success(Unit)
    } catch (e: CancellationException) {
        Log.w(TAG, "WOL 시퀀스 취소됨")
        throw e
    } catch (e: Exception) {
        Log.e(TAG, "WOL 시퀀스 실패: ${e.message}", e)
        Result.failure(e)
    }

    /** 라우터 펌웨어는 성공/실패를 code_* 문자열로 알려준다. */
    private fun isErrorReply(body: String): Boolean =
        body.contains("error", ignoreCase = true) || body.contains("logout", ignoreCase = true)

    /** OkHttp 파싱 예외(EOFException)의 "content=<hex>"에서 서버가 보낸 생 텍스트를 복원. */
    private fun extractRawReply(e: Throwable): String? {
        var cause: Throwable? = e
        while (cause != null) {
            val hex = Regex("content=([0-9a-fA-F]+)").find(cause.message ?: "")
                ?.groupValues?.get(1)
            if (hex != null && hex.length % 2 == 0) {
                return hex.chunked(2)
                    .map { it.toInt(16).toByte() }
                    .toByteArray()
                    .decodeToString()
            }
            cause = cause.cause
        }
        return null
    }

    companion object {
        const val TAG = "PokeWol"
        const val DEFAULT_BASE_URL = "http://58.233.222.185:8079"
    }
}
