7 fa **& Tool Schema** 

AI-Powered Android Personal Assistant 

Version 1.0  |  Confidential  |  June 2026 

## **Table of Contents** 

**Overview................................................................................................................................................3 Tool Schema Architecture.......................................................................................................................4 Device Control Tools...............................................................................................................................5 Communication Tools.............................................................................................................................7 Calendar & Productivity Tools................................................................................................................9 Health & Fitness Tools..........................................................................................................................10 Search & Information Tools..................................................................................................................11 Social Media Tools................................................................................................................................12 Automation Tools.................................................................................................................................13 Function Calling Protocol......................................................................................................................14 Error Codes & Responses......................................................................................................................15** 

AI Android Assistant - API Contract & Tool Schema 

## **1. Overview** 

This document defines the complete tool schema for the AI Android Assistant's function calling protocol. All device capabilities are exposed as structured functions that the LLM can invoke. This contract ensures consistent, type-safe communication between the reasoning layer and the execution layer. 

## **1.1 Schema Design Principles** 

|**Principle**|**Description**|
|---|---|
|Type Safety|All parameters use JSON Schema types with validation|
|Self-Documenting|Function descriptions tell the LLM when and how to use each tool|
|Composability|Functions can be chained for multi-step workflows|
|Idempotency|Read operations are idempotent; writes require confirmation|
|Graceful Degradation|Missing optional parameters use sensible defaults|



## **1.2 Categories** 

|**Category**|**Count**|**Description**|
|---|---|---|
|Device Control|6 functions|App launching, UI navigation, gestures, text input|
|Communication|8 functions|SMS, calls, email, WhatsApp, notifications|
|Calendar|5 functions|Read/write events, agendas, reminders, scheduling|
|Health & Fitness|5 functions|Read health data, summaries, workout|
|||recommendations|
|Search|3 functions|Device search, web search, weather|
|Social Media|2 functions|Post drafting, scheduling, Instagram automation|
|Automation|3 functions|Routine creation, execution, pattern retrieval|



## **2. Tool Schema Architecture** 

Tools are defined as FunctionDeclaration objects using Google's Function Calling protocol. Each function has a name, description, and parameters schema. The LLM receives the full tool catalog at the start of each conversation and can call functions throughout the interaction. 

## **2.1 Function Declaration Format** 

Each tool follows this structure: 

name: function_name description: When and how to use this function parameters:   param_name: 

3 / 14 

AI Android Assistant - API Contract & Tool Schema 

type: string     description: What this parameter means 

## **2.2 Response Format** 

When the LLM calls a function, the app executes it and returns a result: 

status: success data: ... (result object) message: Human-readable result summary 

## **2.3 Error Response Format** 

status: error error_code: PERMISSION_DENIED message: Description of what went wrong recoverable: true 

## **3. Device Control Tools** 

Functions for interacting with the Android device UI and system. 

## **3.1 open_app** 

|**Property**|**Type**|**Description**|
|---|---|---|
|name|string|Display name of the app (e.g., 'Settings', 'Camera')|
||(required)||
|package_name|string|Exact Android package name if known|
||(optional)||



// Example call name: open_app args:   name: WhatsApp 

## **3.2 tap_element** 

|**Property**|**Type**|**Description**|
|---|---|---|
|element_id|string|Accessibility node ID|
||(optional)||
|text|string|Text content of element to tap|
||(optional)||
|content_description|string|Content description of element|
||(optional)||



// Example call name: tap_element args:   content_description: Send button 

## **3.3 type_text** 

|**Property**|**Type**|**Description**|
|---|---|---|
|element_id|string|Target input field ID|
||(optional)||
|text|string|Text to type into the field|



4 / 14 

AI Android Assistant - API Contract & Tool Schema 

|**Property**|**Type**|**Description**|
|---|---|---|
||(required)||
|clear_first|boolean|Whether to clear existing text first|
||(optional)||



