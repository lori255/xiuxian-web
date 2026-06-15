<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import {
  Bell, CheckCircle2, ChevronDown, Database, HelpCircle, History,
  LayoutDashboard, LogOut, MapPinned, MessageCircle, MoonStar, PackageCheck,
  RefreshCcw, ShieldCheck, Sparkles, Sun, Users, X,
  type LucideIcon
} from '@lucide/vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import type { PlayerLongTask, PlayerProfile } from '../services/api'
import { usePlayerStore } from '../stores/player'
import { formatPreviewItems, formatRealmWithLevel, formatSlotType, formatSpiritRoot, formatTaskType } from '../utils/format'

type ThemeName = 'work' | 'game' | 'office'

const props = defineProps<{
  theme: ThemeName
  player: PlayerProfile | null
  readyLongTasks: PlayerLongTask[]
  unreadChat: boolean
}>()

const emit = defineEmits<{
  'select-theme': [theme: ThemeName]
  logout: []
}>()

const route = useRoute()
const router = useRouter()
const playerStore = usePlayerStore()
const readyLongTaskCount = computed(() => props.readyLongTasks.length)
const isAdmin = computed(() => props.player?.role === 'ADMIN')
const notificationsOpen = ref(false)
const expandedKey = ref<string | null>(null)
const themeMenuOpen = ref(false)
const isOfficeTheme = computed(() => props.theme === 'office')

type NavItem = {
  key: string
  label: string
  to: string
  icon: LucideIcon
  paths: string[]
  adminOnly?: boolean
  badge?: () => number
}

const navItems: NavItem[] = [
  { key: 'dashboard', label: '洞府', to: '/', icon: LayoutDashboard, paths: ['/'] },
  { key: 'world', label: '世界', to: '/world', icon: MapPinned, paths: ['/world', '/world-boss', '/battle', '/secret-realm', '/tower', '/raid'] },
  { key: 'return', label: '整备', to: '/character', icon: PackageCheck, paths: ['/character', '/inventory', '/skills', '/professions', '/natal-artifact', '/market', '/merchant', '/sect', '/social'] },
  { key: 'homekeeping', label: '内务', to: '/facilities', icon: ShieldCheck, paths: ['/facilities', '/long-tasks'], badge: () => readyLongTaskCount.value },
  { key: 'records', label: '记录', to: '/records', icon: History, paths: ['/records', '/codex', '/chronicle', '/rankings', '/achievements'] },
  { key: 'admin', label: '资源', to: '/admin/resources', icon: Database, paths: ['/admin'], adminOnly: true },
  { key: 'gm', label: '玩家', to: '/gm/players', icon: Users, paths: ['/gm'], adminOnly: true }
]

const subMenus: Record<string, { label: string; to: string }[]> = {
  world: [
    { label: '地标', to: '/world' },
    { label: '试炼塔', to: '/tower' },
    { label: '周本', to: '/raid' }
  ],
  return: [
    { label: '构筑', to: '/character' },
    { label: '背包', to: '/inventory' },
    { label: '技能', to: '/skills' },
    { label: '本命', to: '/natal-artifact' },
    { label: '副业', to: '/professions' },
    { label: '坊市', to: '/market' },
    { label: '商人', to: '/merchant' },
    { label: '宗门', to: '/sect' },
    { label: '互助', to: '/social' }
  ],
  homekeeping: [
    { label: '设施', to: '/facilities' },
    { label: '派遣', to: '/long-tasks' }
  ],
  records: [
    { label: '手札', to: '/records' },
    { label: '图鉴', to: '/codex' },
    { label: '纪事', to: '/chronicle' },
    { label: '排行', to: '/rankings' },
    { label: '名望', to: '/achievements' }
  ]
}

const officeNavLabels: Record<string, string> = {
  dashboard: '概览',
  world: '区域',
  explore: '任务',
  return: '资产',
  homekeeping: '流程',
  records: '报表',
  admin: '资源'
}

const officeSubLabels: Record<string, string> = {
  '/tower': '试炼塔',
  '/raid': '组队周本',
  '/world-boss': '公共事件',
  '/battle': '世界斗法',
  '/secret-realm': '世界核心',
  '/character': '账户',
  '/inventory': '库存',
  '/skills': '能力',
  '/professions': '生产',
  '/market': '交易',
  '/merchant': '商人',
  '/sect': '组织',
  '/social': '协作',
  '/facilities': '设施',
  '/long-tasks': '流程',
  '/records': '记录',
  '/codex': '资料',
  '/guide': '帮助',
  '/guide/details': '手册',
  '/chronicle': '日志',
  '/rankings': '排行',
  '/achievements': '绩效'
}

