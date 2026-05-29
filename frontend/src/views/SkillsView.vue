<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref } from 'vue'
import { api, type PlayerProfile, type Skill } from '../services/api'
import { usePlayerStore } from '../stores/player'
import { formatElement, formatRealm, formatSkillPath, formatSkillType } from '../utils/format'
import SplitLayout from '../components/SplitLayout.vue'
import Tabs from '../components/Tabs.vue'
import ListItem from '../components/ListItem.vue'
import InfoRow from '../components/InfoRow.vue'

const emit = defineEmits<{
  'profile-updated': [PlayerProfile]
}>()

const playerStore = usePlayerStore()
const player = playerStore.player
const skills = ref<Skill[]>([])
const selectedPath = ref('ALL')
const loading = ref(true)
const actingSkillId = ref<number | null>(null)
const error = ref('')
let refreshQueued = false

const realmOrder: Record<string, number> = { QI_REFINING: 0, FOUNDATION: 1, GOLDEN_CORE: 2, NASCHANT_SOUL: 3 }

const learnedSkills = computed(() => skills.value.filter((s) => s.learned))
const equippedSkills = computed(() => skills.value.filter((s) => s.equipped))
const activeSkills = computed(() => equippedSkills.value.filter((s) => s.type !== 'PASSIVE'))
const passiveSkills = computed(() => equippedSkills.value.filter((s) => s.type === 'PASSIVE'))

const pathOptions = computed(() => ['ALL', ...new Set(skills.value.map((s) => s.pathType || s.type))])
const pathTabs = computed(() => pathOptions.value.map(path => ({ key: path, label: pathLabel(path) })))
const filteredSkills = computed(() => selectedPath.value === 'ALL' ? skills.value : skills.value.filter((s) => (s.pathType || s.type) === selectedPath.value))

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
          <div class="flex-row items-center justify-between" style="margin-bottom: 12px; flex-shrink: 0;">
            <Tabs :tabs="pathTabs" v-model="selectedPath" :border="false" style="margin-bottom: 0;" />
            <span class="text-label">{{ filteredSkills.length }} 门功法</span>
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
