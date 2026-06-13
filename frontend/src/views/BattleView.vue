<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import { api, authStore, type BattleFighter, type BattlePrepare, type BattleRoom, type GameResultCard, type InventoryItem, type NodeWorldMap, type Skill } from '../services/api'
import { subscribeBattle } from '../services/battleSocket'
import { usePlayerStore } from '../stores/player'
import { formatElement, formatRealmWithLevel, formatStatus } from '../utils/format'
import SplitLayout from '../components/SplitLayout.vue'
import InfoRow from '../components/InfoRow.vue'
import NextActions from '../components/NextActions.vue'
import PrimaryActionPanel from '../components/PrimaryActionPanel.vue'
import SkeletonBlock from '../components/SkeletonBlock.vue'

const router = useRouter()
const route = useRoute()
const playerStore = usePlayerStore()
const player = playerStore.player
const inventory = ref<InventoryItem[]>([])
const room = ref<BattleRoom | null>(null)
const prepare = ref<BattlePrepare | null>(null)
const world = ref<NodeWorldMap | null>(null)
const loading = ref(true)
const error = ref('')
const now = ref(Date.now())
const actingSkillId = ref<number | null>(null)
const startingBattle = ref(false)
const selectedStance = ref('BALANCED')
const preparingSource = ref(false)
const selectedSupplyCodes = ref<string[]>([])
let unsubscribe: (() => void) | null = null
let timer: number | undefined
let timeoutRefreshing = false

const stances = [
  { key: 'BALANCED', label: '平', title: '平衡', desc: '无额外修正' },
  { key: 'ATTACK', label: '攻', title: '攻势', desc: '伤害提高，承伤略增' },
  { key: 'DEFENSE', label: '守', title: '守势', desc: '承伤降低，伤害略降' },
  { key: 'CHARGE', label: '蓄', title: '蓄势', desc: '本回合承伤提高，下次出招强化' }
]

const usableSkills = computed<Skill[]>(() => (player.value?.skills ?? []).filter((skill) => skill.equipped && skill.type !== 'PASSIVE'))
const battleSupplies = computed(() => inventory.value.filter((item) => item.code === 'SHADOW_RETREAT_TALISMAN' && item.quantity > 0))
const inCultivation = computed(() => player.value?.cultivationStatus === 'CULTIVATING')
const currentNode = computed(() => world.value?.currentNode || null)
const routeSourceType = computed(() => typeof route.query.sourceType === 'string' ? route.query.sourceType : null)
const routeSourceId = computed(() => typeof route.query.sourceId === 'string' ? route.query.sourceId : null)
const routeSourceName = computed(() => typeof route.query.sourceName === 'string' ? route.query.sourceName : null)
const battleContextTitle = computed(() => currentNode.value ? `${currentNode.value.name} · ${currentNode.value.nodeTypeName}` : '当前位置未定位')
const battleContextDescription = computed(() => {
  if (!currentNode.value) return '从世界地图抵达地标后，斗法目标会按当前位置敌踪和风险理解。'
  const traces = currentNode.value.encounterTags.length ? `敌踪：${currentNode.value.encounterTags.join('、')}` : '暂无明确敌踪'
  return `${currentNode.value.continentName} / ${currentNode.value.zoneName} · 风险 ${currentNode.value.dangerLevel} · ${traces}`
})
const hasRouteBattleSource = computed(() => Boolean(routeSourceType.value && routeSourceId.value))
const battleEntryDescription = computed(() => {
  if (!hasRouteBattleSource.value) return battleContextDescription.value
  return `由${routeSourceName.value || '世界地图'}带入斗法准备；系统会按该来源记录战报、目标进度和后续去向。`
})
const battleSourceType = computed(() => routeSourceType.value)
const battleSourceId = computed(() => routeSourceId.value)
const battleSourceName = computed(() => routeSourceName.value || currentNode.value?.name || null)
const secondsLeft = computed(() => {
  if (!room.value) return 0
  return Math.max(0, Math.ceil((new Date(room.value.turnDeadline).getTime() - now.value) / 1000))
})

