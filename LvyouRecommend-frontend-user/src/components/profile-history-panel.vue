<template>
  <div class="history-panel">
    <div class="card filter-card">
      <div class="filter-head">
        <h3>{{ panelMeta.title }}</h3>
        <p class="muted">{{ panelMeta.tip }}</p>
      </div>

      <div class="filter-grid">
        <el-input
          v-model="filters.keyword"
          clearable
          placeholder="按景点名称筛选"
          @keyup.enter="onSearch"
        />

        <el-select v-model="filters.category_id" clearable placeholder="全部分类">
          <el-option v-for="cat in categories" :key="cat.id" :label="cat.name" :value="cat.id" />
        </el-select>

        <el-select v-model="filters.date_filter" clearable placeholder="快捷时间">
          <el-option label="今天" value="today" />
          <el-option label="最近7天" value="week" />
          <el-option label="最近30天" value="month" />
          <el-option label="最近一年" value="year" />
        </el-select>

        <el-date-picker
          v-model="filters.date_range"
          type="daterange"
          unlink-panels
          value-format="YYYY-MM-DD"
          range-separator="至"
          start-placeholder="开始日期"
          end-placeholder="结束日期"
        />

        <el-select v-model="filters.sort" placeholder="排序字段">
          <el-option v-for="op in sortOptions" :key="op.value" :label="op.label" :value="op.value" />
        </el-select>

        <el-select v-model="filters.order" placeholder="排序方向">
          <el-option label="降序" value="desc" />
          <el-option label="升序" value="asc" />
        </el-select>
      </div>

      <div class="filter-actions">
        <el-button @click="onReset">重置</el-button>
        <el-button type="primary" :loading="loading" @click="onSearch">筛选</el-button>
      </div>
    </div>

    <div class="card list-card">
      <div v-if="loading && list.length === 0" class="skeleton-wrap">
        <el-skeleton :rows="6" animated />
      </div>

      <el-empty v-else-if="list.length === 0" :description="panelMeta.emptyText" />

      <div v-else class="history-list" v-loading="loading">
        <article class="history-item" v-for="item in list" :key="item.id">
          <div class="cover-wrap" @click="goDetail(item)">
            <img :src="assetUrl(item.cover_image)" :alt="item.name" />
          </div>

          <div class="content" @click="goDetail(item)">
            <div class="title-row">
              <h4>{{ item.name }}</h4>
              <span class="category">{{ item.category_name || '未分类' }}</span>
            </div>

            <p class="summary">{{ item.summary || '暂无简介' }}</p>

            <div class="meta-row">
              <span>{{ panelMeta.timeLabel }}：{{ fmtDateTime(item.history_time) }}</span>
              <span>{{ panelMeta.countLabel }}：{{ historyCount(item) }}</span>
              <span v-if="props.type === 'like'">
                当前状态：{{ item.is_currently_liked ? '已点赞' : '已取消点赞' }}
              </span>
            </div>

            <div class="stats-row">
              <span>浏览 {{ item.view_count || 0 }}</span>
              <span>点赞 {{ item.like_count || 0 }}</span>
              <span>收藏 {{ item.collect_count || 0 }}</span>
            </div>
          </div>

          <div class="ops">
            <el-button type="primary" link @click="goDetail(item)">查看详情</el-button>
          </div>
        </article>
      </div>

      <div class="pagination-wrap" v-if="pager.total > 0">
        <el-pagination
          background
          layout="total, sizes, prev, pager, next, jumper"
          :total="pager.total"
          :current-page="pager.page"
          :page-size="pager.per_page"
          :page-sizes="[10, 20, 30, 50]"
          @current-change="onPageChange"
          @size-change="onPageSizeChange"
        />
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { assetUrl } from '../api/http'
import { getLikeHistory, getViewHistory } from '../api/user'
import { getCategories } from '../api/items'

const props = defineProps({
  type: {
    type: String,
    required: true,
    validator: (value) => ['view', 'like'].includes(value)
  }
})

const router = useRouter()
const loading = ref(false)
const list = ref([])
const categories = ref([])
const pager = ref({
  page: 1,
  per_page: 10,
  total: 0,
  pages: 0
})
const filters = ref({
  keyword: '',
  category_id: undefined,
  date_filter: '',
  date_range: [],
  sort: 'recent',
  order: 'desc'
})

const panelMeta = computed(() => {
  if (props.type === 'view') {
    return {
      title: '景点浏览历史',
      tip: '查看你浏览过的景点，可按时间、分类和关键词快速定位。',
      timeLabel: '最近浏览',
      countLabel: '浏览次数',
      emptyText: '暂无浏览历史'
    }
  }
  return {
    title: '景点点赞历史',
    tip: '查看你的点赞记录，并可直达景点详情继续浏览。',
    timeLabel: '最近点赞',
    countLabel: '点赞次数',
    emptyText: '暂无点赞历史'
  }
})

