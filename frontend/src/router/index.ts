import { createRouter, createWebHistory } from 'vue-router'
import { authStore } from '../services/api'
import AuthView from '../views/AuthView.vue'
import CharacterView from '../views/CharacterView.vue'
import DashboardView from '../views/DashboardView.vue'
import BattleView from '../views/BattleView.vue'
import InventoryView from '../views/InventoryView.vue'
import ExploreView from '../views/ExploreView.vue'
import RecordsView from '../views/RecordsView.vue'
import RankingsView from '../views/RankingsView.vue'
import ChronicleView from '../views/ChronicleView.vue'
import SectView from '../views/SectView.vue'
import SkillsView from '../views/SkillsView.vue'
import AchievementsView from '../views/AchievementsView.vue'
import LongTasksView from '../views/LongTasksView.vue'
import FacilitiesView from '../views/FacilitiesView.vue'
import MarketView from '../views/MarketView.vue'
import AdminResourcesView from '../views/AdminResourcesView.vue'

const router = createRouter({
  history: createWebHistory(),
  routes: [
    {
      path: '/',
      name: 'dashboard',
      component: DashboardView,
      meta: { title: '数据看板', requiresAuth: true, updatesProfile: true }
    },
    {
      path: '/login',
      name: 'login',
      component: AuthView,
      meta: { title: '账号登录', public: true }
    },
    {
      path: '/character',
      name: 'character',
      component: CharacterView,
      meta: { title: '个人信息', requiresAuth: true }
    },
    {
      path: '/battle',
      name: 'battle',
      component: BattleView,
      meta: { title: '战斗', requiresAuth: true }
    },
    {
      path: '/explore',
      name: 'explore',
      component: ExploreView,
      meta: { title: '探索', requiresAuth: true }
    },
    {
      path: '/inventory',
      name: 'inventory',
      component: InventoryView,
      meta: { title: '背包', requiresAuth: true }
    },
    {
      path: '/skills',
      name: 'skills',
      component: SkillsView,
      meta: { title: '功法', requiresAuth: true, updatesProfile: true }
    },
    {
      path: '/achievements',
      name: 'achievements',
      component: AchievementsView,
      meta: { title: '成就称号', requiresAuth: true, updatesProfile: true }
    },
    {
      path: '/records',
      name: 'records',
      component: RecordsView,
      meta: { title: '修行记录', requiresAuth: true }
    },
    {
      path: '/chronicle',
      name: 'chronicle',
      component: ChronicleView,
      meta: { title: '世界纪事', requiresAuth: true }
    },
    {
      path: '/rankings',
      name: 'rankings',
      component: RankingsView,
      meta: { title: '排行榜', requiresAuth: true }
    },
    {
      path: '/sect',
      name: 'sect',
      component: SectView,
      meta: { title: '宗门', requiresAuth: true }
    },
    {
      path: '/long-tasks',
      name: 'long-tasks',
      component: LongTasksView,
      meta: { title: '长期派遣', requiresAuth: true, updatesProfile: true }
    },
    {
      path: '/facilities',
      name: 'facilities',
      component: FacilitiesView,
      meta: { title: '个人设施', requiresAuth: true, updatesProfile: true }
    },
    {
      path: '/market',
      name: 'market',
      component: MarketView,
      meta: { title: '坊市', requiresAuth: true }
    },
    {
      path: '/admin/resources',
      name: 'admin-resources',
      component: AdminResourcesView,
      meta: { title: '资源目录', requiresAuth: true }
    }
  ]
})

router.beforeEach((to) => {
  if (to.meta.requiresAuth && !authStore.token) {
    return { name: 'login', query: { redirect: to.fullPath } }
  }
  if (to.name === 'login' && authStore.token) {
    return { name: 'dashboard' }
  }
  return true
})

router.afterEach((to) => {
  const title = typeof to.meta.title === 'string' ? to.meta.title : '修仙无涯'
  document.title = `${title} - 修仙无涯`
})

export default router
