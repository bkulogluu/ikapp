package com.example.ikapp.core.data

/**
 * Cloudflare Workers + D1 bağlantı ayarları.
 * Worker yayınlandığında `DEFAULT_API_BASE_URL` doldurulabilir
 * veya uygulama içindeki Ayarlar ekranından anında girilebilir.
 */
object BackendConfig {
    const val DEFAULT_API_BASE_URL: String = "https://ikapp-api.ikapp-api.workers.dev"

    fun normalizeBaseUrl(raw: String): String {
        val trimmed = raw.trim().trimEnd('/')
        if (trimmed.isEmpty()) return ""
        return when {
            trimmed.startsWith("https://", ignoreCase = true) -> trimmed
            trimmed.startsWith("http://", ignoreCase = true) -> trimmed
            else -> "https://$trimmed"
        }
    }

    fun isValidUrl(raw: String): Boolean {
        val normalized = normalizeBaseUrl(raw)
        if (normalized.isEmpty()) return false
        return (normalized.startsWith("https://", ignoreCase = true) ||
            normalized.startsWith("http://", ignoreCase = true)) &&
            normalized.contains(".")
    }
}
