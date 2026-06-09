<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { api, type PlayerProfile, type Skill } from '../services/api'
import { usePlayerStore } from '../stores/player'
import { addXiuxianEventListener, removeXiuxianEventListener, xiuxianEvents } from '../utils/events'
import { formatElement, formatRealm, formatSkillPath, formatSkillType, formatSources, formatSpiritRoot } from '../utils/format'
import SplitLayout from '../components/SplitLayout.vue'
import InfoRow from '../components/InfoRow.vue'
import PrimaryActionPanel from '../components/PrimaryActionPanel.vue'

const emit = defineEmits<{
  'profile-updated': [PlayerProfile]
}>()

const router = useRouter()
const playerStore = usePlayerStore()
const player = playerStore.player
const skills = ref<Skill[]>([])
const selectedSkillView = ref('ACTIONABLE')
const selectedElementFilter = ref('ALL')
const selectedRealmFilter = ref('ALL')
const selectedTypeFilter = ref('ALL')
const loading = ref(true)
const actingSkillId = ref<number | null>(null)
const error = ref('')
let refreshQueued = false

const realmOrder: Record<string, number> = { QI_REFINING: 0, FOUNDATION: 1, GOLDEN_CORE: 2, NASCHANT_SOUL: 3 }
const elementOrder: Record<string, number> = { METAL: 10, WOOD: 20, WATER: 30, FIRE: 40, EARTH: 50, THUNDER: 60, WIND: 70, ICE: 80, MIXED: 90 }
const typeOrder: Record<string, number> = { ATTACK: 10, CONTROL: 20, DEFENSE: 30, SUPPORT: 40, PASSIVE: 50 }
const maxActiveSkillSlots = 3
const maxPassiveSkillSlots = 4
const learnedSkills = computed(() => skills.value.filter((s) => s.learned))
const equippedSkills = computed(() => skills.value.filter((s) => s.equipped))
const activeSkills = computed(() => equippedSkills.value.filter((s) => s.type !== 'PASSIVE'))
const passiveSkills = computed(() => equippedSkills.value.filter((s) => s.type === 'PASSIVE'))
const learnableSkills = computed(() => skills.value.filter((skill) => !skill.learned && !disabledReason(skill, 'learn')))
const upgradeableSkills = computed(() => learnedSkills.value.filter((skill) => !disabledReason(skill, 'upgrade')))
const emptyActiveSkillSlots = computed(() => Math.max(0, maxActiveSkillSlots - activeSkills.value.length))
const emptyPassiveSkillSlots = computed(() => Math.max(0, maxPassiveSkillSlots - passiveSkills.value.length))
const emptySkillSlots = computed(() => emptyActiveSkillSlots.value + emptyPassiveSkillSlots.value)
const equipCandidate = computed(() => learnedSkills.value.find((skill) => !skill.equipped && !disabledReason(skill, 'equip')) || null)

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
const viewFilteredSkills = computed(() => {
  if (selectedSkillView.value === 'ACTIONABLE') return actionableSkills.value
  if (selectedSkillView.value === 'EQUIPPED') return equippedSkills.value
  if (selectedSkillView.value === 'LEARNED') return learnedSkills.value
  if (selectedSkillView.value === 'LOCKED') return skills.value.filter((skill) => !skill.learned)
  return skills.value
})
const filteredSkills = computed(() => viewFilteredSkills.value.filter((skill) => {
  if (selectedElementFilter.value !== 'ALL' && skill.element !== selectedElementFilter.value) return false
  if (selectedRealmFilter.value !== 'ALL' && skill.realmRequired !== selectedRealmFilter.value) return false
  if (selectedTypeFilter.value !== 'ALL' && skill.type !== selectedTypeFilter.value) return false
  return true
}))
const activeSkillViewMode = computed(() => skillViewModes.find((mode) => mode.key === selectedSkillView.value) || skillViewModes[0])
const availableElements = computed(() => uniqueSorted(skills.value.map((skill) => skill.element), elementOrder))
const availableRealms = computed(() => uniqueSorted(skills.value.map((skill) => skill.realmRequired), realmOrder))
const availableTypes = computed(() => uniqueSorted(skills.value.map((skill) => skill.type), typeOrder))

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
  if (equipCandidate.value) {
    const candidateEmptySlots = equipCandidate.value.type === 'PASSIVE' ? emptyPassiveSkillSlots.value : emptyActiveSkillSlots.value
    return {
      label: '装配优先',
      title: `装配 ${equipCandidate.value.name}`,
      description: `${slotLabel(equipCandidate.value)}还空 ${candidateEmptySlots} 个栏位，先把已掌握功法放入构筑。`,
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
      action: '领悟',
      command: 'learn',
      route: '/skills'
    }
  }
  if (upgradeableSkills.value.length > 0) {
    return {
      label: '可参悟',
      title: `参悟 ${upgradeableSkills.value[0].name}`,
      description: `${upgradeableSkills.value.length} 门功法可提升，优先强化已装配或高频使用功法。`,
      action: '参悟',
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
    label: '构筑完成',
    title: '回世界验证功法构筑',
    description: `主动 ${activeSkills.value.length} 门，被动 ${passiveSkills.value.length} 门，下一步在世界地标处理敌踪验证。`,
    action: '处理敌踪',
    command: 'route',
    route: '/world?intent=ENCOUNTER'
  }
})
const skillFlowChips = computed(() => [
  primarySkillAction.value.label,
  `主动 ${activeSkills.value.length}/${maxActiveSkillSlots}`,
  `被动 ${passiveSkills.value.length}/${maxPassiveSkillSlots}`,
  `可领悟 ${learnableSkills.value.length}`,
  `可参悟 ${upgradeableSkills.value.length}`
])

