<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref } from 'vue'
import { RouterLink } from 'vue-router'
import { api, type CultivationPath, type Equipment, type SpiritRootHistory, type SpiritRootOptions, type Title } from '../services/api'
import { usePlayerStore } from '../stores/player'
import { addXiuxianEventListener, removeXiuxianEventListener, xiuxianEvents } from '../utils/events'
import { formatElement, formatRarity, formatRealmWithLevel, formatSkillPath, formatSources, formatSpiritRoot, formatStatusEffectDescription } from '../utils/format'
import SplitLayout from '../components/SplitLayout.vue'
import Modal from '../components/Modal.vue'
import InfoRow from '../components/InfoRow.vue'

const playerStore = usePlayerStore()
const player = playerStore.player
const titles = ref<Title[]>([])
const cultivationPaths = ref<CultivationPath[]>([])
const error = ref('')

type CharacterTab = 'equipment' | 'skills' | 'achievements' | 'spirit-root'

const activeTab = ref<CharacterTab>('equipment')
const selectedEquipment = ref<Equipment | null>(null)
const spiritRootOptions = ref<SpiritRootOptions | null>(null)
const spiritRootHistory = ref<SpiritRootHistory[]>([])
const changingRoot = ref('')
const spiritRootMessage = ref('')
let refreshQueued = false