const currentBattlePlayerId = computed(() => String(player.value?.id ?? ''))
const isPvpRoom = computed(() => Boolean(room.value?.pvp))
const isWorldBossRoom = computed(() => room.value?.sourceType === 'WORLD_BOSS')
const isDefenderSide = computed(() => Boolean(room.value?.pvp && String(room.value.defenderPlayerId ?? '') === currentBattlePlayerId.value))

const fallbackFighter = (side: 'ALLY' | 'ENEMY'): BattleFighter => ({
  id: side,
  name: side === 'ALLY' ? '我方' : '对手',
  type: side === 'ALLY' ? 'PLAYER' : 'NPC',
  refId: '',
  spiritRoot: '',
  realm: 'QI_REFINING',
  realmLevel: 1,
  hp: 0,
  maxHp: 0,
  mp: 0,
  maxMp: 0,
  attack: 0,
  defense: 0,
  buffs: []
})
const unitFighter = (side: 'ALLY' | 'ENEMY') => room.value?.units?.find((unit) => unit.side === side)?.fighter || null
const battlePlayer = computed(() => unitFighter('ALLY') || room.value?.player || fallbackFighter('ALLY'))
const battleNpc = computed(() => unitFighter('ENEMY') || room.value?.npc || fallbackFighter('ENEMY'))
const opponentName = computed(() => battleNpc.value.name)
const participantFighter = computed(() => isDefenderSide.value ? battleNpc.value : battlePlayer.value)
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
      subtitle: `与 ${opponentName.value} 平分秋色`
    }
  }
  const won = String(room.value.winnerId ?? '') === currentBattlePlayerId.value
  return {
    title: pvp ? (won ? '切磋占优' : '切磋失利') : (won ? '斗法获胜' : '斗法失利'),
    tone: won ? 'success' as const : 'danger' as const,
    subtitle: pvp
      ? (won ? `胜过 ${opponentName.value}` : `不敌 ${opponentName.value}`)
      : (won ? `击败 ${opponentName.value}` : `败退于 ${opponentName.value}`)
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
const worldBossContributionLog = computed(() => (room.value?.battleLog ?? []).find((log) => log.startsWith('世界 Boss：')) || '')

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
    { actionType: 'WORLD', label: '处理敌踪', routeTarget: '/world?intent=ENCOUNTER', confirmRequired: false },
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
  const worldBossDefaults = [
    { actionType: 'WORLD_BOSS', label: '查看贡献', routeTarget: '/world-boss', confirmRequired: false },
    { actionType: 'WORLD', label: '回到世界', routeTarget: '/world', confirmRequired: false },
    { actionType: 'CHARACTER', label: '调整构筑', routeTarget: '/character', confirmRequired: false },
    { actionType: 'RECORDS', label: '查看复盘', routeTarget: '/records', confirmRequired: false }
  ]
  const mergedDefaults = isPvpRoom.value ? pvpDefaults : (isWorldBossRoom.value ? worldBossDefaults : defaults)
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
  const worldBoss = isWorldBossRoom.value
  return {
    resultType: 'BATTLE',
    resultTypeName: pvp ? '切磋结果' : (worldBoss ? '世界Boss战报' : '斗法结果'),
    title: battleResultOutcome.value.title,
    summary: worldBoss
      ? `${battleResultOutcome.value.subtitle}。${worldBossContributionLog.value || '本场输出已按战斗记录尝试结算为世界 Boss 贡献。'}`
      : pvp
      ? `${battleResultOutcome.value.subtitle}。切磋战报已归档，可据此调整功法和装备。`
      : `${battleResultOutcome.value.subtitle}。${won ? '战利品和战报已进入背包、坊市与复盘。' : '建议先整理补给、调整构筑或更换目标。'}`,
    severity: won ? 'IMPORTANT' : 'RISK',
    sourceType: room.value.sourceType || 'BATTLE',
    sourceId: room.value.sourceId || room.value.roomId,
    sourceName: room.value.sourceName || opponentName.value,
    routeTarget: worldBoss ? '/world-boss' : (pvp ? '/records' : '/inventory'),
    highlights: [
      `输出 ${room.value.summary.totalDamageDealt}`,
      `承伤 ${room.value.summary.totalDamageTaken}`,
      `耗灵 ${room.value.summary.totalMpCost}`,
      ...battleRewards.value.slice(0, 2)
    ],
    linkedSystems: worldBoss ? ['世界Boss', '贡献', '复盘'] : (pvp ? ['斗法', '记录', '构筑'] : ['斗法', '背包', '坊市', '复盘']),
    nextRoutes: battleNextActions.value.map((action) => action.routeTarget),
    effects: {
      winnerId: room.value.winnerId,
      npcName: opponentName.value,
      rewards: battleRewards.value,
      totalDamageDealt: room.value.summary.totalDamageDealt,
      totalDamageTaken: room.value.summary.totalDamageTaken
    },
    nextActions: battleNextActions.value,
    idempotencyKey: `BATTLE:${room.value.roomId}:${room.value.roundNumber}`
  }
})

