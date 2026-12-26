<template>
  <article ref="cardRef" class="moment-card reveal" :class="{ expanded: show }" :aria-label="`${moment.date}的动态`">
    <div class="moment-card__body">
      <time class="moment-card__date" :datetime="moment.date">{{ moment.pinned ? "置顶 · " : "" }}{{ formatDate(moment.date) }}</time>
      <p class="moment-card__content">{{ moment.content }}</p>

      <div v-if="moment.images && moment.images.length > 0" class="moment-card__images" :class="{ nine: moment.images.length > 2 }">
        <div v-for="(img, index) in moment.images" :key="index" class="moment-card__image-wrap" role="button" tabindex="0" :aria-label="`查看大图 ${index + 1}`" @click="openImage(img, moment.content)" @keydown.enter.prevent="openImage(img, moment.content)" @keydown.space.prevent="openImage(img, moment.content)">
          <ContentImage class="moment-card__image" :src="img" :alt="moment.content" />
        </div>
      </div>

      <p v-if="moment.tags" class="moment-tags">{{ moment.tags }}</p>
      <div class="moment-card__footer">
        <PocketButton :item-key="'moment:' + moment.id" />
        <span v-if="moment.location" class="moment-card__location">
          <svg aria-hidden="true" width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M20 10c0 4.993-5.539 10.193-7.399 11.799a1 1 0 0 1-1.202 0C9.539 20.193 4 14.993 4 10a8 8 0 0 1 16 0"/><circle cx="12" cy="10" r="3"/></svg>
          {{ moment.location }}
        </span>
        <button v-if="moment.postId" class="text-link" :aria-expanded="show" @click="show = !show">{{ show ? '收起' : '评论' }}</button>
        <button class="moment-card__action moment-card__like-btn" :class="{ liked: liked }" :aria-pressed="liked" :aria-label="liked ? '取消喜欢（仅保存在本机）' : '喜欢（仅保存在本机）'" title="喜欢状态仅保存在本机" @click="toggleLike">
          <svg viewBox="0 0 24 24" :fill="liked ? 'var(--color-coral)' : 'none'" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M20.84 4.61a5.5 5.5 0 0 0-7.78 0L12 5.67l-1.06-1.06a5.5 5.5 0 0 0-7.78 7.78l1.06 1.06L12 21.23l7.78-7.78 1.06-1.06a5.5 5.5 0 0 0 0-7.78z"/></svg>
          <span class="like-count">{{ displayLikes }}</span>
        </button>
      </div>
    </div>
    <GuestbookComments v-if="show" :moment-id="moment.postId" />
  </article>
</template>

<script setup>
import GuestbookComments from './GuestbookComments.vue'
const show = ref(false)
import { ref, computed, inject, onMounted } from 'vue'
import { useReveal } from '../composables/useReveal.js'
import ContentImage from './ContentImage.vue'
import PocketButton from './PocketButton.vue'
import { readStorage, writeStorage } from '../utils/storage.js'

const props = defineProps({
  moment: { type: Object, required: true }
})

const openLightbox = inject('openLightbox')

const cardRef = ref(null)
const { registerReveal } = useReveal()

const likeKey = `kongbailiuting-like-${props.moment.id}`
const liked = ref(readStorage(likeKey) === 'true')
const currentLikeCount = computed(() => parseLikeValue(props.moment.likes) + (liked.value ? 1 : 0))

function parseLikeValue(val) {
  if (typeof val === 'number') return val
  const match = String(val).match(/^(\d+)(\D*)$/)
  return match ? parseInt(match[1], 10) : 0
}

const displayLikes = computed(() => {
  const val = props.moment.likes
  if (typeof val === 'string' && /[^\d]/.test(val)) {
    const match = val.match(/^(\d+)(.*)$/)
    return match ? val + (liked.value ? ' +1' : '') : currentLikeCount.value
  }
  return currentLikeCount.value
})

function toggleLike() {
  liked.value = !liked.value
  writeStorage(likeKey, String(liked.value))
}

function openImage(src, alt) {
  if (openLightbox) {
    openLightbox(src, alt)
  }
}

function formatDate(dateStr) {
  return dateStr.replace(/-/g, '.')
}

onMounted(() => {
  registerReveal(cardRef.value)
})
</script>
