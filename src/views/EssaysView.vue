<template>
  <JournalHeader />
  <section class="section essays" aria-labelledby="essays-title">
    <div class="section__inner notebook">
      <div class="index">
        <div class="thread__heading">
          <h2>最近写下的</h2>
          <router-link to="/essays/write" class="text-link">写随笔 ↗</router-link>
        </div>
        <router-link v-for="entry in items" :key="entry.id" class="entry" :to="'/essays/' + entry.id">
          <time>{{ dateOf(entry.createdAt) }}</time>
          <div>
            <h3>{{ entry.title }}</h3>
            <p>{{ entry.body }}</p>
          </div>
          <span aria-hidden="true">↗</span>
        </router-link>
        <div v-if="error || loading || more" class="index__status" role="status">
          <span v-if="loading">正在翻页…</span>
          <template v-else-if="error">{{ error }}　<button class="text-link" @click="load">重新加载</button></template>
          <button v-else class="text-link" @click="load">更早的随笔 ↓</button>
        </div>
        <div v-else-if="!items.length" class="index__blank">
          <h3>第一篇随笔还在路上。</h3>
          <router-link class="text-link" to="/moments">先翻翻生活碎片 →</router-link>
        </div>
      </div>
      <aside class="author">
        <router-link to="/#about"><img :src="base + 'images/avatar.jpg'" width="70" height="70" alt="">空白流汀</router-link>
        <p>画同人，也写前端。</p>
        <router-link class="text-link" to="/#guestbook">去海边的邮筒留言 ↗</router-link>
        <button v-if="unlocked" class="text-link" @click="lock">退出作者模式</button>
      </aside>
    </div>
  </section>
</template>
<script setup>
import JournalHeader from '../components/JournalHeader.vue'
import { usePages, dateOf, unlocked, lock } from '../composables/useJournal.js'
const base = import.meta.env.BASE_URL
const { items, error, loading, more, load } = usePages('/essays')
load()
</script>
