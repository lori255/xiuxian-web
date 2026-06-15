<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { Boxes, Crown, RotateCcw, Shield, Swords, Users } from '@lucide/vue'
import { api, type RaidLootRoll, type RaidRun, type RaidStageResult, type RaidTeam, type RaidTeamMember } from '../services/api'
import { emitXiuxianEvent, xiuxianEvents } from '../utils/events'

const RAID_CODE = 'ANCIENT_BEAST_DEN'
const stages = [
  { index: 1, name: '石鳞蛮兽', type: 'battle', note: '小兽王之一，可乱序讨伐。' },
  { index: 2, name: '穴居蛛母', type: 'battle', note: '小兽王之一，可乱序讨伐。' },
  { index: 3, name: '嗜血狼王', type: 'battle', note: '小兽王之一，可乱序讨伐。' },
  { index: 4, name: '兽骨大阵', type: 'mechanism', note: '提交金纹石与土纹璞破解机关。' },
  { index: 5, name: '荒古兽王', type: 'battle', note: '终 Boss，需前序阶段全清。' }
]
const roles = [
  { code: 'DAMAGE', label: '主攻', hint: '伤害提高，适合主力输出。' },
  { code: 'BREAK', label: '破势', hint: '机关需求打折，破盾更强。' },
  { code: 'GUARD', label: '护持', hint: '承伤更稳，适合兜底。' }
]

const team = ref<RaidTeam | null>(null)
const members = ref<RaidTeamMember[]>([])
const run = ref<RaidRun | null>(null)
const loot = ref<RaidLootRoll[]>([])
const lastResult = ref<RaidStageResult | null>(null)
const loading = ref(false)
const acting = ref('')
const error = ref('')
const messages = ref<string[]>([])

const teamName = ref('周本小队')
const selectedRole = ref('DAMAGE')
const joinTeamId = ref('')
const joinRole = ref('DAMAGE')
const puppetPlayerId = ref('')
const puppetRole = ref('GUARD')

const stageState = computed<Record<string, { cleared?: boolean; ferocity?: number; bossHpRemaining?: number }>>(() => {
  if (!run.value?.stageStateJson) return {}
  try {
    const parsed = JSON.parse(run.value.stageStateJson)
    return parsed?.stages || {}
  } catch (_err) {
    return {}
  }
})
const runStatusLabel = computed(() => {
  if (!run.value) return '未开本'
  if (run.value.status === 'CLEARED') return '已通关'
  if (run.value.status === 'FAILED') return '已失败'
  return '进行中'
})
const realMembers = computed(() => members.value.filter(member => Number(member.isPuppet) !== 1))
const puppetMembers = computed(() => members.value.filter(member => Number(member.isPuppet) === 1))
const canStart = computed(() => members.value.length >= 3 && (!run.value || run.value.status !== 'ACTIVE'))
const currentStep = computed(() => {
  if (!members.value.length) return '先创建或加入 3 人固定队；缺人可由队长用傀儡补位。'
  if (members.value.length < 3) return `队伍还差 ${3 - members.value.length} 人，满 3 人后可开启周本。`
  if (!run.value) return '队伍已满，可以开启荒古兽王窟。'
  if (run.value.status === 'CLEARED') return '本周已通关，查看固定产出与战利品 roll 点。'
  if (run.value.status === 'FAILED') return '本周副本已结束，等待下周重置或查看失败安慰产出。'
  const next = stages.find(stage => !stageCleared(stage.index))
  return next ? `推进阶段 ${next.index}：${next.name}。` : '阶段状态已齐备，等待结算刷新。'
})

const roleLabel = (role: string) => roles.find(item => item.code === role)?.label || role
const formatTime = (value: string | null | undefined) => {
  if (!value) return '未定'
  return new Intl.DateTimeFormat('zh-CN', { month: '2-digit', day: '2-digit', hour: '2-digit', minute: '2-digit' }).format(new Date(value))
}
const stageCleared = (stageIndex: number) => Boolean(stageState.value[String(stageIndex)]?.cleared)
const stageFerocity = (stageIndex: number) => stageState.value[String(stageIndex)]?.ferocity || 0
const stageBossHp = (stageIndex: number) => stageState.value[String(stageIndex)]?.bossHpRemaining || 0
const memberName = (member: RaidTeamMember) => `修士 ${member.playerId}`

