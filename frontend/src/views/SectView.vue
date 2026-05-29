<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { api, type Sect, type SectOverview, type SectShopItem, type SectTask } from '../services/api'
import { formatItemCode, formatRarity, formatTaskType } from '../utils/format'

const sects = ref<Sect[]>([])
const overview = ref<SectOverview>({ sect: null, me: null, members: [] })
const tasks = ref<SectTask[]>([])
const shopItems = ref<SectShopItem[]>([])
const messages = ref<string[]>([])
const error = ref('')
const loading = ref(false)
const newSectName = ref('')
const newSectNotice = ref('同道互助，稳步修行。')
const showCreateSect = ref(false)

const joined = computed(() => Boolean(overview.value.sect && overview.value.me))
const contribution = computed(() => overview.value.me?.contribution || 0)

const roleLabel = (role: string) => {
  const labels: Record<string, string> = {
    OWNER: '宗主',
    ELDER: '长老',
    MEMBER: '弟子'
  }
  return labels[role] || role
}

const rarityLabel = (rarity: string) => {
  return formatRarity(rarity)
}

const parseCost = (costJson: string) => {
  try {
    const cost = JSON.parse(costJson || '{}') as { spiritStone?: number }
    return cost.spiritStone ? `消耗灵石 ${cost.spiritStone}` : '无消耗'
  } catch {
    return '消耗配置异常'
  }
}

const parseReward = (rewardJson: string) => {
  try {
    const reward = JSON.parse(rewardJson || '{}') as { exp?: number; spiritStone?: number; items?: Array<{ code?: string; quantity?: number }> }
    const parts: string[] = []
    if (reward.exp) parts.push(`修为 ${reward.exp}`)
    if (reward.spiritStone) parts.push(`灵石 ${reward.spiritStone}`)
    if (reward.items?.length) parts.push(`物品 ${reward.items.map((item) => `${formatItemCode(item.code)} x${item.quantity || 1}`).join('、')}`)
    return parts.length ? parts.join(' / ') : '无直接奖励'
  } catch {
    return '奖励配置异常'
  }
}

const load = async () => {
  loading.value = true
  error.value = ''
  try {
    const [sectList, mine] = await Promise.all([api.sects(), api.mySect()])
    sects.value = sectList
    overview.value = mine
    if (mine.sect) {
      const [taskList, shopList] = await Promise.all([api.sectTasks(), api.sectShop()])
      tasks.value = taskList
      shopItems.value = shopList
    } else {
      tasks.value = []
      shopItems.value = []
    }
  } catch (err) {
    error.value = err instanceof Error ? err.message : '宗门数据加载失败'
  } finally {
    loading.value = false
  }
}

const createSect = async () => {
  loading.value = true
  error.value = ''
  try {
    overview.value = await api.createSect(newSectName.value, newSectNotice.value)
    messages.value.unshift(`已创建宗门：${overview.value.sect?.name}`)
    newSectName.value = ''
    showCreateSect.value = false
    await load()
  } catch (err) {
    error.value = err instanceof Error ? err.message : '创建宗门失败'
  } finally {
    loading.value = false
  }
}

const joinSect = async (sectId: string) => {
  loading.value = true
  error.value = ''
  try {
    overview.value = await api.joinSect(sectId)
    messages.value.unshift(`已加入宗门：${overview.value.sect?.name}`)
    await load()
  } catch (err) {
    error.value = err instanceof Error ? err.message : '加入宗门失败'
  } finally {
    loading.value = false
  }
}

const leaveSect = async () => {
  loading.value = true
  error.value = ''
  try {
    await api.leaveSect()
    messages.value.unshift('已退出宗门')
    await load()
  } catch (err) {
    error.value = err instanceof Error ? err.message : '退出宗门失败'
  } finally {
    loading.value = false
  }
}

const completeTask = async (task: SectTask) => {
  loading.value = true
  error.value = ''
  try {
    const result = await api.completeSectTask(task.code)
    messages.value.unshift(...result.reward.messages, `宗门贡献 +${task.contribution}`)
    await load()
  } catch (err) {
    error.value = err instanceof Error ? err.message : '宗门任务失败'
  } finally {
    loading.value = false
  }
}

