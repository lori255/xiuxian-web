<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { api, type PlayerProfile, type Skill } from '../services/api'
import { usePlayerStore } from '../stores/player'
import { formatElement, formatRealm, formatSkillPath, formatSkillType } from '../utils/format'
import SplitLayout from '../components/SplitLayout.vue'
import ListItem from '../components/ListItem.vue'
import InfoRow from '../components/InfoRow.vue'
import MainlineQuickLinks from '../components/MainlineQuickLinks.vue'
import ModuleFlowPanel from '../components/ModuleFlowPanel.vue'

const emit = defineEmits<{
  'profile-updated': [PlayerProfile]
}>()

const router = useRouter()
const playerStore = usePlayerStore()
const player = playerStore.player
const skills = ref<Skill[]>([])
const selectedSkillView = ref('ACTIONABLE')
const loading = ref(true)
const actingSkillId = ref<number | null>(null)
const error = ref('')
let refreshQueued = false

const realmOrder: Record<string, number> = { QI_REFINING: 0, FOUNDATION: 1, GOLDEN_CORE: 2, NASCHANT_SOUL: 3 }
type SkillFlow = {
  key: 'equip' | 'learn' | 'upgrade' | 'verify'
  label: string
  title: string
  description: string
  route: string
  action: string
  command: 'equip' | 'learn' | 'upgrade' | 'route'
  view?: string
}

const learnedSkills = computed(() => skills.value.filter((s) => s.learned))
const equippedSkills = computed(() => skills.value.filter((s) => s.equipped))
const activeSkills = computed(() => equippedSkills.value.filter((s) => s.type !== 'PASSIVE'))
const passiveSkills = computed(() => equippedSkills.value.filter((s) => s.type === 'PASSIVE'))
const learnableSkills = computed(() => skills.value.filter((skill) => !skill.learned && !disabledReason(skill, 'learn')))
const upgradeableSkills = computed(() => learnedSkills.value.filter((skill) => !disabledReason(skill, 'upgrade')))
const emptySkillSlots = computed(() => Math.max(0, 4 - equippedSkills.value.length))
const equipCandidate = computed(() => learnedSkills.value.find((skill) => !skill.equipped && !disabledReason(skill, 'equip')) || null)
const recommendedUpgrade = computed(() => upgradeableSkills.value[0] || learnedSkills.value.find((skill) => !skill.equipped) || skills.value.find((skill) => !skill.learned) || null)
const skillFlows = computed<SkillFlow[]>(() => [
  {
    key: 'equip',
    label: '装配构筑',
    title: equipCandidate.value ? `装配 ${equipCandidate.value.name}` : emptySkillSlots.value > 0 ? `还空 ${emptySkillSlots.value} 个技能位` : '技能栏已满',
    description: equipCandidate.value ? '先把已掌握功法放入构筑，再去斗法或秘境验证。' : `主动 ${activeSkills.value.length} 门，被动 ${passiveSkills.value.length} 门。`,
    route: '/character',
    action: equipCandidate.value ? '立即装配' : '回构筑',
    command: equipCandidate.value ? 'equip' : 'route',
    view: 'EQUIPPED'
  },
  {
    key: 'learn',
    label: '领悟新法',
    title: learnableSkills.value.length ? `可领悟 ${learnableSkills.value.length} 门` : '暂无可领悟',
    description: learnableSkills.value.length ? `优先领悟 ${learnableSkills.value[0].name}，补齐构筑选择。` : '境界、修为或灵石不足时，先回洞府沉淀或去世界获取资源。',
    route: learnableSkills.value.length ? '/skills' : '/',
    action: learnableSkills.value.length ? '立即领悟' : '回洞府',
    command: learnableSkills.value.length ? 'learn' : 'route',
    view: learnableSkills.value.length ? 'ACTIONABLE' : 'LOCKED'
  },
  {
    key: 'upgrade',
    label: '参悟提升',
    title: upgradeableSkills.value.length ? `可参悟 ${upgradeableSkills.value.length} 门` : '暂无可参悟',
    description: upgradeableSkills.value.length ? `优先提升 ${upgradeableSkills.value[0].name}，强化常用主动或被动功法。` : '资源不足时先闭关、游历或坊市周转，再回来提升。',
    route: upgradeableSkills.value.length ? '/skills' : '/',
    action: upgradeableSkills.value.length ? '立即参悟' : '回洞府',
    command: upgradeableSkills.value.length ? 'upgrade' : 'route',
    view: upgradeableSkills.value.length ? 'ACTIONABLE' : 'LEARNED'
  },
  {
    key: 'verify',
    label: '实战验证',
    title: '去斗法检验配置',
    description: '功法调整后应回到斗法、秘境或世界事件验证，而不是只停留在目录。',
    route: '/battle',
    action: '去斗法',
    command: 'route'
  }
])