// Example call name: type_text args:   text: Hello, I'll be late   clear_first: true 

## **3.4 swipe_screen** 

|**Property**|**Type**|**Description**|
|---|---|---|
|direction|string|One of: up, down, left, right|
||(required)||
|distance|integer|Swipe distance in pixels (default: 500)|
||(optional)||



## **3.5 go_back / go_home** 

Navigation functions with no parameters. go_back triggers the system back button. go_home returns to the launcher. 

// Example calls name: go_back, args: {} name: go_home, args: {} 

## **3.6 read_screen** 

|**Property**|**Type**|**Description**|
|---|---|---|
|element_types|array (optional)|Filter by: button, text, input, image|
|include_invisible|boolean|Include off-screen elements (default: false)|
||(optional)||



## **4. Communication Tools** 

Functions for SMS, phone calls, email, and messaging apps. All communication functions require user confirmation before execution. 

## **4.1 send_sms** 

|**Property**|**Type**|**Description**|
|---|---|---|
|contact|string|Contact name or phone number|
||(required)||
|message|string|Message body to send|
||(required)||



// Example call name: send_sms args:   contact: Mom   message: Running 15 min late! 

5 / 14 

AI Android Assistant - API Contract & Tool Schema 

## **4.2 read_sms** 

|**Property**|**Type**|**Description**|
|---|---|---|
|contact|string|Filter by contact name/number|
||(optional)||
|limit|integer|Max messages to return (default: 10)|
||(optional)||
|since_hours|integer|Only messages from last N hours|
||(optional)||



## **4.3 make_call** 

|**Property**|**Type**|**Description**|
|---|---|---|
|contact|string|Contact name or phone number to call|
||(required)||



// Example call name: make_call args:   contact: Dr. Smith 

## **4.4 read_email** 

|**Property**|**Type**|**Description**|
|---|---|---|
|account|string|Gmail account to read from|
||(optional)||
|folder|string|inbox, sent, drafts (default: inbox)|
||(optional)||
|limit|integer|Max emails to return (default: 10)|
||(optional)||
|unread_only|boolean|Only unread messages (default: true)|
||(optional)||



## **4.5 send_email** 

|**Property**|**Type**|**Description**|
|---|---|---|
|to|string|Recipient email address|
||(required)||
|subject|string|Email subject line|
||(required)||
|body|string|Email body content|
||(required)||
|cc|array (optional)|CC recipients|
|attachments|array (optional)|File URIs to attach|



6 / 14 

AI Android Assistant - API Contract & Tool Schema 

// Example call name: send_email args:   to: team@company.com   subject: Weekly Update   body: Hi team, here's this week's summary... 

## **4.6 send_whatsapp_message** 

|**Property**|**Type**|**Description**|
|---|---|---|
|contact|string|Contact name or phone number|
||(required)||
|message|string|Message text to send|
||(required)||



## **4.7 read_notifications** 

|**Property**|**Type**|**Description**|
|---|---|---|
|app_package|string|Filter by app package name|
||(optional)||
|limit|integer|Max notifications to return (default: 20)|
||(optional)||
|dismiss_after_read|boolean|Dismiss from status bar (default: false)|
||(optional)||



## **4.8 reply_to_notification** 

|**Property**|**Type**|**Description**|
|---|---|---|
|notification_id|string|ID of notification to reply to|
||(required)||
|message|string|Reply text content|
||(required)||



## **5. Calendar & Productivity Tools** 

## **5.1 read_calendar** 

|**Property**|**Type**|**Description**|
|---|---|---|
|date|string|Specific date (YYYY-MM-DD) or 'today', 'tomorrow'|
||(optional)||
|date_range_start|string|Start of date range|
||(optional)||
|date_range_end|string|End of date range|
||(optional)||



7 / 14 

AI Android Assistant - API Contract & Tool Schema 

|**Property**|**Type**|**Description**|
|---|---|---|
|query|string|Search in event titles and descriptions|
||(optional)||



