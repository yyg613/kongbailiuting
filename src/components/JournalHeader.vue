<template>
  <header class="panorama" :class="{ 'panorama--archive': archive }">
    <div class="panorama__inside">
      <div>
        <p class="kicker">{{ archive ? 'JOURNAL  /  ARCHIVE' : 'LETTERS  /  ESSAYS' }}</p>
        <h1 :id="archive ? 'moments-title' : 'essays-title'">{{ archive ? '生活碎片' : '随笔' }}</h1>
        <p class="panorama__subtitle">{{ archive ? '沿途的风景，和快门按下的那一秒。' : '写给海风，也写给路过的你。' }}</p>
      </div>
    </div>
  </header>
</template>
<script setup>
defineProps({ archive: Boolean })
</script>