const buyItem = async (item: SectShopItem) => {
  loading.value = true
  error.value = ''
  try {
    const result = await api.buySectShopItem(item.id)
    messages.value.unshift(...result.messages)
    await load()
  } catch (err) {
    error.value = err instanceof Error ? err.message : '兑换失败'
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>

<template>
  <section class="notice-bar">
    <strong>宗门</strong>
    <span>{{ error || (overview.sect ? `${overview.sect.name} · ${overview.sect.notice}` : '创建或加入宗门，完成宗门任务积累贡献并兑换补给。') }}</span>
  </section>

  <section v-if="joined" class="sect-console">
    <aside class="sect-command-panel">
      <div class="panel-title">
        <h2>{{ overview.sect?.name || '尚未入门' }}</h2>
        <span>{{ overview.me ? roleLabel(overview.me.role) : '散修' }}</span>
      </div>
      <p class="sect-notice">{{ overview.sect?.notice }}</p>
      <div class="sect-metrics">
        <span>等级<strong>{{ overview.sect?.level || 0 }}</strong></span>
        <span>资金<strong>{{ overview.sect?.fund || 0 }}</strong></span>
        <span>成员<strong>{{ overview.sect?.memberCount || 0 }}</strong></span>
        <span>贡献<strong>{{ contribution }}</strong></span>
      </div>
      <div class="sect-command-actions">
        <button type="button" class="link-button" :disabled="loading" @click="leaveSect">退出宗门</button>
      </div>
      <ol class="sect-feed">
        <li v-for="message in messages" :key="message">{{ message }}</li>
        <li v-if="messages.length === 0">暂无宗门操作记录。</li>
      </ol>
    </aside>

    <main class="sect-task-board">
      <div class="panel-title">
        <h2>宗门任务</h2>
        <span>{{ tasks.length }} 项</span>
      </div>
      <div v-if="tasks.length" class="sect-task-table">
        <article v-for="task in tasks" :key="task.code" class="sect-task-row">
          <span class="sect-row-type">{{ formatTaskType(task.taskType) }}</span>
          <div>
            <strong>{{ task.name }}</strong>
            <small>{{ parseCost(task.costJson) }} · {{ parseReward(task.rewardJson) }}</small>
          </div>
          <em>贡献 +{{ task.contribution }}</em>
          <button type="button" :disabled="loading" @click="completeTask(task)">完成</button>
        </article>
      </div>
      <p v-else class="empty-hint">暂无宗门任务。</p>
    </main>

    <aside class="sect-side-rail">
      <section class="sect-rail-panel">
        <div class="panel-title">
          <h2>宗门商店</h2>
          <span>贡献兑换</span>
        </div>
        <div v-if="shopItems.length" class="sect-shop-list">
          <article v-for="item in shopItems" :key="item.id" class="sect-shop-row">
            <div>
              <strong>{{ item.name }}</strong>
              <span>{{ rarityLabel(item.rarity) }} · 周限 {{ item.weeklyLimit || '不限' }}</span>
            </div>
            <em>{{ item.costContribution }}</em>
            <button type="button" class="small-button" :disabled="loading || !item.available" @click="buyItem(item)">
              {{ item.available ? '兑换' : '不足' }}
            </button>
          </article>
        </div>
        <p v-else class="empty-hint">宗门商店暂无可兑换物品。</p>
      </section>

      <section class="sect-rail-panel">
        <div class="panel-title">
          <h2>成员</h2>
          <span>{{ overview.members.length }}</span>
        </div>
        <div class="sect-member-list">
          <article v-for="member in overview.members" :key="member.playerId" class="sect-member-row">
            <strong>{{ member.nickname }}</strong>
            <span>{{ roleLabel(member.role) }}</span>
            <em>{{ member.contribution }}</em>
          </article>
        </div>
      </section>
    </aside>
  </section>

  <section v-else class="sect-join-console">
    <article class="sect-command-panel">
      <div class="panel-title">
        <h2>尚未入门</h2>
        <span>散修</span>
      </div>
      <p class="sect-notice">加入宗门后可以完成宗门任务、兑换补给，并进入宗门贡献榜。</p>
      <div class="sect-command-actions">
        <button type="button" class="primary-button" @click="showCreateSect = true">创建宗门</button>
      </div>
    </article>

    <article class="sect-task-board">
      <div class="panel-title">
        <h2>可加入宗门</h2>
        <span>{{ sects.length }} 个</span>
      </div>
      <div class="sect-directory">
        <article v-for="sect in sects" :key="sect.id" class="sect-directory-row">
          <div>
            <strong>{{ sect.name }}</strong>
            <span>{{ sect.notice }}</span>
          </div>
          <em>Lv.{{ sect.level }} · {{ sect.memberCount }} 人</em>
          <button type="button" class="small-button" :disabled="loading" @click.stop="joinSect(sect.id)">加入</button>
        </article>
      </div>
    </article>
  </section>

  <div v-if="showCreateSect" class="modal-backdrop" @click.self="showCreateSect = false">
    <article class="modal-panel sect-create-panel">
      <div class="panel-title">
        <h2>创建宗门</h2>
        <span>2-16 字</span>
      </div>
      <div class="form-stack">
        <label>
          <span>名称</span>
          <input v-model="newSectName" type="text" maxlength="16" placeholder="青云小筑">
        </label>
        <label>
          <span>公告</span>
          <input v-model="newSectNotice" type="text" maxlength="80">
        </label>
        <div class="inline-actions modal-actions">
          <button type="button" class="link-button" @click="showCreateSect = false">取消</button>
          <button type="button" class="primary-button" :disabled="loading || newSectName.trim().length < 2" @click="createSect">创建</button>
        </div>
      </div>
    </article>
  </div>
</template>
