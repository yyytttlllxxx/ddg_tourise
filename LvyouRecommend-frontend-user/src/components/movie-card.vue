<template>
  <div class="card spot-card" @click="onClick">
    <div class="thumb">
      <img :src="cover" :alt="item.name" loading="lazy" @error="onImageError" />
      <div class="badge" v-if="item.avg_rating">评分 {{ Number(item.avg_rating).toFixed(1) }}</div>
    </div>
    <div class="info">
      <div class="title" :title="item.name">{{ item.name }}</div>
      <div class="meta">
        <span v-if="item.category_name" class="tag">{{ item.category_name }}</span>
        <span class="stat">点赞 {{ item.like_count || 0 }}</span>
        <span class="stat">收藏 {{ item.collect_count || 0 }}</span>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, ref, watch } from "vue"
import { assetUrl } from "../api/http"

const props = defineProps({ item: { type: Object, required: true } })
const emit = defineEmits(["click"])

function onClick() {
  emit("click")
}

const fallbackCover = assetUrl("/static/placeholder.jpg")
const coverFailed = ref(false)

function resolveCover(item) {
  const i = props.item
  const path = i?.cover_image || (Array.isArray(i?.images) && i.images[0]) || ""
  return assetUrl(path || "/static/placeholder.jpg")
}

const cover = computed(() => (coverFailed.value ? fallbackCover : resolveCover(props.item)))

watch(
  () => [props.item?.cover_image, Array.isArray(props.item?.images) ? props.item.images[0] : ""],
  () => {
    coverFailed.value = false
  },
  { immediate: true }
)

function onImageError() {
  coverFailed.value = true
}
</script>

<style scoped>
.spot-card {
  cursor: pointer;
  overflow: hidden;
  border: 1px solid rgba(53, 133, 88, 0.24);
  transition: transform 0.22s ease, box-shadow 0.22s ease, border-color 0.22s ease;
}

.spot-card:hover {
  transform: translateY(-5px);
  border-color: rgba(61, 150, 99, 0.42);
  box-shadow: 0 18px 30px rgba(34, 98, 66, 0.18);
}

.thumb {
  position: relative;
  aspect-ratio: 3 / 4;
  overflow: hidden;
  background: linear-gradient(145deg, rgba(228, 245, 233, 0.84), rgba(243, 251, 245, 0.92));
}

.thumb img {
  display: block;
  width: 100%;
  height: 100%;
  object-fit: cover;
  transition: transform 0.26s ease;
}

.spot-card:hover .thumb img {
  transform: scale(1.03);
}

.badge {
  position: absolute;
  right: 10px;
  top: 10px;
  padding: 4px 9px;
  border-radius: 9px;
  font-size: 12px;
  font-weight: 700;
  color: #fff;
  border: 1px solid rgba(41, 117, 74, 0.3);
  background: linear-gradient(140deg, #4fbd82, #2f8e5d);
}

.info {
  position: relative;
  padding: 12px 12px 14px;
}

.title {
  display: -webkit-box;
  overflow: hidden;
  line-height: 1.45;
  max-height: 2.9em;
  font-size: 15px;
  font-weight: 700;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
}

.meta {
  margin-top: 10px;
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
}

.tag {
  padding: 3px 9px;
  border-radius: 999px;
  border: 1px solid rgba(67, 172, 116, 0.3);
  background: rgba(67, 172, 116, 0.14);
  color: #2b8e5d;
  font-size: 12px;
  font-weight: 600;
}

.stat {
  color: var(--theme-muted);
  font-size: 12px;
}
</style>
