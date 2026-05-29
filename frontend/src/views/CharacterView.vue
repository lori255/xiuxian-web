<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { api, type Achievement, type Equipment, type PlayerProfile, type Skill, type Title } from '../services/api'
import { usePlayerStore } from '../stores/player'
import { formatAchievementType, formatElement, formatEffectType, formatRarity, formatRealmWithLevel, formatRewardJson, formatSkillPath, formatSpiritRoot } from '../utils/format'

const playerStore = usePlayerStore()
const player = playerStore.player
const skillCatalog = ref<Skill[]>([])
const achievements = ref<Achievement[]>([])
const titles = ref<Title[]>([])
const error = ref('')
const upgradingEquipmentId = ref<number | null>(null)
const repairingEquipmentId = ref<number | null>(null)

const equippedTitle = computed(() => titles.value.find((title) => title.equipped) ?? null)
const completedAchievementCount = computed(() => achievements.value.filter((achievement) => achievement.completed).length)
const acquiredTitleCount = computed(() => titles.value.filter((title) => title.acquired).length)
const inCultivation = computed(() => player.value?.cultivationStatus === 'CULTIVATING')
const achievementPage = ref(1)
const skillPage = ref(1)
const pageSize = 6
const pagedAchievements = computed(() => achievements.value.slice((achievementPage.value - 1) * pageSize, achievementPage.value * pageSize))
const pagedSkills = computed(() => skillCatalog.value.slice((skillPage.value - 1) * pageSize, skillPage.value * pageSize))
const achievementPageCount = computed(() => Math.max(1, Math.ceil(achievements.value.length / pageSize)))
const skillPageCount = computed(() => Math.max(1, Math.ceil(skillCatalog.value.length / pageSize)))

const formatEffectExpire = (expiresAt: string | null) => {
  if (!expiresAt) {
    return '常驻'
  }
  const remain = Math.max(0, new Date(expiresAt).getTime() - Date.now())
  const hours = Math.floor(remain / 3_600_000)
  const minutes = Math.ceil((remain % 3_600_000) / 60_000)
  if (hours <= 0) {
    return `${minutes} 分钟后消散`
  }
  return `${hours} 小时 ${minutes} 分钟后消散`
}

const slotLabel = (slot: string) => {
  const labels: Record<string, string> = {
    WEAPON: '法器',
    ARMOR: '护甲',
    TALISMAN: '护符',
    BOOTS: '步履'
  }
  return labels[slot] || slot
}

const rarityLabel = (rarity: string) => {
  return formatRarity(rarity)
}

const achievementTypeLabel = (type: string) => {
  return formatAchievementType(type)
}

const titleAttrText = (title: Title | null) => {
  if (!title) {
    return '暂无称号加持'
  }
  try {
    const parsed = JSON.parse(title.attrJson || '{}') as Record<string, number>
    const labels: Record<string, string> = {
      hp: '气血',
      mp: '灵力',
      attack: '攻击',
      defense: '防御'
    }
    const parts = Object.entries(parsed)
      .filter(([, value]) => Number(value) > 0)
      .map(([key, value]) => `${labels[key] || key} +${value}`)
    return parts.length ? parts.join(' / ') : '纪念称号'
  } catch {
    return '称号属性待鉴定'
  }
}

const affixText = (equipment: Equipment) => {
  try {
    const parsed = JSON.parse(equipment.affixJson || '{}') as Record<string, number>
    const labels: Record<string, string> = {
      hp: '气血',
      mp: '灵力',
      attack: '攻击',
      defense: '防御'
    }
    const parts = Object.entries(parsed)
      .filter(([, value]) => Number(value) > 0)
      .map(([key, value]) => `${labels[key] || key} +${value}`)
    return parts.length ? parts.join(' / ') : '无词缀'
  } catch {
    return '词缀待鉴定'
  }
}