const officePageTitles: Record<string, string> = {
  '/': '工作台',
  '/world': '区域看板',
  '/tower': '试炼塔',
  '/raid': '组队周本',
  '/world-boss': '公共事件',
  '/battle': '世界斗法',
  '/secret-realm': '世界核心',
  '/character': '账户资产',
  '/inventory': '库存管理',
  '/skills': '能力配置',
  '/professions': '生产管理',
  '/market': '交易市场',
  '/merchant': '系统商人',
  '/sect': '组织协作',
  '/social': '协作消息',
  '/facilities': '设施管理',
  '/long-tasks': '流程任务',
  '/records': '操作记录',
  '/codex': '资产目录',
  '/guide': '帮助中心',
  '/guide/details': '详细手册',
  '/chronicle': '系统日志',
  '/rankings': '数据排行',
  '/achievements': '绩效指标',
  '/admin/resources': '资源管理',
  '/chat': '消息中心'
}

const themeOptions: Array<{
  key: ThemeName
  label: string
  description: string
  officeLabel: string
  officeDescription: string
  icon: LucideIcon
}> = [
  { key: 'work', label: '绢纸', description: '浅色修行界面', officeLabel: '标准', officeDescription: '标准显示模式', icon: Sun },
  { key: 'game', label: '玄夜', description: '暗色沉浸界面', officeLabel: '深色', officeDescription: '低亮度显示模式', icon: MoonStar },
  { key: 'office', label: '办公', description: '运营后台伪装', officeLabel: '办公', officeDescription: '管理后台显示', icon: Database }
]

const visibleItems = computed(() => navItems.filter(item => !item.adminOnly || isAdmin.value))
const pageTitle = computed(() => {
  if (isOfficeTheme.value) {
    return officePageTitles[route.path] || String(route.meta.title || '工作台')
  }
  return String(route.meta.title || '洞府')
})
const brandGlyph = computed(() => isOfficeTheme.value ? 'OPS' : '仙')
const brandName = computed(() => isOfficeTheme.value ? '运营数据平台' : '修仙无涯')
const navSectionTitle = computed(() => isOfficeTheme.value ? '工作模块' : '五行轮转')
const characterName = computed(() => {
  if (isOfficeTheme.value) return props.player?.nickname || '未登录用户'
  return props.player?.nickname || '未名修士'
})
const characterMeta = computed(() => {
  if (isOfficeTheme.value) return props.player ? `账户在线 · ${props.player.role === 'ADMIN' ? '管理员' : '标准权限'}` : '等待登录'
  return `${realmText.value} · ${spiritRootText.value}`
})
const footerText = computed(() => {
  if (isOfficeTheme.value) return props.player ? '运行正常' : '待登录'
  return props.player ? realmText.value : '静候入局'
})
const hpLabel = computed(() => isOfficeTheme.value ? '健康' : '气血')
const mpLabel = computed(() => isOfficeTheme.value ? '资源' : '灵力')
const expLabel = computed(() => isOfficeTheme.value ? '进度' : '破境')
const chatButtonTitle = computed(() => isOfficeTheme.value ? '消息' : '传音')
const notificationButtonTitle = computed(() => {
  if (readyLongTaskCount.value <= 0) return '通知'
  return `${readyLongTaskCount.value} 个${isOfficeTheme.value ? '流程待处理' : '派遣可领取'}`
})
const notificationTitle = computed(() => readyLongTaskCount.value > 0
  ? `${readyLongTaskCount.value} 条${isOfficeTheme.value ? '流程提醒' : '修行提醒'}`
  : '暂无提醒')
