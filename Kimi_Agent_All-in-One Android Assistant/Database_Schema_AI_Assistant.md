## Database Schema ; i Lal 7 fa **& Data Model** 

AI-Powered Android Personal Assistant 

Version 1.0  |  Confidential  |  June 2026 

## **Table of Contents** 

**Introduction...........................................................................................................................................3 Entity Relationship Diagram...................................................................................................................4 User Profile............................................................................................................................................5 Conversation & Messages......................................................................................................................6 Action Logs.............................................................................................................................................7 Routines & Automation..........................................................................................................................8 Health Data Cache..................................................................................................................................9 Device Content Index...........................................................................................................................10 Audit Log..............................................................................................................................................11 Indexes & Performance........................................................................................................................12 Migration Strategy................................................................................................................................13** 

AI Android Assistant - Database Schema & Data Model 

## **1. Introduction** 

This document defines the complete database schema and data model for the AI Android Assistant application. All data is stored locally in a Room (SQLite) database encrypted with SQLCipher. No personal data leaves the device unless the user explicitly opts into cloud features. 

## **1.1 Design Principles** 

|**Principle**|**Description**|
|---|---|
|Local-First|All data stored on-device using Room + SQLCipher|
|Encrypted at Rest|AES-256 encryption via Android Keystore|
|Normalized|Proper foreign key relationships to maintain data integrity|
|Indexed|Strategic indexes on query-heavy columns for performance|
|Versioned|Migration scripts for schema evolution between releases|
|Audit-Ready|Every action logged with timestamps and reasoning chains|



## **1.2 Technology Stack** 

|**Component**|**Technology**|**Version**|
|---|---|---|
|Database|Room (SQLite)|2.6.1|
|Encryption|SQLCipher|4.5.4|
|Key Management|Android Keystore|API 23+|
|Vector Search|sqlite-vss|0.1.2|
|JSON|Kotlinx Serialization|1.6.2|
|Migrations|Room Migrations|Auto + Manual|



## **2. Entity Relationship Overview** 

The database contains 8 core entities with the following relationships: 

UserProfile (1) -> Conversation (many) -> ChatMessage (many) 

UserProfile (1) -> ActionLog (many) 

UserProfile (1) -> Routine (many) -> RoutineTrigger (many) 

UserProfile (1) -> HealthCache (many) 

UserProfile (1) -> ContentIndex (many) 

UserProfile (1) -> AuditLog (many) 

3 / 13 

AI Android Assistant - Database Schema & Data Model 

Conversation (1) -> ChatMessage (many) 

Routine (1) -> RoutineTrigger (many) -> RoutineAction (many) 

## **2.1 Entity Summary** 

|**Entity**|**Records**|**Purpose**|
|---|---|---|
|UserProfile|1|Consolidated user preferences, habits, and learned|
|||patterns|
|Conversation|1000+|Chat session metadata|
|ChatMessage|10000+|Individual messages (user + assistant)|
|ActionLog|10000+|Every action the assistant takes|
|Routine|100+|User-defined automation workflows|
|HealthCache|365+|Daily health metric snapshots|
|ContentIndex|5000+|Indexed device content for semantic search|
|AuditLog|Unlimited|Security and transparency audit trail|



## **3. User Profile** 

The UserProfile entity stores all learned patterns and explicit user preferences. It is the context base for personalized recommendations. 

## **3.1 user_profile Table** 

|**Column**|**Type**|**Constraints**|**Description**|
|---|---|---|---|
|id|INTEGER|PK, AutoIncrement|Internal ID|
|profile_json|TEXT|NOT NULL|Complete profile as JSON|
|demographics_json|TEXT|NULLABLE|Age range, occupation, status|
|schedule_json|TEXT|NULLABLE|Wake time, sleep time, work|
||||hours|
|communication_json|TEXT|NULLABLE|Frequent contacts, response|
||||preferences|
|health_json|TEXT|NULLABLE|Fitness goals, activity level,|
||||concerns|
|productivity_json|TEXT|NULLABLE|Focus duration, peak hours,|
||||style|
|preferences_json|TEXT|NULLABLE|News, music, dietary|
||||restrictions|
|automation_json|TEXT|NULLABLE|Active routines, disabled|



4 / 13 

AI Android Assistant - Database Schema & Data Model 

