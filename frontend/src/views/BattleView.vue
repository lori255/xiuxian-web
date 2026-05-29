<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { api, authStore, type BattleRoom, type NpcTemplate, type PlayerProfile, type Skill, type TrainingSimulation } from '../services/api'
import { subscribeBattle } from '../services/battleSocket'
import { usePlayerStore } from '../stores/player'
import { formatElement, formatRealmWithLevel, formatStatus } from '../utils/format'

const router = useRouter()
const playerStore = usePlayerStore()
const player = playerStore.player
const npcs = ref<NpcTemplate[]>([])
const room = ref<BattleRoom | null>(null)
const error = ref('')
const now = ref(Date.now())
const actingSkillId = ref<number | null>(null)
const startingNpcId = ref<number | null>(null)
const selectedStance = ref('BALANCED')
const simulatingNpcId = ref<number | null>(null)
const simulation = ref<TrainingSimulation | null>(null)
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
const inCultivation = computed(() => player.value?.cultivationStatus === 'CULTIVATING')
const secondsLeft = computed(() => {
  if (!room.value) {
    return 0
  }
  return Math.max(0, Math.ceil((new Date(room.value.turnDeadline).getTime() - now.value) / 1000))
})

const skillCooldown = (skill: Skill) => room.value?.playerCooldowns?.[String(skill.id)] ?? 0

const skillDisabledReason = (skill: Skill) => {
  if (!room.value) {
    return ''
  }
  if (actingSkillId.value === skill.id) {
    return '施法中'
  }
  if (inCultivation.value) {
    return '闭关中不能出招'
  }
  if (room.value.status !== 'ACTIVE') {
    return '战斗已结束'
  }
  const cooldown = skillCooldown(skill)
  if (cooldown > 0) {
    return `冷却 ${cooldown} 回合`
  }
  if (room.value.player.mp < skill.mpCost) {
    return `灵力不足 ${room.value.player.mp}/${skill.mpCost}`
  }
  return ''
}

const skillMeta = (skill: Skill) => {
  const cooldown = skillCooldown(skill)
  const parts = [`灵力 ${skill.mpCost}`, `冷却 ${cooldown > 0 ? cooldown : skill.cooldown}`]
  if (skill.element) {
    parts.push(formatElement(skill.element))
  }
  return parts.join(' · ')
}

const skillEffectText = (skill: Skill) => {
  if (skill.passiveSummary && skill.type === 'PASSIVE') {
    return skill.passiveSummary
  }
  if (skill.type === 'SUPPORT' || skill.damage < 0) {
    return `治疗 ${Math.abs(skill.damage)}`
  }
  if (skill.type === 'DEFENSE') {
    return '护盾减伤'
  }
  return `伤害 ${skill.damage}`
}

const isSkillDisabled = (skill: Skill) => Boolean(skillDisabledReason(skill))

const load = async () => {
  if (!authStore.token) {
    await router.push('/login')
    return
  }
  try {
    const [profile, npcList] = await Promise.all([playerStore.refreshPlayer(), api.npcs()])
    playerStore.setPlayer(profile)
    npcs.value = npcList
  } catch (err) {
    error.value = err instanceof Error ? err.message : '加载失败'
  }
}

const startBattle = async (npcTemplateId: number) => {
  error.value = ''
  startingNpcId.value = npcTemplateId
  try {
    room.value = await api.startNpcBattle(npcTemplateId)
    selectedStance.value = 'BALANCED'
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
  if (!room.value || actingSkillId.value !== null) {
    return
  }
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
  if (!room.value || room.value.status !== 'ACTIVE' || secondsLeft.value > 0 || timeoutRefreshing) {
    return
  }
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
  if (timer) {
    window.clearInterval(timer)
  }
})
</script>