const load = async () => {
  loading.value = true
  error.value = ''
  try {
    const [memberRows, currentRun, rollRows] = await Promise.all([
      api.raidMembers(),
      api.raidCurrent(),
      api.raidLoot()
    ])
    members.value = memberRows || []
    run.value = currentRun || null
    loot.value = rollRows || []
  } catch (err) {
    error.value = err instanceof Error ? err.message : '组队周本加载失败'
  } finally {
    loading.value = false
  }
}

const runAction = async (key: string, action: () => Promise<unknown>) => {
  if (acting.value) return
  acting.value = key
  error.value = ''
  messages.value = []
  try {
    const result = await action()
    if (key === 'create' && result && typeof result === 'object') {
      team.value = result as RaidTeam
      messages.value = ['队伍已创建，可让队友用队伍 ID 加入，或设置傀儡补位。']
    } else if (key === 'start' && result && typeof result === 'object') {
      run.value = result as RaidRun
      messages.value = ['周本已开启，队伍名单锁定。']
    } else if ((key.startsWith('stage-') || key === 'mechanism') && result && typeof result === 'object') {
      const stageResult = result as RaidStageResult
      lastResult.value = stageResult
      messages.value = stageResult.rewardMessages?.length ? stageResult.rewardMessages : [`${stageResult.stageName}：${stageResult.stageCleared ? '已通过' : '未通过'}`]
    } else if (key === 'roll-need' || key === 'roll-pass') {
      messages.value = [key === 'roll-pass' ? '已放弃该件战利品。' : '已参与该件战利品 roll 点。']
    }
    await load()
    emitXiuxianEvent(xiuxianEvents.inventoryUpdated)
    emitXiuxianEvent(xiuxianEvents.playerUpdated)
  } catch (err) {
    error.value = err instanceof Error ? err.message : '操作失败'
  } finally {
    acting.value = ''
  }
}

const createTeam = () => runAction('create', () => api.raidCreateTeam(teamName.value, selectedRole.value))
const joinTeam = () => {
  if (!joinTeamId.value.trim()) return
  return runAction('join', () => api.raidJoinTeam(joinTeamId.value.trim(), joinRole.value))
}
const setPuppet = () => {
  if (!puppetPlayerId.value.trim()) return
  return runAction('puppet', () => api.raidSetPuppet(puppetPlayerId.value.trim(), puppetRole.value))
}
const leaveTeam = () => runAction('leave', () => api.raidLeaveTeam())
const disbandTeam = () => runAction('disband', () => api.raidDisbandTeam())
const startRaid = () => runAction('start', () => api.raidStart(RAID_CODE))
const challengeStage = (stageIndex: number) => runAction(`stage-${stageIndex}`, () => api.raidChallengeStage(stageIndex))
const contributeMechanism = (stageIndex: number) => runAction('mechanism', () => api.raidContributeMechanism(stageIndex))
const rollNeed = (rollId: string) => runAction('roll-need', () => api.raidRoll(rollId, false))
const rollPass = (rollId: string) => runAction('roll-pass', () => api.raidRoll(rollId, true))

onMounted(load)
</script>

