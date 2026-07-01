package com.arkai.aria.data.intents

/**
 * IntentCategory — The life domain an intention belongs to.
 *
 * Used to:
 *   - Group intents in future UI
 *   - Filter relevant recommendations
 *   - Build personalized prompts ("for your EXAM goal, prioritize...")
 */
enum class IntentCategory {
    EXAM,           // GATE, JEE, UPSC, certifications
    CAREER,         // Job search, internship, portfolio, promotion
    HEALTH,         // Weight, fitness, sleep, nutrition goals
    RELATIONSHIP,   // Social, family, romantic
    FINANCE,        // Savings, income, debt
    PROJECT,        // Side projects, open source, research
    PERSONAL,       // Habits, skills, hobbies, self-improvement
}
