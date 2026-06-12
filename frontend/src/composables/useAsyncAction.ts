import { ref } from 'vue'

/**
 * 把"加载中 + 错误信息 + try/catch/finally"这套样板收敛到一处。
 * 视图只需在 task 里做真正的取数/赋值，调用 run(...) 即可。
 *
 * const { loading, error, run } = useAsyncAction(
 *   (type: string) => api.ranking(type).then(r => { ranking.value = r }),
 *   { errorFallback: '排行榜加载失败' }
 * )
 */
export function useAsyncAction<Args extends unknown[], Result>(
  task: (...args: Args) => Promise<Result>,
  options: { errorFallback?: string } = {}
) {
  const loading = ref(false)
  const error = ref('')
  let latestRunId = 0

  const run = async (...args: Args): Promise<Result | undefined> => {
    const runId = latestRunId + 1
    latestRunId = runId
    loading.value = true
    error.value = ''
    try {
      const result = await task(...args)
      return runId === latestRunId ? result : undefined
    } catch (err) {
      if (runId === latestRunId) {
        error.value = err instanceof Error ? err.message : (options.errorFallback ?? '操作失败')
      }
      return undefined
    } finally {
      if (runId === latestRunId) {
        loading.value = false
      }
    }
  }

  return { loading, error, run }
}
