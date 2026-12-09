import { onMounted, ref, shallowRef } from 'vue'
import { api, query, errorText } from '@/config/axios/request'
import { type Page } from '@/types/page'
/** 每次搜索生成独立序号，避免慢请求覆盖新筛选条件。 */
export function usePaged<T>(
  path: string,
  filters: () => Record<string, unknown> = () => ({}),
  immediate = true,
) {
  const rows = shallowRef<T[]>([]),
    total = ref(0),
    page = ref(1),
    size = ref(10),
    keyword = ref(''),
    loading = ref(false),
    error = ref('')
  let sequence = 0
  async function load() {
    const seq = ++sequence
    loading.value = true
    error.value = ''
    try {
      const data = await api<Page<T>>(
        query(path, {
          page: page.value,
          size: size.value,
          keyword: keyword.value.trim(),
          ...filters(),
        }),
      )
      if (seq === sequence) {
        rows.value = data.list
        total.value = data.total
      }
    } catch (e) {
      if (seq === sequence) {
        rows.value = []
        total.value = 0
        error.value = errorText(e)
      }
    } finally {
      if (seq === sequence) loading.value = false
    }
  }
  function changePage(next: number) {
    page.value = next
    void load()
  }
  function search() {
    changePage(1)
  }
  if (immediate) onMounted(load)
  return { rows, total, page, size, keyword, loading, error, load, search, changePage }
}
