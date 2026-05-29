<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { api, type PlayerProfile } from '../services/api'

const player = ref<PlayerProfile | null>(null)
const error = ref('')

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

onMounted(async () => {
  try {
    player.value = await api.me()
  } catch (err) {
    error.value = err instanceof Error ? err.message : '加载失败'
  }
})
</script>

<template>
  <section v-if="player" class="character-grid">
    <article class="profile-panel">
      <div class="panel-title">
        <h2>属性</h2>
        <span>{{ player.realm }} {{ player.realmLevel }} 层</span>
      </div>
      <div class="attribute-grid">
        <span>气血<strong>{{ player.hp }} / {{ player.maxHp }}</strong></span>
        <span>灵力<strong>{{ player.mp }} / {{ player.maxMp }}</strong></span>
        <span>攻击<strong>{{ player.attack }}</strong></span>
        <span>防御<strong>{{ player.defense }}</strong></span>
        <span>灵石<strong>{{ player.spiritStone }}</strong></span>
        <span>灵根<strong>{{ player.spiritRoot }}</strong></span>
      </div>
    </article>

    <article class="board-panel">
      <div class="panel-title">
        <h2>装备槽</h2>
        <span>一期占位</span>
      </div>
      <div class="equipment-grid">
        <button type="button">法器</button>
        <button type="button">护甲</button>
        <button type="button">丹药</button>
        <button type="button">符箓</button>
      </div>
    </article>

    <article class="activity-panel character-status">
      <div class="panel-title">
        <h2>状态效果</h2>
        <span>{{ player.statusEffects.length }} 项</span>
      </div>
      <ol v-if="player.statusEffects.length" class="message-list compact status-effect-list">
        <li v-for="effect in player.statusEffects" :key="effect.code">
          <strong>{{ effect.name }} x{{ effect.stackCount }}</strong>
          <span>{{ effect.type }} · 效果值 {{ effect.effectValue }} · {{ formatEffectExpire(effect.expiresAt) }}</span>
        </li>
      </ol>
      <p v-else class="empty-hint">当前没有持续状态。</p>
    </article>

    <article class="activity-panel character-skills">
      <div class="panel-title">
        <h2>功法技能</h2>
        <span>{{ player.skills.length }} 项</span>
      </div>
      <ol class="message-list">
        <li v-for="skill in player.skills" :key="skill.id">
          <strong>{{ skill.name }}</strong>
          <span>{{ skill.type }} · Lv.{{ skill.level }} · 消耗 {{ skill.mpCost }}</span>
        </li>
      </ol>
    </article>
  </section>
  <section v-else class="notice-bar">
    <strong>状态</strong>
    <span>{{ error || '加载中' }}</span>
  </section>
</template>
