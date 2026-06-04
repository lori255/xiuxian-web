<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import { api, authStore, type BattlePrepare, type BattleRoom, type GameResultCard, type InventoryItem, type NodeWorldMap, type NpcTemplate, type PlayerProfile, type Skill, type TrainingSimulation } from '../services/api'
import { subscribeBattle } from '../services/battleSocket'
import { usePlayerStore } from '../stores/player'
import { formatElement, formatRealm, formatRealmWithLevel, formatStatus } from '../utils/format'
import SplitLayout from '../components/SplitLayout.vue'
import InfoRow from '../components/InfoRow.vue'
import NextActions from '../components/NextActions.vue'
import PrimaryActionPanel from '../components/PrimaryActionPanel.vue'
import SideDrawer from '../components/SideDrawer.vue'
import SkeletonBlock from '../components/SkeletonBlock.vue'

const router = useRouter()
const route = useRoute()
const playerStore = usePlayerStore()
const player = playerStore.player
const npcs = ref<NpcTemplate[]>([])
const inventory = ref<InventoryItem[]>([])
const room = ref<BattleRoom | null>(null)
const prepare = ref<BattlePrepare | null>(null)
const world = ref<NodeWorldMap | null>(null)
const loading = ref(true)
const error = ref('')
const now = ref(Date.now())
const actingSkillId = ref<number | null>(null)
const startingNpcId = ref<number | null>(null)
const selectedStance = ref('BALANCED')
const simulatingNpcId = ref<number | null>(null)
const preparingNpcId = ref<number | null>(null)
const simulation = ref<TrainingSimulation | null>(null)
const selectedSupplyCodes = ref<string[]>([])
const showTargetDrawer = ref(false)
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
const battleSupplies = computed(() => inventory.value.filter((item) => item.code === 'SHADOW_RETREAT_TALISMAN' && item.quantity > 0))
const inCultivation = computed(() => player.value?.cultivationStatus === 'CULTIVATING')
const currentNode = computed(() => world.value?.currentNode || null)
const currentNodeHasEncounters = computed(() => Boolean(currentNode.value && (currentNode.value.encounterTags.length > 0 || currentNode.value.dangerLevel >= 3)))
const routeSourceType = computed(() => typeof route.query.sourceType === 'string' ? route.query.sourceType : null)
const routeSourceId = computed(() => typeof route.query.sourceId === 'string' ? route.query.sourceId : null)
const routeSourceName = computed(() => typeof route.query.sourceName === 'string' ? route.query.sourceName : null)
const battleContextTitle = computed(() => currentNode.value ? `${currentNode.value.name} · ${currentNode.value.nodeTypeName}` : '当前位置未定位')
const battleContextDescription = computed(() => {
  if (!currentNode.value) return '从世界地图抵达地标后，斗法目标会按当前位置敌踪和风险理解。'
  const traces = currentNode.value.encounterTags.length ? `敌踪：${currentNode.value.encounterTags.join('、')}` : '暂无明确敌踪'
  return `${currentNode.value.continentName} / ${currentNode.value.zoneName} · 风险 ${currentNode.value.dangerLevel} · ${traces}`
})
const hasRouteBattleSource = computed(() => Boolean(routeSourceType.value || routeSourceName.value))
const battleEntryTitle = computed(() => hasRouteBattleSource.value ? `目标来源：${routeSourceName.value || routeSourceType.value}` : battleContextTitle.value)
const battleEntryDescription = computed(() => {
  if (!hasRouteBattleSource.value) return battleContextDescription.value
  return `由${routeSourceName.value || '目标推荐'}带入斗法准备；系统会按该来源记录战报、目标进度和后续去向。`
})
const battleSourceType = computed(() => routeSourceType.value || (currentNode.value ? 'WORLD_NODE' : null))
const battleSourceId = computed(() => routeSourceId.value || (currentNode.value ? String(currentNode.value.id) : null))
const battleSourceName = computed(() => routeSourceName.value || currentNode.value?.name || null)
const localNpcTargets = computed(() => {
  if (!currentNode.value) return npcs.value
  const regionId = currentNode.value.regionId
  const preferred = npcs.value.filter((npc) => npc.regionId === regionId || npc.regionName === currentNode.value?.zoneName)
  return preferred.length ? preferred : npcs.value
})
const secondsLeft = computed(() => {
  if (!room.value) return 0
  return Math.max(0, Math.ceil((new Date(room.value.turnDeadline).getTime() - now.value) / 1000))
})

