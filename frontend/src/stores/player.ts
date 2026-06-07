import { computed, readonly, ref, watch } from 'vue'
import { api, type PlayerProfile, type RewardRecord, type TodayGoals } from '../services/api'

const player = ref<PlayerProfile | null>(null)
const todayGoals = ref<TodayGoals | null>(null)
const recentRewards = ref<RewardRecord[]>([])
const loading = ref(false)
const goalsLoading = ref(false)
const rewardsLoading = ref(false)
let inflight: Promise<PlayerProfile> | null = null
let goalsInflight: Promise<TodayGoals> | null = null
let rewardsInflight: Promise<RewardRecord[]> | null = null

// 脱战自然（呼吸）恢复速率由后端 game_config 下发（/api/meta/client-config），
// 与服务端权威结算保持一致；前端仅在其之上叠加一个随时间平滑增长的“小数预判”，
// 让血/蓝条肉眼可见地持续回升，真实值在任意接口返回时校正（不额外打接口）。
// 下方为后端不可达时的兜底默认，正常情况下会被 setRecoveryRates 覆盖。
const naturalHpRatePerHour = ref(0.2)
const naturalMpRatePerHour = ref(0.15)
const REGEN_TICK_MS = 250
const hpLead = ref(0)
const mpLead = ref(0)

const setRecoveryRates = (hpRatePerHour: number, mpRatePerHour: number) => {
  if (Number.isFinite(hpRatePerHour) && hpRatePerHour > 0) naturalHpRatePerHour.value = hpRatePerHour
  if (Number.isFinite(mpRatePerHour) && mpRatePerHour > 0) naturalMpRatePerHour.value = mpRatePerHour
}

// 真实档案一旦更新（恢复结算 / 受伤 / 消耗），清零预判，以服务端值为准。
watch(player, () => {
  hpLead.value = 0
  mpLead.value = 0
})

const advanceLead = () => {
  const p = player.value
  if (!p || p.cultivationStatus === 'CULTIVATING') return
  if (p.maxHp > 0 && p.hp + hpLead.value < p.maxHp) {
    hpLead.value += (p.maxHp * naturalHpRatePerHour.value / 3600) * (REGEN_TICK_MS / 1000)
  }
  if (p.maxMp > 0 && p.mp + mpLead.value < p.maxMp) {
    mpLead.value += (p.maxMp * naturalMpRatePerHour.value / 3600) * (REGEN_TICK_MS / 1000)
  }
}

if (typeof window !== 'undefined') {
  window.setInterval(advanceLead, REGEN_TICK_MS)
}

// 平滑显示值：服务端权威值 + 预判，封顶到上限。
const breathHp = computed(() => {
  const p = player.value
  if (!p) return 0
  return p.cultivationStatus !== 'CULTIVATING' ? Math.min(p.maxHp, p.hp + hpLead.value) : p.hp
})
const breathMp = computed(() => {
  const p = player.value
  if (!p) return 0
  return p.cultivationStatus !== 'CULTIVATING' ? Math.min(p.maxMp, p.mp + mpLead.value) : p.mp
})

const setPlayer = (nextPlayer: PlayerProfile | null) => {
  player.value = nextPlayer
}

const setTodayGoals = (nextGoals: TodayGoals | null) => {
  todayGoals.value = nextGoals
}

const setRecentRewards = (nextRewards: RewardRecord[]) => {
  recentRewards.value = nextRewards
}

const clearPlayer = () => {
  player.value = null
  todayGoals.value = null
  recentRewards.value = []
}

const refreshPlayer = async (force = false): Promise<PlayerProfile> => {
  if (!force && player.value) {
    return player.value
  }
  if (inflight) {
    return inflight
  }
  loading.value = true
  inflight = api.me()
    .then((profile) => {
      player.value = profile
      return profile
    })
    .catch((error) => {
      player.value = null
      throw error
    })
    .finally(() => {
      loading.value = false
      inflight = null
    })
  return inflight
}

const refreshTodayGoals = async (force = false): Promise<TodayGoals> => {
  if (!force && todayGoals.value) {
    return todayGoals.value
  }
  if (goalsInflight) {
    return goalsInflight
  }
  goalsLoading.value = true
  goalsInflight = api.todayGoals()
    .then((goals) => {
      todayGoals.value = goals
      return goals
    })
    .finally(() => {
      goalsLoading.value = false
      goalsInflight = null
    })
  return goalsInflight
}

const refreshRecentRewards = async (force = false): Promise<RewardRecord[]> => {
  if (!force && recentRewards.value.length > 0) {
    return recentRewards.value
  }
  if (rewardsInflight) {
    return rewardsInflight
  }
  rewardsLoading.value = true
  rewardsInflight = api.recentRewards()
    .then((rewards) => {
      recentRewards.value = rewards
      return rewards
    })
    .finally(() => {
      rewardsLoading.value = false
      rewardsInflight = null
    })
  return rewardsInflight
}

/**
 * Module-scoped singleton store.
 *
 * Keep the returned refs intact when consuming this store. Do not destructure
 * and unwrap values into local constants, otherwise updates after login/logout
 * can stop flowing through the component tree.
 */
export const usePlayerStore = () => ({
  player,
  todayGoals,
  recentRewards,
  breathHp,
  breathMp,
  readonlyPlayer: readonly(player),
  readonlyTodayGoals: readonly(todayGoals),
  readonlyRecentRewards: readonly(recentRewards),
  loading: readonly(loading),
  goalsLoading: readonly(goalsLoading),
  rewardsLoading: readonly(rewardsLoading),
  setPlayer,
  setTodayGoals,
  setRecentRewards,
  setRecoveryRates,
  clearPlayer,
  refreshPlayer,
  refreshTodayGoals,
  refreshRecentRewards
})
