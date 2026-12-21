package com.leejun.recipeapp.domain.recipe.controller

import com.leejun.recipeapp.domain.recipe.dto.SharePreview
import com.leejun.recipeapp.domain.recipe.service.RecipeService
import org.springframework.beans.factory.annotation.Value
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.util.HtmlUtils

/**
 * - 공유 링크(/r/{id})의 웹 페이지다. 앱이 있으면 iOS가 앱을 바로 열고, 없으면 이 페이지를 거쳐 App Store로 간다.
 * - 로그인 없이 열리므로 공개 레시피의 제목과 설명만 보여준다.
 */
@RestController
class SharePageController(
    private val recipeService: RecipeService,
    @Value("\${APP_STORE_URL:}") private val storeUrl: String,
    @Value("\${APPLE_APP_ID:}") private val appleAppId: String
) {

    @GetMapping("/r/{id}", produces = ["text/html;charset=UTF-8"])
    fun page(@PathVariable id: Long): ResponseEntity<String> {
        val preview = recipeService.getSharePreview(id)
        val status = if (preview == null) HttpStatus.NOT_FOUND else HttpStatus.OK
        return ResponseEntity.status(status).contentType(MediaType.parseMediaType("text/html;charset=UTF-8")).body(html(id, preview))
    }

    // Universal Link 설정 파일. APPLE_APP_ID는 "팀ID.번들ID" 형식이다.
    @GetMapping("/.well-known/apple-app-site-association", produces = [MediaType.APPLICATION_JSON_VALUE])
    fun appSiteAssociation(): Map<String, Any> {
        val details = if (appleAppId.isBlank()) emptyList() else listOf(mapOf("appID" to appleAppId, "paths" to listOf("/r/*")))
        return mapOf("applinks" to mapOf("apps" to emptyList<String>(), "details" to details))
    }

    private fun html(id: Long, preview: SharePreview?): String {
        val title = HtmlUtils.htmlEscape(preview?.title ?: "볼 수 없는 레시피입니다", "UTF-8")
        val description = HtmlUtils.htmlEscape(preview?.description.orEmpty(), "UTF-8")
        val scheme = "com.leejun.recipeapp://r/$id"
        val store = HtmlUtils.htmlEscape(storeUrl, "UTF-8")
        // 카카오톡 등의 인앱 브라우저는 Universal Link를 열지 않을 때가 있어, 앱을 먼저 불러 보고 안 열리면 스토어로 보낸다.
        val redirect = if (storeUrl.isBlank() || preview == null) "" else
            """<script>location.href="$scheme";setTimeout(function(){if(!document.hidden)location.href=document.getElementById("store").href},1500)</script>"""
        val storeLink = if (storeUrl.isBlank()) "" else """<a id="store" href="$store">App Store에서 받기</a>"""
        val openLink = if (preview == null) "" else """<a href="$scheme">앱에서 열기</a>"""
        return """<!doctype html><html lang="ko"><head><meta charset="utf-8">
<meta name="viewport" content="width=device-width,initial-scale=1">
<meta property="og:title" content="$title"><meta property="og:description" content="$description">
<title>$title</title>
<style>body{font-family:-apple-system,sans-serif;color:#343D46;text-align:center;padding:64px 24px;word-break:keep-all}
a{display:block;max-width:320px;margin:12px auto;padding:16px;border-radius:14px;background:#ECF0F4;color:#343D46;text-decoration:none;font-weight:700}</style>
</head><body><h1>$title</h1><p>$description</p>$openLink$storeLink$redirect</body></html>"""
    }
}
