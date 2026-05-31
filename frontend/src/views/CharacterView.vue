<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref } from 'vue'
import { RouterLink, useRouter } from 'vue-router'
import { api, type CultivationPath, type Equipment, type Title } from '../services/api'
import { usePlayerStore } from '../stores/player'
import { formatRarity, formatRealmWithLevel, formatSkillPath, formatSpiritRoot } from '../utils/format'
import SplitLayout from '../components/SplitLayout.vue'
import Modal from '../components/Modal.vue'
import ListItem from '../components/ListItem.vue'
import InfoRow from '../components/InfoRow.vue'
import ModuleFlowPanel from '../components/ModuleFlowPanel.vue'

const playerStore = usePlayerStore()
const router = useRouter()
const player = playerStore.player
const titles = ref<Title[]>([])
const cultivationPaths = ref<CultivationPath[]>([])
const error = ref('')

type CharacterTab = 'equipment' | 'skills' | 'achievements'
type BuildFlow = {
  key: 'gear' | 'skills' | 'breakthrough' | 'verify'
  label: string
  title: string
  description: string
  action: string
  tab?: CharacterTab
  route?: string
}

const activeTab = ref<CharacterTab>('equipment')
const selectedEquipment = ref<Equipment | null>(null)
let refreshQueued = false

const characterViewModes = [
  { key: 'equipment', label: '看装备', description: '检查四件装备、强化、修理和空缺部位。' },
  { key: 'skills', label: '看功法', description: '只看当前构筑摘要，具体学习和参悟去功法页。' },
  { key: 'achievements', label: '看名望', description: '只看称号与名望概况，具体目标去名望页。' }
]

const equipmentSlots = ['WEAPON', 'ARMOR', 'TALISMAN', 'BOOTS']

const equippedTitle = computed(() => titles.value.find((title) => title.equipped) ?? null)
const acquiredTitleCount = computed(() => titles.value.filter((t) => t.acquired).length)
const inCultivation = computed(() => player.value?.cultivationStatus === 'CULTIVATING')
const currentPath = computed(() => cultivationPaths.value.find((path) => path.selected) || null)
const pathUnlockText = computed(() => cultivationPaths.value.find((path) => path.lockedReason)?.lockedReason || '练气 3 层后开启')
const equippedSkillCount = computed(() => player.value?.skills.filter((skill) => skill.equipped).length || 0)
const learnedSkillCount = computed(() => player.value?.skills.filter((skill) => skill.learned).length || 0)
const activeSkillCount = computed(() => player.value?.skills.filter((skill) => skill.equipped && skill.type !== 'PASSIVE').length || 0)
const passiveSkillCount = computed(() => player.value?.skills.filter((skill) => skill.equipped && skill.type === 'PASSIVE').length || 0)
const recommendedSkillPaths = computed(() => currentPath.value?.recommendedSkillPaths || [])
const missingEquipmentSlots = computed(() => equipmentSlots.filter((slot) => !(player.value?.equipment || []).some((eq) => eq.slot === slot)))
const upgradeableEquipmentCount = computed(() => player.value?.equipment.filter((eq) => eq.upgradeSpiritStoneCost > 0).length || 0)
const expGap = computed(() => Math.max(0, (player.value?.nextBreakthroughExp || 0) - (player.value?.exp || 0)))
const activeCharacterMode = computed(() => characterViewModes.find((mode) => mode.key === activeTab.value) || characterViewModes[0])
const activeCharacterCount = computed(() => {
  if (activeTab.value === 'equipment') return `${player.value?.equipment.length || 0}/4`
  if (activeTab.value === 'skills') return `${equippedSkillCount.value}/4`
  return `${acquiredTitleCount.value}/${titles.value.length}`
})
const equippedSkills = computed(() => [...(player.value?.skills || [])].filter((skill) => skill.equipped))
const highlightedSkills = computed(() => [...(player.value?.skills || [])]
  .sort((a, b) => {
    const score = (skill: { equipped: boolean; learned: boolean; type: string }) =>
      (skill.equipped ? 0 : 4) + (skill.type === 'PASSIVE' ? 1 : 0) + (skill.learned ? 0 : 1)
    return score(a) - score(b)
  })
  .slice(0, 3))

