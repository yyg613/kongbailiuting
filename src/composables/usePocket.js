import { ref } from 'vue'
import { readStorage, writeStorage } from '../utils/storage.js'

const storageKey = 'kongbailiuting-pocket-v1'

function readPocket() {
  try {
    const saved = JSON.parse(readStorage(storageKey, '[]'))
    return new Set(Array.isArray(saved) ? saved.filter(key => typeof key === 'string') : [])
  } catch {
    return new Set()
  }
}

export const pocket = ref(readPocket())

export function togglePocket(key) {
  if (pocket.value.has(key)) pocket.value.delete(key)
  else pocket.value.add(key)
  writeStorage(storageKey, JSON.stringify([...pocket.value]))
}
