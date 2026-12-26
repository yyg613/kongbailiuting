<template>
  <div ref="thread" class="thread" :class="{ 'thread--board': !threadId }">
    <div class="letter">
      <img v-if="!threadId" class="letter__photo" :src="base + 'images/post.webp'" loading="lazy" width="1122" height="1402" alt="三花猫守着海边的红色邮筒">
      <form class="stationery" @submit.prevent="send">
        <div class="letter__top">
          <h3>{{ threadId ? '写下评论' : '寄一张明信片' }}</h3>
          <svg class="postmark" viewBox="0 0 110 56" aria-hidden="true" fill="none" stroke="currentColor">
            <circle cx="78" cy="28" r="26"/><circle cx="78" cy="28" r="22"/>
            <circle cx="78" cy="25" r="9" fill="currentColor"/>
            <path d="M0 27q9-6 18 0t18 0t18 0t18 0t18 0M0 32q9-6 18 0t18 0t18 0t18 0t18 0M0 37q9-6 18 0t18 0t18 0t18 0t18 0"/>
          </svg>
        </div>
        <div class="letter__fields">
          <label>昵称<input v-model="nickname" placeholder="怎么称呼你？" autocomplete="nickname" required maxlength="32"></label>
          <label>邮箱<input v-model="email" type="email" autocomplete="email" placeholder="you@example.com" required maxlength="254"></label>
        </div>
        <label class="sr-only" :for="'body-' + (threadId || 'board')">{{ threadId ? '评论' : '留言' }}</label>
        <textarea :id="'body-' + (threadId || 'board')" v-model="body" :readonly="sending" class="ruled" maxlength="1000" required rows="4"
          :placeholder="threadId ? '读完这篇，想说点什么？' : '你那边的天空，今天是什么颜色？'"></textarea>
        <div class="letter__bottom">
          <small>昵称和内容会公开。邮箱仅供博主联系，不公开。<br>{{ body.length }} / 1000</small>
          <button class="button" :disabled="sending || loading || cooldown > 0">{{ cooldown ? cooldown + ' 秒后重试' : sending ? '投递中…' : threadId ? '发表评论' : '寄出明信片' }}
            <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linejoin="round" aria-hidden="true"><path d="M2 10 22 2l-8 20-3-9-9-3Zm9 3L22 2"/></svg>
          </button>
        </div>
        <p v-if="warning" class="notice" role="alert">{{ warning }}</p>
      </form>
    </div>
    <div class="thread__heading">
      <h3>{{ threadId ? '最新评论' : '最近来信' }}</h3>
      <a v-if="!threadId" class="text-link" href="https://github.com/yyg613/kongbailiuting/issues" target="_blank" rel="noopener noreferrer">往期 GitHub 留言 ↗</a>
    </div>
    <article v-for="item in items" :key="item.id" class="reply">
      <span class="reply__avatar" aria-hidden="true">{{ Array.from(item.nickname)[0] }}</span>
      <div><strong>{{ item.nickname }}</strong><time>{{ dateOf(item.createdAt) }}</time>
        <button v-if="unlocked" class="text-link" @click="remove(item)">删除</button>
        <p>{{ item.body }}</p>
      </div>
    </article>
    <div class="thread__status" role="status">
      <span v-if="loading">正在收信…</span>
      <span v-else-if="error">{{ error }} <button class="text-link" @click="load">重试</button></span>
      <button v-else-if="more" class="text-link" @click="load">翻看更早的{{ threadId ? '评论' : '来信' }} ↓</button>
      <span v-else-if="!items.length">{{ threadId ? '还没有评论，来坐个沙发吧。' : '邮筒还空着，等第一封来信。' }}</span>
    </div>
  </div>
</template>
<script setup>
import { inject, ref, onMounted, onUnmounted } from 'vue'
import { api, dateOf, usePages, unlocked } from '../composables/useJournal.js'
const props = defineProps({ essayId: Number, momentId: Number })
const threadId = props.essayId || props.momentId
const base = import.meta.env.BASE_URL
const toast = inject('showToast')
const thread = ref(null)
const nickname = ref('')
const email = ref('')
const body = ref('')
const warning = ref('')
const sending = ref(false)
const cooldown = ref(0)
let timer
const { items, loading, more, error, load } = usePages('/comments' + (props.essayId ? '?essayId=' + props.essayId : props.momentId ? '?momentId=' + props.momentId : ''))
let observer
onMounted(() => {
  observer = new IntersectionObserver(entries => {
    if (entries.some(entry => entry.isIntersecting)) {
      observer.disconnect()
      load()
    }
  }, { rootMargin: '400px' })
  observer.observe(thread.value)
})
onUnmounted(() => { observer?.disconnect(); clearInterval(timer) })

async function send() {
  if (sending.value || loading.value || cooldown.value) return
  warning.value = ''
  if (!nickname.value.trim() || !body.value.trim() || !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email.value.trim())) {
    warning.value = '请填写昵称、有效邮箱和正文。'
    return
  }
  sending.value = true
  try {
    const item = await api('/comments', 'POST', {
      nickname: nickname.value.trim(), email: email.value.trim(), body: body.value.trim(), essayId: props.essayId, momentId: props.momentId
    })
    if (error.value && !items.value.length) await load()
    if (!items.value.some(row => row.id === item.id)) items.value.unshift(item)
    body.value = ''
    toast(threadId ? '评论已发布' : '明信片已寄出')
  } catch (e) {
    warning.value = e.message
    if (e.retryAfter) {
      cooldown.value = e.retryAfter
      timer = setInterval(() => {
        if (--cooldown.value <= 0) {
          clearInterval(timer)
          warning.value = ''
        }
      }, 1000)
    }
  } finally {
    sending.value = false
  }
}

async function remove(item) {
  if (!confirm('确定删除这条留言吗？')) return
  try {
    await api('/admin/comments/' + item.id, 'DELETE')
    items.value = items.value.filter(row => row.id !== item.id)
  } catch (e) {
    toast(e.message)
  }
}
</script>