const growthSteps = computed<BuildFlow[]>(() => {
  const missingSlots = missingEquipmentSlots.value.map(slotLabel)
  return [
    {
      key: 'gear',
      label: '装备整备',
      title: missingSlots.length ? `缺 ${missingSlots.join(' / ')}` : `装备 ${player.value?.equipment.length || 0}/4`,
      description: missingSlots.length ? '先回背包换装，背包没有法器再回世界获取。' : upgradeableEquipmentCount.value ? `${upgradeableEquipmentCount.value} 件装备仍可强化或修理。` : '装备齐整，可以进入功法或实战验证。',
      action: missingSlots.length ? '整理背包' : '看装备',
      tab: missingSlots.length ? undefined : 'equipment',
      route: missingSlots.length ? '/inventory' : undefined
    },
    {
      key: 'skills',
      label: '功法构筑',
      title: currentPath.value ? `功法 ${equippedSkillCount.value}/4` : '先确定道途',
      description: currentPath.value
        ? recommendedSkillPaths.value.length ? `推荐方向：${recommendedSkillPaths.value.map(formatSkillPath).join(' / ')}` : '主动和被动功法决定战斗手感，详细调整去功法页。'
        : `路线会影响功法推荐。当前条件：${pathUnlockText.value}`,
      action: currentPath.value && equippedSkillCount.value >= 4 ? '看摘要' : '去功法页',
      tab: currentPath.value && equippedSkillCount.value >= 4 ? 'skills' : undefined,
      route: currentPath.value && equippedSkillCount.value >= 4 ? undefined : '/skills'
    },
    {
      key: 'breakthrough',
      label: '破境准备',
      title: expGap.value <= 0 ? '修为已足，可回洞府' : `还差 ${expGap.value} 修为`,
      description: expGap.value <= 0 ? '构筑检查后回洞府结算闭关和破境材料。' : '修为不足时回世界、斗法或洞府积累，再回构筑复核。',
      action: expGap.value <= 0 ? '回洞府' : '去世界',
      route: expGap.value <= 0 ? '/' : '/world'
    },
    {
      key: 'verify',
      label: '实战验证',
      title: '用斗法检验构筑',
      description: '装备、功法和路线不是终点，下一步用战斗或世界事件验证强度。',
      action: '去斗法',
      route: '/battle'
    }
  ]
})

const primaryBuildAction = computed(() => {
  const missingSlots = missingEquipmentSlots.value.map(slotLabel)
  if (inCultivation.value) {
    return {
      label: '行动锁定',
      title: '闭关中先回洞府',
      description: '闭关状态下不能强化、修理或调整装备，先出关再处理构筑。',
      action: '回洞府',
      route: '/',
      tab: undefined as CharacterTab | undefined
    }
  }
  if (!currentPath.value) {
    return {
      label: '道途未定',
      title: '先确定修行路线',
      description: `路线会影响功法推荐和成长目标。当前条件：${pathUnlockText.value}`,
      action: '看功法路线',
      route: '/skills',
      tab: 'skills' as CharacterTab
    }
  }
  if (missingSlots.length) {
    return {
      label: '装备缺口',
      title: `补齐 ${missingSlots.join(' / ')}`,
      description: '装备空位会直接压低战力，先从背包换装或回世界获取法器。',
      action: '整理背包',
      route: '/inventory',
      tab: 'equipment' as CharacterTab
    }
  }
  if (upgradeableEquipmentCount.value > 0) {
    return {
      label: '装备提升',
      title: `${upgradeableEquipmentCount.value} 件装备可强化`,
      description: '强化或修理后再去斗法验证，能减少战斗中的硬属性短板。',
      action: '看装备',
      route: undefined,
      tab: 'equipment' as CharacterTab
    }
  }
  if (equippedSkillCount.value < 4) {
    return {
      label: '功法未满',
      title: `功法装配 ${equippedSkillCount.value}/4`,
      description: recommendedSkillPaths.value.length ? `当前道途推荐：${recommendedSkillPaths.value.map(formatSkillPath).join(' / ')}` : '先去功法页补齐主动和被动构筑。',
      action: '去功法页',
      route: '/skills',
      tab: 'skills' as CharacterTab
    }
  }
  if (expGap.value <= 0) {
    return {
      label: '破境准备',
      title: '修为已足，可回洞府破境',
      description: '构筑已基本成型，先回洞府确认材料和破境条件。',
      action: '回洞府',
      route: '/',
      tab: undefined as CharacterTab | undefined
    }
  }
  return {
    label: '实战验证',
    title: '去斗法验证当前构筑',
    description: '装备、功法和路线已有基础，下一步用战斗或世界事件验证强度。',
    action: '去斗法',
    route: '/battle',
    tab: undefined as CharacterTab | undefined
  }
})