<template>
  <div class="view-container raid-page">
    <div v-if="error" class="global-toast">{{ error }}</div>

    <section class="raid-hero">
      <div>
        <span class="text-label">组队周本</span>
        <h1>荒古兽王窟</h1>
        <p>3 人固定队推进五段副本，产出本命法宝胚、玄铁法骨与稀有灵纹战利品。</p>
      </div>
      <div class="raid-hero__stats">
        <span><strong>{{ members.length }}/3</strong>队伍</span>
        <span><strong>{{ runStatusLabel }}</strong>状态</span>
        <span><strong>{{ run?.weekKey || '本周' }}</strong>周期</span>
      </div>
    </section>

    <section class="raid-next">
      <Shield :size="18" />
      <div>
        <span class="text-label">当前建议</span>
        <strong>{{ currentStep }}</strong>
        <small v-if="run">截止 {{ formatTime(run.expiresAt) }}</small>
      </div>
      <button class="btn btn-small btn-ghost" type="button" :disabled="loading" @click="load">
        <RotateCcw :size="14" />
        刷新
      </button>
    </section>

    <div v-if="messages.length" class="raid-messages">
      <span v-for="message in messages" :key="message">{{ message }}</span>
    </div>

    <div class="raid-grid">
      <section class="raid-card">
        <div class="section-head">
          <span class="text-label">固定队</span>
          <strong><Users :size="16" /> 创建队伍 / 加入队伍</strong>
        </div>

        <div class="raid-form-grid">
          <label>
            <span class="text-label">队伍名</span>
            <input v-model="teamName" type="text" maxlength="32" placeholder="周本小队">
          </label>
          <label>
            <span class="text-label">职责</span>
            <select v-model="selectedRole">
              <option v-for="role in roles" :key="role.code" :value="role.code">{{ role.label }}</option>
            </select>
          </label>
          <button class="btn btn-primary" type="button" :disabled="Boolean(acting)" @click="createTeam">创建队伍</button>
        </div>

        <div class="raid-form-grid">
          <label>
            <span class="text-label">队伍 ID</span>
            <input v-model="joinTeamId" type="text" inputmode="numeric" placeholder="输入队伍 ID">
          </label>
          <label>
            <span class="text-label">职责</span>
            <select v-model="joinRole">
              <option v-for="role in roles" :key="role.code" :value="role.code">{{ role.label }}</option>
            </select>
          </label>
          <button class="btn btn-secondary" type="button" :disabled="Boolean(acting) || !joinTeamId.trim()" @click="joinTeam">加入队伍</button>
        </div>

        <div class="role-strip">
          <span v-for="role in roles" :key="role.code"><b>{{ role.label }}</b>{{ role.hint }}</span>
        </div>
      </section>

      <section class="raid-card">
        <div class="section-head">
          <span class="text-label">成员</span>
          <strong>{{ realMembers.length }} 真人 · {{ puppetMembers.length }} 傀儡补位</strong>
        </div>

        <div class="member-list">
          <article v-for="member in members" :key="member.id" class="member-row" :class="{ puppet: Number(member.isPuppet) === 1 }">
            <div>
              <strong>{{ memberName(member) }}</strong>
              <small>{{ Number(member.isPuppet) === 1 ? '傀儡补位' : '真人成员' }} · {{ roleLabel(member.role) }}</small>
            </div>
            <span class="tag">{{ member.teamId }}</span>
          </article>
          <div v-if="!loading && members.length === 0" class="empty-state">尚未加入周本队伍。</div>
        </div>

        <div class="raid-form-grid">
          <label>
            <span class="text-label">傀儡补位玩家 ID</span>
            <input v-model="puppetPlayerId" type="text" inputmode="numeric" placeholder="借用离线好友 ID">
          </label>
          <label>
            <span class="text-label">职责</span>
            <select v-model="puppetRole">
              <option v-for="role in roles" :key="role.code" :value="role.code">{{ role.label }}</option>
            </select>
          </label>
          <button class="btn btn-ghost" type="button" :disabled="Boolean(acting) || !puppetPlayerId.trim()" @click="setPuppet">傀儡补位</button>
        </div>

        <div class="team-actions">
          <button class="btn btn-small btn-ghost" type="button" :disabled="Boolean(acting) || !members.length" @click="leaveTeam">离队</button>
          <button class="btn btn-small btn-ghost" type="button" :disabled="Boolean(acting) || !members.length" @click="disbandTeam">解散队伍</button>
        </div>
      </section>
    </div>

    <section class="raid-card">
      <div class="section-head">
        <span class="text-label">副本窗口</span>
        <strong><Crown :size="16" /> 阶段推进</strong>
      </div>

      <div class="raid-start-band">
        <div>
          <strong>{{ run ? `当前：${runStatusLabel}` : '尚未开启本周副本' }}</strong>
          <small>开启后队伍名单锁定，战斗阶段自动推演，机关层由发起者一次性提交材料。</small>
        </div>
        <button class="btn btn-primary" type="button" :disabled="!canStart || Boolean(acting)" @click="startRaid">开启周本</button>
      </div>

      <div class="stage-list">
        <article v-for="stage in stages" :key="stage.index" class="stage-row" :class="{ cleared: stageCleared(stage.index) }">
          <div class="stage-index">{{ stage.index }}</div>
          <div>
            <strong>{{ stage.name }}</strong>
            <small>{{ stage.note }}</small>
            <small v-if="stageFerocity(stage.index) > 0">凶性 +{{ stageFerocity(stage.index) }}%</small>
            <small v-if="stage.index === 5 && stageBossHp(stage.index) > 0">Boss 剩余气血 {{ stageBossHp(stage.index) }}</small>
          </div>
          <button
            v-if="stage.type === 'mechanism'"
            class="btn btn-small btn-secondary"
            type="button"
            :disabled="!run || run.status !== 'ACTIVE' || stageCleared(stage.index) || Boolean(acting)"
            @click="contributeMechanism(stage.index)"
          >
            破解机关
          </button>
          <button
            v-else
            class="btn btn-small btn-secondary"
            type="button"
            :disabled="!run || run.status !== 'ACTIVE' || stageCleared(stage.index) || Boolean(acting)"
            @click="challengeStage(stage.index)"
          >
            <Swords :size="14" />
            挑战
          </button>
        </article>
      </div>
    </section>

    <div class="raid-grid">
      <section class="raid-card">
        <div class="section-head">
          <span class="text-label">最近战报</span>
          <strong><Boxes :size="16" /> 结算</strong>
        </div>
        <div v-if="lastResult" class="battle-log">
          <span>{{ lastResult.stageName }} · {{ lastResult.stageCleared ? '通过' : '未通过' }} · {{ lastResult.rounds }} 回合</span>
          <small v-for="line in lastResult.battleLog.slice(0, 8)" :key="line">{{ line }}</small>
        </div>
        <div v-else class="empty-state">尚无本页操作产生的战报。</div>
      </section>

      <section class="raid-card">
        <div class="section-head">
          <span class="text-label">通关战利品</span>
          <strong>战利品 roll 点</strong>
        </div>
        <div class="loot-list">
          <article v-for="roll in loot" :key="roll.id" class="loot-row" :class="{ settled: Number(roll.settled) === 1 }">
            <div>
              <strong>物品 #{{ roll.itemTemplateId }} ×{{ roll.quantity }}</strong>
              <small>截止 {{ formatTime(roll.deadline) }} · {{ Number(roll.settled) === 1 ? '已结算' : '待表态' }}</small>
            </div>
            <div class="loot-actions">
              <button class="btn btn-small btn-secondary" type="button" :disabled="Boolean(acting) || Number(roll.settled) === 1" @click="rollNeed(roll.id)">需求</button>
              <button class="btn btn-small btn-ghost" type="button" :disabled="Boolean(acting) || Number(roll.settled) === 1" @click="rollPass(roll.id)">放弃</button>
            </div>
          </article>
          <div v-if="!loading && loot.length === 0" class="empty-state">通关后稀有灵纹礼包会进入 roll 点。</div>
        </div>
      </section>
    </div>
  </div>
