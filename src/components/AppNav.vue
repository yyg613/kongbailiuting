<template>
  <nav class="nav" aria-label="主导航" :class="{ 'nav--cover': onCover && !menuOpen }" @keydown.esc="closeMenu(true)">
    <div class="nav__inner">
      <router-link to="/" class="nav__logo" @click="closeMenu()">
        <svg viewBox="0 0 42 40" aria-hidden="true">
          <circle fill="#ea4024" cx="21" cy="17" r="15"/>
          <path fill="none" stroke="currentColor" stroke-width="2.3" d="M0 23q11-5 21 0t21 0M0 29q11-5 21 0t21 0M0 35q11-5 21 0t21 0"/>
        </svg>
        空白流汀
      </router-link>
      <ul id="nav-links" class="nav__links" :class="{ 'nav__links--open': menuOpen }">
        <li v-for="link in links" :key="link.to">
          <router-link :to="link.to" class="nav__link" :class="{ 'nav__link--active': active === link.to }"
            :aria-current="active === link.to ? 'page' : undefined" @click="closeMenu()">{{ link.label }}</router-link>
        </li>
      </ul>
      <div class="nav__actions">
        <button @click="search" aria-label="搜索生活碎片" title="搜索生活碎片">
          <svg viewBox="0 0 24 24"><circle cx="10.5" cy="10.5" r="7.6"/><path d="m16.2 16.2 5 5"/></svg>
        </button>
        <button @click="toggleTheme" :aria-label="isLight ? '切换到深色模式' : '切换到浅色模式'">
          <svg v-if="isLight" viewBox="0 0 24 24"><path d="M21 14A9.4 9.4 0 0 1 10 3a9.35 9.35 0 1 0 11 11Z"/></svg>
          <svg v-else viewBox="0 0 24 24"><circle cx="12" cy="12" r="4.5"/><path d="M12 1v2m0 18v2M1 12h2m18 0h2M4 4l1.5 1.5m13 13L20 20M4 20l1.5-1.5m13-13L20 4"/></svg>
        </button>
        <button ref="toggleRef" class="nav__toggle" aria-controls="nav-links" :aria-expanded="menuOpen" :aria-label="menuOpen ? '关闭菜单' : '打开菜单'" @click="menuOpen = !menuOpen">
          <svg viewBox="0 0 24 24"><path :d="menuOpen ? 'M4 4l16 16M4 20 20 4' : 'M2 8h20M2 16h20'"/></svg>
        </button>
      </div>
    </div>
  </nav>
</template>
<script setup>
import { computed, ref, watch, nextTick } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useTheme } from '../composables/useTheme.js'

defineProps({ onCover: Boolean })
const { currentTheme, toggleTheme } = useTheme()
const isLight = computed(() => currentTheme.value === 'default')
const route = useRoute()
const router = useRouter()
const menuOpen = ref(false)
const toggleRef = ref(null)
const links = [
  { to: '/', label: '首页' },
  { to: '/moments', label: '生活碎片' },
  { to: '/#gallery', label: '作品集' },
  { to: '/#about', label: '关于我' },
  { to: '/#guestbook', label: '留言板' }
]
const active = computed(() => links.find(link => link.to === route.fullPath)?.to || route.path)
async function search() {
  closeMenu()
  await router.push('/moments')
  await nextTick()
  document.getElementById('moment-search')?.focus({ preventScroll: true })
}
function closeMenu(focus = false) { menuOpen.value = false; if (focus) toggleRef.value?.focus() }
watch(() => route.fullPath, () => closeMenu())
</script>

<style scoped>
.nav {
  position: fixed;
  inset: 0 0 auto;
  z-index: 100;
  background: var(--color-card);
  box-shadow: 0 1px var(--color-border);
  backdrop-filter: blur(15px);
  transition: background .3s, color .3s;
}
.nav--cover {
  color: var(--color-text);
  background: transparent;
  box-shadow: none;
  backdrop-filter: none;
  color: var(--cover-ink, var(--color-text));
}
.nav__inner {
  height: var(--nav-height);
  display: grid;
  grid-template-columns: 1fr auto 1fr;
  align-items: center;
  padding: 0 var(--edge);
}
.nav__logo {
  width: fit-content;
  display: flex;
  align-items: center;
  gap: 10px;
  font: bold 21px var(--font-display);
  letter-spacing: .13em;
}
.nav__logo svg { width: 36px; }
.nav__logo:hover svg { transform: rotate(-12deg); }
.nav__links { list-style: none; display: flex; gap: clamp(26px, 3.2vw, 66px); padding: 0; }
.nav__link { display: block; position: relative; font-size: 15px; letter-spacing: .09em; padding: 12px 0; }
.nav__link::after {
  content: '';
  position: absolute;
  background: #ea4024;
  height: 2px;
  width: 22px;
  left: calc(50% - 11px);
  bottom: 2px;
  transform: scaleX(0);
  transition: transform .25s;
}
.nav__link--active::after, .nav__link:hover::after { transform: scaleX(1); }
.nav--cover a:hover { color: inherit; }
.nav__actions { display: flex; align-items: center; justify-self: end; gap: 14px; margin-right: -9px; }
.nav__actions button { width: 40px; height: 44px; padding: 9px; }

.nav__actions svg { display: block; width: 100%; fill: none; stroke: currentColor; stroke-width: 1.7; stroke-linecap: round; }
.nav__logo svg, .nav__actions button { transition: transform .25s; }
.nav__actions button:hover { transform: translateY(-2px); }
.nav__toggle { display: none; }
@media (max-width: 900px) {
  .nav__inner { display: flex; justify-content: space-between; }
  .nav__actions { gap: 2px; }
  .nav__toggle { display: block; }
  .nav__links { display: none; position: absolute; inset: 100% 0 auto; padding: 8px var(--edge) 24px; background: var(--color-surface); box-shadow: 0 14px 20px var(--color-shadow); }
  .nav__links--open { display: block; }
  .nav__link--active { color: var(--color-primary); }
  .nav__link::after { display: none; }
  .nav__logo { font-size: 18px; gap: 6px; }
  .nav__logo svg { width: 34px; }
}
@media (max-width: 350px) {
  .nav__logo { font-size: 16px; letter-spacing: .05em; }
  .nav__logo svg { width: 28px; }
}
</style>