// Example call name: read_calendar args:   date: today 

## **5.2 create_event** 

|**Property**|**Type**|**Description**|
|---|---|---|
|title|string|Event title|
||(required)||
|start_time|string|Start time ISO 8601|
||(required)||
|end_time|string|End time ISO 8601|
||(required)||
|location|string|Event location|
||(optional)||
|description|string|Event description|
||(optional)||
|reminder_minutes|integer|Minutes before to remind (default: 15)|
||(optional)||
|**5.3 delete_event**|||
|**Property**|**Type**|**Description**|
|event_id|string|ID of event to delete|
||(required)||
|confirm|boolean|Must be true to confirm deletion|
||(required)||



## **5.3 delete_event** 

## **5.4 create_reminder** 

|**Property**|**Type**|**Description**|
|---|---|---|
|text|string|Reminder text|
||(required)||
|time|string|When to remind (ISO 8601 or 'in X minutes')|
||(required)||



8 / 14 

AI Android Assistant - API Contract & Tool Schema 

## **5.5 get_daily_agenda** 

|**Property**|**Type**|**Description**|
|---|---|---|
|date|string|Date for agenda (default: today)|
||(optional)||
|include_health|boolean|Include health recommendations (default: true)|
||(optional)||



## **6. Health & Fitness Tools** 

## **6.1 read_health_data** 

|**Property**|**Type**|**Description**|
|---|---|---|
|metric|string|steps, sleep, heart_rate, calories, exercise, hydration|
||(required)||
|period|string|today, week, month (default: today)|
||(optional)||
|start_date|string|Start date YYYY-MM-DD|
||(optional)||
|end_date|string|End date YYYY-MM-DD|
||(optional)||



// Example call name: read_health_data args:   metric: steps   period: week 

## **6.2 get_health_summary** 

|**Property**|**Type**|**Description**|
|---|---|---|
|period|string|daily, weekly, monthly|
||(required)||



## **6.3 recommend_workout** 

|**Property**|**Type**|**Description**|
|---|---|---|
|goal|string|User's fitness goal|
||(optional)||
|fitness_level|string|beginner, intermediate, advanced|
||(optional)||
|available_time_minut|integer|How many minutes available|
|es|(optional)||
|equipment|array (optional)|Available equipment list|



9 / 14 

AI Android Assistant - API Contract & Tool Schema 

## **6.4 log_workout** 

|**Property**|**Type**|**Description**|
|---|---|---|
|exercise_type|string|running, cycling, weights, yoga, etc.|
||(required)||
|duration_minutes|integer|Workout duration|
||(required)||
|calories_burned|integer|Estimated calories burned|
||(optional)||



## **6.5 recommend_fitness_apps** 

|**Property**|**Type**|**Description**|
|---|---|---|
|goal|string|Weight loss, muscle gain, endurance, flexibility|
||(required)||
|category|string|Workout, nutrition, sleep, meditation|
||(optional)||



## **7. Search & Information Tools** 

## **7.1 search_device** 

|**Property**|**Type**|**Description**|
|---|---|---|
|query|string|Search query|
||(required)||
|content_types|array (optional)|contact, message, event, file, note, app|
|limit|integer|Max results (default: 10)|
||(optional)||



// Example call name: search_device args:   query: meeting with Sarah   content_types: message, event 

## **7.2 search_web** 

|**Property**|**Type**|**Description**|
|---|---|---|
|query|string|Web search query|
||(required)||
|result_count|integer|Number of results (default: 5)|
||(optional)||



10 / 14 

AI Android Assistant - API Contract & Tool Schema 

## **7.3 get_weather** 

|**Property**|**Type**|**Description**|
|---|---|---|
|location|string|City name or 'current' for device location|
||(optional)||
|days|integer|Forecast days (default: 1, max: 7)|
||(optional)||



## **8. Social Media Tools** 

## **8.1 create_social_post** 

