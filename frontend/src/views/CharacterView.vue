<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref } from 'vue'
import { api, type Achievement, type Equipment, type PlayerProfile, type Skill, type Title } from '../services/api'
import { usePlayerStore } from '../stores/player'
import { formatAchievementType, formatElement, formatEffectType, formatRarity, formatRealmWithLevel, formatRewardJson, formatSkillPath, formatSpiritRoot } from '../utils/format'
import SplitLayout from '../components/SplitLayout.vue'
import Tabs from '../components/Tabs.vue'
import Modal from '../components/Modal.vue'
import ListItem from '../components/ListItem.vue'
import InfoRow from '../components/InfoRow.vue'

const playerStore = usePlayerStore()
const player = playerStore.player
const skillCatalog = ref<Skill[]>([])
const achievements = ref<Achievement[]>([])
const titles = ref<Title[]>([])
const error = ref('')

const activeTab = ref('equipment') // 'equipment', 'skills', 'achievements'
const selectedEquipment = ref<Equipment | null>(null)
let refreshQueued = false


const equippedTitle = computed(() => titles.value.find((title) => title.equipped) ?? null)
const completedAchievementCount = computed(() => achievements.value.filter((a) => a.completed).length)
const acquiredTitleCount = computed(() => titles.value.filter((t) => t.acquired).length)
const inCultivation = computed(() => player.value?.cultivationStatus === 'CULTIVATING')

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
    const [profile, catalog, ach, tits] = await Promise.all([
      playerStore.refreshPlayer(), api.skillCatalog(), api.achievements(), api.titles()
    ])
    playerStore.setPlayer(profile)
    skillCatalog.value = catalog
    achievements.value = ach
    titles.value = tits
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

const refreshSkills = async (p: PlayerProfile) => {
  playerStore.setPlayer(p)
  skillCatalog.value = await api.skillCatalog()
}

const learnSkill = async (id: number) => { try { await refreshSkills(await api.learnSkill(id)) } catch (err) { error.value = errorMessage(err, '学习失败') } }
const equipSkill = async (id: number) => { try { await refreshSkills(await api.equipSkill(id)) } catch (err) { error.value = errorMessage(err, '装配失败') } }
const unequipSkill = async (id: number) => { try { await refreshSkills(await api.unequipSkill(id)) } catch (err) { error.value = errorMessage(err, '卸下失败') } }
const upgradeSkill = async (id: number) => { try { await refreshSkills(await api.upgradeSkill(id)) } catch (err) { error.value = errorMessage(err, '升级失败') } }

const skillTooltip = (s: Skill) => {
  return `${s.description}\n类型：${formatElement(s.element)}·${formatSkillPath(s.pathType || s.type)}\n消耗：${s.mpCost} 灵力`
}

const errorMessage = (err: unknown, fallback: string) => err instanceof Error ? err.message : fallback

onMounted(() => {
  load()
  window.addEventListener('xiuxian:player-updated', queueRefresh)
  window.addEventListener('xiuxian:achievements-updated', queueRefresh)
})