<template>
  <section class="battle-header">
    <div>
      <h2>{{ room ? `斗法 #${room.roomId.slice(0, 8)}` : '妖兽试炼' }}</h2>
      <p>{{ error || (room ? `${room.npc.name} · 第 ${room.roundNumber} 回合` : '选择一名对手开启斗法') }}</p>
    </div>
    <div class="timer-box">
      <span>出手时限</span>
      <strong>{{ String(secondsLeft).padStart(2, '0') }}s</strong>
    </div>
  </section>

  <section v-if="room" class="fighter-grid">
    <article class="fighter-card">
      <div class="panel-title">
        <h2>修士</h2>
        <span class="status-tag">手动出招</span>
      </div>
      <h3>{{ room.player.name }}</h3>
      <p>{{ formatRealmWithLevel(room.player.realm, room.player.realmLevel) }}</p>
      <div class="meter-group">
        <label><span>体力</span><i>{{ room.player.hp }} / {{ room.player.maxHp }}</i></label>
        <div class="meter"><span :style="{ width: `${Math.round(room.player.hp / room.player.maxHp * 100)}%` }" /></div>
        <label><span>精力</span><i>{{ room.player.mp }} / {{ room.player.maxMp }}</i></label>
        <div class="meter mana"><span :style="{ width: `${Math.round(room.player.mp / room.player.maxMp * 100)}%` }" /></div>
      </div>
    </article>

    <article class="fighter-card">
      <div class="panel-title">
        <h2>敌手</h2>
        <span class="status-tag warning">{{ room.npc.buffs.join('、') || formatStatus(room.status) }}</span>
      </div>
      <h3>{{ room.npc.name }}</h3>
      <p>{{ formatRealmWithLevel(room.npc.realm, room.npc.realmLevel) }}</p>
      <div class="meter-group">
        <label><span>体力</span><i>{{ room.npc.hp }} / {{ room.npc.maxHp }}</i></label>
        <div class="meter"><span :style="{ width: `${Math.round(room.npc.hp / room.npc.maxHp * 100)}%` }" /></div>
        <label><span>精力</span><i>{{ room.npc.mp }} / {{ room.npc.maxMp }}</i></label>
        <div class="meter mana"><span :style="{ width: `${Math.round(room.npc.mp / room.npc.maxMp * 100)}%` }" /></div>
      </div>
    </article>
  </section>

  <section v-if="room?.summary" class="battle-summary-panel board-panel">
    <div class="panel-title">
      <h2>{{ room.winnerId ? '胜负已分' : '败走收功' }}</h2>
      <span>第 {{ room.summary.keyRound }} 回合关键</span>
    </div>
    <div class="summary-grid">
      <span>造成伤害<strong>{{ room.summary.totalDamageDealt }}</strong></span>
      <span>承受伤害<strong>{{ room.summary.totalDamageTaken }}</strong></span>
      <span>治疗恢复<strong>{{ room.summary.totalHealing }}</strong></span>
      <span>消耗灵力<strong>{{ room.summary.totalMpCost }}</strong></span>
    </div>
    <ol class="message-list narrative-list">
      <li v-for="line in room.summary.narrative" :key="line">
        <span>{{ line }}</span>
      </li>
    </ol>
  </section>

  <section class="battle-workspace">
    <article class="action-panel">
      <div class="panel-title">
        <h2>{{ room ? '神通法术' : '可挑战目标' }}</h2>
        <span>{{ room ? `${usableSkills.length} 门已学` : `${npcs.length} 名对手` }}</span>
      </div>
      <div v-if="room" class="action-grid">
        <div class="stance-row">
          <button
            v-for="stance in stances"
            :key="stance.key"
            type="button"
            :class="{ active: selectedStance === stance.key }"
            :title="stance.desc"
            :disabled="room.status !== 'ACTIVE' || inCultivation"
            @click="selectedStance = stance.key"
          >
            <strong>{{ stance.label }}</strong>
            <span>{{ stance.title }}</span>
          </button>
        </div>
        <button
          v-for="skill in usableSkills"
          :key="skill.id"
          class="skill-button"
          type="button"
          :disabled="isSkillDisabled(skill)"
          :title="skillDisabledReason(skill) || skill.description"
          @click="useSkill(skill.id)"
        >
          <span class="skill-name">{{ skill.name }}</span>
          <span class="skill-effect">{{ skillEffectText(skill) }}</span>
          <span class="skill-meta">{{ skillMeta(skill) }}</span>
          <span class="skill-desc">{{ skill.description }}</span>
          <span v-if="skillDisabledReason(skill)" class="skill-reason">{{ skillDisabledReason(skill) }}</span>
        </button>
        <p v-if="usableSkills.length === 0" class="empty-hint">尚未掌握可用神通。</p>
      </div>
      <div v-else class="action-grid">
        <div v-if="simulation" class="simulation-box">
          <div class="panel-title">
            <h2>木人推演 · {{ simulation.npcName }}</h2>
            <span>{{ simulation.estimatedWinRate }}%</span>
          </div>
          <div class="summary-grid">
            <span>你的战力<strong>{{ simulation.playerPowerScore }}</strong></span>
            <span>对手战力<strong>{{ simulation.npcPowerScore }}</strong></span>
            <span>预计回合<strong>{{ simulation.estimatedRounds }}</strong></span>
          </div>
          <ol class="message-list compact">
            <li v-for="line in simulation.narrative" :key="line">{{ line }}</li>
          </ol>
        </div>

        <article v-for="npc in npcs" :key="npc.id" class="npc-target">
          <div>
            <strong>{{ npc.name }}</strong>
            <span>{{ formatRealmWithLevel(npc.realm, npc.realmLevel) }} · 战力 {{ npc.powerScore }} / 你 {{ npc.playerPowerScore }}</span>
            <p>{{ npc.profileText }}</p>
            <small>{{ npc.openingLine }}</small>
            <em class="npc-recommendation" :class="recommendationClass(npc.recommendationLevel)">{{ npc.recommendation }}</em>
          </div>
          <div class="inline-actions npc-actions">
            <button type="button" :disabled="simulatingNpcId === npc.id || inCultivation" :title="inCultivation ? '闭关中不能推演' : ''" @click="simulateNpc(npc.id)">
              {{ simulatingNpcId === npc.id ? '推演中' : '推演' }}
            </button>
            <button type="button" :disabled="startingNpcId === npc.id || inCultivation" :title="inCultivation ? '闭关中不能开战' : ''" @click="startBattle(npc.id)">
              {{ startingNpcId === npc.id ? '开战中' : '开战' }}
            </button>
          </div>
        </article>
      </div>
    </article>

    <article class="log-panel">
      <div class="panel-title">
        <h2>战斗日志</h2>
        <span>WebSocket 已订阅</span>
      </div>
      <ol class="message-list compact">
        <li v-for="log in room?.battleLog ?? ['等待战斗开始']" :key="log">{{ log }}</li>
      </ol>
    </article>
  </section>
</template>
