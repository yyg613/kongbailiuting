<template>
  <JournalCover />

  <section class="section moments" id="moments" aria-labelledby="moments-title">
    <div class="section__inner">
      <div class="section__header"><div><p class="section__label">01　/　JOURNAL</p><h2 class="section__title" id="moments-title">生活碎片</h2></div><router-link to="/moments" class="text-link">全部 {{ momentsData.length }} 条动态 ↗</router-link></div>
      <MomentList :moments="homeMoments" />
      <div class="moments__more"><router-link to="/moments" class="button button--outline">翻阅往期动态 →</router-link></div>
      <router-link id="essays" class="coast-link" to="/essays">
        <img :src="base + 'images/shore.webp'" width="2172" height="724" loading="lazy" alt="">
        <div><p class="kicker">ESSAYS</p><h2>随笔</h2><span>翻开手帐　↗</span></div>
      </router-link>
    </div>
  </section>

  <section class="section gallery" id="gallery" aria-labelledby="gallery-title">
    <div class="section__inner">
      <div class="section__header"><div><p class="section__label">02　/　GALLERY</p><h2 class="section__title" id="gallery-title">作品与收藏</h2></div><span class="section__aside">{{ galleryData.length }} 个画面 · 点击放大</span></div>
      <GalleryGrid :items="expanded ? galleryData : galleryData.slice(0, 3)" />
      <div v-if="galleryData.length > 3" class="gallery__more">
        <button class="button button--outline" :aria-expanded="expanded" @click="toggleGallery">
          {{ expanded ? '收起作品 ↑' : '展开其余 ' + (galleryData.length - 3) + ' 幅 ↓' }}
        </button>
      </div>
    </div>
  </section>

  <ExploreSection />

  <section class="section about" id="about" aria-labelledby="about-title">
    <div class="section__inner about__layout">
      <div class="about__heading">
        <p class="section__label">04　/　PROFILE</p>
        <h2 class="section__title" id="about-title">关于我</h2>
        <img class="about__avatar" :src="avatarUrl" alt="空白流汀的头像" loading="lazy" width="280" height="280">
      </div>
      <div class="about__card">
        <div class="about__identity"><div><h3 class="about__name">空白流汀</h3><p class="about__title">画同人，也写前端</p></div></div>
        <p class="about__bio">五一打通了一直想玩的 RPG，通关以后还惦记着剧情，就又花了三天画了张同人图。写网页也差不多，自己的博客搭好了，还是忍不住给它加点好玩的。</p>
        <p class="about__bio">这里还放着去天津拍的照片、考前突击线性代数的碎碎念，还有一张乱糟糟的电脑桌面截图。那些图标五颜六色的，我看着就觉得舒服。</p>
        <div class="about__tags"><span v-for="tag in ['插画', '前端开发', '摄影', '游戏', '二次元', '咖啡']" :key="tag" class="about__tag">{{ tag }}</span></div>
        <div class="about__contact">
          <a :href="emailLink" class="button button--outline" :title="contactEmail"><span aria-hidden="true">✉</span> 给我发邮件</a>
          <a href="https://space.bilibili.com/515388738" class="text-link" target="_blank" rel="noopener noreferrer">在 bilibili 找到我 ↗</a>
        </div>
        <p class="about__email">{{ contactEmail }}</p>
      </div>
    </div>
  </section>

  <section class="section" aria-labelledby="video-title"><div class="section__inner video-section"><div><p class="section__label">ON MY SCREEN</p><h2 id="video-title">放映室</h2></div><div class="video-frame"><iframe v-if="videoLoaded" src="https://player.bilibili.com/player.html?isOutside=true&aid=616971477&bvid=BV11h4y1F73Y&cid=1224971263&p=1&autoplay=0" title="空白流汀分享的 B 站视频" loading="lazy" allowfullscreen></iframe><button v-else class="video-placeholder" @click="videoLoaded = true"><span aria-hidden="true">▷</span>点击加载 B 站视频<small>视频由 bilibili 提供</small></button></div></div></section>

  <section class="section guestbook" id="guestbook" aria-labelledby="guestbook-title"><div class="section__inner">
    <div class="section__header"><div><p class="section__label">05　/　GUESTBOOK</p><h2 class="section__title" id="guestbook-title">留言板</h2></div><button v-if="unlocked" class="text-link" @click="lock">退出作者模式</button></div>
    <a v-if="staticMirror" href="https://hytrix.top/#/#guestbook" class="button">去主站留言 ↗</a>
    <GuestbookComments v-else />
    <h3 class="archive-heading">往期精选</h3>
    <div class="guestbook__messages" role="list" aria-label="精选留言"><div v-for="(msg, index) in guestbookData" :key="index" class="guestbook__message" role="listitem"><div class="guestbook__message-header"><span class="guestbook__message-avatar" aria-hidden="true">{{ msg.avatar }}</span><div><span class="guestbook__message-name">{{ msg.name }}</span><time class="guestbook__message-time" :datetime="msg.time.replaceAll('.', '-')">{{ msg.time }}</time></div></div><p class="guestbook__message-text">{{ msg.text }}</p></div></div>
  </div></section>
</template>
<script setup>
import JournalCover from '../components/JournalCover.vue'
import { staticMirror, unlocked, lock } from '../composables/useJournal.js'
import { ref, computed } from 'vue'
import MomentList from '../components/MomentList.vue'
import GalleryGrid from '../components/GalleryGrid.vue'
import GuestbookComments from '../components/GuestbookComments.vue'
import ExploreSection from '../components/ExploreSection.vue'
import { moments as momentsData, refresh } from '../composables/useMoments.js'
import galleryData from '../data/gallery.json'
import guestbookData from '../data/guestbook.json'
import { contactEmail, emailLink } from '../data/contact.js'
const base = import.meta.env.BASE_URL
const avatarUrl = base + 'images/avatar.jpg'
refresh()
const homeMoments = computed(() => momentsData.value.slice(0, 4))
const videoLoaded = ref(false)
const expanded = ref(false)

function toggleGallery() {
  expanded.value = !expanded.value
  if (!expanded.value) document.getElementById('gallery')?.scrollIntoView()
}
</script>
