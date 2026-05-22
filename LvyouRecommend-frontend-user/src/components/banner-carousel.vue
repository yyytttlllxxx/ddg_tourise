<template>
  <el-carousel height="320px" :interval="5000" arrow="always" indicator-position="outside">
    <el-carousel-item v-for="b in banners" :key="b.id">
      <div class="slide" @click="go(b.link_url)">
        <img :src="assetUrl(b.image_path)" :alt="b.title" />
        <div class="mask"></div>
        <div class="caption">
          <span class="caption-label">行程灵感</span>
          <h3>{{ b.title }}</h3>
        </div>
      </div>
    </el-carousel-item>
  </el-carousel>
</template>

<script setup>
import { onMounted, ref } from "vue"
import { getBanners } from "../api/items"
import { assetUrl } from "../api/http"

const banners = ref([])

onMounted(async () => {
  try {
    const { data } = await getBanners()
    banners.value = data?.banners || []
  } catch {
    // ignore silently
  }
})

function go(url) {
  if (!url) return
  window.open(url, "_blank")
}
</script>

<style scoped>
.slide {
  position: relative;
  height: 320px;
  overflow: hidden;
  border-radius: var(--radius);
  border: 1px solid rgba(53, 133, 88, 0.24);
  box-shadow: 0 14px 24px rgba(32, 92, 62, 0.18);
  cursor: pointer;
}

.slide img {
  display: block;
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.mask {
  position: absolute;
  inset: 0;
  background: linear-gradient(180deg, rgba(23, 61, 39, 0.04) 8%, rgba(23, 66, 43, 0.58) 100%);
}

.caption {
  position: absolute;
  left: 16px;
  right: 16px;
  bottom: 14px;
  display: grid;
  gap: 8px;
  padding: 11px 13px;
  border-radius: 12px;
  border: 1px solid rgba(212, 246, 225, 0.52);
  background: rgba(23, 76, 48, 0.52);
  color: #eff8f2;
}

.caption-label {
  width: fit-content;
  padding: 2px 8px;
  border-radius: 999px;
  border: 1px solid rgba(219, 250, 230, 0.62);
  font-size: 12px;
  color: #dff5e8;
}

.caption h3 {
  margin: 0;
  font-size: 18px;
  font-weight: 700;
  color: inherit;
}
</style>
