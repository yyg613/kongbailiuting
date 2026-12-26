import { computed, ref } from 'vue'
import archive from '../data/moments.json'
import { api, staticMirror } from './useJournal.js'

export const posts = ref([])
export const loadError = ref('')
export const moments = computed(() => [...posts.value, ...archive].sort((a,b) =>
  Number(!!b.pinned) - Number(!!a.pinned) || b.date.localeCompare(a.date)))
let generation = 0
export async function refresh() {
  if (staticMirror) return
  const version = ++generation
  try {
    const rows = await api('/moments')
    if (version !== generation) return
    posts.value = rows.map(row => ({ ...row, postId: row.id, id: 'post-' + row.id }))
    loadError.value = ''
  } catch {
    if (version === generation) loadError.value = '新动态暂时未能加载。'
  }
}
