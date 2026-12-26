<template>
  <JournalHeader archive />
  <section class="section moments" aria-labelledby="moments-title">
    <div class="section__inner">
      <div class="archive-tools">
        <label class="search-field"><span aria-hidden="true">⌕</span><input id="moment-search" v-model="query" type="search" placeholder="搜索文字、地点或日期…" aria-label="搜索动态"></label>
        <label class="archive-month"><span class="sr-only">按月份筛选</span><select v-model="month"><option value="">全部月份</option><option v-for="value in months" :key="value" :value="value">{{ value.replace('-', ' 年 ') }} 月</option></select></label>
        <router-link class="button" to="/studio">＋ 发碎片</router-link>
        <span class="result-count" role="status">{{ filtered.length }} 条记录</span>
      </div>
      <p v-if="loadError" role="status">{{ loadError }} <button class="text-link" @click="refresh">重试</button></p>
      <MomentList v-if="filtered.length" :moments="visibleMoments" />
      <div v-else class="empty-state"><span aria-hidden="true">☁</span><h2>这片天空暂时是空白</h2><p>试试其他关键词，或看看全部生活碎片。</p><button class="button" @click="reset">清除筛选</button></div>
      <div class="moments__more" v-if="visibleMoments.length < filtered.length"><button class="button" @click="limit += 6">再看一些 · 还有 {{ filtered.length - visibleMoments.length }} 条</button></div>
    </div>
  </section>
</template>
<script setup>
import { computed, ref, watch } from 'vue'
import MomentList from '../components/MomentList.vue'
import JournalHeader from '../components/JournalHeader.vue'
import { moments as allMoments, refresh, loadError } from '../composables/useMoments.js'
refresh()
const query = ref('')
const month = ref('')
const limit = ref(6)
const months = computed(() => [...new Set(allMoments.value.map(item => item.date.slice(0, 7)))].sort().reverse())
const filtered = computed(() => allMoments.value.filter(item => item.date.startsWith(month.value) && `${item.content} ${item.tags || ''} ${item.location || ''} ${item.date}`.toLocaleLowerCase().includes(query.value.trim().toLocaleLowerCase())))
const visibleMoments = computed(() => filtered.value.slice(0, limit.value))
watch([query, month], () => { limit.value = 6 })
function reset() { query.value = ''; month.value = '' }
</script>
