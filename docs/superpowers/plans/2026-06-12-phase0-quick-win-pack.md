# Phase0 Quick Win Pack Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Build the first playable expansion slice: auxiliary material weekly cap, typed daily sky phenomena, trial tower, delve milestone rewards, and guide/frontend entry points.

**Architecture:** Reuse existing world-state, reward, ranking, inventory, and map modules where possible, but add separate typed services for new phase0 mechanics so later phases can depend on them. Existing `/api/world/today` remains compatible; the new sky API exposes the richer multi-effect model.

**Tech Stack:** Spring Boot 3.2, MyBatis-Plus, Flyway, Vue 3, Vite, existing reward/player/world services.

---

### Task 1: Auxiliary Material Weekly Cap

**Files:**
- Create: `backend/src/main/java/com/xiuxian/game/material/entity/PlayerWeeklyMaterialCounter.java`
- Create: `backend/src/main/java/com/xiuxian/game/material/mapper/PlayerWeeklyMaterialCounterMapper.java`
- Create: `backend/src/main/java/com/xiuxian/game/material/service/MaterialCapService.java`
- Test: `backend/src/test/java/com/xiuxian/game/material/service/MaterialCapServiceTest.java`

- [ ] Write tests covering full grant, partial grant with conversion, and capped conversion.
- [ ] Implement ISO week key generation, config keys `material.weekly_auxiliary_cap` and `material.auxiliary_overcap_spirit_stone`.
- [ ] Expose a `tryGrantAuxiliary(playerId, requestedCount)` result with granted count, converted count, spirit stones, and message.
- [ ] Add Flyway table `player_weekly_material_counter`.

### Task 2: Typed Sky Phenomenon

**Files:**
- Create sky entities/mappers/service/controller/dtos under `backend/src/main/java/com/xiuxian/game/sky/`.
- Modify: `backend/src/main/java/com/xiuxian/game/admin/service/AdminResourceService.java`
- Test: `backend/src/test/java/com/xiuxian/game/sky/service/SkyPhenomenonServiceTest.java`

- [ ] Write tests for active effect percent clamp, daily weighted selection, and no-effect fallback.
- [ ] Add Flyway tables `sky_phenomenon_template` and `world_sky_phenomenon`, seed 10 templates, add `sky.daily_count` and `sky.effect_percent_cap`.
- [ ] Implement `GET /api/world/sky-phenomenon/today`.
- [ ] Register `skyPhenomena` in admin resources.

### Task 3: Trial Tower

**Files:**
- Create tower entities/mappers/service/controller/dtos under `backend/src/main/java/com/xiuxian/game/tower/`.
- Modify: `backend/src/main/java/com/xiuxian/game/ranking/service/RankingService.java`
- Test: `backend/src/test/java/com/xiuxian/game/tower/service/TowerServiceTest.java`

- [ ] Write tests for challenge success advancing floor, challenge failure preserving floor, sweep limit, and weekly auxiliary claim cap.
- [ ] Add Flyway tables `tower_modifier_template`, `tower_week`, `player_tower_progress`, seed modifiers, config values, and five spirit-pattern auxiliary materials.
- [ ] Implement `/api/tower/status`, `/challenge`, `/sweep`, `/claim-weekly`, `/ranking`.
- [ ] Add `TOWER` ranking support based on `player_tower_progress`.

### Task 4: Delve Milestones

**Files:**
- Create: `backend/src/main/java/com/xiuxian/game/world/entity/PlayerDelveMilestone.java`
- Create: `backend/src/main/java/com/xiuxian/game/world/mapper/PlayerDelveMilestoneMapper.java`
- Modify: `backend/src/main/java/com/xiuxian/game/world/service/WorldMapService.java`
- Test: `backend/src/test/java/com/xiuxian/game/world/service/WorldMapServiceTest.java`

- [ ] Write tests that depth-3 and full-depth milestones grant once.
- [ ] Add Flyway table `player_delve_milestone` and set `world.delve.complex_event_chance` to 50.
- [ ] Grant spirit stones plus auxiliary materials through `MaterialCapService`.

### Task 5: Frontend And Guide

**Files:**
- Modify: `frontend/src/services/api.ts`
- Create: `frontend/src/views/TowerView.vue`
- Modify: `frontend/src/router/index.ts`
- Modify: `frontend/src/layouts/MainLayout.vue`
- Modify: `frontend/src/views/DashboardView.vue`
- Modify: `frontend/src/views/WorldView.vue`
- Modify: `player_guide.md`

- [ ] Add API contracts and route `/tower`.
- [ ] Add sky banner to dashboard/world.
- [ ] Add tower page with status, modifiers, challenge, sweep, weekly claim, and ranking.
- [ ] Update player guide sections for sky phenomenon, tower, and delve milestones.

### Verification

- [ ] Run `mvn test` in `backend`.
- [ ] Run `npm run test:contracts` in `frontend`.
- [ ] Run `npm run build` in `frontend`.
- [ ] Run Flyway/application verification using the project-local startup path available in this environment.
- [ ] Commit phase0 as `feat: implement phase0 quick win pack`.