const pathLabel = (path: string) => path === 'ALL' ? '全部' : formatSkillPath(path)
const typeLabel = (type: string) => formatSkillType(type)
const elementLabel = (element: string) => formatElement(element)
const realmLabel = (realm: string) => formatRealm(realm)
const slotLabel = (skill: Skill) => skill.type === 'PASSIVE' ? '被动功法栏' : '主动功法栏'
const uniqueSorted = (values: string[], order: Record<string, number>) => Array.from(new Set(values.filter(Boolean)))
  .sort((left, right) => (order[left] ?? 999) - (order[right] ?? 999) || left.localeCompare(right))

const playerRealmIndex = () => realmOrder[player.value?.realm || 'QI_REFINING'] ?? 0
const skillRealmIndex = (skill: Skill) => realmOrder[skill.realmRequired] ?? 0

const spiritRootMatchesSkill = (skill: Skill) => {
  if (!player.value || !skill.element || skill.element === 'BEAST') return false
  const root = player.value.spiritRoot
  const affinities = player.value.spiritRootEffect?.affinityElements || []
  if (skill.element === 'MIXED') {
    return ['FIVE_ELEMENTS', 'MIXED', 'HEAVENLY', 'CHAOS'].includes(root) || affinities.includes('MIXED')
  }
  return affinities.includes(skill.element)
}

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
    if (!spiritRootMatchesSkill(skill)) return `${formatSpiritRoot(player.value.spiritRoot)}不能学习${elementLabel(skill.element)}系功法`
    if (skillRealmIndex(skill) > playerRealmIndex()) return `需要${realmLabel(skill.realmRequired)}境界`
    if (!canAfford(skill)) return '修为或灵石不足'
  }
  if ((action === 'equip' || action === 'upgrade') && !spiritRootMatchesSkill(skill)) return `${formatSpiritRoot(player.value.spiritRoot)}不能使用${elementLabel(skill.element)}系功法`
  if (action === 'equip' && !skill.equipped && skill.type === 'PASSIVE' && passiveSkills.value.length >= maxPassiveSkillSlots) return '被动功法栏已满'
  if (action === 'equip' && !skill.equipped && skill.type !== 'PASSIVE' && activeSkills.value.length >= maxActiveSkillSlots) return '主动功法栏已满'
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
  addXiuxianEventListener(xiuxianEvents.playerUpdated, queueRefresh)
})

onUnmounted(() => {
  removeXiuxianEventListener(xiuxianEvents.playerUpdated, queueRefresh)
})
</script>

