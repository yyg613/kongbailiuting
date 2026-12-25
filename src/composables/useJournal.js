import { ref } from 'vue'

// GitHub Pages hosts a read-only mirror with no API.
export const staticMirror = location.hostname.endsWith('.github.io')

// Keep the author credential only in this tab's memory.
let key = ''
export const unlocked = ref(false)
export function lock() {
  key = ''
  unlocked.value = false
}

export async function unlock(input) {
  await api('/admin/check', 'GET', null, input)
  key = input
  unlocked.value = true
}

export async function api(path, method = 'GET', data, token = key) {
  const headers = {}
  const upload = data instanceof Blob
  if (data) headers['Content-Type'] = upload ? data.type : 'application/json'
  if (path.startsWith('/admin/')) headers.Authorization = 'Bearer ' + token
  let res
  try {
    res = await fetch('/api' + path, {
      method, headers, body: upload ? data : JSON.stringify(data ?? undefined),
      signal: AbortSignal.timeout(upload ? 30000 : 12000), redirect: 'error',
      cache: path === '/background' ? 'default' : 'no-store'
    })
  } catch {
    throw new Error('连接中断，请检查网络后重试。')
  }
  if (res.status === 204) return
  if (res.status === 401) lock()
  const messages = {
    400: upload ? '图片格式有误，请重选图片。' : '请检查填写的内容和邮箱格式。',
    401: '作者密钥无效或尚未配置。',
    404: '没有找到这条记录。',
    413: upload ? '图片过大，请换一张小一些的图片。' : '内容太长，请缩短后再试。',
    429: '发送得有点快，稍等片刻再试。'
  }
  if (!res.ok) {
    const error = new Error(messages[res.status] || '服务暂时连不上，请稍后再试。')
    if (res.status === 429) error.retryAfter = Number(res.headers.get('Retry-After')) || 1
    throw error
  }
  if (path === '/background' && res.headers.get('content-type') === 'image/jpeg') return res
  if (!res.headers.get('content-type')?.includes('application/json')) {
    throw new Error('服务暂时连不上，请稍后再试。')
  }
  return res.json()
}

export function usePages(path) {
  const items = ref([])
  const more = ref(false)
  const loading = ref(false)
  const error = ref('')
  async function load() {
    if (loading.value) return
    loading.value = true
    error.value = ''
    const before = items.value.at(-1)?.id
    const suffix = before ? (path.includes('?') ? '&' : '?') + 'before=' + before : ''
    try {
      const page = await api(path + suffix)
      items.value.push(...page.items)
      more.value = page.more
    } catch (e) {
      error.value = e.message
    } finally {
      loading.value = false
    }
  }
  return { items, more, error, loading, load }
}

export function dateOf(time) {
  return new Date(time).toLocaleDateString('sv-SE', { timeZone: 'Asia/Shanghai' }).replaceAll('-', '.')
}