const battleSourceLabel = computed(() => {
  if (routeSourceType.value === 'WORLD_NODE_CORE') return '地标核心'
  if (routeSourceType.value === 'WORLD_NODE') return '地标敌踪'
  return '未选择来源'
})
const battleCommandTitle = computed(() => {
  if (prepare.value) return `备战：${prepare.value.npcName}`
  if (!hasRouteBattleSource.value) return '从世界地图选择斗法目标'
  return `读取${battleSourceLabel.value}`
})
const battleCommandDescription = computed(() => {
  if (prepare.value) return `${prepare.value.recommendation} · 胜率 ${prepare.value.estimatedWinRate}% · ${prepare.value.sourceName || battleContextTitle.value}`
  if (!hasRouteBattleSource.value) return '斗法目标由世界地图、敌踪挑战或地标核心决定。当前页面不会从 URL 读取 NPC。'
  return `${battleEntryDescription.value} · 进入备战后可确认战力差距、补给和撤退代价。`
})
const battleCommandActionText = computed(() => {
  if (prepare.value) return '确认开战'
  if (!hasRouteBattleSource.value) return '去世界'
  return '读取备战'
})
const handleBattleCommand = async () => {
  if (prepare.value) {
    await startBattle()
    return
  }
  if (!hasRouteBattleSource.value) {
    await router.push('/world')
    return
  }
  await prepareBattle()
}

const battleFlowChips = computed(() => [
  battleSourceLabel.value,
  battleSourceName.value || '来源待确认',
  currentNode.value ? `风险 ${currentNode.value.dangerLevel}` : '未定位'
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
    tag = log.includes(battlePlayer.value.name) ? '出招' : '受击'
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
    const [profile, bag, nodeMap] = await Promise.all([playerStore.refreshPlayer(), api.inventory(), api.nodeWorldMap()])
    playerStore.setPlayer(profile)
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
    if (hasRouteBattleSource.value && !room.value && !startingBattle.value && !preparingSource.value) {
      await prepareBattle()
    }
  } catch (err) {
    error.value = err instanceof Error ? err.message : '加载失败'
  } finally {
    loading.value = false
  }
}

const prepareBattle = async () => {
  if (!battleSourceType.value || !battleSourceId.value) {
    error.value = '请先从世界地图选择敌踪或核心守关'
    return
  }
  error.value = ''
  preparingSource.value = true
  try {
    prepare.value = await api.battleSourcePrepare(battleSourceType.value, battleSourceId.value, battleSourceName.value)
    selectedSupplyCodes.value = []
  } catch (err) {
    error.value = err instanceof Error ? err.message : '备战情报读取失败'
  } finally {
    preparingSource.value = false
  }
}