<template>
  <div class="skills-view">
    <div v-if="error" class="global-toast">{{ error }}</div>

    <template v-if="player">
      <SplitLayout>

        <!-- 左侧：状态与装配 -->
        <template #aside>
          <h2>修士状态</h2>
          <div class="flex-col gap-2">
            <InfoRow label="战力" :value="player.powerScore" value-color="var(--color-warning)" />
            <InfoRow label="已学功法" :value="`${learnedSkills.length} 门`" />
            <InfoRow label="修为 / 灵石" :value="`${player.exp} / ${player.spiritStone}`" />
          </div>

          <div class="skill-equipped-head">
            <h3 class="text-label">主动功法</h3>
            <span class="tag">{{ activeSkills.length }}/{{ maxActiveSkillSlots }}</span>
          </div>

          <div class="compact-row-list">
            <div v-for="skill in activeSkills" :key="skill.id" class="compact-row">
              <div>
                <strong>{{ skill.name }}</strong>
                <span>{{ typeLabel(skill.type) }} · {{ skillEffectText(skill) }}</span>
              </div>
              <span class="tag tag-primary">Lv.{{ skill.level }}</span>
              <button class="btn btn-small btn-ghost" :disabled="actingSkillId === skill.id" @click="runSkillAction(skill, 'unequip')">卸下</button>
            </div>
            <div v-if="activeSkills.length === 0" class="text-label">尚未装配主动功法。</div>
          </div>

          <div class="skill-equipped-head">
            <h3 class="text-label">被动功法</h3>
            <span class="tag">{{ passiveSkills.length }}/{{ maxPassiveSkillSlots }}</span>
          </div>

          <div class="compact-row-list">
            <div v-for="skill in passiveSkills" :key="skill.id" class="compact-row">
              <div>
                <strong>{{ skill.name }}</strong>
                <span>{{ typeLabel(skill.type) }} · {{ skillEffectText(skill) }}</span>
              </div>
              <span class="tag tag-primary">Lv.{{ skill.level }}</span>
              <button class="btn btn-small btn-ghost" :disabled="actingSkillId === skill.id" @click="runSkillAction(skill, 'unequip')">卸下</button>
            </div>
            <div v-if="passiveSkills.length === 0" class="text-label">尚未装配被动功法。</div>
          </div>

          <p class="text-label skill-aside-note">主动功法进入战斗技能栏，被动功法装配后立即生效。</p>
        </template>

        <!-- 右侧：功法库 -->
        <template #default>
          <div class="skills-main">
            <PrimaryActionPanel
              eyebrow="功法主行动"
              :title="primarySkillAction.title"
              :description="primarySkillAction.description"
              :chips="skillFlowChips"
              :primary-action="primarySkillAction.action"
              :busy="actingSkillId !== null"
              :disabled="loading"
              @primary="applyPrimarySkillAction" />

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
                <label class="skill-mode-select">
                  <span class="text-label">元素</span>
                  <select v-model="selectedElementFilter" aria-label="筛选功法元素">
                    <option value="ALL">全部</option>
                    <option v-for="element in availableElements" :key="element" :value="element">{{ elementLabel(element) }}</option>
                  </select>
                </label>
                <label class="skill-mode-select">
                  <span class="text-label">境界</span>
                  <select v-model="selectedRealmFilter" aria-label="筛选功法境界">
                    <option value="ALL">全部</option>
                    <option v-for="realm in availableRealms" :key="realm" :value="realm">{{ realmLabel(realm) }}</option>
                  </select>
                </label>
                <label class="skill-mode-select">
                  <span class="text-label">类型</span>
                  <select v-model="selectedTypeFilter" aria-label="筛选功法类型">
                    <option value="ALL">全部</option>
                    <option v-for="type in availableTypes" :key="type" :value="type">{{ typeLabel(type) }}</option>
                  </select>
                </label>
              </div>
            </div>
            <hr />

            <div class="scroll-area skill-card-scroll">
              <div v-if="filteredSkills.length" class="skill-card-grid">
                <article v-for="skill in filteredSkills" :key="skill.id" class="skill-card">
                  <header class="skill-card__head">
                    <div>
                      <strong>{{ skill.name }}</strong>
                      <small>{{ typeLabel(skill.type) }} · {{ skillEffectText(skill) }}</small>
                    </div>
                    <span class="tag" :class="skill.equipped ? 'tag-success' : (skill.learned ? 'tag-primary' : '')">
                      {{ skill.equipped ? '已装配' : (skill.learned ? `Lv.${skill.level}` : '未掌握') }}
                    </span>
                  </header>

                  <div class="skill-card__tags">
                    <span class="tag">{{ elementLabel(skill.element) }}</span>
                    <span class="tag">{{ pathLabel(skill.pathType || skill.type) }}</span>
                    <span class="tag">{{ realmLabel(skill.realmRequired) }}</span>
                    <span class="tag">{{ skill.type === 'PASSIVE' ? '常驻' : `${skill.mpCost}灵 / ${skill.cooldown}回` }}</span>
                  </div>

                  <p>{{ skill.description }}</p>

                  <div class="skill-card__next">
                    <span>下级</span>
                    <strong>{{ skill.nextLevelSummary }}</strong>
                  </div>

                  <div v-if="!skill.learned" class="skill-card__source">
                    <span>获取</span>
                    <strong>{{ skill.acquisitionSummary || formatSources(skill.acquisitionSources) }}</strong>
                  </div>

                  <footer class="skill-card__actions">
                    <template v-if="!skill.learned">
                      <button class="btn btn-small btn-primary" :disabled="Boolean(disabledReason(skill, 'learn'))" :title="disabledReason(skill, 'learn')" @click="runSkillAction(skill, 'learn')">
                        领悟
                      </button>
                      <small>需 {{ skill.upgradeExpCost }}修为/{{ skill.upgradeSpiritStoneCost }}灵石</small>
                    </template>

                    <template v-else>
                      <button v-if="!skill.equipped" class="btn btn-small btn-ghost" :disabled="Boolean(disabledReason(skill, 'equip'))" :title="disabledReason(skill, 'equip')" @click="runSkillAction(skill, 'equip')">
                        装配
                      </button>
                      <button v-else class="btn btn-small btn-ghost" :disabled="actingSkillId === skill.id" @click="runSkillAction(skill, 'unequip')">
                        卸下
                      </button>
                      <button class="btn btn-small btn-primary" :disabled="Boolean(disabledReason(skill, 'upgrade'))" :title="disabledReason(skill, 'upgrade')" @click="runSkillAction(skill, 'upgrade')">
                        升级
                      </button>
                      <small>耗 {{ skill.upgradeExpCost }}修为/{{ skill.upgradeSpiritStoneCost }}灵石</small>
                    </template>
                  </footer>
                </article>
              </div>
              <div v-if="filteredSkills.length === 0" class="empty-block">当前分类暂无功法。</div>
            </div>
          </div>
        </template>
      </SplitLayout>
    </template>
    <div v-else class="text-label">
      {{ loading ? '加载中...' : '暂无数据' }}
    </div>
  </div>
