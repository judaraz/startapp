# Start.io Android Ad Studio

Native Android application built with Kotlin, Jetpack Compose, and Material 3 for simulating Start.io SDK 5.3.1 ad placements, rotating User-Agent headers, inspecting outgoing ad request logs, and exporting a ready-to-build Android Studio project ZIP.

## Core Features

- **SDK & Privacy Configuration**: Configure your Start.io App ID (with demo preset `204891734`), GDPR Consent (`pas`), CCPA string (`1---`, `1YNN`, `1YYN`), Splash/Return/Autostitials toggles, and Mixed Audience / Child Directed flags, persisted via Jetpack DataStore.
- **User-Agent Rotation Pool**: Parenthesis-aware comma/newline parser (`UserAgentRotator`) supporting round-robin User-Agent rotation across every automatic and manual ad request.
- **Interactive Ad Simulator**: Previews automatic Banner (320x50), MRec (300x250), Native, and Cover (1200x628) placements plus fullscreen Interstitial, Rewarded Video (with 5-second countdown and +50 Coins reward), alternating Auto rotation (with optional 10-second loop), Splash, and Exit placements.
- **Request & Header Log**: Searchable, format-filterable log showing sequence numbers, UA rotation slots, parsed device/OS profiles, latency, and expandable HTTP headers.
- **Android Code Explorer & ZIP Exporter**: Live-synced Kotlin, XML, Gradle, and ProGuard project templates with clipboard copy and Storage Access Framework `.zip` export.
- **SDK 5.3.1 Guide**: Built-in integration reference covering Maven setup, automatic placements, fullscreen listeners, and privacy compliance.