const skillViewModes = [
  { key: 'ACTIONABLE', label: '待处理', description: '当前能学习、装配或参悟的功法。' },
  { key: 'EQUIPPED', label: '看构筑', description: '已经进入构筑的功法，用来检查战斗和被动配置。' },
  { key: 'LEARNED', label: '已掌握', description: '已掌握功法，可继续调整装配与参悟。' },
  { key: 'LOCKED', label: '看缺口', description: '未掌握功法，优先看境界、修为和灵石缺口。' },
  { key: 'ALL', label: '完整目录', description: '完整功法目录，仅用于查阅。' }
]
const actionableSkills = computed(() => skills.value.filter((skill) => {
  if (!skill.learned) return !disabledReason(skill, 'learn')
  if (!skill.equipped && !disabledReason(skill, 'equip')) return true
  return !disabledReason(skill, 'upgrade')
}))
const filteredSkills = computed(() => {
  if (selectedSkillView.value === 'ACTIONABLE') return actionableSkills.value
  if (selectedSkillView.value === 'EQUIPPED') return equippedSkills.value
  if (selectedSkillView.value === 'LEARNED') return learnedSkills.value
  if (selectedSkillView.value === 'LOCKED') return skills.value.filter((skill) => !skill.learned)
  return skills.value
})
const activeSkillViewMode = computed(() => skillViewModes.find((mode) => mode.key === selectedSkillView.value) || skillViewModes[0])

const primarySkillAction = computed(() => {
  if (player.value?.cultivationStatus === 'CULTIVATING') {
    return {
      label: '行动锁定',
      title: '闭关中不能调整功法',
      description: '功法学习、装配和参悟会改变构筑，先回洞府出关再处理。',
      action: '回洞府',
      command: 'route',
      route: '/'
    }
  }
  if (emptySkillSlots.value > 0 && equipCandidate.value) {
    return {
      label: '装配优先',
      title: `装配 ${equipCandidate.value.name}`,
      description: `还空 ${emptySkillSlots.value} 个技能位，先把已掌握功法放入构筑。`,
      action: '立即装配',
      command: 'equip',
      route: '/skills'
    }
  }
  if (learnableSkills.value.length > 0) {
    return {
      label: '可领悟',
      title: `领悟 ${learnableSkills.value[0].name}`,
      description: `${learnableSkills.value.length} 门功法满足境界和资源，优先补齐构筑选择。`,
      action: '立即领悟',
      command: 'learn',
      route: '/skills'
    }
  }
  if (upgradeableSkills.value.length > 0) {
    return {
      label: '可参悟',
      title: `参悟 ${upgradeableSkills.value[0].name}`,
      description: `${upgradeableSkills.value.length} 门功法可提升，优先强化已装配或高频使用功法。`,
      action: '立即参悟',
      command: 'upgrade',
      route: '/skills'
    }
  }
  if (emptySkillSlots.value > 0) {
    return {
      label: '资源缺口',
      title: `还空 ${emptySkillSlots.value} 个技能位`,
      description: '当前没有可直接装配或领悟的功法，先回洞府积累修为和灵石。',
      action: '回洞府',
      command: 'route',
      route: '/'
    }
  }
  return {
    label: '实战验证',
    title: '去斗法验证功法构筑',
    description: `主动 ${activeSkills.value.length} 门，被动 ${passiveSkills.value.length} 门，下一步用战斗验证。`,
    action: '去斗法',
    command: 'route',
    route: '/battle'
  }
})
const skillFlowChips = computed(() => [
  primarySkillAction.value.label,
  `装配 ${equippedSkills.value.length}/4`,
  `空位 ${emptySkillSlots.value}`,
  `可领悟 ${learnableSkills.value.length}`,
  `可参悟 ${upgradeableSkills.value.length}`
])
const skillFlowStates = computed(() => [
  {
    label: '当前构筑',
    title: `主动 ${activeSkills.value.length} · 被动 ${passiveSkills.value.length}`,
    description: emptySkillSlots.value > 0 ? `空位 ${emptySkillSlots.value}` : '技能栏已满'
  },
  {
    label: '资源状态',
    title: `${player.value?.exp || 0} 修为 / ${player.value?.spiritStone || 0} 灵石`,
    description: recommendedUpgrade.value ? `下一项：${recommendedUpgrade.value.name}` : '暂无处理项'
  },
  {
    label: '回流出口',
    title: '装配 / 领悟 / 参悟 / 斗法',
    description: '功法调整完成后回构筑总检或直接实战验证。'
  }
])