const notificationEmptyText = computed(() => isOfficeTheme.value ? '暂无已完成流程提醒' : '暂无已完成派遣提醒')
const notificationActionText = computed(() => isOfficeTheme.value ? '查看流程' : '前往领取')
const activeThemeOption = computed(() => themeOptions.find(option => option.key === props.theme) || themeOptions[0])
const themeMenuOptions = computed(() => themeOptions.map(option => ({
  ...option,
  displayLabel: isOfficeTheme.value ? option.officeLabel : option.label,
  displayDescription: isOfficeTheme.value ? option.officeDescription : option.description
})))
const displayNavLabel = (item: NavItem) => isOfficeTheme.value ? officeNavLabels[item.key] || item.label : item.label
const displaySubLabel = (sub: { label: string; to: string }) => isOfficeTheme.value ? officeSubLabels[sub.to] || sub.label : sub.label
const isActive = (item: NavItem) => item.paths.some(p => route.path === p || (p !== '/' && route.path.startsWith(p + '/')))
const hasSubMenu = (item: NavItem) => Boolean(subMenus[item.key])
const isExpanded = (item: NavItem) => hasSubMenu(item) && (expandedKey.value === item.key || (expandedKey.value === null && isActive(item)))
const toggleSubMenu = (item: NavItem) => {
  expandedKey.value = isExpanded(item) && expandedKey.value === item.key ? null : item.key
}
const safePercent = (value: number, max: number) => max > 0 ? Math.min(100, Math.max(0, Math.round((value / max) * 100))) : 0
// 条宽用平滑（呼吸）值，保留小数 + CSS 过渡，肉眼可见地持续回升；百分比文字取整。
const safePercentFloat = (value: number, max: number) => max > 0 ? Math.min(100, Math.max(0, (value / max) * 100)) : 0
const hpBarWidth = computed(() => props.player ? safePercentFloat(playerStore.breathHp.value, props.player.maxHp) : 0)
const mpBarWidth = computed(() => props.player ? safePercentFloat(playerStore.breathMp.value, props.player.maxMp) : 0)
const hpPercent = computed(() => props.player ? safePercent(playerStore.breathHp.value, props.player.maxHp) : 0)
const mpPercent = computed(() => props.player ? safePercent(playerStore.breathMp.value, props.player.maxMp) : 0)
const expPercent = computed(() => props.player ? safePercent(props.player.exp, props.player.nextBreakthroughExp) : 0)
const realmText = computed(() => props.player ? formatRealmWithLevel(props.player.realm, props.player.realmLevel) : '未入山门')
const spiritRootText = computed(() => props.player ? formatSpiritRoot(props.player.spiritRoot) : '未知灵根')
const inCultivation = computed(() => props.player?.cultivationStatus === 'CULTIVATING' || Boolean(props.player?.cultivationStartedAt))
const activityStatusText = computed(() => {
  if (!props.player) return '未登录'
  if (isOfficeTheme.value) return inCultivation.value ? '处理中' : '在线'
  return inCultivation.value ? '闭关中' : '在线'
})
const themeButtonTitle = computed(() => isOfficeTheme.value ? '显示模式' : '选择主题')

const toggleNotifications = () => {
  themeMenuOpen.value = false
  notificationsOpen.value = !notificationsOpen.value
}
const closeNotifications = () => { notificationsOpen.value = false }
const toggleThemeMenu = () => {
  notificationsOpen.value = false
  themeMenuOpen.value = !themeMenuOpen.value
}
const selectTheme = (nextTheme: ThemeName) => {
  emit('select-theme', nextTheme)
  themeMenuOpen.value = false
}
const openLongTasks = async () => { closeNotifications(); await router.push('/long-tasks') }
const openChat = async () => { closeNotifications(); await router.push('/chat') }
const logout = async () => { emit('logout'); await router.push('/login') }
const refreshPage = () => window.location.reload()

const formatTime = (value: string | null) => {
  if (!value) return ''
  return new Intl.DateTimeFormat('zh-CN', { month: '2-digit', day: '2-digit', hour: '2-digit', minute: '2-digit' }).format(new Date(value))
}
const rewardText = (task: PlayerLongTask) => formatPreviewItems(task.rewardPreview, '待领取')
const taskMeta = (task: PlayerLongTask) => [formatTaskType(task.taskType), formatSlotType(task.slotType)].filter(Boolean).join(' · ')

watch(() => route.path, () => {
  expandedKey.value = null
  themeMenuOpen.value = false
})
</script>