|**Property**|**Type**|**Description**|
|---|---|---|
|platform|string|instagram, twitter, facebook|
||(required)||
|content_type|string|text, photo, story, reel|
||(required)||
|caption|string|Post caption text|
||(optional)||
|media_uris|array (optional)|Photo/video file URIs|
|hashtags|array (optional)|Hashtags to include|



// Example call name: create_social_post args:   platform: instagram   content_type: photo   caption: Morning run complete!   media_uris: file:///photos/run.jpg   hashtags: #morningrun, #fitness 

## **8.2 schedule_social_post** 

|**Property**|**Type**|**Description**|
|---|---|---|
|post|object|create_social_post args object|
||(required)||
|schedule_time|string|ISO 8601 datetime to publish|
||(required)||



## **9. Automation Tools** 

## **9.1 create_routine** 

|**Property**|**Type**|**Description**|
|---|---|---|
|name|string|Routine name|
||(required)||



11 / 14 

AI Android Assistant - API Contract & Tool Schema 

|**Property**|**Type**|**Description**|
|---|---|---|
|description|string|Human-readable description|
||(optional)||
|trigger|object|{ type, config } - trigger configuration|
||(required)||
|actions|array (required)|Ordered list of action objects|



// Example call name: create_routine args:   name: Morning Briefing   trigger:     type: time     config: 07:00, Mon-Fri   actions:     - read_email (unread_only)     - read_health_data (sleep)     - get_weather 

## **9.2 run_routine** 

|**Property**|**Type**|**Description**|
|---|---|---|
|routine_id|string|ID of routine to execute|
||(required)||
|skip_confirmation|boolean|Override confirmation setting|
||(optional)||



## **9.3 get_user_patterns** 

Retrieves detected user behavior patterns for the reasoning layer. No parameters required. Returns a list of pattern objects with type, description, confidence, and last_occurred fields. 

## **10. Function Calling Protocol** 

The function calling protocol follows Google's Gemini Function Calling specification with enhancements for multi-turn device interactions. 

## **10.1 Request Flow** 

System prompt includes full tool catalog (all FunctionDeclarations) 

User message is appended to the conversation 

LLM generates either: text response OR function_call objects 

App executes function(s) and returns results as function_response 

LLM receives function_response and generates final text response 

## **10.2 Parallel Function Calling** 

The LLM can request multiple independent functions in a single turn. Example: read calendar AND check weather simultaneously for planning a day. 

12 / 14 

AI Android Assistant - API Contract & Tool Schema 

// Parallel calls example - read_calendar (date: today) - get_weather (days: 1) - read_health_data (metric: sleep, period: today) 

## **10.3 Multi-Turn Workflows** 

Complex tasks require multiple ReAct cycles. The assistant maintains a workflow state across turns, updating the plan as each step completes. 

## **11. Error Codes & Responses** 

|**Error Code**|**HTTP Equivalent**|**Description**|
|---|---|---|
|PERMISSION_DENIED|403|Required permission not granted|
|APP_NOT_FOUND|404|Target app not installed|
|ELEMENT_NOT_FOUND|404|UI element not found on screen|
|TIMEOUT|408|Operation timed out|
|INVALID_ARGUMENT|400|Invalid function parameter|
|RATE_LIMITED|429|API rate limit exceeded|
|NETWORK_ERROR|503|Network unavailable|
|USER_CANCELLED|-|User cancelled the action|
|NOT_IMPLEMENTED|501|Feature not yet implemented|



## **11.1 Error Handling Strategy** 

Retry with exponential backoff for transient errors (network, rate limit) 

Prompt user for missing permissions with direct Settings link 

Suggest alternatives when apps are not installed 

Log all errors to action_log with full context for debugging 

Graceful fallback: skip failed steps and continue routine execution 

13 / 14 

AI Android Assistant - API Contract & Tool Schema 

## **AI Android Assistant** 

API Contract & Tool Schema 

Version 1.0  |  June 2026  |  Confidential 

14 / 14 

