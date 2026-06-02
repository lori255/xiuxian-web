import { readonly, ref } from 'vue'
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
  readonlyPlayer: readonly(player),
  readonlyTodayGoals: readonly(todayGoals),
  readonlyRecentRewards: readonly(recentRewards),
  loading: readonly(loading),
  goalsLoading: readonly(goalsLoading),
  rewardsLoading: readonly(rewardsLoading),
  setPlayer,
  setTodayGoals,
  setRecentRewards,
  clearPlayer,
  refreshPlayer,
  refreshTodayGoals,
  refreshRecentRewards
})