const characterFlowChips = computed(() => [
  primaryBuildAction.value.label,
  currentPath.value ? currentPath.value.pathName : '未定道途',
  `功法 ${equippedSkillCount.value}/4`,
  `装备 ${player.value?.equipment.length || 0}/4`,
  `破境差 ${expGap.value}`
])

const characterFlowStates = computed(() => [
  {
    label: '当前路线',
    title: currentPath.value ? `${currentPath.value.pathName} Lv.${currentPath.value.level}` : '未定路线',
    description: currentPath.value ? currentPath.value.nextNode : pathUnlockText.value
  },
  {
    label: '战力评估',
    title: String(player.value?.powerScore || 0),
    description: player.value ? `攻击 ${player.value.attack} · 防御 ${player.value.defense}` : '等待角色数据。'
  },
  {
    label: '回流出口',
    title: '背包 / 功法 / 洞府 / 斗法',
    description: '整备结果先在构筑页总检，再回主循环。'
  }
])

const formatEffectExpire = (expiresAt: string | null) => {
  if (!expiresAt) return '常驻'
  const remain = Math.max(0, new Date(expiresAt).getTime() - Date.now())
  const hours = Math.floor(remain / 3_600_000)
  const minutes = Math.ceil((remain % 3_600_000) / 60_000)
  if (hours <= 0) return `${minutes} 分钟后消散`
  return `${hours} 小时 ${minutes} 分钟后消散`
}

const slotLabel = (slot: string) => {
  const labels: Record<string, string> = { WEAPON: '法器', ARMOR: '护甲', TALISMAN: '护符', BOOTS: '步履' }
  return labels[slot] || slot
}

const titleAttrText = (title: Title | null) => {
  if (!title) return '暂无称号加持'
  try {
    const parsed = JSON.parse(title.attrJson || '{}') as Record<string, number>
    const labels: Record<string, string> = { hp: '气血', mp: '灵力', attack: '攻击', defense: '防御' }
    const parts = Object.entries(parsed).filter(([, v]) => Number(v) > 0).map(([k, v]) => `${labels[k] || k} +${v}`)
    return parts.length ? parts.join(' / ') : '纪念称号'
  } catch {
    return '称号属性待鉴定'
  }
}

const equipmentTooltip = (eq: Equipment) => {
  let tip = `等级 ${eq.level} | 耐久 ${eq.durability}/${eq.maxDurability}\n`
  tip += `基础：攻+${eq.attackBonus} 防+${eq.defenseBonus} 血+${eq.hpBonus} 灵+${eq.mpBonus}`
  try {
    const parsed = JSON.parse(eq.affixJson || '{}') as Record<string, number>
    const parts = Object.entries(parsed).filter(([, v]) => Number(v) > 0).map(([k, v]) => `${k} +${v}`)
    if (parts.length) tip += `\n词缀：${parts.join(' / ')}`
  } catch {}
  return tip
}

const parseEquipmentAffix = (json: string) => {
  try {
    const parsed = JSON.parse(json || '{}') as Record<string, number>
    return Object.entries(parsed).filter(([, v]) => Number(v) > 0)
  } catch {
    return []
  }
}

const repairCostText = (eq: Equipment) => {
  const missing = Math.max(0, eq.maxDurability - eq.durability)
  if (missing <= 0) return '耐久已满'
  const spiritStoneCost = missing * 3
  const materialCost = Math.max(1, Math.ceil(missing / 20))
  return `修理需 ${spiritStoneCost} 灵石 / 凝露草 x${materialCost}`
}