const characterViewModes = [
  { key: 'equipment', label: '看装备', description: '检查四件装备、强化、修理和空缺部位。' },
  { key: 'skills', label: '看功法', description: '只看当前构筑摘要，具体学习和参悟去功法页。' },
  { key: 'achievements', label: '看名望', description: '只看称号与名望概况，具体目标去名望页。' },
  { key: 'spirit-root', label: '看灵根', description: '查看当前灵根收益，并规划中后期重塑目标。' }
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
const spiritRootAffinityText = computed(() => {
  const effect = player.value?.spiritRootEffect
  if (!effect?.affinityElements?.length) return '暂无元素亲和'
  return `${effect.affinityElements.map(formatElement).join('、')} +${effect.elementDamagePercent}%`
})
const recommendedSkillPaths = computed(() => currentPath.value?.recommendedSkillPaths || [])
const missingEquipmentSlots = computed(() => equipmentSlots.filter((slot) => !(player.value?.equipment || []).some((eq) => eq.slot === slot)))
const upgradeableEquipmentCount = computed(() => player.value?.equipment.filter((eq) => eq.upgradeSpiritStoneCost > 0).length || 0)
const expGap = computed(() => Math.max(0, (player.value?.nextBreakthroughExp || 0) - (player.value?.exp || 0)))
const activeCharacterMode = computed(() => characterViewModes.find((mode) => mode.key === activeTab.value) || characterViewModes[0])
const activeCharacterCount = computed(() => {
  if (activeTab.value === 'equipment') return `${player.value?.equipment.length || 0}/4`
  if (activeTab.value === 'skills') return `${equippedSkillCount.value}/4`
  if (activeTab.value === 'achievements') return `${acquiredTitleCount.value}/${titles.value.length}`
  return `${spiritRootOptions.value?.options.filter((option) => option.canChange).length || 0}/${spiritRootOptions.value?.options.length || 0}`
})
const equippedSkills = computed(() => [...(player.value?.skills || [])].filter((skill) => skill.equipped))
const highlightedSkills = computed(() => [...(player.value?.skills || [])]
  .sort((a, b) => {
    const score = (skill: { equipped: boolean; learned: boolean; type: string }) =>
      (skill.equipped ? 0 : 4) + (skill.type === 'PASSIVE' ? 1 : 0) + (skill.learned ? 0 : 1)
    return score(a) - score(b)
  })
  .slice(0, 3))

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

const formatTime = (value: string | null) => {
  if (!value) return '无'
  return new Intl.DateTimeFormat('zh-CN', { month: '2-digit', day: '2-digit', hour: '2-digit', minute: '2-digit' }).format(new Date(value))
}

const spiritRootRequirementText = (owned: number, required: number) => `${owned}/${required}`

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
    const [profile, tits, paths, options, history] = await Promise.all([
      playerStore.refreshPlayer(), api.titles(), api.cultivationPaths(), api.spiritRootOptions(), api.spiritRootHistory()
    ])
    playerStore.setPlayer(profile)
    titles.value = tits
    cultivationPaths.value = paths
    spiritRootOptions.value = options
    spiritRootHistory.value = history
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

const changeSpiritRoot = async (targetRoot: string) => {
  if (inCultivation.value || changingRoot.value) return
  changingRoot.value = targetRoot
  spiritRootMessage.value = ''
  try {
    const result = await api.changeSpiritRoot(targetRoot)
    playerStore.setPlayer(result.profile)
    spiritRootMessage.value = `${result.message}；消耗 ${result.consumed.join('、')}`
    const [options, history] = await Promise.all([api.spiritRootOptions(), api.spiritRootHistory()])
    spiritRootOptions.value = options
    spiritRootHistory.value = history
  } catch (err) {
    error.value = errorMessage(err, '灵根重塑失败')
  } finally {
    changingRoot.value = ''
  }
}

const errorMessage = (err: unknown, fallback: string) => err instanceof Error ? err.message : fallback

onMounted(() => {
  load()
  addXiuxianEventListener(xiuxianEvents.playerUpdated, queueRefresh)
})

onUnmounted(() => {
  removeXiuxianEventListener(xiuxianEvents.playerUpdated, queueRefresh)
})
</script>

<template>
  <SplitLayout v-if="player" :error="error" narrow-title="角色内观">
    <template #aside>
      <div class="flex-row items-center gap-2">
          <h1>{{ player.nickname }}</h1>
          <span class="tag tag-primary">{{ formatRealmWithLevel(player.realm, player.realmLevel) }}</span>
        </div>

        <div class="flex-col gap-2">
          <InfoRow label="战力评估" :value="player.powerScore" value-color="var(--color-warning)" />
          <InfoRow label="基础攻击" :value="player.attack" />
          <InfoRow label="基础防御" :value="player.defense" />
          <InfoRow label="灵根资质">
            <span
              class="has-tooltip"
              v-tooltip="player.spiritRootEffect?.effectTexts?.length ? player.spiritRootEffect.effectTexts.join('\n') : '暂无灵根效果'">
              {{ formatSpiritRoot(player.spiritRoot) }}
            </span>
          </InfoRow>
          <InfoRow label="元素亲和" :value="spiritRootAffinityText" />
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
          <div v-if="currentPath" class="flex-row gap-2 flex-wrap">
            <span v-for="bonus in currentPath.bonuses.slice(0, 2)" :key="bonus" class="tag tag-primary">{{ bonus }}</span>
          </div>
          <div v-else class="flex-row gap-2 flex-wrap">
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

        <div class="flex-col gap-2">
          <span class="text-label">持续状态</span>
          <div v-if="player.statusEffects.length" class="flex-col gap-1">
            <div
              v-for="ef in player.statusEffects"
              :key="ef.code"
              class="has-tooltip text-value"
              v-tooltip="formatStatusEffectDescription(ef.code)">
              {{ ef.name }} x{{ ef.stackCount }} <span class="text-label">({{ formatEffectExpire(ef.expiresAt) }})</span>
            </div>
          </div>
          <span v-else class="text-label">体内真气平稳，无异常状态。</span>
        </div>

    </template>

    <template #default>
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

      <div class="scroll-area item-list">
        <!-- 装备 -->
        <div v-if="activeTab === 'equipment'" class="flex-col gap-3">
          <article v-for="eq in player.equipment" :key="eq.id" class="item-row">
            <div class="item-row__main">
              <span class="text-label">{{ slotLabel(eq.slot) }}</span>
              <button type="button" class="interactive-text text-value has-tooltip" v-tooltip="'点击查看详情'" @click="selectedEquipment = eq">
                {{ eq.name }} <span class="text-label text-sm">Lv.{{ eq.level }}</span>
              </button>
            </div>
            <div class="item-row__actions">
              <button type="button" class="btn btn-small btn-ghost" :disabled="inCultivation || eq.upgradeSpiritStoneCost <= 0" :title="inCultivation ? '闭关中不能强化装备' : upgradeCostText(eq)" @click="upgradeEquipment(eq)">强化</button>
              <button type="button" class="btn btn-small btn-ghost" :disabled="inCultivation || eq.durability >= eq.maxDurability" :title="inCultivation ? '闭关中不能修理装备' : repairCostText(eq)" @click="repairEquipment(eq)">修理</button>
              <button type="button" class="btn btn-small btn-danger" :disabled="inCultivation" :title="inCultivation ? '闭关中不能卸下装备' : ''" @click="unequip(eq.itemTemplateId)">卸下</button>
            </div>
          </article>

          <article v-for="slot in ['WEAPON', 'ARMOR', 'TALISMAN', 'BOOTS'].filter(s => !(player?.equipment || []).some(e => e.slot === s))" :key="slot" class="item-row">
            <div class="item-row__main">
              <span class="text-label">{{ slotLabel(slot) }}</span>
              <span class="text-value text-muted">未佩戴</span>
            </div>
          </article>
        </div>

        <!-- 功法 -->
        <div v-if="activeTab === 'skills'" class="flex-col gap-3">
          <div class="character-summary-panel">
            <div class="character-summary-panel__head">
              <div>
                <span class="text-label">功法摘要</span>
                <h3>构筑状态</h3>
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
              <RouterLink class="btn btn-small btn-ghost" to="/world?intent=ENCOUNTER">去世界处理敌踪</RouterLink>
              <RouterLink class="btn btn-small btn-ghost" to="/world">去世界检验</RouterLink>
            </div>
          </div>

          <div class="character-mini-list">
            <div class="character-mini-list__head">
              <span class="text-label">当前装配</span>
              <RouterLink class="btn btn-small btn-ghost" to="/skills">完整功法目录</RouterLink>
            </div>
            <article v-for="sk in equippedSkills" :key="sk.id" class="item-row item-row--stack">
              <div class="item-row__main">
                <div class="flex-row items-center justify-between gap-2">
                  <div class="flex-row items-center gap-2">
                    <span class="text-value">{{ sk.name }}</span>
                    <span class="tag tag-success">Lv.{{ sk.level }}</span>
                  </div>
                  <span class="tag">{{ sk.type === 'PASSIVE' ? '被动' : '主动' }}</span>
                </div>
                <span class="text-label">{{ sk.description }}</span>
                <span class="text-label">{{ sk.type === 'PASSIVE' ? (sk.passiveSummary || '被动加成') : `消耗 ${sk.mpCost} 灵力，冷却 ${sk.cooldown} 回合` }}</span>
              </div>
            </article>
            <div v-if="equippedSkills.length === 0" class="text-label">尚未装配功法，去功法页先处理可用功法。</div>
          </div>

          <div class="character-mini-list">
            <div class="character-mini-list__head">
              <span class="text-label">优先处理</span>
              <span class="text-label">只列最接近下一步的几门</span>
            </div>
            <article v-for="sk in highlightedSkills" :key="sk.id" class="item-row item-row--stack">
              <div class="item-row__main">
                <div class="flex-row items-center gap-2">
                  <span class="text-value">{{ sk.name }}</span>
                  <span class="tag" :class="sk.equipped ? 'tag-success' : (sk.learned ? 'tag-primary' : '')">
                    {{ sk.equipped ? '已装配' : (sk.learned ? `Lv.${sk.level}` : '未掌握') }}
                  </span>
                </div>
                <span class="text-label">{{ sk.description }}</span>
              </div>
            </article>
          </div>
        </div>

          <!-- 成就 -->
        <div v-if="activeTab === 'achievements'" class="flex-col gap-3">
          <div class="character-summary-panel">
            <div class="character-summary-panel__head">
              <div>
                <span class="text-label">名望摘要</span>
                <h3>名望概况</h3>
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
                <small>当前称号收益会计入修行、斗法与探索。</small>
              </div>
              <div class="character-summary-card">
                <span class="text-label">名望用途</span>
                <strong>推动修炼、斗法和探索目标</strong>
                <small>完成关键目标后，名望会沉淀为称号与属性收益。</small>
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
            <div v-if="acquiredTitleCount === 0" class="text-label">暂未获得称号，去名望页看还有哪些目标在路上。</div>
          </div>
        </div>

        <!-- 灵根 -->
        <div v-if="activeTab === 'spirit-root'" class="flex-col gap-3">
          <div class="character-summary-panel">
            <div class="character-summary-panel__head">
              <div>
                <span class="text-label">灵根摘要</span>
                <h3>{{ spiritRootOptions?.currentRootName || formatSpiritRoot(player.spiritRoot) }}</h3>
              </div>
              <span class="tag tag-primary">{{ player.spiritStone.toLocaleString('zh-CN') }} 灵石</span>
            </div>
            <div class="character-summary-grid">
              <div class="character-summary-card">
                <span class="text-label">属性成长</span>
                <strong>{{ player.spiritRootEffect?.hpPercentBonus || 0 }}% / {{ player.spiritRootEffect?.mpPercentBonus || 0 }}% / {{ player.spiritRootEffect?.attackPercentBonus || 0 }}% / {{ player.spiritRootEffect?.defensePercentBonus || 0 }}%</strong>
                <small>依次为气血、灵力、攻击、防御百分比加成。</small>
              </div>
              <div class="character-summary-card">
                <span class="text-label">修炼突破</span>
                <strong>修炼 +{{ player.spiritRootEffect?.cultivationRatePercent || 0 }}% / 突破 +{{ player.spiritRootEffect?.breakthroughRatePercent || 0 }}%</strong>
                <small>修炼加成会随境界提高放大。</small>
              </div>
              <div class="character-summary-card">
                <span class="text-label">玩法亲和</span>
                <strong>副业 +{{ player.spiritRootEffect?.professionBonusPercent || 0 }}% / 探索 +{{ player.spiritRootEffect?.exploreBonusPercent || 0 }}%</strong>
                <small>影响副业经验、探索风险和成功收益。</small>
              </div>
            </div>
            <div v-if="spiritRootMessage" class="surface-note">
              <span class="text-label">{{ spiritRootMessage }}</span>
            </div>
          </div>

          <div class="character-mini-list">
            <div class="character-mini-list__head">
              <span class="text-label">可重塑目标</span>
              <span class="text-label">第一版 100% 成功</span>
            </div>
            <article v-for="option in spiritRootOptions?.options || []" :key="option.targetRoot" class="item-row item-row--stack spirit-root-option">
              <div class="item-row__main">
                <div class="flex-row items-center justify-between gap-2">
                  <div class="flex-row items-center gap-2">
                    <span class="text-value">{{ option.targetName }}</span>
                    <span class="tag">{{ formatRealmWithLevel(option.minRealm, option.minRealmLevel) }}</span>
                  </div>
                  <span class="tag" :class="option.canChange ? 'tag-success' : ''">{{ option.canChange ? '可重塑' : option.disabledReason }}</span>
                </div>
                <span class="text-label">
                  {{ option.effect.affinityElements.map(formatElement).join('、') || '无元素' }} 技能 +{{ option.effect.elementDamagePercent }}%，副业 +{{ option.effect.professionBonusPercent }}%，探索 +{{ option.effect.exploreBonusPercent }}%
                </span>
                <span class="text-label">灵石 {{ player.spiritStone.toLocaleString('zh-CN') }}/{{ option.spiritStoneCost.toLocaleString('zh-CN') }}，冷却 {{ option.cooldownHours }} 小时<span v-if="option.cooldownReadyAt">，可用时间 {{ formatTime(option.cooldownReadyAt) }}</span></span>
                <div class="spirit-root-materials">
                  <span
                    v-for="req in option.requirements"
                    :key="req.code"
                    class="tag has-tooltip"
                    :class="req.sufficient ? 'tag-success' : ''"
                    v-tooltip="formatSources(req.sources)">
                    {{ req.name }} {{ spiritRootRequirementText(req.owned, req.required) }}
                  </span>
                </div>
              </div>
              <div class="item-row__actions">
                <button
                  type="button"
                  class="btn btn-small btn-primary"
                  :disabled="inCultivation || !option.canChange || changingRoot === option.targetRoot"
                  :title="inCultivation ? '闭关中不能重塑灵根' : option.disabledReason"
                  @click="changeSpiritRoot(option.targetRoot)">
                  {{ changingRoot === option.targetRoot ? '重塑中' : '重塑' }}
                </button>
              </div>
            </article>
            <div v-if="!spiritRootOptions?.options?.length" class="text-label">灵根重塑配置尚未载入。</div>
          </div>

          <div class="character-mini-list">
            <div class="character-mini-list__head">
              <span class="text-label">重塑历史</span>
              <span class="text-label">{{ spiritRootHistory.length }} 条</span>
            </div>
            <article v-for="record in spiritRootHistory.slice(0, 6)" :key="record.id" class="item-row">
              <div class="item-row__main">
                <span class="text-value">{{ record.fromRootName }} → {{ record.toRootName }}</span>
                <span class="text-label">{{ formatTime(record.createdAt) }} · {{ record.status }}</span>
              </div>
            </article>
            <div v-if="spiritRootHistory.length === 0" class="text-label">尚无灵根重塑记录。</div>
          </div>
        </div>

      </div>
    </template>
  </SplitLayout>

  <!-- 装备详情弹窗 -->
  <Modal v-if="selectedEquipment" :show="true" @update:show="selectedEquipment = null"
         :title="selectedEquipment.name" :tag="slotLabel(selectedEquipment.slot)">
    <div class="flex-row items-center gap-2">
      <span class="tag">{{ formatRarity(selectedEquipment.rarity) }}</span>
      <span class="tag">Lv.{{ selectedEquipment.level }}</span>
      <span class="text-label">耐久：{{ selectedEquipment.durability }} / {{ selectedEquipment.maxDurability }}</span>
    </div>

    <div class="flex-col gap-2">
      <span class="text-label">基础加成</span>
      <InfoRow label="攻击" :value="`+${selectedEquipment.attackBonus}`" />
      <InfoRow label="防御" :value="`+${selectedEquipment.defenseBonus}`" />
      <InfoRow label="气血" :value="`+${selectedEquipment.hpBonus}`" />
      <InfoRow label="灵力" :value="`+${selectedEquipment.mpBonus}`" />
    </div>

    <div v-if="parseEquipmentAffix(selectedEquipment.affixJson).length" class="flex-col gap-2">
      <span class="text-label">附加词缀</span>
      <InfoRow v-for="[k, v] in parseEquipmentAffix(selectedEquipment.affixJson)" :key="k"
               :label="k" :value="`+${v}`" value-color="var(--color-warning)" />
    </div>

    <p class="quote-note">"{{ selectedEquipment.description }}"</p>

    <template #footer>
      <button class="btn btn-primary" @click="selectedEquipment = null">收起玉简</button>
    </template>
  </Modal>

</template>

<style scoped>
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
  color: var(--ink-muted);
  font-size: 13px;
  line-height: 1.5;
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
  color: var(--ink-muted);
  font-size: 13px;
  line-height: 1.5;
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 2;
}

.character-summary-links,
.character-tag-cloud {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.spirit-root-option {
  align-items: stretch;
}

.spirit-root-materials {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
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

  .character-view-control {
    grid-template-columns: 1fr;
  }

  .character-view-control strong,
  .character-view-control small {
    white-space: normal;
  }
}

</style>
