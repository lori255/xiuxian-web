<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { api, authStore, type BattleRoom, type NpcTemplate, type PlayerProfile, type Skill, type TrainingSimulation } from '../services/api'
import { subscribeBattle } from '../services/battleSocket'
import { usePlayerStore } from '../stores/player'
import { formatElement, formatRealm, formatRealmWithLevel, formatStatus } from '../utils/format'
import SplitLayout from '../components/SplitLayout.vue'
import ListItem from '../components/ListItem.vue'
import InfoRow from '../components/InfoRow.vue'

const router = useRouter()
const playerStore = usePlayerStore()
const player = playerStore.player
const npcs = ref<NpcTemplate[]>([])
const room = ref<BattleRoom | null>(null)
const error = ref('')
const now = ref(Date.now())
const actingSkillId = ref<number | null>(null)
const startingNpcId = ref<number | null>(null)
const selectedStance = ref('BALANCED')
const simulatingNpcId = ref<number | null>(null)
const simulation = ref<TrainingSimulation | null>(null)
let unsubscribe: (() => void) | null = null
let timer: number | undefined
let timeoutRefreshing = false

const stances = [
  { key: 'BALANCED', label: '平', title: '平衡', desc: '无额外修正' },
  { key: 'ATTACK', label: '攻', title: '攻势', desc: '伤害提高，承伤略增' },
  { key: 'DEFENSE', label: '守', title: '守势', desc: '承伤降低，伤害略降' },
  { key: 'CHARGE', label: '蓄', title: '蓄势', desc: '本回合承伤提高，下次出招强化' }
]

const recommendationClass = (level: string) => ({
  safe: level === 'SAFE',
  even: level === 'EVEN',
  danger: level === 'DANGER',
  avoid: level === 'AVOID'
})

const usableSkills = computed<Skill[]>(() => (player.value?.skills ?? []).filter((skill) => skill.equipped && skill.type !== 'PASSIVE'))
const inCultivation = computed(() => player.value?.cultivationStatus === 'CULTIVATING')
const secondsLeft = computed(() => {
  if (!room.value) return 0
  return Math.max(0, Math.ceil((new Date(room.value.turnDeadline).getTime() - now.value) / 1000))
})

const skillCooldown = (skill: Skill) => room.value?.playerCooldowns?.[String(skill.id)] ?? 0

const skillDisabledReason = (skill: Skill) => {
  if (!room.value) return ''
  if (actingSkillId.value === skill.id) return '施法中'
  if (inCultivation.value) return '闭关中不能出招'
  if (room.value.status !== 'ACTIVE') return '战斗已结束'
  const cooldown = skillCooldown(skill)
  if (cooldown > 0) return `冷却 ${cooldown} 回合`
  if (room.value.player.mp < skill.mpCost) return `灵力不足 ${room.value.player.mp}/${skill.mpCost}`
  return ''
}

const skillMeta = (skill: Skill) => {
  const cooldown = skillCooldown(skill)
  const parts = [`灵力 ${skill.mpCost}`, `冷却 ${cooldown > 0 ? cooldown : skill.cooldown}`]
  if (skill.element) parts.push(formatElement(skill.element))
  return parts.join(' · ')
}

const skillEffectText = (skill: Skill) => {
  if (skill.passiveSummary && skill.type === 'PASSIVE') return skill.passiveSummary
  if (skill.type === 'SUPPORT' || skill.damage < 0) return `治疗 ${Math.abs(skill.damage)}`
  if (skill.type === 'DEFENSE') return '护盾减伤'
  return `伤害 ${skill.damage}`
}

const isSkillDisabled = (skill: Skill) => Boolean(skillDisabledReason(skill))

type BattleLogKind = 'damage' | 'heal' | 'shield' | 'skip' | 'finish' | 'start' | 'normal'

const battleResultOutcome = computed(() => {
  if (!room.value?.summary) {
    return null
  }
  const won = room.value.winnerId === room.value.playerId
  return {
    title: won ? '斗法获胜' : '斗法失利',
    tone: won ? 'success' : 'danger',
    subtitle: won ? `击败 ${room.value.npc.name}` : `败退于 ${room.value.npc.name}`
  }
})

const battleResultStats = computed(() => {
  const summary = room.value?.summary
  if (!summary) return []
  return [
    { label: '输出', value: summary.totalDamageDealt, tone: 'damage' },
    { label: '承伤', value: summary.totalDamageTaken, tone: 'danger' },
    { label: '治疗', value: summary.totalHealing, tone: 'heal' },
    { label: '耗灵', value: summary.totalMpCost, tone: 'mana' },
    { label: '关键回合', value: summary.keyRound, tone: 'round' }
  ]
})

