package pl.tawerna.api.security

import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/v1/auth")
class AdminAuthController {
    @GetMapping("/admin-check")
    fun checkAdminAccess(): Map<String, Boolean> = mapOf("authenticated" to true)
}
