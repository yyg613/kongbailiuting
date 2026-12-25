<template>
  <section class="reading">
    <div class="reading__tools">
      <router-link to="/essays" class="text-link">← 全部随笔</router-link>
      <template v-if="unlocked && essay">
        <router-link :to="'/essays/write/' + essay.id" class="text-link">编辑</router-link>
        <button class="text-link" @click="remove">删除随笔</button>
        <button class="text-link" @click="lock">退出作者模式</button>
      </template>
    </div>
    <p v-if="error" role="alert">{{ error }} <button class="text-link" @click="read">重新加载</button></p>
    <template v-else-if="essay">
      <article class="prose">
        <header class="reading__head">
          <p class="kicker">{{ dateOf(essay.createdAt) }}　/　空白流汀</p>
          <h1>{{ essay.title }}</h1>
        </header>
        <p>{{ essay.body }}</p>
      </article>
      <GuestbookComments :essay-id="essay.id" />
    </template>
    <p v-else role="status">正在打开随笔…</p>
  </section>
</template>
<script setup>
import { ref, inject } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { api, dateOf, unlocked, lock } from '../composables/useJournal.js'
import GuestbookComments from '../components/GuestbookComments.vue'
const id = useRoute().params.id
const router = useRouter()
const toast = inject('showToast')
const essay = ref(null)
const error = ref('')
async function read() {
  error.value = ''
  try {
    essay.value = await api('/essays/' + id)
    if (router.currentRoute.value.name === 'essay' && router.currentRoute.value.params.id === id) {
      document.title = essay.value.title + ' · 空白流汀'
    }
  } catch (e) {
    error.value = e.message
  }
}
read()
async function remove() {
  if (!confirm('确定永久删除这篇随笔和它的全部评论吗？')) return
  try {
    await api('/admin/essays/' + id, 'DELETE')
    router.replace('/essays')
  } catch (e) {
    toast(e.message)
  }
}
</script>