const battleRewards = computed(() => {
  const rewardLog = (room.value?.battleLog ?? []).find((log) => log.startsWith('战利品：'))
  if (!rewardLog) return []
  return rewardLog
    .replace(/^战利品：/, '')
    .split('，')
    .map((reward) => reward.trim())
    .filter(Boolean)
})

const battleNarrative = computed(() => (room.value?.summary?.narrative ?? []).filter((line) => !line.startsWith('战利品：')))

const battleLogItems = computed(() => (room.value?.battleLog ?? []).map((log, index) => {
  const roundMatch = log.match(/第\s*(\d+)\s*回合/)
  const damageMatch = log.match(/造成\s*(\d+)\s*点影响/)
  const healMatch = log.match(/恢复\s*(\d+)\s*点体力/)
  let kind: BattleLogKind = 'normal'
  let tag = '战况'
  let amount = ''

  if (log.includes('战斗开始')) {
    kind = 'start'
    tag = '开战'
  } else if (log.includes('战斗结束')) {
    kind = 'finish'
    tag = '胜负'
  } else if (log.includes('错失出手')) {
    kind = 'skip'
    tag = '失机'
  } else if (healMatch) {
    kind = 'heal'
    tag = '疗伤'
    amount = `+${healMatch[1]}`
  } else if (log.includes('进入护身状态')) {
    kind = 'shield'
    tag = '护身'
  } else if (damageMatch) {
    kind = 'damage'
    tag = log.includes(room.value?.player.name ?? '') ? '出招' : '受击'
    amount = `-${damageMatch[1]}`
  }

  const detail = log
    .replace(/^第\s*\d+\s*回合：/, '')
    .replace(/^战斗开始：/, '')
    .replace(/^战斗结束：/, '')

  return {
    id: `${index}-${log}`,
    round: roundMatch?.[1] ?? '',
    kind,
    tag,
    amount,
    detail
  }
}))

const load = async () => {
  if (!authStore.token) {
    await router.push('/login')
    return
  }
  try {
    const [profile, npcList] = await Promise.all([playerStore.refreshPlayer(), api.npcs()])
    playerStore.setPlayer(profile)
    npcs.value = npcList
  } catch (err) {
    error.value = err instanceof Error ? err.message : '加载失败'
  }
}

const startBattle = async (npcTemplateId: number) => {
  error.value = ''
  startingNpcId.value = npcTemplateId
  try {
    room.value = await api.startNpcBattle(npcTemplateId)
    selectedStance.value = 'BALANCED'
    unsubscribe?.()
    unsubscribe = subscribeBattle(room.value.roomId, (nextRoom) => {
      room.value = nextRoom
    })
  } catch (err) {
    error.value = err instanceof Error ? err.message : '开战失败'
  } finally {
    startingNpcId.value = null
  }
}

const simulateNpc = async (npcTemplateId: number) => {
  error.value = ''
  simulatingNpcId.value = npcTemplateId
  try {
    simulation.value = await api.simulateTraining(npcTemplateId)
  } catch (err) {
    error.value = err instanceof Error ? err.message : '推演失败'
  } finally {
    simulatingNpcId.value = null
  }
}

const useSkill = async (skillId: number) => {
  if (!room.value || actingSkillId.value !== null) return
  error.value = ''
  actingSkillId.value = skillId
  try {
    room.value = await api.useSkill(room.value.roomId, skillId, selectedStance.value)
    selectedStance.value = 'BALANCED'
  } catch (err) {
    error.value = err instanceof Error ? err.message : '施法失败'
  } finally {
    actingSkillId.value = null
  }
}

const refreshExpiredRoom = async () => {
  if (!room.value || room.value.status !== 'ACTIVE' || secondsLeft.value > 0 || timeoutRefreshing) return
  timeoutRefreshing = true
  try {
    room.value = await api.battleRoom(room.value.roomId)
  } catch (err) {
    error.value = err instanceof Error ? err.message : '战斗状态刷新失败'
  } finally {
    timeoutRefreshing = false
  }
}

const leaveBattle = () => {
  unsubscribe?.()
  room.value = null
  simulation.value = null
}

onMounted(() => {
  timer = window.setInterval(() => {
    now.value = Date.now()
    refreshExpiredRoom()
  }, 1000)
  load()
})
onBeforeUnmount(() => {
  unsubscribe?.()
  if (timer) window.clearInterval(timer)
})
</script>