onUnmounted(() => {
  window.removeEventListener('xiuxian:player-updated', queueRefresh)
  window.removeEventListener('xiuxian:achievements-updated', queueRefresh)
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
    </template>

    <template #default>
      <Tabs :tabs="[
        { key: 'equipment', label: `装备 (${player.equipment.length}/4)` },
        { key: 'skills', label: `功法 (${player.skills.filter(s=>s.equipped).length}/4)` },
        { key: 'achievements', label: '称号与成就' }
      ]" v-model="activeTab" />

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
              <button type="button" class="btn btn-small btn-ghost" :disabled="inCultivation" :title="inCultivation ? '闭关中不能强化装备' : ''" @click="upgradeEquipment(eq)">强化</button>
              <button type="button" class="btn btn-small btn-ghost" :disabled="inCultivation" :title="inCultivation ? '闭关中不能修理装备' : ''" @click="repairEquipment(eq)">修理</button>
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
          <ListItem v-for="sk in skillCatalog" :key="sk.id" style="margin-bottom: 12px; border-radius: var(--radius-panel); align-items: flex-start;">
            <div class="flex-col gap-2" style="width: 100%;">
              <div class="flex-row items-center justify-between">
                <div class="flex-row items-center gap-2">
                  <span class="text-value" style="font-size: 16px;">{{ sk.name }}</span>
                  <span class="tag" :class="sk.equipped ? 'tag-success' : (sk.learned ? 'tag-primary' : '')">
                    {{ sk.equipped ? '已装配' : (sk.learned ? `Lv.${sk.level}` : '未掌握') }}
                  </span>
                </div>
              </div>

              <div class="flex-row items-center gap-2" style="font-size: 12px;">
                <span class="tag">{{ formatElement(sk.element) }}</span>
                <span class="tag">{{ formatSkillPath(sk.pathType || sk.type) }}</span>
                <span class="text-label">{{ sk.description }}</span>
              </div>

              <div class="flex-col gap-1" style="font-size: 12px; margin-top: 4px; padding: 8px; background: var(--color-bg); border-radius: 6px;">
                <span class="text-label">当前效果: <span class="text-value" style="color: var(--color-success);">{{ sk.type === 'PASSIVE' ? (sk.passiveSummary || '被动加成') : (sk.type === 'SUPPORT' || sk.damage < 0 ? `治疗 ${Math.abs(sk.damage)}` : (sk.type === 'DEFENSE' ? '护盾减伤' : `伤害 ${sk.damage}`)) }}</span></span>
                <span class="text-label">下级效果: <span class="text-value">{{ sk.nextLevelSummary }}</span></span>
                <span class="text-label">灵力消耗: <span class="text-value">{{ sk.type === 'PASSIVE' ? '常驻' : sk.mpCost }}</span> | 冷却: <span class="text-value">{{ sk.type === 'PASSIVE' ? '无' : `${sk.cooldown} 回合` }}</span></span>
              </div>

              <div class="flex-row gap-2" style="margin-top: 8px;">
                <template v-if="!sk.learned">
                  <button type="button" class="btn btn-small btn-primary" :disabled="inCultivation" :title="inCultivation ? '闭关中不能领悟功法' : ''" @click="learnSkill(sk.id)">领悟 (耗 {{ sk.upgradeExpCost }}修为 / {{ sk.upgradeSpiritStoneCost }}灵石)</button>
                </template>
                <template v-else>
                  <button v-if="!sk.equipped" type="button" class="btn btn-small btn-ghost" style="border: 1px solid var(--color-primary-soft);" :disabled="inCultivation" :title="inCultivation ? '闭关中不能装配功法' : ''" @click="equipSkill(sk.id)">装配</button>
                  <button v-else type="button" class="btn btn-small btn-danger" :disabled="inCultivation" :title="inCultivation ? '闭关中不能卸下功法' : ''" @click="unequipSkill(sk.id)">卸下</button>
                  <button type="button" class="btn btn-small btn-primary" :disabled="inCultivation" :title="inCultivation ? '闭关中不能参悟功法' : ''" @click="upgradeSkill(sk.id)">参悟至Lv.{{ sk.level + 1 }} (耗 {{ sk.upgradeExpCost }}修为 / {{ sk.upgradeSpiritStoneCost }}灵石)</button>
                </template>
              </div>
            </div>
          </ListItem>
        </div>

          <!-- 成就 -->
          <div v-if="activeTab === 'achievements'" class="flex-col gap-4">
            <div>
              <h3 class="text-label" style="margin-bottom: 8px;">已获称号 ({{ acquiredTitleCount }}/{{ titles.length }})</h3>
              <div class="flex-row gap-2" style="flex-wrap: wrap;">
                <span v-for="t in titles.filter(t => t.acquired)" :key="t.code" class="tag has-tooltip" :class="t.equipped ? 'tag-primary' : ''" v-tooltip="titleAttrText(t)">
                  {{ t.name }}
                </span>
              </div>
            </div>
            <hr />
          <div>
            <h3 class="text-label" style="margin-bottom: 8px;">修行成就 ({{ completedAchievementCount }}/{{ achievements.length }})</h3>
            <div class="flex-col gap-1">
              <InfoRow v-for="ach in achievements.filter(a => a.completed)" :key="ach.code"
                       :label="ach.name" value="已达成" />
            </div>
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
</style>
