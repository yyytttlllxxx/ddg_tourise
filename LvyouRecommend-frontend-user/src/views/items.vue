<template>
  <div class="items-page">
    <div class="card filter-card">
      <div class="filters-head">
        <div>
          <p class="eyebrow">Travel Finder</p>
          <h3 class="title">景点筛选</h3>
        </div>
        <span class="muted">按分类、关键词与时间快速定位目标景点</span>
      </div>

      <el-form :inline="true" label-position="left" class="filters">
        <el-form-item label="目的地分类">
          <el-select
            v-model="filters.category_id"
            clearable
            placeholder="全部分类"
            style="min-width: 180px"
            @change="reload"
          >
            <el-option v-for="c in categories" :key="c.id" :label="c.name" :value="c.id" />
          </el-select>
        </el-form-item>

        <el-form-item label="关键词">
          <el-input
            v-model="filters.keyword"
            placeholder="景点名 / 主题 / 关键词"
            clearable
            @keyup.enter="reload"
            style="min-width: 220px"
          />
        </el-form-item>

        <el-form-item label="时间范围">
          <el-select
            v-model="filters.date_filter"
            clearable
            placeholder="不限"
            style="min-width: 140px"
            @change="reload"
          >
            <el-option label="今日" value="today" />
            <el-option label="本周" value="week" />
            <el-option label="本月" value="month" />
            <el-option label="今年" value="year" />
          </el-select>
        </el-form-item>

        <el-form-item label="排序">
          <el-select v-model="sort.sort" style="min-width: 160px" @change="reload">
            <el-option label="创建时间" value="created" />
            <el-option label="热度分数" value="hot" />
            <el-option label="平均评分" value="rating" />
            <el-option label="浏览量" value="view_count" />
            <el-option label="点赞数" value="like_count" />
            <el-option label="评论数" value="comment_count" />
            <el-option label="收藏数" value="collect_count" />
            <el-option label="价格" value="price" style="display: none" />
          </el-select>
          <el-select v-model="sort.order" style="min-width: 110px" @change="reload">
            <el-option label="降序" value="desc" />
            <el-option label="升序" value="asc" />
          </el-select>
        </el-form-item>

        <el-form-item>
          <el-button type="primary" @click="reload">应用筛选</el-button>
          <el-button @click="reset">重置</el-button>
        </el-form-item>
      </el-form>
    </div>

    <el-skeleton v-if="loading" :rows="5" animated />
    <el-empty v-else-if="list.length === 0" description="暂无景点" />

    <div v-else class="grid">
      <movie-card v-for="m in list" :key="m.id" :item="m" @click="$router.push(`/items/${m.id}`)" />
    </div>

    <div class="pager-wrap">
      <el-pagination
        background
        layout="prev, pager, next, jumper"
        :page-size="page.per_page"
        :total="page.total"
        :current-page="page.page"
        @current-change="(p) => { page.page = p; reload() }"
      />
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { useRoute, useRouter } from 'vue-router'
import { getItems, getCategories } from '../api/items'
import MovieCard from '../components/movie-card.vue'

const route = useRoute()
const router = useRouter()

const categories = ref([])
const list = ref([])
const loading = ref(false)

const filters = reactive({
  category_id: undefined,
  keyword: route.query.keyword || '',
  date_filter: undefined,
  price_min: undefined,
  price_max: undefined
})

const sort = reactive({ sort: 'created', order: 'desc' })
const page = reactive({ page: 1, per_page: 20, total: 0 })

async function loadCategories() {
  try {
    const { data } = await getCategories()
    categories.value = data?.categories || []
  } catch {
    categories.value = []
  }
}

function cleanQuery(obj) {
  const query = {}
  Object.entries(obj).forEach(([key, value]) => {
    if (value !== '' && value !== undefined && value !== null) query[key] = value
  })
  return query
}

async function reload() {
  loading.value = true
  try {
    const params = cleanQuery({ ...filters, ...sort, page: page.page, per_page: page.per_page })
    const { data } = await getItems(params)
    list.value = data?.items || []
    page.total = data?.total || 0
    router.replace({ path: '/items', query: params })
  } catch (e) {
    list.value = []
    page.total = 0
    ElMessage.error(e?.response?.data?.message || '获取景点列表失败')
  } finally {
    loading.value = false
  }
}

function reset() {
  Object.assign(filters, {
    category_id: undefined,
    keyword: '',
    date_filter: undefined,
    price_min: undefined,
    price_max: undefined
  })
  Object.assign(sort, { sort: 'created', order: 'desc' })
  Object.assign(page, { page: 1, per_page: 20 })
  reload()
}

onMounted(() => {
  loadCategories()
  reload()
})

watch(() => route.query.keyword, (k) => {
  if (typeof k === 'string' && k !== filters.keyword) {
    filters.keyword = k
    page.page = 1
    reload()
  }
})
</script>

<style scoped>
.items-page {
  display: grid;
  gap: 14px;
}

.filter-card {
  padding: 14px 14px 8px;
}

.filters-head {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 10px;
  flex-wrap: wrap;
}

.eyebrow {
  margin: 0 0 3px;
  font-size: 12px;
  text-transform: uppercase;
  letter-spacing: 1.4px;
  color: var(--theme-muted);
}

.muted {
  color: var(--theme-muted);
  font-size: 14px;
}

.filters {
  padding: 8px 8px 2px;
  border-radius: 12px;
  border: 1px dashed rgba(53, 133, 88, 0.24);
  background: rgba(238, 247, 241, 0.7);
}

.filters :deep(.el-form-item) {
  margin-right: 12px;
}

.grid {
  display: grid;
  grid-template-columns: repeat(5, 1fr);
  gap: 14px;
}

.pager-wrap {
  display: flex;
  justify-content: center;
  margin: 4px 0 2px;
}

@media (max-width: 1200px) {
  .grid {
    grid-template-columns: repeat(4, 1fr);
  }
}

@media (max-width: 920px) {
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
