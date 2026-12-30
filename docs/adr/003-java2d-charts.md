# ADR 003: Java2D charts, no chart library

Status: accepted

**Context.** Charts must animate and follow the theme; chart libraries add weight and fight custom styling.

**Decision.** Draw bars, ranked rows and the ring with Java2D in Charts.java.

**Consequences.** Full control and no dependency; more code for each new chart type.