const upgradeDisabledReason = (equipment: Equipment) => {
  if (inCultivation.value) {
    return '闭关中不能强化装备'
  }
  if (equipment.upgradeSpiritStoneCost <= 0) {
    return '已强化至当前上限'
  }
  if ((player.value?.spiritStone || 0) < equipment.upgradeSpiritStoneCost) {
    return '灵石不足'
  }
  return ''
}

const repairCost = (equipment: Equipment) => Math.max(0, equipment.maxDurability - equipment.durability) * 3

const repairDisabledReason = (equipment: Equipment) => {
  if (inCultivation.value) {
    return '闭关中不能修理装备'
  }
  if (equipment.durability >= equipment.maxDurability) {
    return '耐久已满'
  }
  if ((player.value?.spiritStone || 0) < repairCost(equipment)) {
    return '灵石不足'
  }
  return ''
}

const rewardText = (rewardJson: string) => formatRewardJson(rewardJson)

const unequip = async (itemTemplateId: number) => {
  try {
    playerStore.setPlayer(await api.unequipItem(itemTemplateId))
  } catch (err) {
    error.value = err instanceof Error ? err.message : '卸下失败'
  }
}

const upgradeEquipment = async (equipment: Equipment) => {
  upgradingEquipmentId.value = equipment.id
  try {
    playerStore.setPlayer(await api.upgradeEquipment(equipment.id))
  } catch (err) {
    error.value = err instanceof Error ? err.message : '强化失败'
  } finally {
    upgradingEquipmentId.value = null
  }
}

const repairEquipment = async (equipment: Equipment) => {
  repairingEquipmentId.value = equipment.id
  try {
    playerStore.setPlayer(await api.repairEquipment(equipment.id))
  } catch (err) {
    error.value = err instanceof Error ? err.message : '修理失败'
  } finally {
    repairingEquipmentId.value = null
  }
}

const load = async () => {
  try {
    const [profile, catalog, achievementList, titleList] = await Promise.all([
      playerStore.refreshPlayer(),
      api.skillCatalog(),
      api.achievements(),
      api.titles()
    ])
    playerStore.setPlayer(profile)
    skillCatalog.value = catalog
    achievements.value = achievementList
    titles.value = titleList
  } catch (err) {
    error.value = err instanceof Error ? err.message : '加载失败'
  }
}

const refreshSkills = async (nextPlayer: PlayerProfile) => {
  playerStore.setPlayer(nextPlayer)
  skillCatalog.value = await api.skillCatalog()
}

const learnSkill = async (skillId: number) => {
  try {
    await refreshSkills(await api.learnSkill(skillId))
  } catch (err) {
    error.value = err instanceof Error ? err.message : '学习失败'
  }
}

const equipSkill = async (skillId: number) => {
  try {
    await refreshSkills(await api.equipSkill(skillId))
  } catch (err) {
    error.value = err instanceof Error ? err.message : '装配失败'
  }
}

const unequipSkill = async (skillId: number) => {
  try {
    await refreshSkills(await api.unequipSkill(skillId))
  } catch (err) {
    error.value = err instanceof Error ? err.message : '卸下失败'
  }
}

const upgradeSkill = async (skillId: number) => {
  try {
    await refreshSkills(await api.upgradeSkill(skillId))
  } catch (err) {
    error.value = err instanceof Error ? err.message : '升级失败'
  }
}

const equipTitle = async (titleCode: string) => {
  try {
    playerStore.setPlayer(await api.equipTitle(titleCode))
    titles.value = await api.titles()
  } catch (err) {
    error.value = err instanceof Error ? err.message : '称号装配失败'
  }
}

const skillEffectText = (skill: Skill) => {
  if (skill.type === 'PASSIVE') {
    return skill.passiveSummary || '被动加成'
  }
  if (skill.type === 'SUPPORT' || skill.damage < 0) {
    return `治疗 ${Math.abs(skill.damage)}`
  }
  if (skill.type === 'DEFENSE') {
    return '护盾'
  }
  return `伤害 ${skill.damage}`
}

onMounted(load)
</script>