<template>
  <div class="app-shell">
    <header class="topbar">
      <div class="brand">
        <span class="brand-glyph">{{ brandGlyph }}</span>
        <span>{{ brandName }}</span>
      </div>

      <div class="topbar-center">
        <span class="section-label">{{ pageTitle }}</span>
        <strong>{{ props.player?.nickname || '过客' }}</strong>
      </div>

      <div class="topbar-right">
        <div class="status-pill" :class="inCultivation ? 'cultivating' : 'online'">
          <span class="status-dot"></span>
          {{ activityStatusText }}
        </div>
        <button class="topbar-btn" title="刷新" @click="refreshPage"><RefreshCcw :size="16" /></button>
        <button class="topbar-btn" :title="chatButtonTitle" @click="openChat">
          <MessageCircle :size="16" />
          <span v-if="props.unreadChat" class="chat-dot"></span>
        </button>
        <button class="topbar-btn" :title="notificationButtonTitle" @click="toggleNotifications">
          <Bell :size="16" />
          <span v-if="readyLongTaskCount > 0" class="notification-badge">{{ readyLongTaskCount }}</span>
        </button>
        <div class="theme-picker">
          <button
            class="topbar-btn"
            :title="themeButtonTitle"
            type="button"
            aria-haspopup="menu"
            :aria-expanded="themeMenuOpen"
            @click="toggleThemeMenu"
          >
            <component :is="activeThemeOption.icon" :size="16" />
          </button>
          <div v-if="themeMenuOpen" class="theme-menu" role="menu" aria-label="选择主题">
            <button
              v-for="option in themeMenuOptions"
              :key="option.key"
              class="theme-option"
              :class="{ active: props.theme === option.key }"
              type="button"
              role="menuitemradio"
              :aria-checked="props.theme === option.key"
              @click="selectTheme(option.key)"
            >
              <component :is="option.icon" :size="15" />
              <span>
                <strong>{{ option.displayLabel }}</strong>
                <small>{{ option.displayDescription }}</small>
              </span>
              <CheckCircle2 v-if="props.theme === option.key" :size="15" />
            </button>
          </div>
        </div>
        <button v-if="props.player" class="topbar-btn" title="退出登录" @click="logout"><LogOut :size="16" /></button>
      </div>
    </header>

    <aside class="sidebar">
      <section class="char-block">
        <div class="char-name">{{ characterName }}</div>
        <div class="char-realm">{{ characterMeta }}</div>
        <div class="stat-bars">
          <div class="stat-row">
            <span class="stat-label">{{ hpLabel }}</span>
            <span class="bar-track"><span class="bar-fill hp" :style="{ width: `${hpBarWidth}%` }"></span></span>
            <span class="stat-val">{{ hpPercent }}%</span>
          </div>
          <div class="stat-row">
            <span class="stat-label">{{ mpLabel }}</span>
            <span class="bar-track"><span class="bar-fill mp" :style="{ width: `${mpBarWidth}%` }"></span></span>
            <span class="stat-val">{{ mpPercent }}%</span>
          </div>
          <div class="stat-row">
            <span class="stat-label">{{ expLabel }}</span>
            <span class="bar-track"><span class="bar-fill exp" :style="{ width: `${expPercent}%` }"></span></span>
            <span class="stat-val">{{ expPercent }}%</span>
          </div>
        </div>
      </section>

      <nav class="nav-area" aria-label="主导航">
        <div class="nav-section-title">{{ navSectionTitle }}</div>
        <div
          v-for="item in visibleItems"
          :key="item.key"
          class="nav-entry"
          :class="{ active: isActive(item), expanded: isExpanded(item) }"
        >
          <button
            v-if="hasSubMenu(item)"
            class="nav-item nav-item--accordion"
            type="button"
            :aria-expanded="isExpanded(item)"
            :aria-controls="`nav-sub-${item.key}`"
            @click="toggleSubMenu(item)"
          >
            <component :is="item.icon" :size="16" class="nav-icon" />
            <span>{{ displayNavLabel(item) }}</span>
            <span v-if="item.badge && item.badge() > 0" class="nav-badge">{{ item.badge() }}</span>
            <ChevronDown :size="14" class="nav-chevron" />
          </button>
          <RouterLink v-else class="nav-item" :to="item.to">
            <component :is="item.icon" :size="16" class="nav-icon" />
            <span>{{ displayNavLabel(item) }}</span>
            <span v-if="item.badge && item.badge() > 0" class="nav-badge">{{ item.badge() }}</span>
          </RouterLink>
          <div v-if="subMenus[item.key]" :id="`nav-sub-${item.key}`" class="nav-sub">
            <RouterLink
              v-for="sub in subMenus[item.key]"
              :key="sub.to"
              :to="sub.to"
              class="nav-sub-item"
              :class="{ active: route.path === sub.to }"
              @click="expandedKey = null"
            >{{ displaySubLabel(sub) }}</RouterLink>
          </div>
        </div>
      </nav>

      <footer class="sidebar-footer">
        <RouterLink class="footer-guide" to="/guide" title="攻略" aria-label="攻略">
          <HelpCircle :size="16" />
        </RouterLink>
        <span class="avatar"><Sparkles :size="14" /></span>
        <span class="footer-name">{{ footerText }}</span>
      </footer>
    </aside>

    <main class="content"><slot /></main>

    <div v-if="notificationsOpen" class="notification-layer" @click.self="closeNotifications">
      <section class="notification-drawer" aria-label="通知">
        <header class="notification-drawer__header">
          <div>
            <span class="text-label">通知</span>
            <h2>{{ notificationTitle }}</h2>
          </div>
          <button class="icon-button" @click="closeNotifications"><X :size="16" /></button>
        </header>

        <div class="notification-drawer__body">
          <div v-if="readyLongTaskCount === 0" class="notification-empty">
            <Bell :size="20" />
            <strong>暂无通知</strong>
            <span>{{ notificationEmptyText }}</span>
          </div>
          <button v-for="task in props.readyLongTasks" :key="task.id" class="notification-item" @click="openLongTasks">
            <span class="notification-item__icon"><CheckCircle2 :size="15" /></span>
            <span class="notification-item__content">
              <strong>{{ task.name }}</strong>
              <span>{{ taskMeta(task) }} · {{ rewardText(task) }}</span>
              <small>{{ formatTime(task.finishAt) }}</small>
            </span>
          </button>
        </div>

        <footer class="notification-drawer__footer">
          <button class="btn btn-primary" :disabled="readyLongTaskCount === 0" @click="openLongTasks">{{ notificationActionText }}</button>
        </footer>
      </section>
    </div>
  </div>
