# ADR 002: Integer hundredths and BigDecimal

Status: accepted

**Context.** Floating point drifts when averaging marks and comparing against pass marks.

**Decision.** Store marks as integer hundredths; do all percentage, GPA and average maths with BigDecimal HALF_UP to 2 decimals.

**Consequences.** Exact results and testable boundaries. Values need conversion at the UI edge (util.Marks).