const pathLabel = (path: string) => path === 'ALL' ? '全部' : formatSkillPath(path)
const typeLabel = (type: string) => formatSkillType(type)
const elementLabel = (element: string) => formatElement(element)
const realmLabel = (realm: string) => formatRealm(realm)

const playerRealmIndex = () => realmOrder[player.value?.realm || 'QI_REFINING'] ?? 0
const skillRealmIndex = (skill: Skill) => realmOrder[skill.realmRequired] ?? 0

const skillEffectText = (skill: Skill) => {
  if (skill.type === 'PASSIVE') return skill.passiveSummary || '被动加成'
  if (skill.type === 'SUPPORT' || skill.damage < 0) return `治疗 ${Math.abs(skill.damage)}`
  if (skill.type === 'DEFENSE') return '护盾减伤'
  return `伤害 ${skill.damage}`
}

const canAfford = (skill: Skill) => player.value ? player.value.exp >= skill.upgradeExpCost && player.value.spiritStone >= skill.upgradeSpiritStoneCost : false

const disabledReason = (skill: Skill, action: 'learn' | 'equip' | 'upgrade') => {
  if (!player.value) return '角色状态加载中'
  if (actingSkillId.value === skill.id) return '处理中'
  if (player.value.cultivationStatus === 'CULTIVATING') return '闭关中不可调整功法'
  if (action === 'learn') {
    if (skillRealmIndex(skill) > playerRealmIndex()) return `需要${realmLabel(skill.realmRequired)}境界`
    if (!canAfford(skill)) return '修为或灵石不足'
  }
  if (action === 'equip' && !skill.equipped && equippedSkills.value.length >= 4) return '装配功法已达上限'
  if (action === 'upgrade' && !canAfford(skill)) return '修为或灵石不足'
  return ''
}

const refreshSkills = async (nextPlayer: PlayerProfile) => {
  playerStore.setPlayer(nextPlayer)
  emit('profile-updated', nextPlayer)
  skills.value = await api.skillCatalog()
}

const runSkillAction = async (skill: Skill, action: 'learn' | 'equip' | 'unequip' | 'upgrade') => {
  if (actingSkillId.value !== null) return
  actingSkillId.value = skill.id
  error.value = ''
  try {
    if (action === 'learn') await refreshSkills(await api.learnSkill(skill.id))
    else if (action === 'equip') await refreshSkills(await api.equipSkill(skill.id))
    else if (action === 'unequip') await refreshSkills(await api.unequipSkill(skill.id))
    else await refreshSkills(await api.upgradeSkill(skill.id))
  } catch (err) {
    error.value = err instanceof Error ? err.message : '功法操作失败'
  } finally {
    actingSkillId.value = null
  }
}

const applySkillFlow = async (flow: SkillFlow) => {
  if (flow.view) selectedSkillView.value = flow.view
  if (flow.command === 'equip' && equipCandidate.value) {
    await runSkillAction(equipCandidate.value, 'equip')
    return
  }
  if (flow.command === 'learn' && learnableSkills.value[0]) {
    await runSkillAction(learnableSkills.value[0], 'learn')
    return
  }
  if (flow.command === 'upgrade' && upgradeableSkills.value[0]) {
    await runSkillAction(upgradeableSkills.value[0], 'upgrade')
    return
  }
  await router.push(flow.route)
}

const applyPrimarySkillAction = async () => {
  const action = primarySkillAction.value
  if (action.command === 'equip' && equipCandidate.value) {
    await runSkillAction(equipCandidate.value, 'equip')
    return
  }
  if (action.command === 'learn' && learnableSkills.value[0]) {
    await runSkillAction(learnableSkills.value[0], 'learn')
    return
  }
  if (action.command === 'upgrade' && upgradeableSkills.value[0]) {
    await runSkillAction(upgradeableSkills.value[0], 'upgrade')
    return
  }
  await router.push(action.route)
}