</template>

<style scoped>
.app-shell {
  position: relative;
  display: grid;
  grid-template-columns: 220px minmax(0, 1fr);
  grid-template-rows: 56px minmax(0, 1fr);
  width: 100vw;
  height: 100vh;
  overflow: hidden;
  background: transparent;
}

.app-shell::before {
  content: '';
  position: absolute;
  inset: 0;
  z-index: 0;
  background:
    radial-gradient(ellipse 50% 36% at 90% 8%, var(--gold-soft), transparent 64%),
    radial-gradient(ellipse 44% 54% at 12% 90%, var(--jade-soft), transparent 64%);
  pointer-events: none;
}

:global(:root[data-theme='office']) .app-shell::before {
  background:
    linear-gradient(180deg, rgba(226, 232, 240, 0.66), transparent 220px),
    linear-gradient(90deg, rgba(148, 163, 184, 0.08) 1px, transparent 1px),
    linear-gradient(180deg, rgba(148, 163, 184, 0.08) 1px, transparent 1px);
  background-size: auto, 28px 28px, 28px 28px;
}

.topbar {
  position: relative;
  z-index: 40;
  grid-column: 1 / -1;
  display: grid;
  grid-template-columns: 220px minmax(0, 1fr) auto;
  align-items: center;
  min-width: 0;
  padding: 0 18px 0 16px;
  border-bottom: 0.5px solid var(--color-border);
  background: color-mix(in srgb, var(--color-bg) 90%, transparent);
  backdrop-filter: blur(8px);
}

.brand {
  display: flex;
  align-items: center;
  gap: 10px;
  min-width: 0;
  font-family: var(--font-display);
  font-size: 19px;
  letter-spacing: 2px;
  color: var(--color-text);
}

:global(:root[data-theme='office']) .brand {
  font-size: 16px;
  font-weight: 700;
  letter-spacing: 0;
}

.brand-glyph {
  display: grid;
  width: 28px;
  height: 28px;
  place-items: center;
  border-radius: 6px;
  background: linear-gradient(135deg, var(--color-primary), var(--color-primary-strong));
  color: #fffdf6;
  font-family: var(--font-body);
  font-size: 14px;
  font-weight: 700;
  letter-spacing: 0;
}

:global(:root[data-theme='office']) .brand-glyph {
  width: 36px;
  border-radius: 5px;
  font-size: 11px;
}

.topbar-center {
  display: flex;
  min-width: 0;
  align-items: baseline;
  gap: 10px;
}

