package com.arkai.aria.navigation

/**
 * Type-safe route definitions for every screen in ARIA.
 *
 * Navigation hierarchy (v2):
 *   Home  = Aria Today (the actionable dashboard)
 *   Chat  = Conversational AI screen
 */
sealed class Screen(val route: String) {
    // ── Onboarding Flow ──
    data object Splash : Screen("splash")
    data object OnboardingCarousel : Screen("onboarding_carousel")
    data object PermissionSetup : Screen("permission_setup")
    data object Personalization : Screen("personalization")

    // ── Core Experience (Bottom Nav destinations) ──
    /** Aria Today — the actionable daily dashboard. Home tab. */
    data object Home : Screen("aria_today")

    /** Chat — conversational AI with prompt deep-link support. */
    data object Chat : Screen("chat?prompt={prompt}") {
        const val BASE_ROUTE = "chat?prompt={prompt}"
        fun withPrompt(prompt: String): String =
            "chat?prompt=${java.net.URLEncoder.encode(prompt, "UTF-8")}"
    }

    data object Routines : Screen("routines")
    data object Insights : Screen("insights")
    data object Browser : Screen("browser")

    // ── Secondary Screens ──
    data object Tasks : Screen("tasks")
    data object DayPlanner : Screen("day_planner")
    data object HealthDashboard : Screen("health_dashboard")
    data object Memory : Screen("memory")
    data object Notifications : Screen("notifications")
    data object Settings : Screen("settings")
    data object AuditLog : Screen("audit_log")
    data object ApiSetup : Screen("api_setup")
    data object WebSearch : Screen("web_search?query={query}") {
        const val BASE_ROUTE = "web_search?query={query}"
        fun withQuery(query: String): String =
            "web_search?query=${java.net.URLEncoder.encode(query, "UTF-8")}"
    }

    // ── Additional Screens ──
    data object Visual : Screen("visual")
    data object McpSettings : Screen("mcp_settings")
    data object PersonalizationChat : Screen("personalization_chat")
}