</template>

<style scoped>
.raid-page {
  display: grid;
  gap: 16px;
}

.raid-hero,
.raid-next,
.raid-card {
  border: 1px solid var(--color-border);
  border-radius: 8px;
  background: var(--color-surface);
}

.raid-hero {
  display: grid;
  grid-template-columns: minmax(0, 1fr) auto;
  align-items: end;
  gap: 16px;
  padding: 18px;
}

.raid-hero h1 {
  margin: 4px 0 6px;
  font-size: clamp(28px, 5vw, 44px);
}

.raid-hero p,
.raid-next small,
.raid-card small {
  color: var(--color-muted);
}

.raid-hero__stats,
.raid-messages,
.team-actions,
.loot-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.raid-hero__stats span {
  display: grid;
  min-width: 92px;
  gap: 2px;
  padding: 10px;
  border: 1px solid var(--color-border);
  border-radius: 6px;
  color: var(--color-muted);
  font-size: 12px;
}

.raid-hero__stats strong {
  color: var(--color-text);
}

.raid-next {
  display: grid;
  grid-template-columns: auto minmax(0, 1fr) auto;
  align-items: center;
  gap: 12px;
  padding: 12px 14px;
}

.raid-next strong,
.raid-next small {
  display: block;
}

.raid-messages span {
  padding: 8px 10px;
  border: 1px solid rgba(110, 190, 140, 0.3);
  border-radius: 8px;
  background: rgba(110, 190, 140, 0.08);
  color: var(--color-text);
  font-size: 13px;
}