const sortOptions = computed(() => {
  if (props.type === 'view') {
    return [
      { label: '最近时间', value: 'recent' },
      { label: '浏览次数', value: 'view_times' },
      { label: '总浏览量', value: 'view_count' },
      { label: '总点赞数', value: 'like_count' },
      { label: '总收藏数', value: 'collect_count' },
      { label: '景点名称', value: 'name' }
    ]
  }
  return [
    { label: '最近时间', value: 'recent' },
    { label: '点赞次数', value: 'like_times' },
    { label: '总点赞数', value: 'like_count' },
    { label: '总浏览量', value: 'view_count' },
    { label: '总收藏数', value: 'collect_count' },
    { label: '景点名称', value: 'name' }
  ]
})

const fetchHistory = computed(() => (props.type === 'view' ? getViewHistory : getLikeHistory))

function buildParams(page = 1) {
  const [dateFrom, dateTo] = filters.value.date_range || []
  return {
    page,
    per_page: pager.value.per_page,
    keyword: filters.value.keyword?.trim() || undefined,
    category_id: filters.value.category_id || undefined,
    date_filter: filters.value.date_filter || undefined,
    date_from: dateFrom || undefined,
    date_to: dateTo || undefined,
    sort: filters.value.sort || 'recent',
    order: filters.value.order || 'desc'
  }
}

async function load(page = 1) {
  loading.value = true
  try {
    const { data } = await fetchHistory.value(buildParams(page))
    list.value = data?.items || []
    pager.value = {
      page: data?.page || page,
      per_page: data?.per_page || pager.value.per_page,
      total: data?.total || 0,
      pages: data?.pages || 0
    }
  } catch (e) {
    list.value = []
    pager.value = {
      page,
      per_page: pager.value.per_page,
      total: 0,
      pages: 0
    }
    ElMessage.error(e?.response?.data?.message || `${panelMeta.value.title}加载失败`)
  } finally {
    loading.value = false
  }
}

async function loadCategories() {
  try {
    const { data } = await getCategories()
    categories.value = data?.categories || []
  } catch {
    categories.value = []
  }
}

function onSearch() {
  load(1)
}

function onReset() {
  filters.value = {
    keyword: '',
    category_id: undefined,
    date_filter: '',
    date_range: [],
    sort: 'recent',
    order: 'desc'
  }
  load(1)
}

function onPageChange(page) {
  load(page)
}

function onPageSizeChange(perPage) {
  pager.value.per_page = perPage
  load(1)
}

function goDetail(item) {
  if (!item?.id) return
  router.push(`/items/${item.id}`)
}

function historyCount(item) {
  return props.type === 'view' ? (item.view_times || 0) : (item.like_times || 0)
}

function fmtDateTime(value) {
  return value ? String(value).replace('T', ' ').split('.')[0] : '--'
}

onMounted(async () => {
  await loadCategories()
  await load(1)
})
</script>

<style scoped>
.history-panel {
  display: grid;
  gap: 12px;
}

.filter-card,
.list-card {
  padding: 16px;
}

.filter-head {
  margin-bottom: 12px;
}

.filter-head h3 {
  margin-bottom: 6px;
}

.muted {
  color: var(--theme-muted);
}

.filter-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 12px;
}

.filter-actions {
  margin-top: 12px;
  display: flex;
  justify-content: flex-end;
  gap: 10px;
}

.skeleton-wrap {
  padding: 6px 4px;
}

.history-list {
  display: grid;
  gap: 10px;
}

.history-item {
  display: grid;
  grid-template-columns: 140px 1fr auto;
  gap: 12px;
  padding: 10px;
  border-radius: 12px;
  border: 1px solid rgba(67, 139, 93, 0.2);
  background: rgba(251, 255, 252, 0.82);
}

.cover-wrap {
  border-radius: 10px;
  overflow: hidden;
  cursor: pointer;
}

.cover-wrap img {
  width: 100%;
  height: 100%;
  min-height: 94px;
  object-fit: cover;
  display: block;
}

.content {
  cursor: pointer;
  display: grid;
  gap: 6px;
}

.title-row {
  display: flex;
  align-items: center;
  gap: 8px;
}

.title-row h4 {
  margin: 0;
  font-size: 18px;
}

.category {
  font-size: 12px;
  color: #2f8e5d;
  padding: 2px 8px;
  border-radius: 999px;
  background: rgba(59, 157, 100, 0.14);
}

.summary {
  margin: 0;
  color: var(--theme-muted);
  line-height: 1.7;
}

.meta-row,
.stats-row {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  color: var(--theme-muted);
  font-size: 13px;
}

.ops {
  display: flex;
  align-items: center;
}

.pagination-wrap {
  display: flex;
  justify-content: flex-end;
  margin-top: 14px;
}

@media (max-width: 1180px) {
  .filter-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 920px) {
  .filter-grid {
    grid-template-columns: 1fr;
  }

  .history-item {
    grid-template-columns: 1fr;
  }

  .cover-wrap img {
    min-height: 170px;
  }

  .ops {
    justify-content: flex-end;
  }
}
</style>
