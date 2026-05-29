<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref } from 'vue'
import { api, type Sect, type SectOverview, type SectShopItem, type SectTask } from '../services/api'
import { formatRarity, formatRewardJson, formatTaskType } from '../utils/format'
import SplitLayout from '../components/SplitLayout.vue'
import Modal from '../components/Modal.vue'
import ListItem from '../components/ListItem.vue'
import InfoRow from '../components/InfoRow.vue'
import Tabs from '../components/Tabs.vue'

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
const showLeaveConfirm = ref(false)
const activeSectPanel = ref<'tasks' | 'shop'>('tasks')
let refreshQueued = false

const sectPanelTabs = [
  { key: 'tasks', label: '宗门任务' },
  { key: 'shop', label: '珍宝阁' }
]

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
  return formatRewardJson(rewardJson, '无固定收益')
}

const shopLimitText = (item: SectShopItem) => {
  if (!item.weeklyLimit) return '不限购'
  return `本周剩余 ${item.remainingThisWeek ?? 0}/${item.weeklyLimit}`
}

const shopButtonText = (item: SectShopItem) => {
  if (item.weeklyLimit && item.remainingThisWeek === 0) return '已达上限'
  if (contribution.value < item.costContribution) return '贡献不足'
  return item.available ? '兑换' : '不可兑换'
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

const queueRefresh = () => {
  if (refreshQueued || loading.value) return
  refreshQueued = true
  window.setTimeout(() => {
    refreshQueued = false
    void load()
  }, 120)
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
    showLeaveConfirm.value = false
    await load()
  } catch (err) {
    error.value = err instanceof Error ? err.message : '退出宗门失败'
  } finally {
    loading.value = false
  }
}

const completeTask = async (task: SectTask) => {
  if (task.completedToday) return
  loading.value = true
  error.value = ''
  try {
    const result = await api.completeSectTask(task.code)
    messages.value.unshift(...result.reward.messages, `宗门贡献 +${task.contribution}`)
    messages.value = messages.value.slice(0, 12)
    await load()
  } catch (err) {
    error.value = err instanceof Error ? err.message : '宗门任务失败'
  } finally {
    loading.value = false
  }
}