.topbar-center strong {
  overflow: hidden;
  color: var(--color-text);
  font-size: 13px;
  font-weight: 600;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.section-label {
  color: var(--color-muted);
  font-size: 10px;
  font-weight: 500;
  letter-spacing: 3px;
}

:global(:root[data-theme='office']) .section-label,
:global(:root[data-theme='office']) .nav-section-title {
  letter-spacing: 0.5px;
}

.topbar-right {
  display: flex;
  align-items: center;
  gap: 10px;
}

.status-pill {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  min-height: 26px;
  padding: 3px 11px;
  border: 0.5px solid var(--color-border);
  border-radius: 999px;
  font-size: 12px;
  font-weight: 500;
  letter-spacing: 0.5px;
}

.status-pill.cultivating {
  border-color: color-mix(in srgb, var(--color-primary) 25%, transparent);
  background: var(--color-primary-soft);
  color: var(--color-primary);
}

.status-pill.online {
  border-color: color-mix(in srgb, var(--color-warning) 28%, transparent);
  background: var(--gold-soft);
  color: var(--color-warning);
}

:global(:root[data-theme='office']) .status-pill.online {
  border-color: color-mix(in srgb, var(--color-success) 28%, transparent);
  background: color-mix(in srgb, var(--color-success) 10%, transparent);
  color: var(--color-success);
}

.status-dot {
  width: 6px;
  height: 6px;
  border-radius: 999px;
  background: currentColor;
  animation: pulse-dot 2s ease-in-out infinite;
}

@keyframes pulse-dot {
  0%, 100% { opacity: 1; }
  50% { opacity: 0.4; }
}

.topbar-btn,
.icon-button {
  position: relative;
  display: grid;
  width: 32px;
  height: 32px;
  place-items: center;
  border: 0.5px solid transparent;
  border-radius: 8px;
  color: var(--color-muted);
}

.topbar-btn:hover,
.icon-button:hover {
  border-color: var(--color-border);
  background: var(--color-surface-muted);
  color: var(--color-text);
}

.theme-picker {
  position: relative;
}

.theme-menu {
  position: absolute;
  top: calc(100% + 8px);
  right: 0;
  z-index: 80;
  display: grid;
  min-width: 190px;
  gap: 4px;
  padding: 6px;
  border: 0.5px solid var(--color-border);
  border-radius: 8px;
  background: var(--paper-solid);
  box-shadow: var(--shadow-panel);
}

.theme-option {
  display: grid;
  grid-template-columns: 18px minmax(0, 1fr) 18px;
  align-items: center;
  gap: 8px;
  min-height: 44px;
  padding: 7px 8px;
  border-radius: 6px;
  color: var(--color-muted);
  text-align: left;
}

.theme-option span {
  display: grid;
  min-width: 0;
  gap: 2px;
}

.theme-option strong,
.theme-option small {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.theme-option strong {
  color: var(--color-text);
  font-size: 12px;
  font-weight: 700;
}

.theme-option small {
  color: var(--color-muted);
  font-size: 11px;
}

.theme-option:hover,
.theme-option.active {
  background: var(--color-primary-soft);
  color: var(--color-primary);
}

.sidebar {
  position: relative;
  z-index: 30;
  grid-column: 1;
  grid-row: 2;
  display: flex;
  min-height: 0;
  flex-direction: column;
  overflow: visible;
  border-right: 0.5px solid var(--color-border);
  background: color-mix(in srgb, var(--color-bg-accent) 72%, transparent);
}

.char-block {
  display: flex;
  flex-direction: column;
  gap: 10px;
  padding: 20px 16px 16px;
  border-bottom: 0.5px solid var(--color-border);
}

.char-name {
  font-family: var(--font-display);
  font-size: 18px;
  letter-spacing: 2px;
  color: var(--color-text);
}

:global(:root[data-theme='office']) .char-name {
  font-size: 15px;
  font-weight: 700;
  letter-spacing: 0;
}

.char-realm {
  margin-top: -6px;
  color: var(--color-primary);
  font-size: 11px;
  font-weight: 600;
  letter-spacing: 1px;
}

:global(:root[data-theme='office']) .char-realm,
:global(:root[data-theme='office']) .nav-item {
  letter-spacing: 0;
}

.stat-bars {
  display: flex;
  flex-direction: column;
  gap: 7px;
}

.stat-row {
  display: flex;
  align-items: center;
  gap: 8px;
}

.stat-label {
  width: 24px;
  flex-shrink: 0;
  color: var(--color-muted);
  font-size: 10px;
  letter-spacing: 0.5px;
}

.bar-track {
  height: 4px;
  flex: 1;
  overflow: hidden;
  border-radius: 999px;
  background: rgba(90, 70, 40, 0.12);
}

.bar-fill {
  display: block;
  height: 100%;
  border-radius: inherit;
  transition: width 0.45s ease;
}

.bar-fill.hp { background: var(--color-danger); }
.bar-fill.mp { background: var(--color-primary); }
.bar-fill.exp { background: var(--color-warning); }

.stat-val {
  width: 32px;
  color: var(--ink-muted);
  font-size: 10px;
  text-align: right;
}

.nav-area {
  flex: 1;
  min-height: 0;
  overflow: visible;
  padding: 12px 0;
}

.nav-section-title {
  padding: 6px 16px 5px;
  color: var(--color-muted);
  font-size: 10px;
  font-weight: 500;
  letter-spacing: 2px;
}

.nav-entry {
  position: relative;
}

.nav-item {
  position: relative;
  display: flex;
  width: 100%;
  align-items: center;
  gap: 10px;
  min-height: 36px;
  padding: 0 16px;
  border-left: 2px solid transparent;
  color: var(--ink-muted);
  font-family: var(--font-body);
  font-size: 13px;
  letter-spacing: 1px;
  line-height: 1;
  word-break: keep-all;
  writing-mode: horizontal-tb;
}

.nav-item--accordion {
  text-align: left;
}

.nav-item span:not(.nav-badge) {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.nav-item:hover {
  background: rgba(90, 70, 40, 0.06);
  color: var(--color-text);
}

:global(:root[data-theme='office']) .nav-item:hover {
  background: rgba(15, 23, 42, 0.055);
}

.nav-entry.active > .nav-item {
  border-left-color: var(--color-primary);
  background: var(--color-primary-soft);
  color: var(--color-primary);
  font-weight: 600;
}

.nav-icon {
  width: 18px;
  flex-shrink: 0;
}

.nav-badge,
.notification-badge {
  display: inline-flex;
  min-width: 16px;
  height: 16px;
  align-items: center;
  justify-content: center;
  border-radius: 999px;
  background: var(--color-danger);
  color: #fff;
  font-size: 10px;
  font-weight: 700;
  line-height: 1;
}

.nav-badge {
  margin-left: auto;
  padding: 0 5px;
}

.nav-chevron {
  flex-shrink: 0;
  margin-left: auto;
  transition: transform var(--motion-fast);
}

.nav-entry.expanded .nav-chevron {
  transform: rotate(180deg);
}

.notification-badge {
  position: absolute;
  top: 1px;
  right: 1px;
  padding: 0 4px;
}

.chat-dot {
  position: absolute;
  top: 2px;
  right: 2px;
  width: 12px;
  height: 12px;
  border: 2px solid var(--paper-solid);
  border-radius: 999px;
  background: var(--color-danger);
  box-shadow: 0 0 0 2px color-mix(in srgb, var(--color-danger) 20%, transparent);
}

.nav-sub {
  display: grid;
  max-height: 0;
  gap: 2px;
  overflow: hidden;
  padding: 0 8px 0 38px;
  opacity: 0;
  pointer-events: none;
  transition:
    max-height var(--motion-smooth),
    opacity var(--motion-fast),
    padding var(--motion-smooth);
}

.nav-entry.expanded .nav-sub {
  max-height: 220px;
  padding-top: 3px;
  padding-bottom: 7px;
  opacity: 1;
  pointer-events: auto;
}

.nav-sub-item {
  display: block;
  padding: 7px 10px;
  border-radius: 5px;
  color: var(--color-muted);
  font-size: 11px;
  letter-spacing: 0.5px;
  line-height: 1;
  white-space: nowrap;
  writing-mode: horizontal-tb;
}

.nav-sub-item:hover,
.nav-sub-item.active {
  background: var(--color-primary-soft);
  color: var(--color-primary);
}

.sidebar-footer {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 12px 16px;
  border-top: 0.5px solid var(--color-border);
}

.avatar {
  display: grid;
  width: 28px;
  height: 28px;
  flex-shrink: 0;
  place-items: center;
  border: 1px solid color-mix(in srgb, var(--color-primary) 25%, transparent);
  border-radius: 999px;
  background: var(--color-primary-soft);
  color: var(--color-primary);
}

.footer-name {
  overflow: hidden;
  color: var(--ink-muted);
  font-size: 12px;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.footer-guide {
  display: grid;
  width: 28px;
  height: 28px;
  flex-shrink: 0;
  place-items: center;
  border: 1px solid var(--color-border);
  border-radius: 999px;
  color: var(--ink-muted);
  transition: color 0.15s ease, border-color 0.15s ease, background 0.15s ease;
}

.footer-guide:hover,
.footer-guide.router-link-active {
  border-color: color-mix(in srgb, var(--color-primary) 35%, transparent);
  background: var(--color-primary-soft);
  color: var(--color-primary);
}

.content {
  position: relative;
  z-index: 1;
  grid-column: 2;
  grid-row: 2;
  min-width: 0;
  min-height: 0;
  /* 兜底滚动：自然增高的页面（无内部滚动区）超出可视高度时整页可滚，避免被裁剪。 */
  overflow-x: hidden;
  overflow-y: auto;
}

.notification-layer {
  position: fixed;
  inset: 0;
  z-index: 40;
  display: flex;
  justify-content: flex-end;
  background: color-mix(in srgb, var(--color-bg) 44%, transparent);
}

.notification-drawer {
  display: flex;
  width: min(360px, calc(100vw - 24px));
  height: 100%;
  flex-direction: column;
  border-left: 1px solid var(--color-border);
  background: var(--paper-solid);
  box-shadow: var(--shadow-hover);
}

.notification-drawer__header,
.notification-drawer__footer {
  flex-shrink: 0;
  padding: 14px 16px;
  border-bottom: 1px solid var(--color-border);
}

.notification-drawer__header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.notification-drawer__header h2 {
  margin-top: 3px;
  font-size: 15px;
}

.notification-drawer__body {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  padding: 8px;
}

.notification-drawer__footer {
  border-top: 1px solid var(--color-border);
  border-bottom: 0;
}

.notification-drawer__footer .btn {
  width: 100%;
}

.notification-empty {
  display: flex;
  min-height: 150px;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 6px;
  color: var(--color-muted);
  text-align: center;
}

.notification-empty strong {
  color: var(--color-text);
  font-size: 13px;
}

.notification-empty span {
  font-size: 12px;
}

.notification-item {
  display: grid;
  width: 100%;
  grid-template-columns: 28px minmax(0, 1fr);
  gap: 8px;
  padding: 9px;
  border-radius: 6px;
  text-align: left;
}

.notification-item:hover {
  background: var(--color-surface-muted);
}

.notification-item__icon {
  display: grid;
  width: 28px;
  height: 28px;
  place-items: center;
  border-radius: 6px;
  background: var(--color-primary-soft);
  color: var(--color-primary);
}

.notification-item__content {
  display: flex;
  min-width: 0;
  flex-direction: column;
  gap: 2px;
}

.notification-item__content strong,
.notification-item__content span,
.notification-item__content small {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.notification-item__content strong {
  color: var(--color-text);
  font-size: 13px;
  font-weight: 600;
}

.notification-item__content span,
.notification-item__content small {
  color: var(--color-muted);
  font-size: 11px;
}

@media (max-width: 820px) {
  .app-shell {
    grid-template-columns: 1fr;
    grid-template-rows: auto auto minmax(0, 1fr);
  }

  .topbar {
    grid-row: 1;
    grid-template-columns: minmax(0, 1fr) auto;
    row-gap: 6px;
    padding: 10px 12px;
  }

  .topbar-center {
    display: none;
  }

  .topbar-right {
    gap: 6px;
  }

  .status-pill {
    display: none;
  }

  .sidebar {
    grid-row: 2;
    grid-column: 1;
    flex-direction: column;
    border-right: 0;
    border-bottom: 1px solid var(--color-border);
  }

  .char-block,
  .sidebar-footer {
    display: none;
  }

  .nav-area {
    display: grid;
    grid-template-columns: repeat(3, minmax(0, 1fr));
    width: 100%;
    max-height: 42vh;
    overflow-x: hidden;
    overflow-y: auto;
    padding: 6px;
    gap: 2px;
  }

  .nav-section-title {
    display: none;
  }

  .nav-item {
    min-width: 0;
    justify-content: flex-start;
    border-left: 0;
    border-bottom: 2px solid transparent;
    padding: 0 10px;
  }

  .nav-entry.active > .nav-item {
    border-bottom-color: var(--color-primary);
  }

  .nav-sub {
    padding-left: 30px;
  }

  .content {
    grid-row: 3;
    grid-column: 1;
  }
}

@media (max-width: 560px) {
  .nav-area {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}
</style>