const upgradeCostText = (eq: Equipment) => {
  if (eq.upgradeSpiritStoneCost <= 0) return '已达强化上限'
  return `强化需 ${eq.upgradeSpiritStoneCost} 灵石 / 狼妖牙 x${Math.max(1, eq.level)}`
}

const upgradeEquipment = async (eq: Equipment) => {
  if (inCultivation.value) return
  try { playerStore.setPlayer(await api.upgradeEquipment(eq.id)) } catch (err) { error.value = errorMessage(err, '强化失败') }
}

const repairEquipment = async (eq: Equipment) => {
  if (inCultivation.value) return
  try { playerStore.setPlayer(await api.repairEquipment(eq.id)) } catch (err) { error.value = errorMessage(err, '修理失败') }
}

const unequip = async (id: number) => {
  if (inCultivation.value) return
  try { playerStore.setPlayer(await api.unequipItem(id)) } catch (err) { error.value = errorMessage(err, '卸下失败') }
}

const load = async () => {
  try {
    const [profile, tits, paths] = await Promise.all([
      playerStore.refreshPlayer(), api.titles(), api.cultivationPaths()
    ])
    playerStore.setPlayer(profile)
    titles.value = tits
    cultivationPaths.value = paths
  } catch (err) { error.value = errorMessage(err, '角色加载失败') }
}

const queueRefresh = () => {
  if (refreshQueued) return
  refreshQueued = true
  window.setTimeout(() => {
    refreshQueued = false
    void load()
  }, 120)
}

const selectPath = async (code: string) => {
  try {
    cultivationPaths.value = await api.selectCultivationPath(code)
  } catch (err) {
    error.value = errorMessage(err, '路线选择失败')
  }
}

const applyGrowthStep = (step: BuildFlow) => {
  if (step.tab) activeTab.value = step.tab
  if (step.route) {
    void router.push(step.route)
  }
}

const applyPrimaryBuildAction = () => {
  const action = primaryBuildAction.value
  if (action.tab) activeTab.value = action.tab
  if (action.route) {
    void router.push(action.route)
  }
}

const errorMessage = (err: unknown, fallback: string) => err instanceof Error ? err.message : fallback

onMounted(() => {
  load()
  window.addEventListener('xiuxian:player-updated', queueRefresh)
})

onUnmounted(() => {
  window.removeEventListener('xiuxian:player-updated', queueRefresh)
})
</script>