|**Column**|**Type**|**Constraints**|**Description**|
|---|---|---|---|
||||features|
|created_at|INTEGER|NOT NULL|Unix timestamp|
|updated_at|INTEGER|NOT NULL|Unix timestamp|
|version|INTEGER|NOT NULL, DEFAULT|Schema version for migrations|
|||1||



## **3.2 Profile JSON Schema** 

The profile_json column contains a structured JSON object with these top-level keys: 

demographics: age_range, occupation (student/professional), language_preferences 

schedule: typical_wake_time, typical_sleep_time, work_hours, preferred_meal_times, exercise_days communication: frequent_contacts array with name/relationship/channel, response_time_preference 

health: fitness_goals, current_activity_level, health_concerns, preferred_workout_types, target_sleep_hours 

productivity: preferred_focus_duration, peak_productivity_hours, task_management_style 

preferences: preferred_news_sources, music_genres, dietary_restrictions 

automation: active_routine_ids, disabled_feature_flags, privacy_settings 

## **4. Conversation & Messages** 

Stores all conversational interactions between the user and the assistant. Messages are encrypted at rest and can be searched via semantic search. 

## 

## 

|**Column**|**Type**|**Constraints**|**Description**|
|---|---|---|---|
|id|INTEGER|PK, AutoIncrement|Conversation ID|
|title|TEXT|NULLABLE|Auto-generated or user-set title|
|context_json|TEXT|NULLABLE|Conversation context (active|
||||tools, etc.)|
|status|TEXT|NOT NULL, DEFAULT|active, archived, deleted|
|||active||
|created_at|INTEGER|NOT NULL|Unix timestamp|
|updated_at|INTEGER|NOT NULL|Unix timestamp|



5 / 13 

AI Android Assistant - Database Schema & Data Model 

|**Column**|**Type**|**Constraints**|**Description**|
|---|---|---|---|
|message_count|INTEGER|NOT NULL, DEFAULT|Cached message count|
|||0||



## **4.2 chat_message Table** 

|**Column**|**Type**|**Constraints**|**Description**|
|---|---|---|---|
|id|INTEGER|PK, AutoIncrement|Message ID|
|conversation_id|INTEGER|FK ->|Parent conversation|
|||conversation.id,||
|||INDEX||
|role|TEXT|NOT NULL|user, assistant, system, tool|
|content|TEXT|NOT NULL|Message text content|
|content_embedding|BLOB|NULLABLE|Vector embedding for semantic|
||||search|
|tool_calls_json|TEXT|NULLABLE|Function calls (assistant|
||||messages)|
|tool_results_json|TEXT|NULLABLE|Function results (tool messages)|
|metadata_json|TEXT|NULLABLE|Tokens used, latency, model|
||||version|
|created_at|INTEGER|NOT NULL|Unix timestamp|



## **4.3 Indexes on chat_message** 

|**4.3 Indexes on chat_message**|||
|---|---|---|
|**Index Name**|**Columns**|**Type**|
|idx_chat_msg_conv_id|conversation_id|B-Tree|
|idx_chat_msg_created|created_at|B-Tree|
|idx_chat_msg_role|role|B-Tree|



## **5. Action Logs** 

Every action the assistant takes is recorded for transparency, debugging, and learning. This is the primary data source for the behavioral learning engine. 

## **5.1 action_log Table** 

|**Column**|**Type**|**Constraints**|**Description**|
|---|---|---|---|
|id|INTEGER|PK, AutoIncrement|Action ID|
|conversation_id|INTEGER|FK ->|Associated conversation|



6 / 13 

AI Android Assistant - Database Schema & Data Model 

|**Column**|**Type**|**Constraints**|**Description**|
|---|---|---|---|
|||conversation.id,||
|||NULLABLE||
|action_type|TEXT|NOT NULL, INDEX|Type of action (send_sms,|
||||open_app, etc.)|
|action_category|TEXT|NOT NULL|Device, Communication,|
||||Calendar, Health, Social, Search|
|status|TEXT|NOT NULL|pending, success, failed,|
||||cancelled|
|input_json|TEXT|NULLABLE|Action parameters|
|output_json|TEXT|NULLABLE|Action results|
|reasoning_chain_json|TEXT|NULLABLE|ReAct reasoning steps|
|error_message|TEXT|NULLABLE|Error details if failed|
|user_confirmed|INTEGER|NOT NULL, DEFAULT|Boolean: was user confirmation|
|||0|required|
|execution_time_ms|INTEGER|NULLABLE|Action execution duration|
|created_at|INTEGER|NOT NULL|Unix timestamp|



