<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { api, type PlayerProfile, type Skill } from '../services/api'
import { usePlayerStore } from '../stores/player'
import { formatElement, formatRealm, formatSkillPath, formatSkillType } from '../utils/format'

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

const realmOrder: Record<string, number> = {
  QI_REFINING: 0,
  FOUNDATION: 1,
  GOLDEN_CORE: 2,
  NASCHANT_SOUL: 3
}

const learnedSkills = computed(() => skills.value.filter((skill) => skill.learned))
const equippedSkills = computed(() => skills.value.filter((skill) => skill.equipped))
const activeSkills = computed(() => equippedSkills.value.filter((skill) => skill.type !== 'PASSIVE'))
const passiveSkills = computed(() => equippedSkills.value.filter((skill) => skill.type === 'PASSIVE'))
const pathOptions = computed(() => {
  const paths = [...new Set(skills.value.map((skill) => skill.pathType || skill.type))]
  return ['ALL', ...paths]
})
const filteredSkills = computed(() => {
  if (selectedPath.value === 'ALL') {
    return skills.value
  }
  return skills.value.filter((skill) => (skill.pathType || skill.type) === selectedPath.value)
})

const pathLabel = (path: string) => path === 'ALL' ? '全部' : formatSkillPath(path)
const typeLabel = (type: string) => formatSkillType(type)
const elementLabel = (element: string) => formatElement(element)
const realmLabel = (realm: string) => formatRealm(realm)
const playerRealmIndex = () => realmOrder[player.value?.realm || 'QI_REFINING'] ?? 0
const skillRealmIndex = (skill: Skill) => realmOrder[skill.realmRequired] ?? 0

const skillEffectText = (skill: Skill) => {
  if (skill.type === 'PASSIVE') {
    return skill.passiveSummary || '被动加成'
  }
  if (skill.type === 'SUPPORT' || skill.damage < 0) {
    return `治疗 ${Math.abs(skill.damage)}`
  }
  if (skill.type === 'DEFENSE') {
    return '护盾减伤'
  }
  return `伤害 ${skill.damage}`
}

const canAfford = (skill: Skill) => {
  if (!player.value) {
    return false
  }
  return player.value.exp >= skill.upgradeExpCost && player.value.spiritStone >= skill.upgradeSpiritStoneCost
}

const disabledReason = (skill: Skill, action: 'learn' | 'equip' | 'upgrade') => {
  if (!player.value) {
    return '角色状态加载中'
  }
  if (actingSkillId.value === skill.id) {
    return '处理中'
  }
  if (player.value.cultivationStatus === 'CULTIVATING') {
    return '闭关中不可调整功法'
  }
  if (action === 'learn') {
    if (skillRealmIndex(skill) > playerRealmIndex()) {
      return `需要${realmLabel(skill.realmRequired)}境界`
    }
    if (!canAfford(skill)) {
      return '修为或灵石不足'
    }
  }
  if (action === 'equip' && !skill.equipped && equippedSkills.value.length >= 4) {
    return '装配功法已达上限'
  }
  if (action === 'upgrade' && !canAfford(skill)) {
    return '修为或灵石不足'
  }
  return ''
}

const refreshSkills = async (nextPlayer: PlayerProfile) => {
  playerStore.setPlayer(nextPlayer)
  emit('profile-updated', nextPlayer)
  skills.value = await api.skillCatalog()
}