<template>
  <SplitLayout v-if="player" :error="error" narrow-title="角色内观">
    <template #aside>
      <div class="flex-row items-center gap-2">
          <h1>{{ player.nickname }}</h1>
          <span class="tag tag-primary">{{ formatRealmWithLevel(player.realm, player.realmLevel) }}</span>
        </div>

        <div class="flex-col gap-2" style="margin-top: 16px;">
          <InfoRow label="战力评估" :value="player.powerScore" value-color="var(--color-warning)" />
          <InfoRow label="基础攻击" :value="player.attack" />
          <InfoRow label="基础防御" :value="player.defense" />
          <InfoRow label="灵根资质" :value="formatSpiritRoot(player.spiritRoot)" />
          <InfoRow label="功法/装备" :value="`${equippedSkillCount}/4 · ${player.equipment.length}/4`" />
        </div>

        <hr />

        <div class="flex-col gap-2">
          <span class="text-label">修行路线</span>
          <div class="flex-row items-center justify-between gap-2">
            <strong class="text-value">{{ currentPath ? `${currentPath.pathName} Lv.${currentPath.level}` : '未定路线' }}</strong>
            <span class="tag">{{ currentPath ? '已定道途' : pathUnlockText }}</span>
          </div>
          <span class="text-label">{{ currentPath ? currentPath.nextNode : '路线会影响目标推荐和功法搭配。' }}</span>
          <div v-if="currentPath" class="flex-row gap-2" style="flex-wrap: wrap;">
            <span v-for="bonus in currentPath.bonuses.slice(0, 2)" :key="bonus" class="tag tag-primary">{{ bonus }}</span>
          </div>
          <div v-else class="flex-row gap-2" style="flex-wrap: wrap;">
            <button
              v-for="path in cultivationPaths"
              :key="path.pathCode"
              type="button"
              class="btn btn-small"
              :class="path.selectable ? 'btn-primary' : 'btn-ghost'"
              :disabled="!path.selectable"
              :title="path.lockedReason || path.description"
              @click="selectPath(path.pathCode)">
              {{ path.pathName }}
            </button>
          </div>
        </div>

        <hr />

        <div class="flex-col gap-2">
          <span class="text-label">当前称号</span>
          <div class="has-tooltip text-value" v-tooltip="titleAttrText(equippedTitle)">
            {{ equippedTitle ? `【${formatRarity(equippedTitle.rarity)}】${equippedTitle.name}` : '未佩戴称号' }}
          </div>
        </div>

        <div class="flex-col gap-2" style="margin-top: 16px;">
          <span class="text-label">持续状态</span>
          <div v-if="player.statusEffects.length" class="flex-col gap-1">
            <div v-for="ef in player.statusEffects" :key="ef.code" class="text-value" style="font-size: 13px;">
              {{ ef.name }} x{{ ef.stackCount }} <span class="text-label">({{ formatEffectExpire(ef.expiresAt) }})</span>
            </div>
          </div>
          <span v-else class="text-label">体内真气平稳，无异常状态。</span>
        </div>

        <div class="character-loop-card">
          <span class="text-label">成长回路</span>
          <strong>装备、功法、破境、验证</strong>
          <small>这里做整备后的总检；细节处理完回到这里决定是否进战斗。</small>
        </div>
    </template>

    <template #default>
      <ModuleFlowPanel
        eyebrow="构筑总检"
        :title="primaryBuildAction.title"
        :description="primaryBuildAction.description"
        :chips="characterFlowChips"
        :states="characterFlowStates"
        :flows="growthSteps"
        :primary-action="primaryBuildAction.action"
        @primary="applyPrimaryBuildAction"
        @flow="applyGrowthStep">
        <template #actions>
          <RouterLink class="btn btn-ghost" to="/inventory">整理背包</RouterLink>
          <RouterLink class="btn btn-ghost" to="/skills">功法页</RouterLink>
          <RouterLink class="btn btn-ghost" to="/battle">去斗法</RouterLink>
        </template>
        <template #after>
          <div class="character-verify-strip">
            <span class="text-label">构筑验证</span>
            <RouterLink class="btn btn-small btn-primary" to="/battle">去斗法</RouterLink>
            <RouterLink class="btn btn-small btn-ghost" to="/world">去世界</RouterLink>
            <RouterLink class="btn btn-small btn-ghost" to="/professions">补材料</RouterLink>
          </div>
        </template>
      </ModuleFlowPanel>

      <div class="character-view-control">
        <div>
          <span class="text-label">构筑视角</span>
          <strong>{{ activeCharacterMode.label }} · {{ activeCharacterCount }}</strong>
          <small>{{ activeCharacterMode.description }}</small>
        </div>
        <label class="character-mode-select">
          <span class="text-label">切换</span>
          <select v-model="activeTab" aria-label="切换角色构筑视角">
            <option v-for="mode in characterViewModes" :key="mode.key" :value="mode.key">{{ mode.label }}</option>
          </select>
        </label>
      </div>

      <div class="scroll-area text-flow">
        <!-- 装备 -->
        <div v-if="activeTab === 'equipment'" class="flex-col gap-3">
          <ListItem v-for="eq in player.equipment" :key="eq.id">
            <div class="flex-col gap-1">
              <span class="text-label">{{ slotLabel(eq.slot) }}</span>
              <button type="button" class="interactive-text text-value has-tooltip" v-tooltip="'点击查看详情'" @click="selectedEquipment = eq">
                {{ eq.name }} <span class="text-label" style="font-size: 12px; margin-left: 4px;">Lv.{{ eq.level }}</span>
              </button>
            </div>
            <div class="flex-row gap-2" style="margin-left: 16px;">
              <button type="button" class="btn btn-small btn-ghost" :disabled="inCultivation || eq.upgradeSpiritStoneCost <= 0" :title="inCultivation ? '闭关中不能强化装备' : upgradeCostText(eq)" @click="upgradeEquipment(eq)">强化</button>
              <button type="button" class="btn btn-small btn-ghost" :disabled="inCultivation || eq.durability >= eq.maxDurability" :title="inCultivation ? '闭关中不能修理装备' : repairCostText(eq)" @click="repairEquipment(eq)">修理</button>
              <button type="button" class="btn btn-small btn-danger" :disabled="inCultivation" :title="inCultivation ? '闭关中不能卸下装备' : ''" @click="unequip(eq.itemTemplateId)">卸下</button>
            </div>
          </ListItem>

          <ListItem v-for="slot in ['WEAPON', 'ARMOR', 'TALISMAN', 'BOOTS'].filter(s => !(player?.equipment || []).some(e => e.slot === s))" :key="slot">
            <div class="flex-col gap-1">
              <span class="text-label">{{ slotLabel(slot) }}</span>
              <span class="text-value" style="color: var(--color-muted);">未佩戴</span>
            </div>
          </ListItem>
        </div>

        <!-- 功法 -->
        <div v-if="activeTab === 'skills'" class="flex-col gap-3">
          <div class="character-summary-panel">
            <div class="character-summary-panel__head">
              <div>
                <span class="text-label">功法摘要</span>
                <h3>这里只看构筑状态，不重复功法目录</h3>
              </div>
              <RouterLink class="btn btn-small btn-primary" to="/skills">去功法页</RouterLink>
            </div>
            <div class="character-summary-grid">
              <div class="character-summary-card">
                <span class="text-label">当前道途</span>
                <strong>{{ currentPath ? currentPath.pathName : '未定路线' }}</strong>
                <small>{{ currentPath ? currentPath.nextNode : pathUnlockText }}</small>
              </div>
              <div class="character-summary-card">
                <span class="text-label">已学 / 已装配</span>
                <strong>{{ learnedSkillCount }} 门 / {{ equippedSkillCount }}/4</strong>
                <small>主动 {{ activeSkillCount }} 门，被动 {{ passiveSkillCount }} 门。</small>
              </div>
              <div class="character-summary-card">
                <span class="text-label">路线关联</span>
                <strong>{{ recommendedSkillPaths.length ? '有推荐功法方向' : '暂无路线限定' }}</strong>
                <small>{{ recommendedSkillPaths.length ? recommendedSkillPaths.map(formatSkillPath).join(' / ') : '去功法页按当前道途整理构筑。' }}</small>
              </div>
            </div>
            <div class="character-summary-links">
              <RouterLink class="btn btn-small btn-ghost" to="/battle">去斗法验证</RouterLink>
              <RouterLink class="btn btn-small btn-ghost" to="/world">去世界检验</RouterLink>
            </div>
          </div>

          <div class="character-mini-list">
            <div class="character-mini-list__head">
              <span class="text-label">当前装配</span>
              <RouterLink class="btn btn-small btn-ghost" to="/skills">完整功法目录</RouterLink>
            </div>
            <ListItem v-for="sk in equippedSkills" :key="sk.id">
              <div class="flex-col gap-1" style="width: 100%;">
                <div class="flex-row items-center justify-between gap-2">
                  <div class="flex-row items-center gap-2">
                    <span class="text-value">{{ sk.name }}</span>
                    <span class="tag tag-success">Lv.{{ sk.level }}</span>
                  </div>
                  <span class="tag">{{ sk.type === 'PASSIVE' ? '被动' : '主动' }}</span>
                </div>
                <span class="text-label" style="font-size: 12px;">{{ sk.description }}</span>
                <span class="text-label" style="font-size: 12px;">{{ sk.type === 'PASSIVE' ? (sk.passiveSummary || '被动加成') : `消耗 ${sk.mpCost} 灵力，冷却 ${sk.cooldown} 回合` }}</span>
              </div>
            </ListItem>
            <div v-if="equippedSkills.length === 0" class="text-label" style="font-size: 12px;">尚未装配功法，去功法页先处理可用功法。</div>
          </div>

          <div class="character-mini-list">
            <div class="character-mini-list__head">
              <span class="text-label">优先处理</span>
              <span class="text-label">只列最接近下一步的几门</span>
            </div>
            <ListItem v-for="sk in highlightedSkills" :key="sk.id">
              <div class="flex-col gap-1" style="width: 100%;">
                <div class="flex-row items-center gap-2">
                  <span class="text-value">{{ sk.name }}</span>
                  <span class="tag" :class="sk.equipped ? 'tag-success' : (sk.learned ? 'tag-primary' : '')">
                    {{ sk.equipped ? '已装配' : (sk.learned ? `Lv.${sk.level}` : '未掌握') }}
                  </span>
                </div>
                <span class="text-label" style="font-size: 12px;">{{ sk.description }}</span>
              </div>
            </ListItem>
          </div>
        </div>

          <!-- 成就 -->
        <div v-if="activeTab === 'achievements'" class="flex-col gap-3">
          <div class="character-summary-panel">
            <div class="character-summary-panel__head">
              <div>
                <span class="text-label">名望摘要</span>
                <h3>这里只看称号和名望概况，完整目标去名望页</h3>
              </div>
              <RouterLink class="btn btn-small btn-primary" to="/achievements">去名望页</RouterLink>
            </div>
            <div class="character-summary-grid">
              <div class="character-summary-card">
                <span class="text-label">当前称号</span>
                <strong>{{ equippedTitle ? equippedTitle.name : '未佩戴称号' }}</strong>
                <small>{{ equippedTitle ? titleAttrText(equippedTitle) : '完成成就后可获得称号收益。' }}</small>
              </div>
              <div class="character-summary-card">
                <span class="text-label">已获称号</span>
                <strong>{{ acquiredTitleCount }}/{{ titles.length }}</strong>
                <small>称号在这里只做结果提示，装配管理去名望页。</small>
              </div>
              <div class="character-summary-card">
                <span class="text-label">名望用途</span>
                <strong>推动修炼、斗法和探索目标</strong>
                <small>名望来自主循环，不再单独做一套重复清单。</small>
              </div>
            </div>
            <div class="character-summary-links">
              <RouterLink class="btn btn-small btn-ghost" to="/records">看修行记录</RouterLink>
              <RouterLink class="btn btn-small btn-ghost" to="/rankings">看追榜参照</RouterLink>
            </div>
          </div>

          <div class="character-mini-list">
            <div class="character-mini-list__head">
              <span class="text-label">已获称号</span>
              <span class="text-label">{{ acquiredTitleCount }} 个</span>
            </div>
            <div class="character-tag-cloud">
              <span v-for="t in titles.filter(t => t.acquired).slice(0, 8)" :key="t.code" class="tag has-tooltip" :class="t.equipped ? 'tag-primary' : ''" v-tooltip="titleAttrText(t)">
                {{ t.name }}
              </span>
            </div>
            <div v-if="acquiredTitleCount === 0" class="text-label" style="font-size: 12px;">暂未获得称号，去名望页看还有哪些目标在路上。</div>
          </div>
        </div>

      </div>
    </template>
  </SplitLayout>

  <!-- 装备详情弹窗 -->
  <Modal v-if="selectedEquipment" :show="true" @update:show="selectedEquipment = null"
         :title="selectedEquipment.name" :tag="slotLabel(selectedEquipment.slot)">
    <div class="flex-row items-center gap-2" style="font-size: 12px;">
      <span class="tag">{{ formatRarity(selectedEquipment.rarity) }}</span>
      <span class="tag">Lv.{{ selectedEquipment.level }}</span>
      <span class="text-label">耐久：{{ selectedEquipment.durability }} / {{ selectedEquipment.maxDurability }}</span>
    </div>

    <div class="flex-col gap-2" style="margin-top: 16px;">
      <span class="text-label">基础加成</span>
      <InfoRow label="攻击" :value="`+${selectedEquipment.attackBonus}`" />
      <InfoRow label="防御" :value="`+${selectedEquipment.defenseBonus}`" />
      <InfoRow label="气血" :value="`+${selectedEquipment.hpBonus}`" />
      <InfoRow label="灵力" :value="`+${selectedEquipment.mpBonus}`" />
    </div>

    <div v-if="parseEquipmentAffix(selectedEquipment.affixJson).length" class="flex-col gap-2" style="margin-top: 16px;">
      <span class="text-label">附加词缀</span>
      <InfoRow v-for="[k, v] in parseEquipmentAffix(selectedEquipment.affixJson)" :key="k"
               :label="k" :value="`+${v}`" value-color="var(--color-warning)" />
    </div>

    <p class="text-label" style="font-size: 12px; margin-top: 16px; font-style: italic;">"{{ selectedEquipment.description }}"</p>

    <template #footer>
      <button class="btn btn-primary" @click="selectedEquipment = null">收起玉简</button>
    </template>
  </Modal>