<template>
  <section v-if="player" class="character-console">
    <aside class="character-sheet-panel">
      <div class="panel-title">
        <h2>属性</h2>
        <span>{{ formatRealmWithLevel(player.realm, player.realmLevel) }}</span>
      </div>
      <div class="attribute-grid">
        <span>气血<strong>{{ player.hp }} / {{ player.maxHp }}</strong></span>
        <span>灵力<strong>{{ player.mp }} / {{ player.maxMp }}</strong></span>
        <span>攻击<strong>{{ player.attack }}</strong></span>
        <span>防御<strong>{{ player.defense }}</strong></span>
        <span>战力<strong>{{ player.powerScore }}</strong></span>
        <span>灵石<strong>{{ player.spiritStone }}</strong></span>
        <span>灵根<strong>{{ formatSpiritRoot(player.spiritRoot) }}</strong></span>
        <span>称号<strong>{{ equippedTitle?.name || '未装配' }}</strong></span>
      </div>
      <div v-if="equippedTitle" class="current-title">
        <span class="rarity-tag">{{ rarityLabel(equippedTitle.rarity) }}</span>
        <strong>{{ equippedTitle.name }}</strong>
        <small>{{ titleAttrText(equippedTitle) }}</small>
      </div>
      <div class="character-status-inline">
        <strong>状态效果</strong>
        <ol v-if="player.statusEffects.length">
          <li v-for="effect in player.statusEffects" :key="effect.code">
            {{ effect.name }} x{{ effect.stackCount }} · {{ formatEffectExpire(effect.expiresAt) }}
          </li>
        </ol>
        <span v-else>当前没有持续状态。</span>
      </div>
    </aside>

    <main class="character-gear-panel">
      <div class="panel-title">
        <h2>装备槽</h2>
        <span>{{ player.equipment.length }} / 4</span>
      </div>
      <div class="equipment-grid">
        <article v-for="equipment in player.equipment" :key="equipment.id" class="equipment-slot filled">
          <div>
            <span>{{ slotLabel(equipment.slot) }} · Lv.{{ equipment.level }}</span>
            <strong>{{ equipment.name }}</strong>
            <small>攻 +{{ equipment.attackBonus }} / 防 +{{ equipment.defenseBonus }} / 气血 +{{ equipment.hpBonus }} / 灵力 +{{ equipment.mpBonus }}</small>
            <small>耐久：{{ equipment.durability }} / {{ equipment.maxDurability }}{{ equipment.durability <= 0 ? ' · 属性失效' : '' }}</small>
            <small>词缀：{{ affixText(equipment) }}</small>
          </div>
          <div class="inline-actions equipment-actions">
            <button
              type="button"
              class="small-button"
              :disabled="Boolean(upgradeDisabledReason(equipment)) || upgradingEquipmentId === equipment.id"
              :title="upgradeDisabledReason(equipment)"
              @click="upgradeEquipment(equipment)"
            >
              {{ equipment.upgradeSpiritStoneCost > 0 ? `强化 ${equipment.upgradeSpiritStoneCost} 灵石` : '已满级' }}
            </button>
            <button
              type="button"
              class="small-button"
              :disabled="Boolean(repairDisabledReason(equipment)) || repairingEquipmentId === equipment.id"
              :title="repairDisabledReason(equipment)"
              @click="repairEquipment(equipment)"
            >
              修理 {{ repairCost(equipment) }} 灵石
            </button>
            <button type="button" class="small-button" :disabled="inCultivation" :title="inCultivation ? '闭关中不能卸下装备' : ''" @click="unequip(equipment.itemTemplateId)">卸下</button>
          </div>
        </article>
        <article v-for="slot in ['WEAPON', 'ARMOR', 'TALISMAN', 'BOOTS'].filter((slot) => !player?.equipment.some((equipment) => equipment.slot === slot))" :key="slot" class="equipment-slot empty">
          <div>
            <span>{{ slotLabel(slot) }}</span>
            <strong>未穿戴</strong>
            <small>可在背包中穿戴对应装备</small>
          </div>
        </article>
      </div>
    </main>

    <aside class="character-achievement-panel">
      <div class="panel-title">
        <h2>成就称号</h2>
        <span>{{ completedAchievementCount }} / {{ achievements.length }} · 称号 {{ acquiredTitleCount }} / {{ titles.length }}</span>
      </div>
      <div class="compact-split">
        <section class="compact-list-table">
          <article v-for="achievement in pagedAchievements" :key="achievement.code" class="compact-row" :class="{ completed: achievement.completed }">
            <strong>{{ achievement.name }}</strong>
            <span>{{ achievementTypeLabel(achievement.achievementType) }}</span>
            <em>{{ achievement.completed ? '已完成' : `${achievement.progress}/${achievement.targetCount}` }}</em>
            <div class="achievement-progress">
              <div>
                <i :style="{ width: `${Math.min(100, Math.round((achievement.progress / achievement.targetCount) * 100))}%` }" />
              </div>
            </div>
          </article>
          <div class="pager-row">
            <button type="button" class="small-button" :disabled="achievementPage <= 1" @click="achievementPage -= 1">上一页</button>
            <span>{{ achievementPage }} / {{ achievementPageCount }}</span>
            <button type="button" class="small-button" :disabled="achievementPage >= achievementPageCount" @click="achievementPage += 1">下一页</button>
          </div>
        </section>

        <section class="title-list compact-title-list">
          <article v-for="title in titles" :key="title.code" class="title-card" :class="{ acquired: title.acquired, equipped: title.equipped }">
            <div>
              <h3>{{ title.name }}</h3>
              <small>{{ title.equipped ? '已装配' : title.acquired ? rarityLabel(title.rarity) : '未获得' }}</small>
            </div>
            <button type="button" class="small-button" :disabled="!title.acquired || title.equipped" :title="!title.acquired ? '尚未获得该称号' : title.equipped ? '当前已装配' : ''" @click="equipTitle(title.code)">
              {{ title.equipped ? '当前称号' : '装配' }}
            </button>
          </article>
        </section>
      </div>
    </aside>

    <article class="character-skill-panel">
      <div class="panel-title">
        <h2>功法技能</h2>
        <span>{{ player.skills.filter((skill) => skill.equipped).length }} / 4 已装配 · {{ skillPage }} / {{ skillPageCount }}</span>
      </div>
      <div class="skill-table">
        <article v-for="skill in pagedSkills" :key="skill.id" class="skill-table-row" :class="{ learned: skill.learned, equipped: skill.equipped }">
          <div>
            <strong>{{ skill.name }}</strong>
            <span>{{ formatElement(skill.element) }} · {{ formatSkillPath(skill.pathType || skill.type) }} · {{ skill.description }}</span>
          </div>
          <em>{{ skill.learned ? `Lv.${skill.level}` : '未学' }}</em>
          <span>{{ skillEffectText(skill) }}</span>
          <span>{{ skill.type === 'PASSIVE' ? '常驻' : `${skill.mpCost} 灵力` }}</span>
          <div class="skill-row-actions">
            <button v-if="!skill.learned" type="button" class="small-button" @click="learnSkill(skill.id)">
              学习
            </button>
            <button v-else-if="!skill.equipped" type="button" class="small-button" @click="equipSkill(skill.id)">装配</button>
            <button v-else type="button" class="small-button" @click="unequipSkill(skill.id)">卸下</button>
            <button v-if="skill.learned" type="button" class="small-button" @click="upgradeSkill(skill.id)">
              升级
            </button>
          </div>
        </article>
      </div>
      <div class="pager-row">
        <button type="button" class="small-button" :disabled="skillPage <= 1" @click="skillPage -= 1">上一页</button>
        <span>{{ skillPage }} / {{ skillPageCount }}</span>
        <button type="button" class="small-button" :disabled="skillPage >= skillPageCount" @click="skillPage += 1">下一页</button>
      </div>
    </article>
  </section>
  <section v-else class="notice-bar">
    <strong>状态</strong>
    <span>{{ error || '加载中' }}</span>
  </section>
</template>
