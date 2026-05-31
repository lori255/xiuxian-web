<script setup lang="ts">
import { computed, ref } from 'vue'
import { Bell, CheckCircle2, ChevronDown, Compass, Database, History, LayoutDashboard, LogOut, MapPinned, MoonStar, PackageCheck, RefreshCcw, ShieldCheck, Sparkles, Menu, X, type LucideIcon } from '@lucide/vue'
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
const title = computed(() => (typeof route.meta.title === 'string' ? route.meta.title : '洞府'))
const readyLongTaskCount = computed(() => props.readyLongTasks.length)
const isAdmin = computed(() => props.player?.role === 'ADMIN')

type NavChild = {
  label: string
  to: string
}

type NavGroup = {
  key: string
  label: string
  to: string
  icon: LucideIcon
  children?: NavChild[]
  adminOnly?: boolean
}

type LoopStep = {
  key: string
  label: string
  caption: string
  marker: string
  to: string
  icon: LucideIcon
  paths: string[]
  badge?: () => number
}

const navGroups: NavGroup[] = [
  {
    key: 'cultivation',
    label: '修炼',
    to: '/',
    icon: LayoutDashboard
  },
  {
    key: 'world',
    label: '世界',
    to: '/world',
    icon: MapPinned
  },
  {
    key: 'action',
    label: '行动',
    to: '/explore',
    icon: Compass,
    children: [
      { label: '探索', to: '/explore' },
      { label: '斗法', to: '/battle' },
      { label: '秘境', to: '/secret-realm' }
    ]
  },
  {
    key: 'return',
    label: '回流',
    to: '/inventory',
    icon: PackageCheck,
    children: [
      { label: '构筑总检', to: '/character' },
      { label: '背包', to: '/inventory' },
      { label: '坊市', to: '/market' },
      { label: '副业', to: '/professions' },
      { label: '构筑', to: '/skills' },
      { label: '宗门', to: '/sect' }
    ]
  },
  {
    key: 'homekeeping',
    label: '内务',
    to: '/facilities',
    icon: ShieldCheck,
    children: [
      { label: '洞府设施', to: '/facilities' },
      { label: '派遣回收', to: '/long-tasks' },
      { label: '传闻互助', to: '/social' }
    ]
  },
  {
    key: 'records',
    label: '复盘',
    to: '/records',
    icon: History,
    children: [
      { label: '修行复盘', to: '/records' },
      { label: '纪事', to: '/chronicle' },
      { label: '追榜', to: '/rankings' },
      { label: '名望', to: '/achievements' }
    ]
  },
  { key: 'admin', label: '资源', to: '/admin/resources', icon: Database, adminOnly: true }
]

const loopSteps: LoopStep[] = [
  { key: 'cultivation', label: '修炼', caption: '闭关/破境', marker: '01', to: '/', icon: LayoutDashboard, paths: ['/'] },
  { key: 'world', label: '世界', caption: '选地标', marker: '02', to: '/world', icon: MapPinned, paths: ['/world'] },
  { key: 'explore', label: '行动', caption: '探索/斗法/秘境', marker: '03', to: '/explore', icon: Compass, paths: ['/explore', '/battle', '/secret-realm'] },
  { key: 'return', label: '回流', caption: '背包/构筑/宗门', marker: '04', to: '/inventory', icon: PackageCheck, paths: ['/character', '/inventory', '/skills', '/professions', '/market', '/sect', '/social', '/achievements', '/records', '/chronicle', '/rankings'] },
  { key: 'homekeeping', label: '内务', caption: '设施/派遣', marker: '05', to: '/facilities', icon: ShieldCheck, paths: ['/facilities', '/long-tasks'], badge: () => readyLongTaskCount.value }
]

const isCollapsed = ref(false)
const notificationsOpen = ref(false)
const expandedGroups = ref<Set<string>>(new Set())

const visibleNavGroups = computed(() => navGroups.filter((group) => !group.adminOnly || isAdmin.value))

const isGroupActive = (group: NavGroup) => route.path === group.to || Boolean(group.children?.some((child) => route.path === child.to))

const isLoopStepActive = (step: LoopStep) => step.paths.some((path) => route.path === path || (path !== '/' && route.path.startsWith(`${path}/`)))
const activeLoopIndex = computed(() => Math.max(0, loopSteps.findIndex((step) => isLoopStepActive(step))))
const currentLoopStep = computed(() => loopSteps[activeLoopIndex.value] || loopSteps[0])
const nextLoopStep = computed(() => loopSteps[(activeLoopIndex.value + 1) % loopSteps.length] || loopSteps[0])
const isLoopStepNext = (step: LoopStep) => step.key === nextLoopStep.value.key && step.key !== currentLoopStep.value.key

const isGroupExpanded = (group: NavGroup) => isGroupActive(group) || expandedGroups.value.has(group.key)

const toggleGroup = (group: NavGroup) => {
  if (!group.children?.length) return
  expandedGroups.value = expandedGroups.value.has(group.key) ? new Set() : new Set([group.key])
}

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
        <span v-if="!isCollapsed" class="nav-section-label">主线</span>
        <div v-for="group in visibleNavGroups" :key="group.key" class="nav-group" :class="{ active: isGroupActive(group), expanded: isGroupExpanded(group) }">
          <div class="nav-group-row">
            <RouterLink class="nav-item nav-item-main" :to="group.to" :title="group.label">
              <component :is="group.icon" :size="18" />
              <span>{{ group.label }}</span>
            </RouterLink>
            <button
              v-if="group.children?.length && !isCollapsed"
              class="nav-expand"
              type="button"
              :title="isGroupExpanded(group) ? `收起${group.label}` : `展开${group.label}`"
              :aria-expanded="isGroupExpanded(group)"
              @click="toggleGroup(group)">
              <ChevronDown :size="15" />
            </button>
          </div>
          <div v-if="group.children?.length && !isCollapsed && isGroupExpanded(group)" class="nav-sublist">
            <RouterLink v-for="child in group.children" :key="child.to" class="nav-subitem" :to="child.to">
              {{ child.label }}
            </RouterLink>
          </div>
        </div>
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

      <nav v-if="props.player" class="loop-rail" aria-label="主循环">
        <RouterLink class="loop-rail__label" :to="nextLoopStep.to" :title="`前往${nextLoopStep.label}`">
          <span>主循环</span>
          <strong>{{ currentLoopStep.label }} -> {{ nextLoopStep.label }}</strong>
        </RouterLink>
        <RouterLink
          v-for="step in loopSteps"
          :key="step.key"
          class="loop-rail__step"
          :class="{ active: isLoopStepActive(step), next: isLoopStepNext(step) }"
          :to="step.to"
          :title="`${step.label}：${step.caption}`">
          <span class="loop-rail__marker">{{ step.marker }}</span>
          <span>
            <strong>{{ step.label }}</strong>
            <small>{{ step.caption }}</small>
          </span>
          <em v-if="step.badge && step.badge() > 0">{{ step.badge() }}</em>
        </RouterLink>
      </nav>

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
