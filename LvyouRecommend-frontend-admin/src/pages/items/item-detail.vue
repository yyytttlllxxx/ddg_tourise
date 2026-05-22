<template>
  <div class="item-detail-page">
    <div class="page-header">
      <div class="page-actions">
        <el-button :icon="ArrowLeft" @click="$router.go(-1)">返回</el-button>
      </div>
      <div class="page-actions">
        <el-button type="primary" :icon="Edit" @click="$router.push(`/app/items/${route.params.id}/edit`)">
          编辑景点
        </el-button>
        <el-popconfirm title="确认删除该景点？" @confirm="onDelete" width="200">
          <template #reference>
            <el-button type="danger" :icon="Delete">删除景点</el-button>
          </template>
        </el-popconfirm>
      </div>
    </div>

    <div v-if="loading" class="card">
      <el-skeleton :rows="8" animated />
    </div>

    <div v-else-if="item" class="detail-content">
      <div class="card info-card">
        <div class="book-overview">
          <el-image
            :src="img(item.cover_image)"
            class="book-cover"
            fit="cover"
            :preview-src-list="[img(item.cover_image)]"
          >
            <template #error>
              <div class="image-slot">
                <el-icon><Picture /></el-icon>
                <span>暂无封面</span>
              </div>
            </template>
          </el-image>

          <div class="book-meta">
            <h1 class="book-title">{{ item.name }}</h1>
            <div class="meta-list">
              <div class="meta-item">
                <span class="meta-label">分类</span>
                <el-tag type="primary">{{ getCategoryName(item.category_id) || '未分类' }}</el-tag>
              </div>
              <div class="meta-item">
                <span class="meta-label">状态</span>
                <el-tag :type="item.status === 1 ? 'success' : 'info'">{{ item.status === 1 ? '上线' : '下线' }}</el-tag>
              </div>
              <div class="meta-item">
                <span class="meta-label">参考价格</span>
                <span class="price">¥{{ item.price ?? 0 }}</span>
              </div>
              <div class="meta-item">
                <span class="meta-label">创建时间</span>
                <span>{{ formatDate(item.created_at) }}</span>
              </div>
            </div>
          </div>
        </div>

        <div class="summary-block" v-if="item.summary">
          <h3 class="section-title">景点简介</h3>
          <p>{{ item.summary }}</p>
        </div>
      </div>

      <div class="card">
        <div class="card-header">
          <h3 class="section-title">数据统计</h3>
        </div>
        <div class="stats-grid">
          <div class="stat-box">
            <span>浏览量</span>
            <strong>{{ item.view_count || 0 }}</strong>
          </div>
          <div class="stat-box">
            <span>点赞数</span>
            <strong>{{ item.like_count || 0 }}</strong>
          </div>
          <div class="stat-box">
            <span>收藏数</span>
            <strong>{{ item.collect_count || 0 }}</strong>
          </div>
          <div class="stat-box">
            <span>评论数</span>
            <strong>{{ item.comment_count || 0 }}</strong>
          </div>
          <div class="stat-box">
            <span>平均评分</span>
            <strong>{{ item.avg_rating || '0.0' }}</strong>
          </div>
          <div class="stat-box">
            <span>热度分值</span>
            <strong>{{ item.hot_score ? item.hot_score.toFixed(1) : '0.0' }}</strong>
          </div>
        </div>
      </div>

      <div class="card" v-if="item.detail">
        <div class="card-header">
          <h3 class="section-title">详细介绍</h3>
        </div>
        <div class="rich-content" v-html="item.detail"></div>
      </div>
    </div>

    <div v-else class="card empty-wrap">
      <el-empty description="景点不存在或已被删除" />
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { itemsApi } from '@/api/modules/items'
import { categoriesApi } from '@/api/modules/categories'
import { ElMessage } from 'element-plus'
import { resolveFileUrl } from '@/utils/file'
import { ArrowLeft, Edit, Delete, Picture } from '@element-plus/icons-vue'