const load = async () => {
  loading.value = true
  error.value = ''
  try {
    const [profile, catalog] = await Promise.all([playerStore.refreshPlayer(), api.skillCatalog()])
    playerStore.setPlayer(profile)
    skills.value = catalog
    emit('profile-updated', profile)
  } catch (err) {
    error.value = err instanceof Error ? err.message : '加载功法失败'
  } finally {
    loading.value = false
  }
}

const queueRefresh = () => {
  if (refreshQueued || loading.value || actingSkillId.value !== null) return
  refreshQueued = true
  window.setTimeout(() => {
    refreshQueued = false
    void load()
  }, 120)
}

onMounted(() => {
  load()
  window.addEventListener('xiuxian:player-updated', queueRefresh)
})

onUnmounted(() => {
  window.removeEventListener('xiuxian:player-updated', queueRefresh)
})
</script>

<template>
  <div>
    <div v-if="error" class="global-toast">{{ error }}</div>

    <template v-if="player">
      <SplitLayout>

        <!-- 左侧：装配与状态 -->
        <template #aside>
          <h2>已装配功法</h2>
          <span class="text-label">{{ equippedSkills.length }} / 4 已装配</span>
          <hr />

          <div class="scroll-area flex-col gap-2" style="max-height: 40%;">
            <ListItem v-for="skill in equippedSkills" :key="skill.id" style="margin-bottom: 12px;">
              <div class="flex-col gap-1" style="width: 100%;">
                <div class="flex-row items-center justify-between">
                  <span class="text-value">{{ skill.name }} <span class="tag tag-primary" style="margin-left: 8px;">Lv.{{ skill.level }}</span></span>
                  <button class="btn btn-small btn-ghost" :disabled="actingSkillId === skill.id" @click="runSkillAction(skill, 'unequip')">卸下</button>
                </div>
                <span class="text-label" style="font-size: 12px;">{{ typeLabel(skill.type) }} · {{ skillEffectText(skill) }}</span>
              </div>
            </ListItem>
            <div v-if="equippedSkills.length === 0" class="text-label" style="font-size: 12px;">尚未装配功法，学习后可在右侧装配。</div>
          </div>

          <h3 class="text-label" style="margin-top: 16px;">修行状态</h3>
          <div class="flex-col gap-2">
            <InfoRow label="战力评分" :value="player.powerScore" value-color="var(--color-warning)" />
            <InfoRow label="已学功法" :value="`${learnedSkills.length} 门`" />
            <InfoRow label="修为 / 灵石" :value="`${player.exp} / ${player.spiritStone}`" />
          </div>
          <p class="text-label" style="margin-top: 12px; font-size: 12px;">主动功法会进入战斗技能栏，被动功法装配后立即计入角色属性或修炼效率。</p>
        </template>

        <!-- 右侧：功法库 -->
        <template #default>
          <ModuleFlowPanel
            eyebrow="功法分流"
            :title="primarySkillAction.title"
            :description="primarySkillAction.description"
            :chips="skillFlowChips"
            :states="skillFlowStates"
            :flows="skillFlows"
            :primary-action="primarySkillAction.action"
            :busy="actingSkillId !== null"
            :disabled="loading"
            @primary="applyPrimarySkillAction"
            @flow="applySkillFlow">
            <template #actions>
              <MainlineQuickLinks
                :routes="['/character', '/battle', '/world', '/']"
                :labels="{ '/character': '回构筑' }" />
            </template>
          </ModuleFlowPanel>

          <div class="skill-view-control">
            <div>
              <span class="text-label">构筑视角</span>
              <strong>{{ activeSkillViewMode.label }} · {{ filteredSkills.length }} 门</strong>
              <small>{{ activeSkillViewMode.description }}</small>
            </div>
            <div class="skill-view-control__actions">
              <label class="skill-mode-select">
                <span class="text-label">切换</span>
                <select v-model="selectedSkillView" aria-label="切换功法视角">
                  <option v-for="mode in skillViewModes" :key="mode.key" :value="mode.key">{{ mode.label }}</option>
                </select>
              </label>
              <MainlineQuickLinks
                small
                primary-route="/battle"
                :routes="['/battle', '/world']"
                :labels="{ '/battle': '去斗法验证' }" />
            </div>
          </div>
          <hr style="margin-top: 0;" />

          <div class="scroll-area text-flow">
            <ListItem v-for="skill in filteredSkills" :key="skill.id" style="margin-bottom: 12px; border-radius: var(--radius-panel); align-items: flex-start;">
              <div class="flex-row gap-4" style="width: 100%;">

                <!-- 功法信息 -->
                <div class="flex-col gap-2" style="flex: 1.5;">
                  <div class="flex-row items-center gap-2">
                    <span class="text-value" style="font-size: 16px;">{{ skill.name }}</span>
                    <span class="tag" :class="skill.equipped ? 'tag-success' : (skill.learned ? 'tag-primary' : '')">
                      {{ skill.equipped ? '已装配' : (skill.learned ? `Lv.${skill.level}` : '未掌握') }}
                    </span>
                  </div>
                  <div class="flex-row items-center gap-2" style="font-size: 12px;">
                    <span class="tag">{{ elementLabel(skill.element) }}</span>
                    <span class="tag">{{ pathLabel(skill.pathType || skill.type) }}</span>
                    <span class="tag">{{ realmLabel(skill.realmRequired) }}</span>
                    <span class="text-label">{{ typeLabel(skill.type) }}</span>
                  </div>
                  <span class="text-label" style="font-size: 13px;">{{ skill.description }}</span>
                </div>

                <!-- 效果信息 -->
                <div class="flex-col gap-1" style="flex: 1; font-size: 12px;">
                  <span class="text-label">当前效果: <span class="text-value" style="color: var(--color-success);">{{ skillEffectText(skill) }}</span></span>
                  <span class="text-label">下级效果: <span class="text-value">{{ skill.nextLevelSummary }}</span></span>
                  <span class="text-label">灵力消耗: <span class="text-value">{{ skill.type === 'PASSIVE' ? '常驻' : skill.mpCost }}</span></span>
                  <span class="text-label">冷却时间: <span class="text-value">{{ skill.type === 'PASSIVE' ? '无' : `${skill.cooldown} 回合` }}</span></span>
                </div>

                <!-- 操作按钮 -->
                <div class="flex-col gap-2 items-end" style="width: 120px;">
                  <template v-if="!skill.learned">
                    <button class="btn btn-primary" style="width: 100%; justify-content: center;" :disabled="Boolean(disabledReason(skill, 'learn'))" :title="disabledReason(skill, 'learn')" @click="runSkillAction(skill, 'learn')">
                      领悟
                    </button>
                    <span class="text-label" style="font-size: 11px;">需 {{ skill.upgradeExpCost }}修为/{{ skill.upgradeSpiritStoneCost }}灵石</span>
                  </template>

                  <template v-else>
                    <div class="flex-row gap-2" style="width: 100%;">
                      <button v-if="!skill.equipped" class="btn btn-ghost" style="flex: 1; border: 1px solid var(--color-primary-soft);" :disabled="Boolean(disabledReason(skill, 'equip'))" :title="disabledReason(skill, 'equip')" @click="runSkillAction(skill, 'equip')">
                        装配
                      </button>
                      <button v-else class="btn btn-ghost" style="flex: 1;" :disabled="actingSkillId === skill.id" @click="runSkillAction(skill, 'unequip')">
                        卸下
                      </button>
                    </div>

                    <button class="btn btn-primary" style="width: 100%; justify-content: center;" :disabled="Boolean(disabledReason(skill, 'upgrade'))" :title="disabledReason(skill, 'upgrade')" @click="runSkillAction(skill, 'upgrade')">
                      升至Lv.{{ skill.level + 1 }}
                    </button>
                    <span class="text-label" style="font-size: 11px;">耗 {{ skill.upgradeExpCost }}修为/{{ skill.upgradeSpiritStoneCost }}灵石</span>
                  </template>
                </div>
              </div>
            </ListItem>
            <div v-if="filteredSkills.length === 0" class="text-label" style="text-align: center; padding: 40px 0;">当前分类暂无功法。</div>
          </div>
        </template>
      </SplitLayout>
    </template>
    <div v-else class="text-label">
      {{ loading ? '加载中...' : '暂无数据' }}
    </div>
  </div>
</template>
