<template>
  <div class="item-list-page">
    <div class="page-header">
      <div>
        <h2 class="page-title">景点内容</h2>
        <p class="page-desc">管理景点信息、分类与上线状态</p>
      </div>
      <div class="page-actions">
        <el-input
          v-model="query.search"
          placeholder="搜索景点名称 / 分类"
          class="search-input"
          clearable
          @clear="onSearch"
          @keyup.enter="onSearch"
        >
          <template #prefix>
            <el-icon><Search /></el-icon>
          </template>
        </el-input>
        <el-button type="primary" :icon="Plus" @click="$router.push('/app/items/create')">
          新增景点
        </el-button>
      </div>
    </div>

    <div class="card table-card">
      <div class="card-header">
        <div class="table-info">
          <span class="total-count">共 {{ pagination.total || 0 }} 条景点</span>
        </div>
        <div class="table-actions">
          <el-button text :icon="Refresh" @click="fetchList" :loading="loading">刷新</el-button>
        </div>
      </div>

      <el-table
        :data="list"
        class="modern-table"
        :loading="loading"
        stripe
        @selection-change="handleSelectionChange"
      >
        <el-table-column type="selection" width="55" />
        <el-table-column type="index" width="72" label="序号">
          <template #default="{ $index }">
            <span class="index-number">{{ (query.page - 1) * query.per_page + $index + 1 }}</span>
          </template>
        </el-table-column>

        <el-table-column label="景点信息" min-width="240">
          <template #default="{ row }">
            <div class="item-info">
              <el-image
                :src="getItemCover(row)"
                class="cover-image"
                fit="cover"
                :preview-src-list="[getItemCover(row)]"
              >
                <template #error>
                  <div class="cover-fallback">暂无图</div>
                </template>
              </el-image>
              <div class="item-main">
                <div class="item-name">{{ row.name }}</div>
                <el-tag size="small" type="info">{{ getCategoryName(row.category_id) || '未分类' }}</el-tag>
              </div>
            </div>
          </template>
        </el-table-column>

        <el-table-column label="数据统计" min-width="180">
          <template #default="{ row }">
            <div class="stats-info">
              <div class="stat-item"><el-icon><View /></el-icon><span>{{ row.view_count || 0 }}</span></div>
              <div class="stat-item"><el-icon><StarFilled /></el-icon><span>{{ row.like_count || 0 }}</span></div>
              <div class="stat-item"><el-icon><Star /></el-icon><span>{{ row.collect_count || 0 }}</span></div>
              <div class="stat-item"><el-icon><Trophy /></el-icon><span>{{ row.avg_rating || '0.0' }}</span></div>
            </div>
          </template>
        </el-table-column>

        <el-table-column prop="status" label="状态" width="86">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'info'" size="small">
              {{ row.status === 1 ? '上线' : '下线' }}
            </el-tag>
          </template>
        </el-table-column>

        <el-table-column prop="created_at" label="创建时间" width="150">
          <template #default="{ row }">
            <div class="meta-time">
              <el-icon size="14"><Clock /></el-icon>
              <span>{{ formatDate(row.created_at) }}</span>
            </div>
          </template>
        </el-table-column>

        <el-table-column label="操作" width="210">
          <template #default="{ row }">
            <div class="action-buttons">
              <el-button size="small" text type="primary" @click="$router.push(`/app/items/${row.id}`)">
                详情
              </el-button>
              <el-button size="small" text type="primary" @click="$router.push(`/app/items/${row.id}/edit`)">
                编辑
              </el-button>
              <el-popconfirm title="确认删除该景点？" @confirm="onDelete(row)" width="200">
                <template #reference>
                  <el-button size="small" text type="danger">删除</el-button>
                </template>
              </el-popconfirm>
            </div>
          </template>
        </el-table-column>
      </el-table>

      <div class="table-footer">
        <div class="batch-actions" v-if="selectedItems.length > 0">
          <span class="selected-info">已选择 {{ selectedItems.length }} 条景点</span>
        </div>

        <el-pagination
          background
          layout="total, sizes, prev, pager, next, jumper"
          :page-sizes="[10, 20, 50, 100]"
          :page-size="query.per_page"
          :current-page="query.page"
          :total="pagination.total"
          @current-change="handlePageChange"
          @size-change="handleSizeChange"
          class="pagination"
        />
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { itemsApi } from '@/api/modules/items'
import { categoriesApi } from '@/api/modules/categories'
import { ElMessage } from 'element-plus'
import { resolveFileUrl } from '@/utils/file'
import { Search, Plus, Refresh, View, StarFilled, Star, Trophy, Clock } from '@element-plus/icons-vue'

const list = ref([])
const categories = ref([])
const loading = ref(false)
const selectedItems = ref([])
const query = reactive({ page: 1, per_page: 10, search: '' })
const pagination = reactive({ total: 0 })

const img = (v) => resolveFileUrl(v)
const getItemCover = (row) => img(row?.cover_image || (row?.images && row.images[0]) || '/static/placeholder.jpg')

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

async function fetchList() {
  loading.value = true
  try {
    const { data } = await itemsApi.list(query)
    if (Array.isArray(data)) {
      list.value = data
      pagination.total = data.length || 0
    } else {
      list.value = data?.items || []
      pagination.total = data?.total || 0
    }
  } catch (error) {
    ElMessage.error('获取景点列表失败')
    console.error('获取景点列表失败:', error)
  } finally {
    loading.value = false
  }
}

function onSearch() {
  query.page = 1
  fetchList()
}

function handlePageChange(page) {
  query.page = page
  fetchList()
}

function handleSizeChange(size) {
  query.per_page = size
  query.page = 1
  fetchList()
}

function handleSelectionChange(selection) {
  selectedItems.value = selection
}

async function onDelete(row) {
  try {
    await itemsApi.remove(row.id)
    ElMessage.success('删除成功')
    fetchList()
  } catch (error) {
    ElMessage.error('删除失败')
    console.error('删除景点失败:', error)
  }
}

onMounted(() => {
  fetchCategories()
  fetchList()
})
</script>

<style scoped>
.item-list-page {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.item-info {
  display: flex;
  align-items: center;
  gap: 12px;
}

.cover-image {
  width: 56px;
  height: 72px;
  border-radius: 10px;
  border: 1px solid rgba(52, 133, 87, 0.24);
}

.cover-fallback {
  width: 56px;
  height: 72px;
  display: grid;
  place-items: center;
  font-size: 12px;
  color: var(--paper-text-muted);
  background: rgba(239, 248, 242, 0.8);
  border-radius: 10px;
}

.item-main {
  display: flex;
  flex-direction: column;
  gap: 8px;
  min-width: 0;
}

.item-name {
  font-size: 14px;
  font-weight: 600;
  color: var(--paper-text);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.stats-info {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}

.stat-item {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  color: var(--paper-text-muted);
  font-size: 12px;
}

.meta-time {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  font-size: 12px;
  color: var(--paper-text-muted);
}

.action-buttons {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  flex-wrap: nowrap;
}

.action-buttons :deep(.el-button) {
  margin-left: 0;
  padding: 0 4px;
}
</style>