const currentBattlePlayerId = computed(() => String(player.value?.id ?? ''))
const isPvpRoom = computed(() => Boolean(room.value?.pvp))
const isDefenderSide = computed(() => Boolean(room.value?.pvp && String(room.value.defenderPlayerId ?? '') === currentBattlePlayerId.value))
const participantFighter = computed(() => isDefenderSide.value ? room.value?.npc : room.value?.player)
const participantCooldowns = computed(() => isDefenderSide.value ? room.value?.npcCooldowns : room.value?.playerCooldowns)
const hasSubmittedPvpAction = computed(() => {
  if (!room.value?.pvp || room.value.status !== 'ACTIVE') return false
  return isDefenderSide.value ? Boolean(room.value.pendingDefenderSkillId) : Boolean(room.value.pendingPlayerSkillId)
})

const skillCooldown = (skill: Skill) => participantCooldowns.value?.[String(skill.id)] ?? 0

const resourcePercent = (current: number, max: number) => {
  if (!max || max <= 0) return 0
  return Math.max(0, Math.min(100, Math.round((current / max) * 100)))
}

const skillDisabledReason = (skill: Skill) => {
  if (!room.value) return ''
  if (actingSkillId.value === skill.id) return '施法中'
  if (inCultivation.value) return '闭关中不能出招'
  if (room.value.status !== 'ACTIVE') return '战斗已结束'
  if (hasSubmittedPvpAction.value) return '已出招，等待对手'
  const cooldown = skillCooldown(skill)
  if (cooldown > 0) return `冷却 ${cooldown} 回合`
  const fighter = participantFighter.value
  if (fighter && fighter.mp < skill.mpCost) return `灵力不足 ${fighter.mp}/${skill.mpCost}`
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

const toggleSupply = (code: string) => {
  selectedSupplyCodes.value = selectedSupplyCodes.value.includes(code) ? [] : [code]
}

const isSkillDisabled = (skill: Skill) => Boolean(skillDisabledReason(skill))

type BattleLogKind = 'damage' | 'heal' | 'shield' | 'skip' | 'finish' | 'start' | 'normal'

const battleResultOutcome = computed(() => {
  if (!room.value?.summary) {
    return null
  }
  const pvp = isPvpRoom.value
  if (pvp && !room.value.winnerId) {
    return {
      title: '切磋平局',
      tone: 'warning' as const,
      subtitle: `与 ${room.value.npc.name} 平分秋色`
    }
  }
  const won = String(room.value.winnerId ?? '') === currentBattlePlayerId.value
  return {
    title: pvp ? (won ? '切磋占优' : '切磋失利') : (won ? '斗法获胜' : '斗法失利'),
    tone: won ? 'success' as const : 'danger' as const,
    subtitle: pvp
      ? (won ? `胜过 ${room.value.npc.name}` : `不敌 ${room.value.npc.name}`)
      : (won ? `击败 ${room.value.npc.name}` : `败退于 ${room.value.npc.name}`)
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
const visibleBattleNarrative = computed(() => battleNarrative.value.slice(0, isPvpRoom.value ? 2 : 3))
const battleFollowUps = computed(() => room.value?.summary?.followUpActions ?? [])
const battleNextActions = computed(() => {
  const won = String(room.value?.winnerId ?? '') === currentBattlePlayerId.value
  const followUps = battleFollowUps.value.map((action) => ({
    actionType: action.actionType,
    label: action.label,
    routeTarget: action.routeTarget,
    confirmRequired: action.actionType === 'SECT_HELP'
  }))
  const pvpDefaults = [
    { actionType: 'RECORDS', label: '查看复盘', routeTarget: '/records', confirmRequired: false },
    { actionType: 'BATTLE', label: '继续斗法', routeTarget: '/battle', confirmRequired: false },
    { actionType: 'CHARACTER', label: '调整构筑', routeTarget: '/character', confirmRequired: false },
    { actionType: 'RANKINGS', label: '寻找对手', routeTarget: '/rankings', confirmRequired: false }
  ]
  const defaults = won
    ? [
        { actionType: 'INVENTORY', label: '整理背包', routeTarget: '/inventory', confirmRequired: false },
        { actionType: 'MARKET', label: '卖战利品', routeTarget: '/market', confirmRequired: false },
        { actionType: 'PROFESSION', label: '炼制补给', routeTarget: '/professions', confirmRequired: false },
        { actionType: 'EXPLORE', label: '继续游历', routeTarget: '/world', confirmRequired: false }
      ]
    : [
        { actionType: 'INVENTORY', label: '整理背包', routeTarget: '/inventory', confirmRequired: false },
        { actionType: 'CHARACTER', label: '构筑总检', routeTarget: '/character', confirmRequired: false },
        { actionType: 'PROFESSION', label: '炼制补给', routeTarget: '/professions', confirmRequired: false },
        { actionType: 'EXPLORE', label: '换地标', routeTarget: '/world', confirmRequired: false }
      ]
  const mergedDefaults = isPvpRoom.value ? pvpDefaults : defaults
  const seen = new Set<string>()
  return [...followUps, ...mergedDefaults].filter((action) => {
    if (!action.routeTarget || seen.has(action.routeTarget)) return false
    seen.add(action.routeTarget)
    return true
  }).slice(0, 4)
})

const battleResultCard = computed<GameResultCard | null>(() => {
  if (!room.value?.summary || !battleResultOutcome.value) return null
  const won = String(room.value.winnerId ?? '') === currentBattlePlayerId.value
  const pvp = isPvpRoom.value
  return {
    resultType: 'BATTLE',
    resultTypeName: pvp ? '切磋结果' : '斗法结果',
    title: battleResultOutcome.value.title,
    summary: pvp
      ? `${battleResultOutcome.value.subtitle}。切磋战报已归档，可据此调整功法和装备。`
      : `${battleResultOutcome.value.subtitle}。${won ? '战利品和战报已进入背包、坊市与复盘。' : '建议先整理补给、调整构筑或更换目标。'}`,
    severity: won ? 'IMPORTANT' : 'RISK',
    sourceType: room.value.sourceType || 'BATTLE',
    sourceId: room.value.sourceId || room.value.roomId,
    sourceName: room.value.sourceName || room.value.npc.name,
    routeTarget: pvp ? '/records' : '/inventory',
    highlights: [
      `输出 ${room.value.summary.totalDamageDealt}`,
      `承伤 ${room.value.summary.totalDamageTaken}`,
      `耗灵 ${room.value.summary.totalMpCost}`,
      ...battleRewards.value.slice(0, 2)
    ],
    linkedSystems: pvp ? ['斗法', '记录', '构筑'] : ['斗法', '背包', '坊市', '复盘'],
    nextRoutes: battleNextActions.value.map((action) => action.routeTarget),
    effects: {
      winnerId: room.value.winnerId,
      npcName: room.value.npc.name,
      rewards: battleRewards.value,
      totalDamageDealt: room.value.summary.totalDamageDealt,
      totalDamageTaken: room.value.summary.totalDamageTaken
    },
    nextActions: battleNextActions.value,
    idempotencyKey: `BATTLE:${room.value.roomId}:${room.value.roundNumber}`
  }
})

const targetSummary = computed(() => {
  const danger = localNpcTargets.value.filter((npc) => npc.recommendationLevel === 'DANGER' || npc.recommendationLevel === 'AVOID').length
  const viable = localNpcTargets.value.length - danger
  return {
    total: localNpcTargets.value.length,
    viable,
    danger
  }
})
const primaryBattleTarget = computed(() => {
  const targets = localNpcTargets.value
  if (!targets.length) return null
  return targets.find((npc) => npc.recommendationLevel === 'SAFE')
    || targets.find((npc) => npc.recommendationLevel === 'EVEN')
    || targets.find((npc) => npc.recommendationLevel === 'DANGER')
    || targets[0]
})
const battleCommandTitle = computed(() => {
  if (prepare.value) return `备战：${prepare.value.npcName}`
  if (!currentNode.value) return '先从世界地图定位敌踪'
  if (!primaryBattleTarget.value) return '当前位置暂无可用目标'
  if (currentNodeHasEncounters.value) return `追踪 ${primaryBattleTarget.value.name}`
  return `常规切磋：${primaryBattleTarget.value.name}`
})
const battleCommandDescription = computed(() => {
  if (prepare.value) return `${prepare.value.recommendation} · 胜率 ${prepare.value.estimatedWinRate}% · ${prepare.value.sourceName || battleContextTitle.value}`
  if (!currentNode.value) return '世界地图决定斗法目标池。先去风险地标，再从敌踪进入斗法。'
  if (!primaryBattleTarget.value) return '可以换一个风险更高或有敌踪的地标。'
  return `${battleContextDescription.value} · 推荐先推演，再进入备战。`
})
const battleCommandActionText = computed(() => {
  if (prepare.value) return '确认开战'
  if (!currentNode.value) return '去世界'
  if (!primaryBattleTarget.value) return '换地标'
  return '备战推荐目标'
})
const handleBattleCommand = async () => {
  if (prepare.value) {
    await startBattle(prepare.value.npcTemplateId, prepare.value.sourceType, prepare.value.sourceName)
    return
  }
  if (!currentNode.value || !primaryBattleTarget.value) {
    await router.push('/world')
    return
  }
  await prepareBattle(primaryBattleTarget.value.id, battleSourceType.value, battleSourceName.value)
}

const battleFlowChips = computed(() => [
  hasRouteBattleSource.value ? '目标推荐' : currentNodeHasEncounters.value ? '地标敌踪' : '常规切磋',
  `目标 ${targetSummary.value.total}`,
  `可试 ${targetSummary.value.viable}`,
  `高危 ${targetSummary.value.danger}`
])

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
const visibleBattleLogItems = computed(() => battleLogItems.value.slice().reverse())

const load = async () => {
  if (!authStore.token) {
    await router.push('/login')
    return
  }
  loading.value = true
  try {
    const [profile, npcList, bag, nodeMap] = await Promise.all([playerStore.refreshPlayer(), api.npcs(), api.inventory(), api.nodeWorldMap()])
    playerStore.setPlayer(profile)
    npcs.value = npcList
    inventory.value = bag
    world.value = nodeMap
    const roomQuery = typeof route.query.room === 'string' ? route.query.room : ''
    if (roomQuery && !room.value) {
      room.value = await api.battleRoom(roomQuery)
      unsubscribe?.()
      unsubscribe = subscribeBattle(room.value.roomId, (nextRoom) => {
        room.value = nextRoom
      })
      return
    }
    const npcQuery = typeof route.query.npc === 'string' ? Number(route.query.npc) : 0
    if (npcQuery > 0 && npcList.some((npc) => npc.id === npcQuery) && !room.value && !startingNpcId.value) {
      await prepareBattle(npcQuery, battleSourceType.value, battleSourceName.value)
    }
  } catch (err) {
    error.value = err instanceof Error ? err.message : '加载失败'
  } finally {
    loading.value = false
  }
}

const prepareBattle = async (npcTemplateId: number, sourceType: string | null = null, sourceName: string | null = null) => {
  error.value = ''
  preparingNpcId.value = npcTemplateId
  try {
    prepare.value = await api.battlePrepare(npcTemplateId, sourceType, sourceName)
    selectedSupplyCodes.value = []
    simulation.value = null
  } catch (err) {
    error.value = err instanceof Error ? err.message : '备战情报读取失败'
  } finally {
    preparingNpcId.value = null
  }
}

const startBattle = async (npcTemplateId: number, sourceType: string | null = null, sourceName: string | null = null) => {
  error.value = ''
  startingNpcId.value = npcTemplateId
  try {
    room.value = await api.startNpcBattle(npcTemplateId, sourceType || battleSourceType.value, battleSourceId.value, sourceName || battleSourceName.value, selectedSupplyCodes.value)
    selectedStance.value = 'BALANCED'
    inventory.value = await api.inventory()
    selectedSupplyCodes.value = []
    prepare.value = null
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
  <div class="full-height">
    <div v-if="error" class="global-toast">{{ error }}</div>

    <div v-if="error && loading === false && !player && npcs.length === 0" class="view-container">
      <section class="state-panel state-panel--tall">
        <strong>斗法数据载入失败</strong>
        <span>{{ error }}</span>
        <button class="btn btn-primary btn-small" type="button" @click="load">重新载入</button>
      </section>
    </div>

    <div v-else-if="loading && !room" class="view-container">
      <section class="loading-skeleton loading-skeleton--loose" aria-busy="true" aria-label="斗法数据加载中">
        <SkeletonBlock height="34px" width="36%" />
        <div class="loading-skeleton__row">
          <SkeletonBlock height="108px" />
          <SkeletonBlock height="108px" />
        </div>
        <div class="loading-skeleton__grid" style="--skeleton-columns: 3">
          <SkeletonBlock height="148px" />
          <SkeletonBlock height="148px" />
          <SkeletonBlock height="148px" />
        </div>
      </section>
    </div>

    <!-- 非战斗状态：妖兽试炼/切磋列表 -->
    <SplitLayout v-else-if="!room" narrow-title="论道与试炼">
      <template #aside>
        <div v-if="player" class="flex-col gap-2">
          <InfoRow label="你的战力" :value="player.powerScore" value-color="var(--color-warning)" />
          <InfoRow label="境界" :value="formatRealmWithLevel(player.realm, player.realmLevel)" />
        </div>

        <hr />
        <div class="battle-location-card">
          <span class="text-label">当前位置</span>
          <strong>{{ battleContextTitle }}</strong>
          <small>{{ battleContextDescription }}</small>
          <RouterLink class="btn btn-small btn-ghost" to="/world">更换地标</RouterLink>
        </div>
        <div class="battle-side-metrics">
          <div>
            <span class="text-label">目标</span>
            <strong>{{ targetSummary.total }}</strong>
          </div>
          <div>
            <span class="text-label">可试</span>
            <strong>{{ targetSummary.viable }}</strong>
          </div>
          <div>
            <span class="text-label">高危</span>
            <strong>{{ targetSummary.danger }}</strong>
          </div>
        </div>
      </template>

      <template #default>
        <PrimaryActionPanel
          eyebrow="斗法主行动"
          :title="battleCommandTitle"
          :description="battleCommandDescription"
          :chips="battleFlowChips"
          :primary-action="startingNpcId || preparingNpcId ? '处理中' : battleCommandActionText"
          :busy="Boolean(preparingNpcId) || Boolean(startingNpcId)"
          :disabled="inCultivation"
          @primary="handleBattleCommand">
          <template #actions>
            <button v-if="primaryBattleTarget" class="btn btn-ghost" type="button" :disabled="simulatingNpcId === primaryBattleTarget.id || inCultivation" @click="simulateNpc(primaryBattleTarget.id)">
              {{ simulatingNpcId === primaryBattleTarget.id ? '推演中' : '先推演' }}
            </button>
          </template>
        </PrimaryActionPanel>

        <div v-if="prepare" class="battle-prepare-panel">
          <div class="battle-prepare-panel__head">
            <div>
              <span class="text-label">战斗准备 · {{ prepare.sourceName || battleContextTitle }}</span>
              <h2>{{ prepare.npcName }} <span>{{ prepare.realmText }}</span></h2>
            </div>
            <span class="tag" :class="prepare.estimatedWinRate >= 50 ? 'tag-success' : 'tag-danger'">胜率 {{ prepare.estimatedWinRate }}%</span>
          </div>

          <div class="battle-prepare-location">
            <span class="text-label">地标上下文</span>
            <strong>{{ battleContextTitle }}</strong>
            <small>{{ battleContextDescription }}</small>
          </div>

          <div class="battle-prepare-stats">
            <div>
              <span>你的战力</span>
              <strong>{{ prepare.playerPowerScore }}</strong>
            </div>
            <div>
              <span>对手战力</span>
              <strong>{{ prepare.npcPowerScore }}</strong>
            </div>
            <div>
              <span>建议</span>
              <strong>{{ prepare.recommendation }}</strong>
            </div>
          </div>

          <div class="battle-prepare-grid">
            <div>
              <span class="text-label">行前准备</span>
              <p v-for="hint in prepare.preparationHints" :key="hint">{{ hint }}</p>
            </div>
            <div>
              <span class="text-label">失败分支</span>
              <p v-for="branch in prepare.failureBranches" :key="branch">{{ branch }}</p>
            </div>
            <div>
              <span class="text-label">撤退代价</span>
              <p v-for="cost in prepare.retreatCosts" :key="cost">{{ cost }}</p>
            </div>
          </div>

          <div class="surface-note">
            <div class="flex-row items-center justify-between gap-2">
              <span class="text-label">携带补给</span>
              <span class="text-label">最多 1 张符箓</span>
            </div>
            <div v-if="battleSupplies.length" class="flex-row gap-2 flex-wrap">
              <button
                v-for="item in battleSupplies"
                :key="item.code"
                type="button"
                class="btn btn-small"
                :class="selectedSupplyCodes.includes(item.code) ? 'btn-primary' : 'btn-ghost'"
                :title="item.description"
                @click="toggleSupply(item.code)">
                {{ item.name }} x{{ item.quantity }}
              </button>
            </div>
            <span v-else class="text-label">暂无可携带符箓，可在副业制符后再备战。</span>
          </div>

          <div class="flex-row items-center justify-between gap-2">
            <div class="flex-row gap-2 flex-wrap">
              <span v-for="system in prepare.linkedSystems" :key="system" class="tag tag-primary">{{ system }}</span>
            </div>
            <div class="flex-row gap-2">
              <button class="btn btn-ghost btn-small" type="button" @click="prepare = null">稍后再战</button>
              <button class="btn btn-danger btn-small" type="button" :disabled="startingNpcId === prepare.npcTemplateId || inCultivation" @click="startBattle(prepare.npcTemplateId, prepare.sourceType, prepare.sourceName)">
                {{ startingNpcId === prepare.npcTemplateId ? '开战中' : '确认开战' }}
              </button>
            </div>
          </div>
        </div>

        <!-- 推演结果面板 -->
        <div v-if="simulation" class="surface-note surface-note--loose">
          <div class="flex-row items-center justify-between">
            <span class="text-value">木人推演 · {{ simulation.npcName }}</span>
            <span class="tag" :class="simulation.estimatedWinRate > 50 ? 'tag-success' : 'tag-danger'">胜率预估 {{ simulation.estimatedWinRate }}%</span>
          </div>
          <div class="flex-row gap-4">
            <span class="text-label">战力对比：{{ simulation.playerPowerScore }} vs {{ simulation.npcPowerScore }}</span>
            <span class="text-label">预计鏖战 {{ simulation.estimatedRounds }} 回合</span>
          </div>
          <div class="flex-col gap-1">
            <span v-for="line in simulation.narrative" :key="line" class="text-label">{{ line }}</span>
          </div>
        </div>

        <section class="battle-target-details">
          <header class="battle-target-head">
            <div>
              <span class="text-label">{{ currentNodeHasEncounters ? '当前位置敌踪' : '更多可挑战目标' }}</span>
              <h3>{{ localNpcTargets.length }} 个目标</h3>
            </div>
            <button class="btn btn-small btn-ghost" type="button" @click="showTargetDrawer = true">选择目标</button>
          </header>
          <span class="text-label">主行动优先推荐一个目标，其余目标放入目标抽屉手动挑选。</span>
        </section>
      </template>
    </SplitLayout>

    <!-- 战斗状态：修仙战报流 -->
    <div v-else class="battle-room-layout">
      <!-- 战斗头部状态栏 -->
      <div class="battle-room-header">
        <div class="battle-room-side battle-room-side--player">
          <span class="text-value text-primary">{{ room.player.name }} <span class="text-label">({{ formatRealmWithLevel(room.player.realm, room.player.realmLevel) }})</span></span>
          <div class="battle-vital-stack">
            <div class="battle-vital battle-vital--hp" :title="`血量 ${room.player.hp}/${room.player.maxHp}`">
              <div class="battle-vital__head">
                <span>血量</span>
                <strong>{{ room.player.hp }}/{{ room.player.maxHp }}</strong>
              </div>
              <div class="battle-vital__track">
                <span :style="{ width: `${resourcePercent(room.player.hp, room.player.maxHp)}%` }"></span>
              </div>
            </div>
            <div class="battle-vital battle-vital--mp" :title="`灵力 ${room.player.mp}/${room.player.maxMp}`">
              <div class="battle-vital__head">
                <span>灵力</span>
                <strong>{{ room.player.mp }}/{{ room.player.maxMp }}</strong>
              </div>
              <div class="battle-vital__track">
                <span :style="{ width: `${resourcePercent(room.player.mp, room.player.maxMp)}%` }"></span>
              </div>
            </div>
          </div>
          <div v-if="room.supplies?.length" class="battle-supply-tags">
            <span v-for="supply in room.supplies" :key="supply.code" class="tag" :class="supply.consumed ? 'tag-danger' : 'tag-primary'">
              {{ supply.name }}{{ supply.consumed ? '已耗' : '待触发' }}
            </span>
          </div>
        </div>

        <div class="battle-room-center">
          <span class="text-value">第 {{ room.roundNumber }} 回合</span>
          <span v-if="room.status === 'ACTIVE'" class="tag tag-warning">{{ String(secondsLeft).padStart(2, '0') }}s</span>
          <span v-else class="tag" :class="String(room.winnerId ?? '') === currentBattlePlayerId ? 'tag-success' : 'tag-danger'">战斗结束</span>
        </div>

        <div class="battle-room-side battle-room-side--npc">
          <span class="text-value text-danger">{{ room.npc.name }} <span class="text-label">({{ formatRealmWithLevel(room.npc.realm, room.npc.realmLevel) }})</span></span>
          <div class="battle-vital-stack">
            <div class="battle-vital battle-vital--hp" :title="`血量 ${room.npc.hp}/${room.npc.maxHp}`">
              <div class="battle-vital__head">
                <span>血量</span>
                <strong>{{ room.npc.hp }}/{{ room.npc.maxHp }}</strong>
              </div>
              <div class="battle-vital__track">
                <span :style="{ width: `${resourcePercent(room.npc.hp, room.npc.maxHp)}%` }"></span>
              </div>
            </div>
            <div class="battle-vital battle-vital--mp" :title="`灵力 ${room.npc.mp}/${room.npc.maxMp}`">
              <div class="battle-vital__head">
                <span>灵力</span>
                <strong>{{ room.npc.mp }}/{{ room.npc.maxMp }}</strong>
              </div>
              <div class="battle-vital__track">
                <span :style="{ width: `${resourcePercent(room.npc.mp, room.npc.maxMp)}%` }"></span>
              </div>
            </div>
          </div>
        </div>
      </div>

      <!-- 战斗日志区 -->
      <div class="scroll-area flex-col gap-1 battle-log-panel">
        <div v-if="room.summary && battleResultOutcome" class="battle-result-panel">
          <div class="battle-result-panel__header">
            <div class="flex-col gap-1">
              <span class="text-label">战斗结算</span>
              <strong :class="`battle-result-panel__title--${battleResultOutcome.tone}`">{{ battleResultOutcome.title }}</strong>
              <small>{{ battleResultOutcome.subtitle }}</small>
            </div>
            <span class="tag" :class="battleResultOutcome.tone === 'success' ? 'tag-success' : (battleResultOutcome.tone === 'warning' ? 'tag-warning' : 'tag-danger')">
              {{ isPvpRoom ? '虚拟切磋' : `${room.roundNumber} 回合` }}
            </span>
          </div>

          <div class="battle-result-stats">
            <div v-for="stat in battleResultStats" :key="stat.label" class="battle-result-stat" :class="`battle-result-stat--${stat.tone}`">
              <span>{{ stat.label }}</span>
              <strong>{{ stat.value }}</strong>
            </div>
          </div>

          <div v-if="!isPvpRoom" class="battle-result-rewards">
            <span class="text-label">奖励</span>
            <div v-if="battleRewards.length > 0" class="battle-reward-list">
              <span v-for="reward in battleRewards" :key="reward" class="battle-reward-chip">{{ reward }}</span>
            </div>
            <span v-else class="text-label">无战利品</span>
          </div>

          <div class="battle-result-narrative">
            <span v-for="line in visibleBattleNarrative" :key="line">{{ line }}</span>
          </div>
        </div>

        <div class="battle-log-panel__head">
          <div>
            <span class="text-label">战报</span>
            <strong>{{ visibleBattleLogItems.length }} 条</strong>
          </div>
        </div>

        <div class="battle-log-list">
          <div v-for="item in visibleBattleLogItems" :key="item.id" class="battle-log-item" :class="`battle-log-item--${item.kind}`">
            <span class="battle-log-item__tag">{{ item.tag }}</span>
            <span class="battle-log-item__content">
              <small v-if="item.round">第 {{ item.round }} 回合</small>
              <strong>{{ item.detail }}</strong>
            </span>
            <span v-if="item.amount" class="battle-log-item__amount">{{ item.amount }}</span>
          </div>
        </div>
      </div>

      <!-- 战斗操作区 -->
      <div v-if="room.status === 'ACTIVE'" class="battle-action-panel">
        <div v-if="hasSubmittedPvpAction" class="surface-note">
          <span class="text-label">本回合已出招</span>
          <strong class="text-value">等待对手回应</strong>
        </div>
        <div class="battle-stance-row">
          <span class="text-label">架势</span>
          <div class="battle-stance-options">
            <button v-for="stance in stances" :key="stance.key"
                    class="btn btn-small"
                    :class="selectedStance === stance.key ? 'btn-primary' : 'btn-ghost'"
                    :title="stance.desc"
                    :disabled="inCultivation"
                    @click="selectedStance = stance.key">
              {{ stance.label }}
            </button>
          </div>
        </div>

        <div class="battle-skill-row">
          <button v-for="skill in usableSkills" :key="skill.id"
                  class="btn btn-ghost btn-bordered"
                  :disabled="isSkillDisabled(skill)"
                  :title="skillDisabledReason(skill) || skill.description"
                  @click="useSkill(skill.id)">
            <span class="text-value">{{ skill.name }}</span>
            <span class="text-label text-sm">({{ skillMeta(skill) }})</span>
          </button>
          <span v-if="usableSkills.length === 0" class="text-label">尚未掌握可用神通。</span>
        </div>
      </div>

      <div v-else class="battle-action-panel battle-action-panel--finished">
        <NextActions
          v-if="battleResultCard"
          :card="battleResultCard"
          :actions="battleNextActions"
          :max="3" />
      </div>

    </div>

    <SideDrawer :show="showTargetDrawer" title="可挑战目标" eyebrow="斗法目标" @close="showTargetDrawer = false">
      <div class="scroll-area item-list battle-target-list">
        <article v-for="npc in localNpcTargets" :key="npc.id" class="item-row item-row--stack">
          <div class="item-row__main">
            <div class="item-row__title">
              <span class="text-value">{{ npc.name }}</span>
              <span class="tag">{{ formatRealmWithLevel(npc.realm, npc.realmLevel) }}</span>
              <span class="text-label">战力 {{ npc.powerScore }}</span>
            </div>
            <div class="flex-row gap-2">
              <span class="tag">{{ npc.regionName || '未知区域' }}</span>
              <span class="text-label">区域门槛 {{ formatRealm(npc.regionMinRealm || npc.realm) }}</span>
              <span v-if="npc.regionRiskLevel !== null" class="text-label">风险 {{ npc.regionRiskLevel }}</span>
            </div>
            <span class="text-label">{{ npc.profileText }}</span>
          </div>

          <div class="item-row__actions">
            <span class="text-label text-sm" :class="recommendationClass(npc.recommendationLevel)">
              {{ npc.recommendation }}
            </span>
            <button class="btn btn-small btn-ghost" :disabled="simulatingNpcId === npc.id || inCultivation" @click="simulateNpc(npc.id)">
              {{ simulatingNpcId === npc.id ? '推演中' : '推演' }}
            </button>
            <button class="btn btn-small btn-danger" :disabled="preparingNpcId === npc.id || inCultivation" @click="prepareBattle(npc.id, battleSourceType, battleSourceName)">
              {{ preparingNpcId === npc.id ? '备战中' : '备战' }}
            </button>
          </div>
        </article>
      </div>
    </SideDrawer>
  </div>
</template>
