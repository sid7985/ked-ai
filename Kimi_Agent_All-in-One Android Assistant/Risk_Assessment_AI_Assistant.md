## Risk Assessment ; i Lal 7 fa **& Mitigation Matrix** 

AI-Powered Android Personal Assistant 

Version 1.0  |  Confidential  |  June 2026 

## **Table of Contents** 

**Risk Overview........................................................................................................................................3 Platform & Policy Risks...........................................................................................................................4 Technical Risks........................................................................................................................................5 Product & User Risks..............................................................................................................................6 Privacy & Security Risks..........................................................................................................................7 Business Risks........................................................................................................................................8 Mitigation Strategies..............................................................................................................................9 Contingency Plans................................................................................................................................10** 

AI Android Assistant - Risk Assessment 

## **1. Risk Overview** 

This document identifies and assesses all significant risks facing the AI Android Assistant project. Each risk is scored by probability (1-5) and impact (1-5), with a combined risk score guiding prioritization. 

## **1.1 Risk Scoring Matrix** 

|**Level**|**Probability**|**Impact**|**Action Required**|
|---|---|---|---|
|Critical (20-25)|5 x 5|Almost certain|Immediate mitigation required, executive escalation|
|||x Severe||
|High (15-19)|4 x 4|Likely x Major|Active mitigation, regular monitoring|
|Medium (9-|3 x 3|Possible x|Planned mitigation, periodic review|
|14)||Moderate||
|Low (4-8)|2 x 2|Unlikely x|Accept and monitor|
|||Minor||
|Minimal (1-3)|1 x 1|Rare x|No action required|
|||Negligible||



## **1.2 Risk Summary by Category** 

|**Category**|**Risk Count**|**Highest Score**|**Primary Concern**|
|---|---|---|---|
|Platform & Policy|4 risks|20 (Critical)|Google Play accessibility|
||||restrictions|
|Technical|5 risks|16 (High)|Cross-app automation|
||||brittleness|
|Product & User|4 risks|15 (High)|User trust and permission|
||||adoption|
|Privacy & Security|3 risks|15 (High)|Data breach or misuse|
||||perception|
|Business|3 risks|12 (Medium)|Competition from platform|
||||owners|



## **2. Platform & Policy Risks** 

|**ID**|**Risk Description**|**Prob**|**Impact**|**Score**|**Level**|
|---|---|---|---|---|---|
|**R-PLAT-001**|Google Play restricts AccessibilityService to|5|5|**20**|Critical|
||accessibility apps|||||
|**R-PLAT-002**|Android version fragmentation limits API|4|3|**12**|Medium|
||availability|||||



3 / 8 

AI Android Assistant - Risk Assessment 

|**ID**|**Risk Description**|**Prob**|**Impact**|**Score**|**Level**|
|---|---|---|---|---|---|
|**R-PLAT-003**|OEM customizations break accessibility tree|3|4|**12**|Medium|
||structure|||||
|**R-PLAT-004**|Health Connect API changes or deprecation|2|4|**8**|Low|



## **2.1 R-PLAT-001 Detailed: Play Store Accessibility Restrictions** 

Google Play Store strictly limits AccessibilityService usage to apps that genuinely assist users with disabilities. General-purpose automation assistants have been removed from the Play Store for policy violations. 

Mitigation: Position as accessibility-focused productivity assistant 

Mitigation: Set isAccessibilityTool=true in manifest 

Mitigation: Include TalkBack compatibility, high-contrast mode, switch access 

Contingency: Direct APK distribution via website if Play Store blocks 

Contingency: Reduce automation scope to Play Store-approved APIs only 

## **3. Technical Risks** 

|**ID**|**Risk Description**|**Prob**|**Impact**|**Score**|**Level**|
|---|---|---|---|---|---|
|**R-TECH-001**|Cross-app UI automation breaks with app|4|4|**16**|High|
||updates|||||
|**R-TECH-002**|LLM function calling produces invalid or|4|4|**16**|High|
||hallucinated actions|||||
|**R-TECH-003**|On-device LLM (Gemini Nano) unavailable on|3|4|**12**|Medium|
||target devices|||||
|**R-TECH-004**|Background task killing by battery optimizers|4|3|**12**|Medium|
|**R-TECH-005**|Semantic search performance degrades with|3|3|**9**|Medium|
||large datasets|||||



## **3.1 R-TECH-001 Detailed: UI Automation Brittleness** 

App UI layouts change frequently, especially for social media apps. Accessibility-based automation depends on stable element identifiers. 

Mitigation: Use contentDescription over class names for element selection 

Mitigation: Implement action retry with re-serialization on failure 

Mitigation: Maintain per-app automation success/failure tracking 

