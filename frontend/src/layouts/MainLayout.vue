<script setup lang="ts">
import { computed, ref } from 'vue'
import { Award, Backpack, Bell, BookOpenText, Clock3, History, Home, IdCard, LayoutDashboard, LogOut, Map, MoonStar, Newspaper, RefreshCcw, ShieldCheck, Sparkles, Store, Swords, Trophy, UsersRound, Menu } from '@lucide/vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import type { PlayerProfile } from '../services/api'
import { formatRealmWithLevel } from '../utils/format'

const props = defineProps<{
  theme: 'work' | 'game'
  player: PlayerProfile | null
  readyLongTaskCount: number
}>()

const emit = defineEmits<{
  'toggle-theme': []
  logout: []
}>()

const route = useRoute()
const router = useRouter()
const title = computed(() => (typeof route.meta.title === 'string' ? route.meta.title : '数据看板'))

const isCollapsed = ref(false)

const toggleSidebar = () => {
  isCollapsed.value = !isCollapsed.value
}

const logout = async () => {
  emit('logout')
  await router.push('/login')
}

const openNotifications = async () => {
  if (props.readyLongTaskCount > 0) {
    await router.push('/long-tasks')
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
          <button class="icon-button" type="button" :title="props.readyLongTaskCount > 0 ? `${props.readyLongTaskCount} 个派遣可领取` : '暂无通知'" @click="openNotifications">
            <Bell :size="18" />
            <span v-if="props.readyLongTaskCount > 0" class="notification-badge">{{ props.readyLongTaskCount }}</span>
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
  </div>
</template>