## **5.2 Indexes on action_log** 

|**5.2 Indexes on action_log**|||
|---|---|---|
|**Index Name**|**Columns**|**Type**|
|idx_action_type|action_type|B-Tree|
|idx_action_category|action_category|B-Tree|
|idx_action_status|status|B-Tree|
|idx_action_created|created_at|B-Tree|
|idx_action_category_created|action_category, created_at|Composite|



## **6. Routines & Automation** 

Stores user-defined automation workflows (IF-THEN rules) and their execution history. 

## **6.1 routine Table** 

|**Column**|**Type**|**Constraints**|**Description**|
|---|---|---|---|
|id|INTEGER|PK, AutoIncrement|Routine ID|
|name|TEXT|NOT NULL|User-defined or auto-generated|
||||name|
|description|TEXT|NULLABLE|Human-readable description|



7 / 13 

AI Android Assistant - Database Schema & Data Model 

|**Column**|**Type**|**Constraints**|**Description**|
|---|---|---|---|
|trigger_json|TEXT|NOT NULL|Trigger configuration (time,|
||||location, event)|
|actions_json|TEXT|NOT NULL|Ordered list of actions to|
||||execute|
|is_active|INTEGER|NOT NULL, DEFAULT|Boolean: is routine enabled|
|||1||
|requires_confirmation|INTEGER|NOT NULL, DEFAULT|Boolean: require user approval|
|||1||
|run_count|INTEGER|NOT NULL, DEFAULT|Total executions|
|||0||
|success_count|INTEGER|NOT NULL, DEFAULT|Successful executions|
|||0||
|created_at|INTEGER|NOT NULL|Unix timestamp|
|updated_at|INTEGER|NOT NULL|Unix timestamp|
|last_run_at|INTEGER|NULLABLE|Unix timestamp|



## **6.2 routine_execution Table** 

|**Column**|**Type**|**Constraints**|**Description**|
|---|---|---|---|
|id|INTEGER|PK, AutoIncrement|Execution ID|
|routine_id|INTEGER|FK -> routine.id|Parent routine|
|status|TEXT|NOT NULL|success, failed, partial, cancelled|
|trigger_info_json|TEXT|NULLABLE|What triggered this execution|
|results_json|TEXT|NULLABLE|Per-action results|
|started_at|INTEGER|NOT NULL|Unix timestamp|
|completed_at|INTEGER|NULLABLE|Unix timestamp|



## **7. Health Data Cache** 

Caches health data from Health Connect for fast local queries and trend analysis. Data is refreshed periodically via WorkManager. 

## **7.1 health_cache Table** 

|**Column**|**Type**|**Constraints**|**Description**|
|---|---|---|---|
|id|INTEGER|PK, AutoIncrement|Record ID|
|date|TEXT|NOT NULL, INDEX|Date in YYYY-MM-DD format|



8 / 13 

AI Android Assistant - Database Schema & Data Model 

|**Column**|**Type**|**Constraints**|**Description**|
|---|---|---|---|
|metric_type|TEXT|NOT NULL, INDEX|steps, sleep, heart_rate,|
||||calories, exercise, hydration|
|value|REAL|NOT NULL|Numeric value|
|unit|TEXT|NOT NULL|count, hours, bpm, kcal,|
||||minutes, ml|
|source_app|TEXT|NULLABLE|App that provided the data|
|details_json|TEXT|NULLABLE|Additional metric-specific data|
|created_at|INTEGER|NOT NULL|Unix timestamp|
|synced_at|INTEGER|NULLABLE|Last Health Connect sync|
||||timestamp|



## **7.2 health_goals Table** 

|**Column**|**Type**|**Constraints**|**Description**|
|---|---|---|---|
|id|INTEGER|PK, AutoIncrement|Goal ID|
|goal_type|TEXT|NOT NULL|steps, sleep, exercise, hydration,|
||||weight|
|target_value|REAL|NOT NULL|Goal target|
|current_value|REAL|NULLABLE|Current progress|
|unit|TEXT|NOT NULL|Unit of measurement|
|frequency|TEXT|NOT NULL|daily, weekly, monthly|
|is_active|INTEGER|NOT NULL, DEFAULT|Boolean: is goal active|
|||1||
|start_date|TEXT|NOT NULL|YYYY-MM-DD|
|end_date|TEXT|NULLABLE|YYYY-MM-DD or NULL for|
||||ongoing|
|created_at|INTEGER|NOT NULL|Unix timestamp|