.raid-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 16px;
}

.raid-card {
  display: grid;
  gap: 12px;
  padding: 14px;
}

.section-head {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  align-items: center;
}

.section-head strong {
  display: inline-flex;
  align-items: center;
  gap: 6px;
}

.raid-form-grid {
  display: grid;
  grid-template-columns: minmax(0, 1fr) minmax(120px, 0.42fr) auto;
  gap: 8px;
  align-items: end;
}

.raid-form-grid label {
  display: grid;
  gap: 4px;
}

.raid-form-grid input,
.raid-form-grid select {
  width: 100%;
  height: 36px;
  border: 1px solid var(--color-border);
  border-radius: 6px;
  background: var(--color-surface-muted);
  color: var(--color-text);
  padding: 0 10px;
}

.role-strip,
.member-list,
.stage-list,
.loot-list,
.battle-log {
  display: grid;
  gap: 8px;
}

.role-strip {
  grid-template-columns: repeat(3, minmax(0, 1fr));
}

.role-strip span,
.member-row,
.stage-row,
.loot-row,
.raid-start-band,
.battle-log {
  border: 1px solid var(--color-border);
  border-radius: 8px;
  background: var(--color-surface-muted);
}

.role-strip span {
  display: grid;
  gap: 3px;
  padding: 9px;
  color: var(--color-muted);
  font-size: 12px;
}

.role-strip b {
  color: var(--color-text);
}

.member-row,
.loot-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 12px;
  padding: 10px;
}

.member-row div,
.loot-row div,
.stage-row div {
  display: grid;
  gap: 3px;
}

.member-row.puppet {
  border-style: dashed;
}

.raid-start-band {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 12px;
  padding: 12px;
}

.stage-row {
  display: grid;
  grid-template-columns: auto minmax(0, 1fr) auto;
  align-items: center;
  gap: 12px;
  padding: 10px;
}

.stage-row.cleared {
  border-color: rgba(110, 190, 140, 0.35);
  background: rgba(110, 190, 140, 0.07);
}

.stage-index {
  width: 34px;
  height: 34px;
  border-radius: 8px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  background: rgba(190, 150, 80, 0.14);
  color: var(--color-warning);
  font-weight: 700;
}

.battle-log {
  padding: 10px;
}

.battle-log span {
  font-weight: 700;
}

.battle-log small {
  line-height: 1.5;
}

.loot-row.settled {
  opacity: 0.72;
}

.empty-state {
  padding: 16px;
  border: 1px dashed var(--color-border);
  border-radius: 8px;
  color: var(--color-muted);
  text-align: center;
}

@media (max-width: 760px) {
  .raid-hero,
  .raid-next,
  .raid-grid,
  .stage-row,
  .raid-start-band {
    grid-template-columns: 1fr;
  }

  .raid-hero__stats,
  .raid-start-band {
    align-items: stretch;
  }

  .raid-form-grid,
  .role-strip {
    grid-template-columns: 1fr;
  }

  .member-row,
  .loot-row {
    align-items: flex-start;
    flex-direction: column;
  }
}
</style>
