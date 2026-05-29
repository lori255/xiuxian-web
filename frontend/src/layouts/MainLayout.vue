<script setup lang="ts">
import { computed, ref } from 'vue'
import { Award, Backpack, Bell, BookOpenText, CheckCircle2, Clock3, Database, History, Home, IdCard, LayoutDashboard, LogOut, Map, MoonStar, Newspaper, RefreshCcw, ShieldCheck, Sparkles, Store, Swords, Trophy, UsersRound, Menu, X } from '@lucide/vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import type { PlayerLongTask, PlayerProfile } from '../services/api'
import { formatRealmWithLevel, formatRewardJson, formatSlotType, formatTaskType } from '../utils/format'

const props = defineProps<{
  theme: 'work' | 'game'
  player: PlayerProfile | null
  readyLongTasks: PlayerLongTask[]
}>()

const emit = defineEmits<{
  'toggle-theme': []
  logout: []
}>()

const route = useRoute()
const router = useRouter()
const title = computed(() => (typeof route.meta.title === 'string' ? route.meta.title : '数据看板'))
const readyLongTaskCount = computed(() => props.readyLongTasks.length)
const isAdmin = computed(() => props.player?.role === 'ADMIN')

const isCollapsed = ref(false)
const notificationsOpen = ref(false)

const toggleSidebar = () => {
  isCollapsed.value = !isCollapsed.value
}

const logout = async () => {
  notificationsOpen.value = false
  emit('logout')
  await router.push('/login')
}

const toggleNotifications = () => {
  notificationsOpen.value = !notificationsOpen.value
}

const closeNotifications = () => {
  notificationsOpen.value = false
}

const openLongTasks = async () => {
  closeNotifications()
  await router.push('/long-tasks')
}

const formatTime = (value: string | null) => {
  if (!value) return '时间未知'
  return new Intl.DateTimeFormat('zh-CN', { month: '2-digit', day: '2-digit', hour: '2-digit', minute: '2-digit' }).format(new Date(value))
}

const rewardText = (task: PlayerLongTask) => {
  return formatRewardJson(task.rewardJson, '等待领取')
}

const taskMeta = (task: PlayerLongTask) => {
  const parts = [formatTaskType(task.taskType), formatSlotType(task.slotType)].filter(Boolean)
  return parts.join(' / ')
}

const handleOverlayClick = (event: MouseEvent) => {
  if (event.target === event.currentTarget) {
    closeNotifications()
  }
}

const refreshPage = () => {
  window.location.reload()
}
</script>

