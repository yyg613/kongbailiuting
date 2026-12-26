<template>
  <a class="skip-link" href="#main-content">跳到主要内容</a>
  <BackgroundPanel ref="background" />
  <AppNav :on-cover="onCover" @background="background.open()" />
  <main id="main-content" tabindex="-1">
    <section v-if="staticMirror && (route.path.startsWith('/essays') || route.name === 'studio')" class="reading">
      <h1>{{ route.meta.title }}</h1>
      <a class="button" :href="'https://hytrix.top/#' + route.path">前往主站 ↗</a>
    </section>
    <router-view v-else :key="route.path" />
  </main>
  <AppFooter />
  <MusicPlayer :on-cover="onCover" />
  <Teleport to="body">
    <div v-if="lightboxOpen" class="lightbox lightbox--open" role="dialog" aria-modal="true" aria-label="图片预览" @click.self="closeLightbox">
      <button class="lightbox__close" @click="closeLightbox" aria-label="关闭预览">×</button>
      <img class="lightbox__image" :src="lightboxSrc" :alt="lightboxAlt" referrerpolicy="no-referrer">
      <p class="lightbox__caption">{{ lightboxAlt }}</p>
    </div>
    <div class="toast" :class="{ 'toast--show': toastVisible }" role="status">{{ toastMessage }}</div>
  </Teleport>
  <button v-show="showBackToTop" class="back-to-top" aria-label="回到顶部" @click="scrollToTop">↑</button>
</template>
<script setup>
import { useRoute } from 'vue-router'
import { computed, ref, onMounted, onUnmounted, provide } from 'vue'
import { useLightbox } from './composables/useLightbox.js'
import { useToast } from './composables/useToast.js'
import { useTheme } from './composables/useTheme.js'
import { staticMirror } from './composables/useJournal.js'
import AppNav from './components/AppNav.vue'
import BackgroundPanel from './components/BackgroundPanel.vue'
import AppFooter from './components/AppFooter.vue'
import MusicPlayer from './components/MusicPlayer.vue'
useTheme().initTheme()
const { lightboxOpen, lightboxSrc, lightboxAlt, openLightbox, closeLightbox, handleKeydown } = useLightbox()
const { toastMessage, toastVisible, showToast } = useToast()
provide('openLightbox', openLightbox)
provide('showToast', showToast)
const route = useRoute()
const background = ref(null)
const atTop = ref(window.scrollY < 32)
const onCover = computed(() => route.name === 'home' && atTop.value)
const showBackToTop = ref(false)
function scrollToTop() { window.scrollTo({ top: 0, behavior: matchMedia('(prefers-reduced-motion: reduce)').matches ? 'instant' : 'smooth' }) }
function onScroll() {
  atTop.value = window.scrollY < 32
  showBackToTop.value = window.scrollY > Math.max(500, window.innerHeight * .8)
}
onMounted(() => {
  onScroll()
  window.addEventListener('scroll', onScroll, { passive: true })
  document.addEventListener('keydown', handleKeydown)
})
onUnmounted(() => {
  window.removeEventListener('scroll', onScroll)
  document.removeEventListener('keydown', handleKeydown)
})
</script>