const startBattle = async () => {
  if (!battleSourceType.value || !battleSourceId.value) {
    error.value = '请先从世界地图选择敌踪或核心守关'
    return
  }
  error.value = ''
  startingBattle.value = true
  try {
    room.value = await api.startSourceBattle(battleSourceType.value, battleSourceId.value, prepare.value?.sourceName || battleSourceName.value, selectedSupplyCodes.value)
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
    startingBattle.value = false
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

    <div v-if="error && loading === false && !player && !world" class="view-container">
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

    <!-- 非战斗状态：世界来源备战 -->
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
            <span class="text-label">来源</span>
            <strong>{{ hasRouteBattleSource ? '已选' : '未选' }}</strong>
          </div>
          <div>
            <span class="text-label">类型</span>
            <strong>{{ battleSourceLabel }}</strong>
          </div>
          <div>
            <span class="text-label">地标</span>
            <strong>{{ battleSourceName || '待定' }}</strong>
          </div>
        </div>
      </template>

      <template #default>
        <PrimaryActionPanel
          eyebrow="斗法主行动"
          :title="battleCommandTitle"
          :description="battleCommandDescription"
          :chips="battleFlowChips"
          :primary-action="startingBattle || preparingSource ? '处理中' : battleCommandActionText"
          :busy="preparingSource || startingBattle"
          :disabled="inCultivation"
          @primary="handleBattleCommand" />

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
              <button class="btn btn-danger btn-small" type="button" :disabled="startingBattle || inCultivation" @click="startBattle">
                {{ startingBattle ? '开战中' : '确认开战' }}
              </button>
            </div>
          </div>
        </div>

        <section v-if="!prepare" class="battle-target-details">
          <span class="text-label">斗法目标由世界地图决定：在地标对敌踪发起挑战或迎战核心守关，即会带入对应来源。</span>
          <RouterLink class="btn btn-small btn-ghost" to="/world">回到世界地图</RouterLink>
        </section>
      </template>
    </SplitLayout>

    <!-- 战斗状态：修仙战报流 -->
    <div v-else class="battle-room-layout">
      <!-- 战斗头部状态栏 -->
      <div class="battle-room-header">
        <div class="battle-room-side battle-room-side--player">
          <span class="text-value text-primary">{{ battlePlayer.name }} <span class="text-label">({{ formatRealmWithLevel(battlePlayer.realm, battlePlayer.realmLevel) }})</span></span>
          <div class="battle-vital-stack">
            <div class="battle-vital battle-vital--hp" :title="`血量 ${battlePlayer.hp}/${battlePlayer.maxHp}`">
              <div class="battle-vital__head">
                <span>血量</span>
                <strong>{{ battlePlayer.hp }}/{{ battlePlayer.maxHp }}</strong>
              </div>
              <div class="battle-vital__track">
                <span :style="{ width: `${resourcePercent(battlePlayer.hp, battlePlayer.maxHp)}%` }"></span>
              </div>
            </div>
            <div class="battle-vital battle-vital--mp" :title="`灵力 ${battlePlayer.mp}/${battlePlayer.maxMp}`">
              <div class="battle-vital__head">
                <span>灵力</span>
                <strong>{{ battlePlayer.mp }}/{{ battlePlayer.maxMp }}</strong>
              </div>
              <div class="battle-vital__track">
                <span :style="{ width: `${resourcePercent(battlePlayer.mp, battlePlayer.maxMp)}%` }"></span>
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
          <span class="text-value text-danger">{{ battleNpc.name }} <span class="text-label">({{ formatRealmWithLevel(battleNpc.realm, battleNpc.realmLevel) }})</span></span>
          <div class="battle-vital-stack">
            <div class="battle-vital battle-vital--hp" :title="`血量 ${battleNpc.hp}/${battleNpc.maxHp}`">
              <div class="battle-vital__head">
                <span>血量</span>
                <strong>{{ battleNpc.hp }}/{{ battleNpc.maxHp }}</strong>
              </div>
              <div class="battle-vital__track">
                <span :style="{ width: `${resourcePercent(battleNpc.hp, battleNpc.maxHp)}%` }"></span>
              </div>
            </div>
            <div class="battle-vital battle-vital--mp" :title="`灵力 ${battleNpc.mp}/${battleNpc.maxMp}`">
              <div class="battle-vital__head">
                <span>灵力</span>
                <strong>{{ battleNpc.mp }}/{{ battleNpc.maxMp }}</strong>
              </div>
              <div class="battle-vital__track">
                <span :style="{ width: `${resourcePercent(battleNpc.mp, battleNpc.maxMp)}%` }"></span>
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
  </div>
</template>
