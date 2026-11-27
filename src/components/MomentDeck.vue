<template>
  <div v-if="card" class="deck">
    <button class="print" :aria-label="flipped ? '翻回正面' : '翻看卡片背面的原文'" :aria-pressed="flipped" @click="flipped = !flipped">
      <span v-if="flipped" class="print__back">{{ card.content }}</span>
      <ContentImage v-else-if="photo" :key="photo" class="print__photo" :src="photo" :alt="card.date + ' 的生活照片'" />
      <span v-else class="print__back">手写的一页</span>
      <span class="print__caption"><time :datetime="card.date">{{ card.date }}</time><span>{{ flipped ? '看正面 ↶' : '翻到背面 ↷' }}</span></span>
    </button>
    <div class="deck__tools">
      <p class="deck__counter" role="status">第 {{ position + 1 }} 张 / 共 {{ order.length }} 张</p>
      <h3>生活拍立得</h3>
      <p>点照片读背面的原文。这叠翻完之前，每次都会遇见不同的日子。</p>
      <button class="button" @click="draw">{{ position + 1 === order.length ? '重新洗牌' : '再抽一张' }} ↻</button>
      <PocketButton :item-key="'moment:' + card.id" />
    </div>
  </div>
  <p v-else>还没有可翻阅的生活碎片。</p>
</template>

<script setup>
import { computed, ref } from 'vue'
import moments from '../data/moments.json'
import ContentImage from './ContentImage.vue'
import PocketButton from './PocketButton.vue'

const ids = moments.map(item => item.id)
const storageKey = 'kongbailiuting-photo-deck'
function shuffle() {
  const shuffled = [...ids]
  for (let i = shuffled.length - 1; i > 0; i--) {
    const j = Math.floor(Math.random() * (i + 1))
    ;[shuffled[i], shuffled[j]] = [shuffled[j], shuffled[i]]
  }
  return shuffled
}
function restore() {
  try {
    const saved = JSON.parse(sessionStorage.getItem(storageKey))
    if (Array.isArray(saved?.order) && saved.order.length === ids.length &&
        new Set(saved.order).size === ids.length && saved.order.every(id => ids.includes(id)) &&
        Number.isInteger(saved.position) && saved.position >= 0 && saved.position < ids.length) return saved
  } catch { /* Session storage is optional. */ }
  return { order: shuffle(), position: 0 }
}
const initial = restore()
const order = ref(initial.order)
const position = ref(initial.position)
const flipped = ref(false)
const card = computed(() => moments.find(item => item.id === order.value[position.value]))
const photo = computed(() => card.value?.id === 13 ? import.meta.env.BASE_URL + 'images/desk.webp' : card.value?.images?.[0])
function persist() {
  try { sessionStorage.setItem(storageKey, JSON.stringify({ order: order.value, position: position.value })) } catch { /* In-memory deck. */ }
}
persist()
function draw() {
  if (position.value === order.value.length - 1) {
    const previous = card.value.id
    const next = shuffle()
    if (next.length > 1 && next[0] === previous) next.push(next.shift())
    order.value = next
    position.value = 0
  } else position.value++
  flipped.value = false
  persist()
}
</script>

<style scoped>
.deck { display: grid; grid-template-columns: minmax(0, 1.2fr) minmax(0, 1fr); align-items: center; gap: clamp(24px, 5vw, 66px); padding: clamp(22px, 4vw, 46px); border: 1px solid var(--color-border); border-radius: 10px; background: var(--color-soft); }
.print { width: 100%; min-width: 0; padding: 12px 12px 0; background: var(--color-surface); border: 1px solid var(--color-border); box-shadow: 2px 7px 17px var(--color-shadow); transform: rotate(-2deg); text-align: left; }
.print__back, .print__photo { display: grid; width: 100%; aspect-ratio: 1.65; object-fit: cover; }
.print__back { place-content: center; padding: 12px; background: var(--color-bg); font: 16px/1.9 var(--font-display); overflow-wrap: anywhere; }
.print__caption { display: flex; justify-content: space-between; align-items: center; padding: 12px 2px; font-size: 12px; color: var(--color-text-secondary); }
.deck__counter { color: var(--color-primary); font-size: 12px; font-variant-numeric: tabular-nums; }
.deck__tools h3 { margin: 8px 0; font: 500 28px var(--font-display); }
.deck__tools > p:not(.deck__counter) { margin-bottom: 20px; color: var(--color-text-secondary); }
.deck__tools .button { margin-right: 12px; }
@media (max-width: 680px) { .deck { grid-template-columns: 1fr; } }
</style>