<template>
  <div class="app-shell">
    <aside class="sidebar" :class="{ collapsed: isCollapsed }">
      <div class="sidebar-header">
        <div class="brand">
          <Sparkles :size="20" />
          <span>修仙纪事</span>
        </div>
        <button class="collapse-btn" @click="toggleSidebar" :title="isCollapsed ? '展开菜单' : '收起菜单'">
          <Menu :size="18" />
        </button>
      </div>

      <nav class="nav-list" aria-label="主导航">
        <RouterLink class="nav-item" to="/" title="洞府">
          <LayoutDashboard :size="18" />
          <span>洞府</span>
        </RouterLink>
        <RouterLink class="nav-item" to="/character" title="角色">
          <IdCard :size="18" />
          <span>角色</span>
        </RouterLink>
        <RouterLink class="nav-item" to="/explore" title="探索">
          <Map :size="18" />
          <span>探索</span>
        </RouterLink>
        <RouterLink class="nav-item" to="/inventory" title="背包">
          <Backpack :size="18" />
          <span>背包</span>
        </RouterLink>
        <RouterLink class="nav-item" to="/skills" title="功法">
          <BookOpenText :size="18" />
          <span>功法</span>
        </RouterLink>
        <RouterLink class="nav-item" to="/battle" title="战斗">
          <Swords :size="18" />
          <span>战斗</span>
        </RouterLink>
        <RouterLink class="nav-item" to="/records" title="记录">
          <History :size="18" />
          <span>记录</span>
        </RouterLink>
        <RouterLink class="nav-item" to="/achievements" title="成就">
          <Award :size="18" />
          <span>成就</span>
        </RouterLink>
        <RouterLink class="nav-item" to="/chronicle" title="纪事">
          <Newspaper :size="18" />
          <span>纪事</span>
        </RouterLink>
        <RouterLink class="nav-item" to="/rankings" title="排行">
          <Trophy :size="18" />
          <span>排行</span>
        </RouterLink>
        <RouterLink class="nav-item" to="/sect" title="宗门">
          <UsersRound :size="18" />
          <span>宗门</span>
        </RouterLink>
        <RouterLink class="nav-item" to="/long-tasks" title="派遣">
          <Clock3 :size="18" />
          <span>派遣</span>
        </RouterLink>
        <RouterLink class="nav-item" to="/facilities" title="设施">
          <Home :size="18" />
          <span>设施</span>
        </RouterLink>
        <RouterLink class="nav-item" to="/market" title="坊市">
          <Store :size="18" />
          <span>坊市</span>
        </RouterLink>
        <RouterLink v-if="isAdmin" class="nav-item" to="/admin/resources" title="资源目录">
          <Database :size="18" />
          <span>资源</span>
        </RouterLink>
      </nav>

      <div class="sidebar-footer">
        <ShieldCheck :size="16" />
        <div class="login-state">
          <strong>{{ props.player?.nickname || '未登录' }}</strong>
          <span>{{ props.player ? formatRealmWithLevel(props.player.realm, props.player.realmLevel) : '请先登录' }}</span>
        </div>
        <button v-if="props.player && !isCollapsed" class="icon-button" type="button" title="退出登录" @click="logout">
          <LogOut :size="16" />
        </button>
      </div>
    </aside>

    <div class="main-column">
      <header class="topbar">
        <h1>{{ title }}</h1>

        <div class="topbar-actions">
          <div class="runtime-pill" v-if="props.player">
            <span />
            <strong>{{ props.player.cultivationStatus === 'CULTIVATING' ? '闭关中' : '在线' }}</strong>
          </div>
          <button class="icon-button" type="button" title="刷新" @click="refreshPage">
            <RefreshCcw :size="18" />
          </button>
          <button class="icon-button" type="button" :title="readyLongTaskCount > 0 ? `${readyLongTaskCount} 个派遣可领取` : '暂无通知'" :aria-expanded="notificationsOpen" aria-controls="notification-drawer" @click="toggleNotifications">
            <Bell :size="18" />
            <span v-if="readyLongTaskCount > 0" class="notification-badge">{{ readyLongTaskCount }}</span>
          </button>
          <button class="theme-toggle" type="button" title="切换主题" @click="emit('toggle-theme')">
            <MoonStar :size="17" />
            <span>{{ props.theme === 'work' ? '摸鱼' : '华丽' }}</span>
          </button>
          <button v-if="props.player && isCollapsed" class="icon-button" type="button" title="退出登录" @click="logout">
            <LogOut :size="16" />
          </button>
        </div>
      </header>

      <main class="content">
        <slot />
      </main>
    </div>

    <div v-if="notificationsOpen" class="notification-layer" @click="handleOverlayClick">
      <section id="notification-drawer" class="notification-drawer" aria-label="通知明细">
        <header class="notification-drawer__header">
          <div>
            <span class="text-label">通知</span>
            <h2>{{ readyLongTaskCount > 0 ? `${readyLongTaskCount} 条修行提醒` : '暂无修行提醒' }}</h2>
          </div>
          <button class="icon-button" type="button" title="关闭通知" @click="closeNotifications">
            <X :size="18" />
          </button>
        </header>

        <div class="notification-drawer__body">
          <div v-if="readyLongTaskCount === 0" class="notification-empty">
            <Bell :size="22" />
            <strong>暂无通知</strong>
            <span>有派遣完成时会在这里显示。</span>
          </div>

          <button v-for="task in props.readyLongTasks" :key="task.id" class="notification-item" type="button" @click="openLongTasks">
            <span class="notification-item__icon">
              <CheckCircle2 :size="17" />
            </span>
            <span class="notification-item__content">
              <strong>{{ task.name }}</strong>
              <span>{{ taskMeta(task) }} · {{ rewardText(task) }}</span>
              <small>完成于 {{ formatTime(task.finishAt) }}</small>
            </span>
          </button>
        </div>

        <footer class="notification-drawer__footer">
          <button class="btn btn-primary" type="button" :disabled="readyLongTaskCount === 0" @click="openLongTasks">前往领取</button>
        </footer>
      </section>
    </div>
  </div>
</template>
