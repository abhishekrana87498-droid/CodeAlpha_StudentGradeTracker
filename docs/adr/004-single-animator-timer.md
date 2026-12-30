# ADR 004: One shared animation timer

Status: accepted

**Context.** A timer per component wastes resources and makes reduce-motion hard to honour.

**Decision.** Animator runs every animation from one 16 ms timer with ease-out cubic easing and a global reduce-motion switch.

**Consequences.** Cheap, consistent motion. Animations must be expressed as progress callbacks.
