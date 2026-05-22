<template>
  <div v-if="loading"><el-skeleton :rows="8" animated /></div>
  <div v-else-if="!item"><el-empty description="未找到该景点" /></div>

  <div v-else class="detail-page">
    <div class="card head-card">
      <div class="cover-wrap">
        <img :src="cover" :alt="item.name" />
      </div>

      <div class="meta">
        <p class="eyebrow">Travel Profile</p>
        <h1>{{ item.name }}</h1>

        <div class="row tags">
          <span class="tag">{{ item.category_name || '未分类' }}</span>
          <span class="stat">浏览 {{ item.view_count || 0 }}</span>
          <span class="stat">点赞 {{ item.like_count || 0 }}</span>
          <span class="stat">收藏 {{ item.collect_count || 0 }}</span>
        </div>

        <div class="row">
          <el-button
            :type="item.is_liked ? 'success' : 'primary'"
            :loading="op.like"
            :disabled="!authed"
            @click="toggleLike"
          >
            {{ item.is_liked ? '已加入想去' : '加入想去' }}
          </el-button>
          <el-button
            :type="item.is_collected ? 'warning' : 'info'"
            :loading="op.collect"
            :disabled="!authed"
            @click="toggleCollect"
          >
            {{ item.is_collected ? '已收藏' : '加入收藏' }}
          </el-button>
          <div class="rating-wrap">
            <span>我的评分：</span>
            <el-rate v-model="myRating" @change="onRate" :disabled="!authed" />
            <span class="muted">平均 {{ Number(item.avg_rating || 0).toFixed(1) }}</span>
          </div>
        </div>
      </div>
    </div>

    <div class="card content-card">
      <div class="content-title">景点简介</div>
      <div class="content-body" v-html="item.detail"></div>
    </div>

    <section class="card similar-card">
      <div class="similar-head">
        <h3>相似景点</h3>
        <span class="muted">根据当前景点自动推荐</span>
      </div>
      <div class="grid">
        <movie-card v-for="m in similar" :key="m.id" :item="m" @click="$router.push(`/items/${m.id}`)" />
      </div>
    </section>

    <comment-list :item-id="id" />
  </div>
</template>

<script setup>
import { onMounted, ref, computed, watch } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { assetUrl } from '../api/http'
import {
  getItemDetail,
  likeItem,
  unlikeItem,
  collectItem,
  uncollectItem,
  rateItem,
  viewItem
} from '../api/items'
import { getItemBased } from '../api/recommend'
import MovieCard from '../components/movie-card.vue'
import CommentList from '../components/comment-list.vue'
import { useUserStore } from '../store/user'

const route = useRoute()
const id = computed(() => route.params.id)

const item = ref(null)
const similar = ref([])
const loading = ref(true)
const myRating = ref(0)
const op = ref({ like: false, collect: false, rate: false })

const user = useUserStore()
const authed = computed(() => user.isAuthed)

const cover = computed(() => assetUrl(item.value?.cover_image || ''))

async function load() {
  loading.value = true
  try {
    const { data } = await getItemDetail(id.value)
    item.value = data
    myRating.value = data?.user_rating || 0
    viewItem(id.value).catch(() => {})
    try {
      const s = await getItemBased(id.value)
      similar.value = s.data?.recommendations || []
    } catch {
      similar.value = []
    }
  } catch (e) {
    item.value = null
    similar.value = []
    ElMessage.error(e?.response?.data?.message || '获取景点详情失败')
  } finally {
    loading.value = false
  }
}

async function toggleLike() {
  if (!item.value) return
  if (!authed.value) {
    ElMessage.warning('请先登录后再操作')
    return
  }
  op.value.like = true
  try {
    if (item.value.is_liked) {
      await unlikeItem(id.value)
      item.value.is_liked = false
      item.value.like_count = (item.value.like_count || 1) - 1
      ElMessage.success('已取消想去')
    } else {
      await likeItem(id.value)
      item.value.is_liked = true
      item.value.like_count = (item.value.like_count || 0) + 1
      ElMessage.success('已加入想去')
    }
  } catch (e) {
    ElMessage.error(e?.response?.data?.message || '操作失败')
  } finally {
    op.value.like = false
  }
}

