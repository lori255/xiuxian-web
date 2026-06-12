# Skill Balance And Effects Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Make skill effects extensible, make configured control variants actually affect battle, rebalance control skills toward high MP cost, and verify realm gap attenuation for negative effects.

**Architecture:** Keep the database-driven `skill_effect` model, but route active effects through small handler methods instead of a single switch block. Hard control remains playable; repeated controls get battle-side diminishing chance through a short per-target control pressure buff, while SQL balance raises MP/cooldown for control skills so double-control loadouts cannot loop cheaply.

**Tech Stack:** Java 17, Spring Boot service tests, Flyway SQL migrations, JUnit 5/AssertJ.

---

### Task 1: Add Regression Tests

**Files:**
- Modify: `backend/src/test/java/com/xiuxian/game/battle/service/BattleEngineTest.java`
- Modify: `backend/src/test/java/com/xiuxian/game/SeedDataValidationTest.java`

- [x] Add battle tests for silence blocking skill casting, root weakening current action, repeated control building control pressure, and realm gap weakening configured negative effects.
- [x] Add seed validation for minimum control MP/cooldown by realm.

### Task 2: Refactor And Fix Battle Effects

**Files:**
- Modify: `backend/src/main/java/com/xiuxian/game/battle/service/BattleEngine.java`

- [x] Replace the monolithic active-effect switch with an effect handler registry.
- [x] Make `SILENCE` prevent configured active skill casting for the affected action.
- [x] Make `ROOT` reduce outgoing damage for the affected action instead of being display-only.
- [x] Add `CONTROL_PRESSURE` to reduce repeated enemy control chance and cap accumulated pressure as an immunity safety valve.
- [x] Apply level suppression consistently to enemy-side negative effects.

### Task 3: Rebalance Control Skill Data

**Files:**
- Create: `backend/src/main/resources/db/migration/V91__skill_control_balance_and_effects.sql`

- [x] Raise control skill MP costs and cooldowns by realm.
- [x] Diversify configured control stat keys into stun/root/silence while keeping all control skills useful.
- [x] Keep control duration data-driven and do not impose a global one-round cap.

### Task 4: Verify

**Files:**
- No source edits.

- [x] Run targeted battle and seed validation tests.
- [x] Run full backend test suite.
- [x] Review git diff before commit.