Contingency: Fall back to notification-based interactions 

4 / 8 

AI Android Assistant - Risk Assessment 

Contingency: Use MediaProjection + visual LLM for dynamic UIs 

## **4. Product & User Risks** 

|**ID**|**Risk Description**|**Prob**|**Impact**|**Score**|**Level**|
|---|---|---|---|---|---|
|**R-PROD-001**|Users unwilling to grant deep device permissions|4|4|**16**|High|
|**R-PROD-002**|Wrong action executed due to misunderstanding|3|5|**15**|High|
||(trust erosion)|||||
|**R-PROD-003**|Assistant too slow for real-time interaction|3|3|**9**|Medium|
|**R-PROD-004**|Feature scope too broad, MVP lacks focus|3|3|**9**|Medium|



## **4.1 R-PROD-001 Detailed: Permission Adoption** 

The assistant requires extensive permissions (Accessibility, SMS, Calls, Calendar, Health, Notifications). Users may be hesitant to grant these all at once. 

Mitigation: Progressive permission requests at feature first-use 

Mitigation: Clear explanation of why each permission is needed 

Mitigation: Modular permission toggles in settings 

Mitigation: Sandbox mode for testing before live execution 

Mitigation: Transparent audit log showing every action taken 

## **5. Privacy & Security Risks** 

|**ID**|**Risk Description**|**Prob**|**Impact**|**Score**|**Level**|
|---|---|---|---|---|---|
|**R-SEC-001**|Sensitive user data exposed in cloud LLM calls|3|5|**15**|High|
|**R-SEC-002**|Local database encryption bypassed on rooted|3|3|**9**|Medium|
||devices|||||
|**R-SEC-003**|Notification content logged without user|2|4|**8**|Low|
||awareness|||||



## **5.1 R-SEC-001 Detailed: Cloud LLM Data Exposure** 

When complex tasks require cloud LLM processing, sensitive data (contact names, messages, health metrics) could be transmitted to cloud servers. 

Mitigation: Anonymize all data before cloud transmission 

Mitigation: Replace contact names with placeholders (Contact_A) 

Mitigation: Use on-device models for privacy-sensitive operations 

5 / 8 

AI Android Assistant - Risk Assessment 

Mitigation: Aggregate health data before cloud analysis 

Mitigation: Clear opt-in with explicit data usage explanation 

## **6. Business Risks** 

|**ID**|**Risk Description**|**Prob**|**Impact**|**Score**|**Level**|
|---|---|---|---|---|---|
|**R-BIZ-001**|Google launches competing native assistant|3|4|**12**|Medium|
||feature|||||
|**R-BIZ-002**|Open-source alternatives reduce differentiation|3|3|**9**|Medium|
|**R-BIZ-003**|Insufficient funding to reach Phase 3|2|5|**10**|Medium|



## **7. Mitigation Strategies Summary** 

|**Risk**|**Strategy**|**Owner**|**Timeline**|
|---|---|---|---|
|R-PLAT-001|Accessibility positioning + direct|Product Lead|Week 1|
||APK|||
|R-TECH-001|Content description selectors +|Lead Dev|Weeks 3-4|
||retry|||
|R-TECH-002|AutoCheck validation + sandbox|Lead Dev|Weeks 5-6|
||mode|||
|R-PROD-001|Progressive permissions +|Android Dev|Weeks 1-2|
||transparency|||
|R-PROD-002|Mandatory confirmation gates +|Android Dev|Weeks 5-6|
||undo|||
|R-SEC-001|Anonymization + on-device|Lead Dev|Weeks 1-2|
||routing|||
|R-BIZ-001|Vertical focus (students +|Product Lead|Week 1|
||health)|||



## **8. Contingency Plans** 

Should critical risks materialize, the following contingency plans ensure project continuity: 

## **8.1 Plan A: Play Store Approved (Best Case)** 

Full feature set with accessibility positioning. All automation features available through Play Store. Marketing focuses on productivity + accessibility angle. 

6 / 8 

AI Android Assistant - Risk Assessment 

## **8.2 Plan B: Play Store Restricted (Likely)** 

Core app on Play Store with limited automation. Full-featured APK distributed via website for power users. Two-tier feature strategy: Play Store version uses APIs only, APK version enables AccessibilityService. 

## **8.3 Plan C: Play Store Blocked (Worst Case)** 

Full app distributed via F-Droid and direct website download. Pivot to enterprise B2B market where IT departments can sideload. Focus on team productivity and device management use cases. 

7 / 8 

AI Android Assistant - Risk Assessment 

## **AI Android Assistant** 

Risk Assessment & Mitigation Matrix 

Version 1.0  |  June 2026  |  Confidential 

8 / 8 