</template>

<style scoped>
.character-loop-card {
  display: grid;
  gap: 6px;
  margin-top: 16px;
  padding: 11px;
  border: 1px solid var(--color-border);
  border-radius: 8px;
  background: var(--color-surface-muted);
}

.character-loop-card strong {
  color: var(--color-text);
  font-size: 14px;
  font-weight: 650;
}

.character-loop-card small {
  color: var(--color-muted);
  font-size: 12px;
  line-height: 1.4;
}

.character-verify-strip {
  display: flex;
  align-items: center;
  justify-content: flex-end;
  gap: 8px;
  padding-top: 2px;
}

.character-verify-strip .text-label {
  margin-right: auto;
}

.character-view-control {
  display: grid;
  grid-template-columns: minmax(0, 1fr) minmax(180px, 240px);
  align-items: center;
  gap: 12px;
  margin-bottom: 12px;
  padding: 10px 12px;
  border: 1px solid var(--color-border);
  border-radius: 8px;
  background: var(--color-surface-muted);
}

.character-view-control > div {
  display: grid;
  min-width: 0;
  gap: 2px;
}

.character-view-control strong,
.character-view-control small {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.character-view-control strong {
  color: var(--color-text);
  font-size: 14px;
  font-weight: 650;
}

.character-view-control small {
  color: var(--color-muted);
  font-size: 12px;
}

.character-mode-select {
  display: grid;
  gap: 5px;
  min-width: 0;
}

.character-mode-select select {
  width: 100%;
}

.character-summary-panel,
.character-mini-list {
  display: grid;
  gap: 12px;
  padding: 12px;
  border: 1px solid var(--color-border);
  border-radius: 8px;
  background: var(--color-surface-muted);
}

.character-summary-panel__head,
.character-mini-list__head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
}