</template>

<style scoped>
.skills-view {
  height: 100%;
  min-height: 0;
}

.skills-main {
  display: flex;
  height: 100%;
  min-height: 0;
  flex-direction: column;
  gap: 16px;
}

.skills-main hr {
  flex-shrink: 0;
  width: 100%;
}

.skill-equipped-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  margin-top: 14px;
}

.skill-aside-note {
  margin-top: 10px;
  font-size: 12px;
}

.skill-card-scroll {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
}

.skill-card-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(260px, 1fr));
  gap: 8px;
}

.skill-card {
  display: grid;
  gap: 7px;
  min-width: 0;
  min-height: 154px;
  padding: 12px;
  border: 1px solid var(--color-border);
  border-radius: 8px;
  background:
    linear-gradient(135deg, color-mix(in srgb, var(--color-primary) 4%, transparent), transparent 56%),
    var(--color-surface);
}

.skill-card__head {
  display: flex;
  min-width: 0;
  align-items: flex-start;
  justify-content: space-between;
  gap: 8px;
}

.skill-card__head div {
  display: grid;
  min-width: 0;
  gap: 2px;
}

.skill-card__head strong,
.skill-card__head small,
.skill-card p,
.skill-card__next strong {
  overflow: hidden;
  text-overflow: ellipsis;
}

.skill-card__head strong,
.skill-card__head small,
.skill-card__next strong {
  white-space: nowrap;
}

.skill-card__head strong {
  color: var(--color-text);
  font-size: 14px;
  line-height: 1.25;
}

.skill-card__head small,
.skill-card p,
.skill-card__next {
  color: var(--color-muted);
  font-size: 12px;
  line-height: 1.35;
}

.skill-card__tags {
  display: flex;
  flex-wrap: wrap;
  gap: 5px;
}

.skill-card p {
  display: -webkit-box;
  margin: 0;
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 2;
}

.skill-card__next {
  display: grid;
  min-width: 0;
  grid-template-columns: auto minmax(0, 1fr);
  gap: 6px;
}

.skill-card__source {
  display: grid;
  min-width: 0;
  grid-template-columns: auto minmax(0, 1fr);
  gap: 6px;
  color: var(--color-muted);
  font-size: 12px;
  line-height: 1.35;
}

.skill-card__next strong {
  color: var(--color-text);
  font-weight: 600;
}

.skill-card__source strong {
  overflow: hidden;
  color: var(--color-text);
  font-weight: 600;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.skill-card__actions {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 5px;
}

.skill-card__actions small {
  color: var(--color-muted);
  font-size: 11px;
}

@media (max-width: 760px) {
  .skill-card-grid {
    grid-template-columns: 1fr;
  }
}
</style>