<template>
  <div style="height: 100%;">
    <div v-if="error" class="global-toast">{{ error }}</div>

    <!-- 非战斗状态：妖兽试炼/切磋列表 -->
    <SplitLayout v-if="!room" narrow-title="论道与试炼">
      <template #aside>

        <div v-if="player" class="flex-col gap-2">
          <InfoRow label="你的战力" :value="player.powerScore" value-color="var(--color-warning)" />
          <InfoRow label="境界" :value="formatRealmWithLevel(player.realm, player.realmLevel)" />
        </div>

        <hr />
        <span class="text-label">点击列表中的对手可以进行推演，预估胜率。</span>
      </template>

      <template #default>
        <!-- 推演结果面板 -->
        <div v-if="simulation" class="flex-col gap-2" style="background: var(--color-surface-muted); padding: 16px; border-radius: 8px; margin-bottom: 16px;">
          <div class="flex-row items-center justify-between">
            <span class="text-value">木人推演 · {{ simulation.npcName }}</span>
            <span class="tag" :class="simulation.estimatedWinRate > 50 ? 'tag-success' : 'tag-danger'">胜率预估 {{ simulation.estimatedWinRate }}%</span>
          </div>
          <div class="flex-row gap-4" style="font-size: 13px;">
            <span class="text-label">战力对比：{{ simulation.playerPowerScore }} vs {{ simulation.npcPowerScore }}</span>
            <span class="text-label">预计鏖战 {{ simulation.estimatedRounds }} 回合</span>
          </div>
          <div class="flex-col gap-1" style="margin-top: 8px;">
            <span v-for="line in simulation.narrative" :key="line" class="text-label" style="font-size: 13px;">{{ line }}</span>
          </div>
        </div>

        <h3 class="text-label" style="margin-bottom: 12px;">可挑战目标 ({{ npcs.length }})</h3>
        <div class="scroll-area text-flow">
          <ListItem v-for="npc in npcs" :key="npc.id" style="margin-bottom: 8px; border-radius: 8px;">
            <div class="flex-col gap-1">
              <div class="flex-row items-center gap-2">
                <span class="text-value">{{ npc.name }}</span>
                <span class="tag">{{ formatRealmWithLevel(npc.realm, npc.realmLevel) }}</span>
                <span class="text-label" style="font-size: 12px;">战力 {{ npc.powerScore }}</span>
              </div>
              <div class="flex-row gap-2" style="font-size: 12px;">
                <span class="tag">{{ npc.regionName || '未知区域' }}</span>
                <span class="text-label">区域门槛 {{ formatRealm(npc.regionMinRealm || npc.realm) }}</span>
                <span v-if="npc.regionRiskLevel !== null" class="text-label">风险 {{ npc.regionRiskLevel }}</span>
              </div>
              <span class="text-label" style="font-size: 12px;">{{ npc.profileText }}</span>
            </div>

            <div class="flex-row gap-2">
              <span class="text-label" style="margin-right: 12px; font-size: 12px;" :class="recommendationClass(npc.recommendationLevel)">
                {{ npc.recommendation }}
              </span>
              <button class="btn btn-small btn-ghost" :disabled="simulatingNpcId === npc.id || inCultivation" @click="simulateNpc(npc.id)">
                {{ simulatingNpcId === npc.id ? '推演中' : '推演' }}
              </button>
              <button class="btn btn-small btn-danger" :disabled="startingNpcId === npc.id || inCultivation" @click="startBattle(npc.id)">
                {{ startingNpcId === npc.id ? '开战中' : '拔剑' }}
              </button>
            </div>
          </ListItem>
        </div>
      </template>
    </SplitLayout>

    <!-- 战斗状态：修仙战报流 -->
    <div v-else class="flex-col" style="height: 100%; gap: 16px;">
      <!-- 战斗头部状态栏 -->
      <div class="flex-row justify-between items-center" style="background: var(--color-surface-muted); border-radius: 8px; flex-shrink: 0;">
        <div class="flex-col gap-1" style="width: 30%;">
          <span class="text-value" style="color: var(--color-primary);">{{ room.player.name }} <span class="text-label">({{ formatRealmWithLevel(room.player.realm, room.player.realmLevel) }})</span></span>
          <div class="flex-row gap-2" style="font-size: 13px;">
            <span class="text-label">血</span> <span class="text-value">{{ room.player.hp }}/{{ room.player.maxHp }}</span>
            <span class="text-label">灵</span> <span class="text-value">{{ room.player.mp }}/{{ room.player.maxMp }}</span>
          </div>
        </div>

        <div class="flex-col items-center gap-1" style="width: 40%;">
          <span class="text-value">第 {{ room.roundNumber }} 回合</span>
          <span v-if="room.status === 'ACTIVE'" class="tag tag-warning">{{ String(secondsLeft).padStart(2, '0') }}s</span>
          <span v-else class="tag" :class="room.winnerId === room.playerId ? 'tag-success' : 'tag-danger'">战斗结束</span>
        </div>

        <div class="flex-col gap-1 items-end" style="width: 30%;">
          <span class="text-value" style="color: var(--color-danger);">{{ room.npc.name }} <span class="text-label">({{ formatRealmWithLevel(room.npc.realm, room.npc.realmLevel) }})</span></span>
          <div class="flex-row gap-2" style="font-size: 13px;">
            <span class="text-value">{{ room.npc.hp }}/{{ room.npc.maxHp }}</span> <span class="text-label">血</span>
            <span class="text-value">{{ room.npc.mp }}/{{ room.npc.maxMp }}</span> <span class="text-label">灵</span>
          </div>
        </div>
      </div>

      <!-- 战斗日志区 -->
      <div class="scroll-area flex-col gap-1" style="background: var(--color-bg-accent); padding: 16px; border-radius: 8px;">
        <div v-if="room.summary && battleResultOutcome" class="battle-result-panel">
          <div class="battle-result-panel__header">
            <div class="flex-col gap-1">
              <span class="text-label">战斗结算</span>
              <strong :class="`battle-result-panel__title--${battleResultOutcome.tone}`">{{ battleResultOutcome.title }}</strong>
              <small>{{ battleResultOutcome.subtitle }}</small>
            </div>
            <span class="tag" :class="battleResultOutcome.tone === 'success' ? 'tag-success' : 'tag-danger'">
              {{ room.roundNumber }} 回合
            </span>
          </div>

          <div class="battle-result-stats">
            <div v-for="stat in battleResultStats" :key="stat.label" class="battle-result-stat" :class="`battle-result-stat--${stat.tone}`">
              <span>{{ stat.label }}</span>
              <strong>{{ stat.value }}</strong>
            </div>
          </div>

          <div class="battle-result-rewards">
            <span class="text-label">奖励</span>
            <div v-if="battleRewards.length > 0" class="battle-reward-list">
              <span v-for="reward in battleRewards" :key="reward" class="battle-reward-chip">{{ reward }}</span>
            </div>
            <span v-else class="text-label">无战利品</span>
          </div>

          <div class="battle-result-narrative">
            <span v-for="line in battleNarrative" :key="line">{{ line }}</span>
          </div>
        </div>

        <div v-for="item in battleLogItems" :key="item.id" class="battle-log-item" :class="`battle-log-item--${item.kind}`">
          <span class="battle-log-item__tag">{{ item.tag }}</span>
          <span class="battle-log-item__content">
            <small v-if="item.round">第 {{ item.round }} 回合</small>
            <strong>{{ item.detail }}</strong>
          </span>
          <span v-if="item.amount" class="battle-log-item__amount">{{ item.amount }}</span>
        </div>
      </div>

      <!-- 战斗操作区 -->
      <div v-if="room.status === 'ACTIVE'" class="flex-col gap-2" style="flex-shrink: 0;">
        <div class="flex-row gap-2 items-center">
          <span class="text-label">架势：</span>
          <button v-for="stance in stances" :key="stance.key"
                  class="btn btn-small"
                  :class="selectedStance === stance.key ? 'btn-primary' : 'btn-ghost'"
                  :title="stance.desc"
                  :disabled="inCultivation"
                  @click="selectedStance = stance.key">
            {{ stance.label }}
          </button>
        </div>

        <div class="flex-row gap-2 flex-wrap">
          <button v-for="skill in usableSkills" :key="skill.id"
                  class="btn btn-ghost"
                  style="border: 1px solid var(--color-primary-soft);"
                  :disabled="isSkillDisabled(skill)"
                  :title="skillDisabledReason(skill) || skill.description"
                  @click="useSkill(skill.id)">
            <span class="text-value">{{ skill.name }}</span>
            <span class="text-label" style="font-size: 12px; margin-left: 4px;">({{ skillMeta(skill) }})</span>
          </button>
          <span v-if="usableSkills.length === 0" class="text-label">尚未掌握可用神通。</span>
        </div>
      </div>

      <div v-else class="flex-row justify-between" style="flex-shrink: 0;">
        <button class="btn btn-primary" @click="leaveBattle">收功退出</button>
      </div>

    </div>
  </div>
</template>