const route = useRoute()
const router = useRouter()

const item = ref(null)
const categories = ref([])
const loading = ref(false)

const img = (v) => resolveFileUrl(v)

function getCategoryName(categoryId) {
  if (!categoryId) return '未分类'
  const category = categories.value.find(cat => cat.id === categoryId)
  return category?.name || '未分类'
}

function formatDate(dateString) {
  if (!dateString) return '-'
  const date = new Date(dateString)
  return date.toLocaleString('zh-CN', {
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit'
  })
}

async function fetchCategories() {
  try {
    const { data } = await categoriesApi.list({ per_page: 100 })
    if (Array.isArray(data)) {
      categories.value = data
    } else {
      categories.value = data?.items || []
    }
  } catch (error) {
    console.error('获取分类列表失败:', error)
  }
}

async function fetchItem() {
  loading.value = true
  try {
    const { data } = await itemsApi.get(route.params.id)
    item.value = data
  } catch (error) {
    ElMessage.error('获取景点详情失败')
    console.error('获取景点详情失败:', error)
  } finally {
    loading.value = false
  }
}

async function onDelete() {
  try {
    await itemsApi.remove(route.params.id)
    ElMessage.success('删除成功')
    router.push('/app/items')
  } catch (error) {
    ElMessage.error('删除失败')
    console.error('删除景点失败:', error)
  }
}

onMounted(() => {
  fetchCategories()
  fetchItem()
})
</script>

<style scoped>
.item-detail-page {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.detail-content {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.book-overview {
  display: flex;
  gap: 20px;
}

.book-cover {
  width: 180px;
  height: 240px;
  border-radius: 12px;
  border: 1px solid rgba(52, 133, 87, 0.24);
}

.image-slot {
  width: 100%;
  height: 100%;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 8px;
  color: var(--paper-text-subtle);
  background: rgba(232, 247, 237, 0.56);
}

.book-meta {
  flex: 1;
}

.book-title {
  margin: 0 0 16px;
  font-size: 30px;
  color: var(--paper-text);
}

.meta-list {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 10px;
}

.meta-item {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  color: var(--paper-text-muted);
}

.meta-label {
  min-width: 60px;
  font-size: 13px;
}

.price {
  font-weight: 700;
  color: var(--paper-primary);
}

.summary-block {
  margin-top: 20px;
  padding: 14px;
  border-radius: 12px;
  border: 1px solid rgba(52, 133, 87, 0.18);
  background: rgba(232, 247, 237, 0.56);
}

.summary-block p {
  margin: 8px 0 0;
  color: var(--paper-text-muted);
  line-height: 1.7;
}

.section-title {
  margin: 0;
  font-size: 18px;
  color: var(--paper-text);
}

.stats-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 10px;
  padding-top: 16px;
}

.stat-box {
  display: flex;
  flex-direction: column;
  gap: 4px;
  padding: 12px;
  border-radius: 10px;
  border: 1px solid rgba(52, 133, 87, 0.2);
  background: rgba(232, 247, 237, 0.52);
}

.stat-box span {
  font-size: 12px;
  color: var(--paper-text-muted);
}

.stat-box strong {
  font-size: 20px;
  color: var(--paper-text);
}

.rich-content {
  padding-top: 16px;
  color: var(--paper-text-muted);
  line-height: 1.75;
}

.rich-content :deep(h1),
.rich-content :deep(h2),
.rich-content :deep(h3),
.rich-content :deep(h4),
.rich-content :deep(h5),
.rich-content :deep(h6) {
  color: var(--paper-text);
}

.empty-wrap {
  display: flex;
  align-items: center;
  justify-content: center;
  min-height: 360px;
}

@media (max-width: 960px) {
  .book-overview {
    flex-direction: column;
  }

  .meta-list {
    grid-template-columns: 1fr;
  }

  .stats-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}
</style>