.character-summary-panel__head > div,
.character-mini-list__head {
  min-width: 0;
}

.character-summary-panel__head h3 {
  margin-top: 3px;
  color: var(--color-text);
  font-size: 15px;
  line-height: 1.3;
}

.character-summary-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 10px;
}

.character-summary-card {
  display: grid;
  min-height: 96px;
  align-content: start;
  gap: 5px;
  padding: 10px;
  border: 1px solid var(--color-border);
  border-radius: 8px;
  background: var(--color-bg-accent);
}

.character-summary-card strong,
.character-summary-card small {
  overflow: hidden;
  text-overflow: ellipsis;
}

.character-summary-card strong {
  color: var(--color-text);
  font-size: 14px;
  line-height: 1.35;
}

.character-summary-card small {
  display: -webkit-box;
  color: var(--color-muted);
  font-size: 12px;
  line-height: 1.4;
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 2;
}

.character-summary-links,
.character-tag-cloud {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.interactive-text {
  cursor: pointer;
  background: none;
  border: none;
  padding: 0;
  text-align: left;
  font: inherit;
  color: var(--color-primary);
  transition: opacity 0.2s;
}
.interactive-text:hover {
  text-decoration: underline;
  opacity: 0.8;
}

@media (max-width: 900px) {
  .character-summary-panel__head,
  .character-mini-list__head {
    align-items: stretch;
    flex-direction: column;
  }

  .character-summary-grid {
    grid-template-columns: 1fr;
  }

  .character-verify-strip {
    align-items: flex-start;
    flex-direction: column;
  }

  .character-verify-strip .text-label {
    margin-right: 0;
  }

  .character-view-control {
    grid-template-columns: 1fr;
  }

  .character-view-control strong,
  .character-view-control small {
    white-space: normal;
  }
}

</style>
