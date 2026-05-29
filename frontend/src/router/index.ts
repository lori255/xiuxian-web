import { createRouter, createWebHistory } from 'vue-router'
import AuthView from '../views/AuthView.vue'
import CharacterView from '../views/CharacterView.vue'
import DashboardView from '../views/DashboardView.vue'
import BattleView from '../views/BattleView.vue'
import InventoryView from '../views/InventoryView.vue'
import ExploreView from '../views/ExploreView.vue'
import RecordsView from '../views/RecordsView.vue'

const router = createRouter({
  history: createWebHistory(),
  routes: [
    {
      path: '/',
      name: 'dashboard',
      component: DashboardView,
      meta: { title: '数据看板' }
    },
    {
      path: '/login',
      name: 'login',
      component: AuthView,
      meta: { title: '账号登录' }
    },
    {
      path: '/character',
      name: 'character',
      component: CharacterView,
      meta: { title: '个人信息' }
    },
    {
      path: '/battle',
      name: 'battle',
      component: BattleView,
      meta: { title: '战斗' }
    },
    {
      path: '/explore',
      name: 'explore',
      component: ExploreView,
      meta: { title: '探索' }
    },
    {
      path: '/inventory',
      name: 'inventory',
      component: InventoryView,
      meta: { title: '背包' }
    },
    {
      path: '/records',
      name: 'records',
      component: RecordsView,
      meta: { title: '修行记录' }
    }
  ]
})

router.afterEach((to) => {
  const title = typeof to.meta.title === 'string' ? to.meta.title : '运营数据中心'
  document.title = `${title} - 运营数据中心`
})

export default router
