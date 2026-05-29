<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { api, type Sect, type SectOverview, type SectShopItem, type SectTask } from '../services/api'
import { formatItemCode, formatRarity, formatTaskType } from '../utils/format'
import SplitLayout from '../components/SplitLayout.vue'
import Modal from '../components/Modal.vue'
import ListItem from '../components/ListItem.vue'
import InfoRow from '../components/InfoRow.vue'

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
  const labels: Record<string, string> = { OWNER: '宗主', ELDER: '长老', MEMBER: '弟子' }
  return labels[role] || role
}

const rarityLabel = (rarity: string) => formatRarity(rarity)

const parseCost = (costJson: string) => {
  try {
    const cost = JSON.parse(costJson || '{}') as { spiritStone?: number }
    return cost.spiritStone ? `消耗灵石 ${cost.spiritStone}` : '无消耗'
  } catch { return '消耗配置异常' }
}

const parseReward = (rewardJson: string) => {
  try {
    const reward = JSON.parse(rewardJson || '{}') as { exp?: number; spiritStone?: number; items?: Array<{ code?: string; quantity?: number }> }
    const parts: string[] = []
    if (reward.exp) parts.push(`修为 ${reward.exp}`)
    if (reward.spiritStone) parts.push(`灵石 ${reward.spiritStone}`)
    if (reward.items?.length) parts.push(`物品 ${reward.items.map((item) => `${formatItemCode(item.code)} x${item.quantity || 1}`).join('、')}`)
    return parts.length ? parts.join(' / ') : '无固定收益'
  } catch { return '奖励配置异常' }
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
  <div>
    <div v-if="error" class="global-toast">{{ error }}</div>

    <template v-if="joined">
      <SplitLayout>
        <!-- 左侧：宗门信息与成员 -->
        <template #aside>
          <div class="flex-row items-center justify-between">
            <h2>{{ overview.sect?.name }}</h2>
            <button class="btn btn-small btn-ghost" :disabled="loading" @click="leaveSect">退出宗门</button>
          </div>
          <p class="text-label" style="font-size: 13px;">{{ overview.sect?.notice }}</p>
          <hr />

          <div class="flex-col gap-2">
            <InfoRow label="身份" :value="overview.me ? roleLabel(overview.me.role) : '散修'" value-color="var(--color-primary)" />
            <InfoRow label="个人贡献" :value="contribution" value-color="var(--color-warning)" />
            <InfoRow label="宗门等级/资金" :value="`Lv.${overview.sect?.level || 0} · 资金 ${overview.sect?.fund || 0}`" />
          </div>

          <h3 class="text-label" style="margin-top: 16px;">同门录 ({{ overview.members.length }})</h3>
          <div class="scroll-area flex-col gap-2" style="max-height: 180px;">
            <div v-for="member in overview.members" :key="member.playerId" class="flex-row items-center justify-between">
              <div class="flex-row items-center gap-2">
                <span class="tag" :class="member.role === 'OWNER' ? 'tag-primary' : ''">{{ roleLabel(member.role) }}</span>
                <span class="text-value">{{ member.nickname }}</span>
              </div>
              <span class="text-label" style="font-size: 12px;">贡献 {{ member.contribution }}</span>
            </div>
          </div>

          <h3 class="text-label" style="margin-top: 16px;">事务日志</h3>
          <div class="scroll-area text-flow">
            <div v-for="(msg, index) in messages" :key="index" class="text-row" style="font-size: 13px; opacity: 0.8;">
              <span class="text-label">·</span>
              <span>{{ msg }}</span>
            </div>
            <div v-if="messages.length === 0" class="text-label" style="font-size: 12px;">暂无事务记录。</div>
          </div>
        </template>

        <!-- 右侧：宗门任务与商店 -->
        <template #default>
          <h2>宗门任务</h2>
          <hr style="margin-top: 8px;" />
          <div class="scroll-area text-flow" style="max-height: 40%;">
            <ListItem v-for="task in tasks" :key="task.code" style="margin-bottom: 12px;">
              <div class="flex-row items-center gap-4">
                <div class="flex-col gap-1" style="flex: 1;">
                  <div class="flex-row items-center gap-2">
                    <span class="text-value">{{ task.name }}</span>
                    <span class="tag">{{ formatTaskType(task.taskType) }}</span>
                  </div>
                  <span class="text-label" style="font-size: 12px;">{{ parseReward(task.rewardJson) }}</span>
                </div>
                <div class="flex-col gap-1" style="font-size: 12px; align-items: flex-end;">
                  <span style="color: var(--color-warning);">贡献 +{{ task.contribution }}</span>
                  <span class="text-label">{{ parseCost(task.costJson) }}</span>
                </div>
                <button class="btn btn-primary btn-small" :disabled="loading" @click="completeTask(task)">领赏</button>
              </div>
            </ListItem>
            <div v-if="tasks.length === 0" class="text-label" style="text-align: center; padding: 20px 0;">暂无宗门任务。</div>
          </div>

          <h2 style="margin-top: 16px;">珍宝阁</h2>
          <hr style="margin-top: 8px;" />
          <div class="scroll-area text-flow">
            <ListItem v-for="item in shopItems" :key="item.id" style="margin-bottom: 12px;">
              <div class="flex-row items-center gap-4">
                <div class="flex-col gap-1" style="flex: 1;">
                  <div class="flex-row items-center gap-2">
                    <span class="text-value">{{ item.name }}</span>
                    <span class="tag">{{ rarityLabel(item.rarity) }}</span>
                  </div>
                  <span class="text-label" style="font-size: 12px;">周限购: {{ item.weeklyLimit || '不限' }}</span>
                </div>
                <div class="flex-row items-center gap-3">
                  <span style="color: var(--color-warning); font-size: 13px;">{{ item.costContribution }} 贡献</span>
                  <button class="btn btn-small" :class="item.available ? 'btn-ghost' : 'btn-disabled'" style="border: 1px solid currentColor;" :disabled="loading || !item.available" @click="buyItem(item)">
                    {{ item.available ? '兑换' : '库存不足' }}
                  </button>
                </div>
              </div>
            </ListItem>
            <div v-if="shopItems.length === 0" class="text-label" style="text-align: center; padding: 20px 0;">珍宝阁暂无可兑换物品。</div>
          </div>
        </template>
      </SplitLayout>
    </template>

    <template v-else>
      <SplitLayout narrow-title="暂无宗门">
        <template #aside>
          <p class="text-label">加入宗门后可以完成宗门任务、兑换补给，并进入宗门榜单。</p>
          <hr />
          <button class="btn btn-primary" style="width: 100%; justify-content: center;" @click="showCreateSect = true">开宗立派</button>
        </template>

        <template #default>
          <h2>寻访仙门</h2>
          <hr />
          <div class="scroll-area text-flow">
            <ListItem v-for="sect in sects" :key="sect.id" style="margin-bottom: 12px;">
              <div class="flex-row items-center justify-between" style="width: 100%;">
                <div class="flex-col gap-1">
                  <div class="flex-row items-center gap-2">
                    <span class="text-value" style="font-size: 16px;">{{ sect.name }}</span>
                    <span class="tag tag-primary">Lv.{{ sect.level }}</span>
                    <span class="text-label" style="font-size: 12px;">{{ sect.memberCount }} 人</span>
                  </div>
                  <span class="text-label">{{ sect.notice }}</span>
                </div>
                <button class="btn btn-ghost" style="border: 1px solid var(--color-primary-soft);" :disabled="loading" @click.stop="joinSect(sect.id)">拜入</button>
              </div>
            </ListItem>
          </div>
        </template>
      </SplitLayout>

    <!-- 弹窗：创建宗门 -->
    <Modal v-if="showCreateSect" :show="true" @update:show="showCreateSect = false" title="创立宗门">
      <div class="flex-col gap-3">
        <label class="flex-col gap-1">
          <span class="text-label">宗门名号 (2-16字)</span>
          <input v-model="newSectName" type="text" maxlength="16" placeholder="例如：青云宗" style="padding: 8px; border-radius: 4px; border: 1px solid var(--color-border); background: var(--color-surface); color: var(--color-text);" />
        </label>
        <label class="flex-col gap-1">
          <span class="text-label">宗门通告</span>
          <input v-model="newSectNotice" type="text" maxlength="80" style="padding: 8px; border-radius: 4px; border: 1px solid var(--color-border); background: var(--color-surface); color: var(--color-text);" />
        </label>
      </div>
      <template #footer>
        <button class="btn btn-ghost" @click="showCreateSect = false">取消</button>
        <button class="btn btn-primary" :disabled="loading || newSectName.trim().length < 2" @click="createSect">广纳门徒</button>
      </template>
    </Modal>
    </template>

  </div>
</template>