async function toggleCollect() {
  if (!item.value) return
  if (!authed.value) {
    ElMessage.warning('请先登录后再操作')
    return
  }
  op.value.collect = true
  try {
    if (item.value.is_collected) {
      await uncollectItem(id.value)
      item.value.is_collected = false
      item.value.collect_count = (item.value.collect_count || 1) - 1
      ElMessage.success('已取消收藏')
    } else {
      await collectItem(id.value)
      item.value.is_collected = true
      item.value.collect_count = (item.value.collect_count || 0) + 1
      ElMessage.success('收藏成功')
    }
  } catch (e) {
    ElMessage.error(e?.response?.data?.message || '操作失败')
  } finally {
    op.value.collect = false
  }
}

async function onRate(v) {
  if (!authed.value) {
    ElMessage.warning('请先登录后再评分')
    return
  }
  op.value.rate = true
  try {
    const { data } = await rateItem(id.value, v)
    item.value.avg_rating = data?.avg_rating || item.value.avg_rating
    ElMessage.success('评分成功')
  } catch (e) {
    ElMessage.error(e?.response?.data?.message || '评分失败')
  } finally {
    op.value.rate = false
  }
}

onMounted(load)
watch(id, load)
</script>

<style scoped>
.detail-page {
  display: grid;
  gap: 16px;
}

.head-card {
  display: grid;
  grid-template-columns: 300px 1fr;
  gap: 18px;
  padding: 18px;
}

.cover-wrap {
  padding: 6px;
  border-radius: 16px;
  border: 1px solid rgba(53, 133, 88, 0.24);
  background: rgba(241, 248, 243, 0.9);
}

.cover-wrap img {
  display: block;
  width: 100%;
  height: 100%;
  min-height: 360px;
  border-radius: 12px;
  object-fit: cover;
}

.eyebrow {
  margin: 0;
  font-size: 12px;
  text-transform: uppercase;
  letter-spacing: 1.6px;
  color: var(--theme-muted);
}

.meta {
  display: grid;
  align-content: flex-start;
  gap: 8px;
}

.meta h1 {
  font-size: 32px;
  line-height: 1.3;
}

.row {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}

.tags {
  margin-top: 2px;
}

.tag {
  padding: 4px 11px;
  border-radius: 999px;
  border: 1px solid rgba(67, 172, 116, 0.32);
  background: rgba(67, 172, 116, 0.14);
  color: #2b8e5d;
  font-size: 13px;
  font-weight: 700;
}

.stat {
  color: var(--theme-muted);
  font-size: 13px;
}

.rating-wrap {
  display: inline-flex;
  align-items: center;
  gap: 7px;
  padding: 8px 10px;
  border-radius: 10px;
  border: 1px dashed rgba(53, 133, 88, 0.32);
  background: rgba(240, 248, 242, 0.72);
}

.content-card {
  padding: 18px;
}

.content-title {
  font-size: 18px;
  font-weight: 700;
  margin-bottom: 10px;
}

.content-body {
  color: var(--theme-text);
  line-height: 1.9;
}

.similar-card {
  padding: 14px;
}

.similar-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 10px;
  margin: 2px 4px 14px;
}

.muted {
  color: var(--theme-muted);
  font-size: 13px;
}

.grid {
  display: grid;
  grid-template-columns: repeat(5, 1fr);
  gap: 14px;
}

@media (max-width: 1200px) {
  .grid {
    grid-template-columns: repeat(4, 1fr);
  }
}

@media (max-width: 1024px) {
  .head-card {
    grid-template-columns: 1fr;
  }

  .cover-wrap img {
    min-height: 280px;
  }

  .meta h1 {
    font-size: 28px;
  }

  .grid {
    grid-template-columns: repeat(3, 1fr);
  }
}

@media (max-width: 640px) {
  .grid {
    grid-template-columns: repeat(2, 1fr);
  }
}
</style>