const buyItem = async (item: SectShopItem) => {
  if (!item.available) return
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

onMounted(() => {
  load()
  window.addEventListener('xiuxian:sect-updated', queueRefresh)
})

onUnmounted(() => {
  window.removeEventListener('xiuxian:sect-updated', queueRefresh)
})
</script>

<template>
  <div class="sect-view">
    <div v-if="error" class="global-toast">{{ error }}</div>

    <template v-if="joined">
      <SplitLayout>
        <!-- 左侧：宗门信息与成员 -->
        <template #aside>
          <div class="flex-row items-center justify-between">
            <h2>{{ overview.sect?.name }}</h2>
            <button class="btn btn-small btn-danger" :disabled="loading" @click="showLeaveConfirm = true">退出宗门</button>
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
          <div class="scroll-area text-flow" style="flex: 1; min-height: 0;">
            <div v-for="(msg, index) in messages" :key="index" class="text-row" style="font-size: 13px; opacity: 0.8;">
              <span class="text-label">·</span>
              <span>{{ msg }}</span>
            </div>
            <div v-if="messages.length === 0" class="text-label" style="font-size: 12px;">暂无事务记录。</div>
          </div>
        </template>

        <!-- 右侧：宗门任务与商店 -->
        <template #default>
          <section class="sect-workspace">
            <div class="sect-workspace-header">
              <Tabs :tabs="sectPanelTabs" v-model="activeSectPanel" :border="false" />
              <span class="text-label" style="font-size: 12px;">{{ activeSectPanel === 'tasks' ? '每日各一次' : '优先兑换宗门补给' }}</span>
            </div>

            <div v-if="activeSectPanel === 'tasks'" class="sect-scroll text-flow">
              <ListItem v-for="task in tasks" :key="task.code" style="margin-bottom: 8px;">
                <div class="flex-row items-center gap-4">
                  <div class="flex-col gap-1" style="flex: 1; min-width: 0;">
                    <div class="flex-row items-center gap-2">
                      <span class="text-value">{{ task.name }}</span>
                      <span class="tag">{{ formatTaskType(task.taskType) }}</span>
                      <span v-if="task.completedToday" class="tag tag-success">今日已完成</span>
                    </div>
                    <span class="text-label" style="font-size: 12px;">{{ parseReward(task.rewardJson) }}</span>
                  </div>
                  <div class="flex-col gap-1" style="font-size: 12px; align-items: flex-end;">
                    <span style="color: var(--color-warning);">贡献 +{{ task.contribution }}</span>
                    <span class="text-label">{{ parseCost(task.costJson) }}</span>
                  </div>
                  <button class="btn btn-primary btn-small" :disabled="loading || task.completedToday" @click="completeTask(task)">
                    {{ task.completedToday ? '已完成' : '领赏' }}
                  </button>
                </div>
              </ListItem>
              <div v-if="tasks.length === 0" class="text-label" style="text-align: center; padding: 20px 0;">暂无宗门任务。</div>
            </div>

            <div v-else class="sect-scroll sect-shop-scroll text-flow">
              <ListItem v-for="item in shopItems" :key="item.id" style="margin-bottom: 8px;">
                <div class="flex-row items-center gap-4">
                  <div class="flex-col gap-1" style="flex: 1;">
                    <div class="flex-row items-center gap-2">
                      <span class="text-value">{{ item.name }}</span>
                      <span class="tag">{{ rarityLabel(item.rarity) }}</span>
                    </div>
                    <span class="text-label" style="font-size: 12px;">{{ shopLimitText(item) }}</span>
                  </div>
                  <div class="flex-row items-center gap-3">
                    <span style="color: var(--color-warning); font-size: 13px;">{{ item.costContribution }} 贡献</span>
                    <button class="btn btn-small" :class="item.available ? 'btn-ghost' : 'btn-danger'" style="border: 1px solid currentColor;" :disabled="loading || !item.available" @click="buyItem(item)">
                      {{ shopButtonText(item) }}
                    </button>
                  </div>
                </div>
              </ListItem>
              <div v-if="shopItems.length === 0" class="text-label" style="text-align: center; padding: 20px 0;">珍宝阁暂无可兑换物品。</div>
            </div>
          </section>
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

    <Modal v-if="showLeaveConfirm" :show="true" @update:show="showLeaveConfirm = false" title="确认退出宗门" tag="危险操作">
      <div class="text-flow">
        <span class="text-label">退出后将离开当前宗门，宗门任务和珍宝阁兑换需要重新加入宗门后才能使用。</span>
        <div class="flex-col gap-1" style="padding: 12px; border: 1px solid var(--color-border); border-radius: 6px; background: var(--color-surface-muted);">
          <span class="text-label">当前宗门</span>
          <span class="text-value">{{ overview.sect?.name || '未知宗门' }}</span>
        </div>
      </div>
      <template #footer>
        <button class="btn btn-ghost" :disabled="loading" @click="showLeaveConfirm = false">取消</button>
        <button class="btn btn-danger" :disabled="loading" @click="leaveSect">{{ loading ? '处理中' : '确认退出' }}</button>
      </template>
    </Modal>
    </template>

  </div>
</template>

<style scoped>
.sect-view {
  height: 100%;
  min-height: 0;
}

.sect-workspace {
  display: flex;
  flex-direction: column;
  height: 100%;
  min-height: 0;
  overflow: hidden;
}

.sect-workspace-header {
  display: flex;
  flex: 0 0 auto;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 12px;
  padding-bottom: 8px;
  border-bottom: 1px solid var(--color-border);
}

.sect-panel {
  display: flex;
  min-height: 0;
  overflow: hidden;
  flex-direction: column;
}

.sect-scroll {
  flex: 1 1 auto;
  min-height: 0;
  overflow-y: auto;
  overflow-x: hidden;
  overscroll-behavior: contain;
  padding-right: 8px;
  padding-bottom: 12px;
}

.sect-shop-scroll {
  scrollbar-gutter: stable;
}

@media (max-width: 900px) {
  .sect-view {
    height: auto;
  }

  .sect-workspace {
    height: auto;
    overflow: visible;
  }

  .sect-workspace-header {
    align-items: flex-start;
    flex-direction: column;
  }

  .sect-panel {
    min-height: 0;
    overflow: visible;
  }

  .sect-scroll {
    overflow: visible;
    padding-right: 0;
  }
}
</style>
