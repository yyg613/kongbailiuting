<template>
  <button class="pocket-button" type="button" :aria-pressed="saved" aria-label="口袋收藏" @click="togglePocket(itemKey)">
    <svg aria-hidden="true" viewBox="0 0 20 20" width="14" height="14" stroke="currentColor" stroke-width="1.5" :fill="saved ? 'currentColor' : 'none'"><path d="M5 3h10v14l-5-3-5 3z"/></svg>
    {{ saved ? '已收进口袋' : '收进口袋' }}
  </button>
</template>
<script setup>
import { computed } from 'vue'
import { pocket, togglePocket } from '../composables/usePocket.js'
const props = defineProps({ itemKey: { type: String, required: true } })
const saved = computed(() => pocket.value.has(props.itemKey))
</script>
<style scoped>
.pocket-button { display: inline-flex; align-items: center; justify-content: center; gap: 5px; min-height: 36px; color: var(--color-text-secondary); font-size: 12px; white-space: nowrap; }
.pocket-button[aria-pressed="true"], .pocket-button:hover { color: var(--color-primary); }
</style>
