import { createRouter, createWebHistory } from 'vue-router'
import { authStore } from '../services/api'

const AuthView = () => import('../views/AuthView.vue')
const DashboardView = () => import('../views/DashboardView.vue')
const CharacterView = () => import('../views/CharacterView.vue')
const WorldView = () => import('../views/WorldView.vue')
const WorldBossView = () => import('../views/WorldBossView.vue')
const TowerView = () => import('../views/TowerView.vue')
const RaidView = () => import('../views/RaidView.vue')
const BattleView = () => import('../views/BattleView.vue')
const SecretRealmView = () => import('../views/SecretRealmView.vue')
const InventoryView = () => import('../views/InventoryView.vue')
const MarketView = () => import('../views/MarketView.vue')
const MerchantView = () => import('../views/MerchantView.vue')
const ProfessionsView = () => import('../views/ProfessionsView.vue')
const SkillsView = () => import('../views/SkillsView.vue')
const NatalArtifactView = () => import('../views/NatalArtifactView.vue')
const SectView = () => import('../views/SectView.vue')
const SocialView = () => import('../views/SocialView.vue')
const ChatView = () => import('../views/ChatView.vue')
const AchievementsView = () => import('../views/AchievementsView.vue')
const RecordsView = () => import('../views/RecordsView.vue')
const GuideView = () => import('../views/GuideView.vue')
const GuideDetailView = () => import('../views/GuideDetailView.vue')
const ItemCodexView = () => import('../views/ItemCodexView.vue')
const ChronicleView = () => import('../views/ChronicleView.vue')
const RankingsView = () => import('../views/RankingsView.vue')
const LongTasksView = () => import('../views/LongTasksView.vue')
const FacilitiesView = () => import('../views/FacilitiesView.vue')
const AdminResourcesView = () => import('../views/AdminResourcesView.vue')
const AuditLogView = () => import('../views/admin/AuditLogView.vue')
const GmLayout = () => import('../views/gm/GmLayout.vue')
const GmPlayersView = () => import('../views/gm/GmPlayersView.vue')

const router = createRouter({
  history: createWebHistory(),
  scrollBehavior(to, _from, savedPosition) {
    if (savedPosition) return savedPosition
    if (to.hash) return { el: to.hash, top: 12, behavior: 'smooth' }
    return { top: 0 }
  },
  routes: [
    {
      path: '/',
      name: 'dashboard',
      component: DashboardView,
      meta: { title: '洞府', requiresAuth: true, updatesProfile: true }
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
      meta: { title: '修士整备', requiresAuth: true }
    },
    {
      path: '/battle',
      name: 'battle',
      component: BattleView,
      meta: { title: '斗法', requiresAuth: true }
    },
    {
      path: '/world',
      name: 'world',
      component: WorldView,
      meta: { title: '世界地标', requiresAuth: true }
    },
    {
      path: '/world-boss',
      name: 'world-boss',
      component: WorldBossView,
      meta: { title: '世界Boss', requiresAuth: true }
    },
    {
      path: '/tower',
      name: 'tower',
      component: TowerView,
      meta: { title: '试炼塔', requiresAuth: true, updatesProfile: true }
    },
    {
      path: '/raid',
      name: 'raid',
      component: RaidView,
      meta: { title: '组队周本', requiresAuth: true, updatesProfile: true }
    },
    {
      path: '/natal-artifact',
      name: 'natal-artifact',
      component: NatalArtifactView,
      meta: { title: '本命法宝', requiresAuth: true, updatesProfile: true }
    },
    {
      path: '/inventory',
      name: 'inventory',
      component: InventoryView,
      meta: { title: '收获整备', requiresAuth: true }
    },
    {
      path: '/professions',
      name: 'professions',
      component: ProfessionsView,
      meta: { title: '副业', requiresAuth: true, updatesProfile: true }
    },
    {
      path: '/skills',
      name: 'skills',
      component: SkillsView,
      meta: { title: '功法构筑', requiresAuth: true, updatesProfile: true }
    },
    {
      path: '/achievements',
      name: 'achievements',
      component: AchievementsView,
      meta: { title: '名望称号', requiresAuth: true, updatesProfile: true }
    },
    {
      path: '/records',
      name: 'records',
      component: RecordsView,
      meta: { title: '修行复盘', requiresAuth: true }
    },
    {
      path: '/guide',
      name: 'guide',
      component: GuideView,
      meta: { title: '攻略更新', requiresAuth: true }
    },
    {
      path: '/guide/details',
      name: 'guide-details',
      component: GuideDetailView,
      meta: { title: '详细攻略', requiresAuth: true }
    },
    {
      path: '/codex',
      name: 'codex',
      component: ItemCodexView,
      meta: { title: '物品图鉴', requiresAuth: true }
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
      meta: { title: '追榜参照', requiresAuth: true }
    },
    {
      path: '/sect',
      name: 'sect',
      component: SectView,
      meta: { title: '宗门事务', requiresAuth: true }
    },
    {
      path: '/long-tasks',
      name: 'long-tasks',
      component: LongTasksView,
      meta: { title: '派遣回收', requiresAuth: true, updatesProfile: true }
    },
    {
      path: '/facilities',
      name: 'facilities',
      component: FacilitiesView,
      meta: { title: '洞府设施', requiresAuth: true, updatesProfile: true }
    },
    {
      path: '/market',
      name: 'market',
      component: MarketView,
      meta: { title: '坊市流转', requiresAuth: true }
    },
    {
      path: '/merchant',
      name: 'merchant',
      component: MerchantView,
      meta: { title: '系统商人', requiresAuth: true, updatesProfile: true }
    },
    {
      path: '/social',
      name: 'social',
      component: SocialView,
      meta: { title: '传闻互助', requiresAuth: true }
    },
    {
      path: '/chat',
      name: 'chat',
      component: ChatView,
      meta: { title: '传音聊天', requiresAuth: true }
    },
    {
      path: '/secret-realm',
      name: 'secret-realm',
      component: SecretRealmView,
      meta: { title: '秘境深入', requiresAuth: true }
    },
    {
      path: '/admin/resources',
      name: 'admin-resources',
      component: AdminResourcesView,
      meta: { title: '资源目录', requiresAuth: true }
    },
    {
      path: '/admin/audit',
      name: 'admin-audit',
      component: AuditLogView,
      meta: { title: '审计日志', requiresAuth: true }
    },
    {
      path: '/gm',
      component: GmLayout,
      meta: { requiresAuth: true },
      children: [
        {
          path: 'players',
          name: 'gm-players',
          component: GmPlayersView,
          meta: { title: 'GM 玩家管理', requiresAuth: true }
        }
      ]
    },
    {
      // 探索已并入探幽，旧 /explore 链接统一回到世界地图
      path: '/explore',
      redirect: '/world'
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
