package com.arkai.aria.data.events

/**
 * LifeEventPublisher — The interface every feature module uses to publish events.
 *
 * Architectural rule: Features call publish(). They never read from the event store directly.
 * The event store is Aria's internal knowledge, not a feature-level API.
 *
 * Usage example in TasksViewModel:
 *   publisher.publish(
 *       type = LifeEventType.TASK_COMPLETED,
 *       source = "Tasks",
 *       label = task.title,
 *       confidence = 1.0f
 *   )
 */
interface LifeEventPublisher {

    /**
     * Publish a life event to the append-only event store.
     *
     * @param type The canonical event type.
     * @param source The feature module publishing this event (e.g. "Tasks", "Health", "Habits").
     * @param numericValue Optional numeric measurement (sleep hours, step count, water fraction).
     * @param label Optional human-readable label (task name, habit name).
     * @param confidence Certainty that this event accurately reflects reality (0.0–1.0).
     *   Default 1.0 = user explicitly performed this action.
     *   Use < 1.0 for sensor readings or AI inferences.
     * @param metadata Optional JSON string for extra structured data.
     */
    suspend fun publish(
        type: LifeEventType,
        source: String,
        numericValue: Float? = null,
        label: String? = null,
        confidence: Float = 1.0f,
        metadata: String? = null,
    )
}