const runSkillAction = async (skill: Skill, action: 'learn' | 'equip' | 'unequip' | 'upgrade') => {
  if (actingSkillId.value !== null) {
    return
  }
  actingSkillId.value = skill.id
  error.value = ''
  try {
    if (action === 'learn') {
      await refreshSkills(await api.learnSkill(skill.id))
    } else if (action === 'equip') {
      await refreshSkills(await api.equipSkill(skill.id))
    } else if (action === 'unequip') {
      await refreshSkills(await api.unequipSkill(skill.id))
    } else {
      await refreshSkills(await api.upgradeSkill(skill.id))
    }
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

onMounted(load)
</script>

<template>
  <section v-if="player" class="skill-page">
    <article class="profile-panel skill-overview">
      <div class="panel-title">
        <h2>功法总览</h2>
        <span>{{ equippedSkills.length }} / 4 已装配</span>
      </div>
      <div class="summary-grid">
        <span>已学功法<strong>{{ learnedSkills.length }}</strong></span>
        <span>主动栏位<strong>{{ activeSkills.length }}</strong></span>
        <span>被动常驻<strong>{{ passiveSkills.length }}</strong></span>
        <span>战力评分<strong>{{ player.powerScore }}</strong></span>
        <span>修为余量<strong>{{ player.exp }}</strong></span>
        <span>灵石余量<strong>{{ player.spiritStone }}</strong></span>
      </div>
      <p class="skill-note">主动功法会进入战斗技能栏，被动功法装配后立即计入角色属性、修炼效率或突破准备。</p>
    </article>

    <article class="activity-panel equipped-skill-panel">
      <div class="panel-title">
        <h2>已装配</h2>
        <span>{{ equippedSkills.length }} 门</span>
      </div>
      <div v-if="equippedSkills.length" class="equipped-skill-list">
        <article v-for="skill in equippedSkills" :key="skill.id" class="equipped-skill">
          <div>
            <strong>{{ skill.name }}</strong>
            <span>{{ typeLabel(skill.type) }} · {{ skillEffectText(skill) }} · Lv.{{ skill.level }}</span>
          </div>
          <button type="button" class="small-button" :disabled="actingSkillId === skill.id" @click="runSkillAction(skill, 'unequip')">卸下</button>
        </article>
      </div>
      <p v-else class="empty-hint">尚未装配功法，学习后可在下方装配。</p>
    </article>

    <article class="activity-panel skill-library">
      <div class="panel-title">
        <h2>功法库</h2>
        <span>{{ filteredSkills.length }} 门</span>
      </div>
      <div class="tab-row">
        <button
          v-for="path in pathOptions"
          :key="path"
          type="button"
          :class="{ active: selectedPath === path }"
          @click="selectedPath = path"
        >
          {{ pathLabel(path) }}
        </button>
      </div>
      <div class="skill-card-grid">
        <article v-for="skill in filteredSkills" :key="skill.id" class="skill-card" :class="{ learned: skill.learned, equipped: skill.equipped }">
          <header>
            <div class="item-tags">
              <span class="rarity-tag">{{ elementLabel(skill.element) }}</span>
              <span class="realm-tag">{{ pathLabel(skill.pathType || skill.type) }}</span>
              <span class="realm-tag">{{ realmLabel(skill.realmRequired) }}</span>
              <span v-if="skill.equipped" class="status-tag">已装配</span>
              <span v-else-if="skill.learned" class="status-tag warning">已掌握</span>
            </div>
            <h3>{{ skill.name }}</h3>
            <p>{{ skill.description }}</p>
          </header>
          <div class="resource-list compact">
            <div><span>类型</span><strong>{{ typeLabel(skill.type) }}</strong></div>
            <div><span>等级</span><strong>{{ skill.learned ? `Lv.${skill.level}` : '未学' }}</strong></div>
            <div><span>当前</span><strong>{{ skillEffectText(skill) }}</strong></div>
            <div><span>下级</span><strong>{{ skill.nextLevelSummary }}</strong></div>
            <div><span>灵力</span><strong>{{ skill.type === 'PASSIVE' ? '常驻' : skill.mpCost }}</strong></div>
            <div><span>冷却</span><strong>{{ skill.type === 'PASSIVE' ? '无' : `${skill.cooldown} 回合` }}</strong></div>
          </div>
          <div class="inline-actions">
            <button
              v-if="!skill.learned"
              type="button"
              class="small-button"
              :disabled="Boolean(disabledReason(skill, 'learn'))"
              :title="disabledReason(skill, 'learn')"
              @click="runSkillAction(skill, 'learn')"
            >
              学习 {{ skill.upgradeExpCost }} / {{ skill.upgradeSpiritStoneCost }}
            </button>
            <button
              v-else-if="!skill.equipped"
              type="button"
              class="small-button"
              :disabled="Boolean(disabledReason(skill, 'equip'))"
              :title="disabledReason(skill, 'equip')"
              @click="runSkillAction(skill, 'equip')"
            >
              装配
            </button>
            <button v-else type="button" class="small-button" :disabled="actingSkillId === skill.id" @click="runSkillAction(skill, 'unequip')">卸下</button>
            <button
              v-if="skill.learned"
              type="button"
              class="small-button"
              :disabled="Boolean(disabledReason(skill, 'upgrade'))"
              :title="disabledReason(skill, 'upgrade')"
              @click="runSkillAction(skill, 'upgrade')"
            >
              升级 {{ skill.upgradeExpCost }} / {{ skill.upgradeSpiritStoneCost }}
            </button>
          </div>
        </article>
        <p v-if="filteredSkills.length === 0" class="empty-hint">当前分类暂无功法。</p>
      </div>
    </article>
  </section>
  <section v-else class="notice-bar">
    <strong>功法</strong>
    <span>{{ error || (loading ? '加载中' : '暂无数据') }}</span>
  </section>
</template>
