<template>
  <div class="gallery__grid">
    <article v-for="item in items" :key="item.id" class="gallery__entry">
      <button class="gallery__item" :aria-label="`查看作品：${item.title}`" @click="openLightbox(item.image, item.title)">
        <span class="gallery__image-wrap"><ContentImage class="gallery__image" :src="item.image" :alt="item.title" /></span>
        <span class="gallery__overlay">
          <span class="gallery__item-title">{{ item.title }}</span>
          <span class="gallery__item-desc">{{ item.desc }}</span>
        </span>
      </button>
      <PocketButton :item-key="'gallery:' + item.id" />
    </article>
  </div>
</template>

<script setup>
import { inject } from 'vue'
import ContentImage from './ContentImage.vue'
import PocketButton from './PocketButton.vue'
defineProps({ items: { type: Array, required: true } })
const openLightbox = inject('openLightbox')
</script>

<style scoped>
.gallery__entry { min-width: 0; }
.gallery__item, .gallery__image-wrap, .gallery__overlay { display: block; width: 100%; }
</style>
