<template>
  <section class="reading editor">
    <div class="reading__tools">
      <router-link to="/essays" class="text-link">← 全部随笔</router-link>
      <button v-if="unlocked" class="text-link" @click="lock">退出作者模式</button>
    </div>
    <header class="reading__head">
      <p class="kicker">WRITING　/　空白流汀</p>
      <h1>{{ id ? '编辑随笔' : '写随笔' }}</h1>
    </header>
    <p v-if="!secure" class="notice">请使用 HTTPS 打开博客后再输入作者密钥。</p>
    <form v-else-if="!unlocked" class="stationery unlock" @submit.prevent="login">
      <label>作者密钥<input type="password" v-model="token" required autocomplete="current-password" placeholder="仅博主可发布和管理内容"></label>
      <button class="button" :disabled="busy">打开手帐 →</button>
    </form>
    <form v-else-if="ready" class="stationery" @submit.prevent="publish">
      <input class="editor__title" v-model="title" :readonly="busy" placeholder="给这篇随笔起个名字" aria-label="标题" maxlength="100" required>
      <textarea class="ruled" v-model="body" :readonly="busy" rows="12" aria-label="正文" placeholder="今天想写点什么？" maxlength="30000" required></textarea>
      <div class="letter__bottom">
        <small>{{ body.length }} / 30000　{{ saved }}</small>
        <button class="button" :disabled="busy || !title.trim() || !body.trim()">{{ busy ? '保存中…' : id ? '保存修改' : '发布随笔' }}</button>
      </div>
    </form>
    <p v-else-if="!error" role="status">正在打开手帐…</p>
    <p v-if="error" class="notice" role="alert">{{ error }} <button v-if="!ready && unlocked" class="text-link" @click="prepare">重试</button></p>
  </section>
</template>
<script setup>
import { ref, watch, inject } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { api, unlocked, unlock, lock } from '../composables/useJournal.js'
const id = useRoute().params.id
const router = useRouter()
const secure = window.isSecureContext
const toast = inject('showToast')
const token = ref('')
const error = ref('')
const busy = ref(false)
const ready = ref(false)
const title = ref('')
const body = ref('')
const saved = ref('')
const draft = 'journal-draft-' + (id || 'new')

async function login() {
  busy.value = true
  error.value = ''
  try {
    await unlock(token.value.trim())
    token.value = ''
    if (!ready.value) await prepare()
  } catch (e) {
    error.value = e.message
  } finally {
    busy.value = false
  }
}

async function prepare() {
  error.value = ''
  try {
    const original = id ? await api('/essays/' + id) : { title: '', body: '' }
    let copy
    try { copy = JSON.parse(localStorage.getItem(draft)) } catch { /* Storage unavailable. */ }
    const source = copy && confirm('发现这台设备上未发布的草稿，要恢复吗？') ? copy : original
    title.value = source.title
    body.value = source.body
    ready.value = true
  } catch (e) {
    error.value = e.message
  }
}
if (unlocked.value) prepare()

watch([title, body], () => {
  if (!ready.value) return
  try {
    localStorage.setItem(draft, JSON.stringify({ title: title.value, body: body.value }))
    saved.value = '草稿已存到本机'
  } catch {
    saved.value = '本机无法保存草稿'
  }
}, { flush: 'sync' })

async function publish() {
  if (busy.value) return
  busy.value = true
  error.value = ''
  try {
    const result = await api('/admin/essays' + (id ? '/' + id : ''), id ? 'PUT' : 'POST',
      { title: title.value.trim(), body: body.value.trim() })
    try { localStorage.removeItem(draft) } catch { /* Storage unavailable. */ }
    toast(id ? '修改已保存' : '随笔已发布')
    router.replace('/essays/' + (id || result.id))
  } catch (e) {
    error.value = e.message
  } finally {
    busy.value = false
  }
}
</script>
