<template>
  <section id="explore" class="section" aria-labelledby="explore-title">
    <div class="section__inner">
      <div class="explore__header">
        <div><p class="section__label">03　/　PLAYROOM</p><h2 id="explore-title" class="section__title">随便逛逛</h2></div>
        <div class="explore__switch" role="group" aria-label="选择逛逛方式">
          <button v-for="choice in choices" :key="choice.id" :aria-pressed="panel === choice.id" @click="panel = choice.id">
            {{ choice.label }}<span v-if="choice.id === 'pocket'"> · {{ savedMoments.length + savedGallery.length }}</span>
          </button>
        </div>
      </div>
      <MomentDeck :key="moments.map(m => m.id).join()" v-if="panel === 'deck'" />
      <DesktopHunt v-if="visitedDesk" v-show="panel === 'desk'" />
      <div v-if="panel === 'pocket'" class="pocket-view">
        <p v-if="!savedMoments.length && !savedGallery.length" class="empty-state">
          口袋还是空的。遇到喜欢的动态或作品，点「收进口袋」就能在这里重看。
        </p>
        <template v-else>
          <p class="pocket-hint">收藏保存在当前浏览器中。</p>
          <template v-if="savedMoments.length">
            <h3>生活碎片</h3>
            <MomentList :moments="savedMoments" />
          </template>
          <template v-if="savedGallery.length">
            <h3>作品集</h3>
            <GalleryGrid :items="savedGallery" />
          </template>
        </template>
      </div>
    </div>
  </section>
</template>
<script setup>
import { computed, ref, watch } from 'vue'
import MomentDeck from './MomentDeck.vue'
import DesktopHunt from './DesktopHunt.vue'
import MomentList from './MomentList.vue'
import GalleryGrid from './GalleryGrid.vue'
import { moments } from '../composables/useMoments.js'
import gallery from '../data/gallery.json'
import { pocket } from '../composables/usePocket.js'

const panel = ref('deck')
const choices = [
  { id: 'deck', label: '抽张拍立得' },
  { id: 'desk', label: '桌面寻物' },
  { id: 'pocket', label: '我的口袋' }
]
const visitedDesk = ref(false)
watch(panel, value => { if (value === 'desk') visitedDesk.value = true })
const savedMoments = computed(() => moments.value.filter(item => pocket.value.has('moment:' + item.id)))
const savedGallery = computed(() => gallery.filter(item => pocket.value.has('gallery:' + item.id)))
</script>
<style scoped>
.explore__header { display: flex; align-items: center; justify-content: space-between; gap: 16px; flex-wrap: wrap; margin-bottom: 24px; }
.explore__switch { display: flex; flex-wrap: wrap; gap: 4px; }
.explore__switch button { font-size: 13px; padding: 9px 12px; border-bottom: 2px solid transparent; color: var(--color-text-secondary); }
.explore__switch button[aria-pressed=true] { color: var(--color-primary); border-color: currentColor; }
.pocket-hint { color: var(--color-text-secondary); font-size: 13px; }
.pocket-view h3 { margin: 18px 0 12px; }
</style>
