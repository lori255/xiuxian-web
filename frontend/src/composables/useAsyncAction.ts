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

  const run = async (...args: Args): Promise<Result | undefined> => {
    loading.value = true
    error.value = ''
    try {
      return await task(...args)
    } catch (err) {
      error.value = err instanceof Error ? err.message : (options.errorFallback ?? '操作失败')
      return undefined
    } finally {
      loading.value = false
    }
  }

  return { loading, error, run }
}
