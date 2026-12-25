package com.lormusic.desktop

import java.net.URL
import java.util.Properties

internal fun resolveLorraineEndpoint(): String {
    System.getProperty("lormusic.lorraineEndpoint", "")?.trim()?.takeIf { it.startsWith("https://") }?.let { return it }
    System.getenv("LORRAINE_ENDPOINT")?.trim()?.takeIf { it.startsWith("https://") }?.let { return it }
    return runCatching {
        val stream = object {}.javaClass.getResourceAsStream("/lormusic-endpoint.properties") ?: return@runCatching ""
        val props = Properties().apply { stream.use { load(it) } }
        props.getProperty("endpoint", "").trim().takeIf { it.startsWith("https://") }.orEmpty()
    }.getOrDefault("")
}

internal fun resolveServerOrigin(): String {
    val ep = resolveLorraineEndpoint()
    val u = runCatching { if (ep.startsWith("https://")) URL(ep) else null }.getOrNull() ?: return ""
    return "${u.protocol}://${u.host}" + if (u.port > 0) ":${u.port}" else ""
}