## **8. Device Content Index** 

Stores indexed device content with vector embeddings for semantic search. Content is periodically re-indexed via WorkManager. 

## **8.1 content_index Table** 

|**Column**|**Type**|**Constraints**|**Description**|
|---|---|---|---|
|id|INTEGER|PK, AutoIncrement|Index entry ID|



9 / 13 

AI Android Assistant - Database Schema & Data Model 

|**Column**|**Type**|**Constraints**|**Description**|
|---|---|---|---|
|content_type|TEXT|NOT NULL, INDEX|contact, message,|
||||calendar_event, file, note, app|
|source_uri|TEXT|NOT NULL|Content URI or identifier|
|title|TEXT|NOT NULL|Display title|
|body_text|TEXT|NULLABLE|Searchable content body|
|embedding|BLOB|NULLABLE|Vector embedding (768-dim|
||||float32)|
|metadata_json|TEXT|NULLABLE|Type-specific metadata|
|last_modified|INTEGER|NOT NULL|Content last modified|
||||timestamp|
|indexed_at|INTEGER|NOT NULL|Index timestamp|



## **8.2 Indexes on content_index** 

|**Index Name**|**Columns**|**Type**|
|---|---|---|
|idx_content_type|content_type|B-Tree|
|idx_content_modified|last_modified|B-Tree|
|idx_content_title|title|FULLTEXT|



## **9. Audit Log** 

Immutable audit trail for security, transparency, and compliance. Records every permission change, data access, and system event. 

## **9.1 audit_log Table** 

|**Column**|**Type**|**Constraints**|**Description**|
|---|---|---|---|
|id|INTEGER|PK, AutoIncrement|Audit entry ID|
|event_type|TEXT|NOT NULL, INDEX|permission_change,|
||||data_access, action_executed,|
||||settings_change|
|event_category|TEXT|NOT NULL|security, privacy, automation,|
||||system|
|description|TEXT|NOT NULL|Human-readable event|
||||description|
|details_json|TEXT|NULLABLE|Structured event details|
|user_initiated|INTEGER|NOT NULL, DEFAULT|Boolean: was this user-initiated|



10 / 13 

AI Android Assistant - Database Schema & Data Model 

|**Column**|**Type**|**Constraints**|**Description**|
|---|---|---|---|
|||1||
|created_at|INTEGER|NOT NULL|Unix timestamp|



## **10. Indexes & Performance** 

All indexes are designed to support the most common query patterns while minimizing write overhead. 

## **10.1 Index Strategy** 

|**Table**|**Index Strategy**|**Rationale**|
|---|---|---|
|chat_message|conversation_id + created_at|Message history queries|
||composite||
|action_log|category + created_at composite|Filtered action history|
|health_cache|date + metric_type composite|Daily health dashboards|
|content_index|content_type + last_modified|Incremental re-indexing|
||composite||
|routine|is_active index|Active routine filtering|
|audit_log|event_type + created_at composite|Security audit queries|



## **10.2 Query Performance Targets** 

|**Query Pattern**|**Target Latency**|**Max Rows**|
|---|---|---|
|Recent chat messages by conversation|<50ms|100|
|Action log filtered by category/week|<100ms|1000|
|Health data for date range|<50ms|365|
|Semantic search (vector similarity)|<200ms|100|
|Audit log filtered by event type|<100ms|10000|
|Active routines lookup|<20ms|100|



## **11. Migration Strategy** 

Schema evolution is managed through Room's migration framework with both automatic and manual migration paths. 

11 / 13 

AI Android Assistant - Database Schema & Data Model 

## **11.1 Migration Principles** 

Destructive migrations are NEVER used in production 

Every schema change requires a version bump and migration script 

Migrations are tested against populated databases before release 

Fallback to destructive migration only in debug builds 

Database version stored in user_profile.version for tracking 

## **11.2 Version History** 

|**Version**|**Release**|**Changes**|
|---|---|---|
|1|v1.0.0|Initial schema: all 8 core entities|
|2|v1.1.0|Added content_embedding to chat_message (sqlite-vss)|
|3|v1.2.0|Added health_goals table, added indexes on health_cache|



12 / 13 

AI Android Assistant - Database Schema & Data Model 

## **AI Android Assistant** 

Database Schema & Data Model 

Version 1.0  |  June 2026  |  Confidential 

13 / 13 

