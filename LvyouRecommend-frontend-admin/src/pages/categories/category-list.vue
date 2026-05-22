<template>
  <div class="category-list-page">
    <div class="page-header">
      <div>
        <h2 class="page-title">目的地分类</h2>
        <p class="page-desc">维护分类名称、排序与状态</p>
      </div>
      <div class="page-actions">
        <el-input
          v-model="query.search"
          placeholder="搜索分类名称 / 描述"
          class="search-input"
          clearable
          @clear="onSearch"
          @keyup.enter="onSearch"
        >
          <template #prefix>
            <el-icon><Search /></el-icon>
          </template>
        </el-input>
        <el-button type="primary" :icon="Plus" @click="$router.push('/app/categories/create')">
          新建分类
        </el-button>
      </div>
    </div>

    <div class="card table-card">
      <div class="card-header">
        <div class="table-info">
          <span class="total-count">共 {{ pagination.total || 0 }} 个分类</span>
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
        <el-table-column type="index" width="80" label="序号">
          <template #default="{ $index }">
            <span class="index-number">{{ (query.page - 1) * query.per_page + $index + 1 }}</span>
          </template>
        </el-table-column>

        <el-table-column label="分类信息" min-width="220">
          <template #default="{ row }">
            <div class="category-info">
              <div class="category-icon">
                <el-icon><FolderOpened /></el-icon>
              </div>
              <div>
                <div class="category-name">{{ row.name }}</div>
                <div class="category-desc">{{ row.description || '暂无描述' }}</div>
              </div>
            </div>
          </template>
        </el-table-column>

        <el-table-column prop="sort_order" label="排序" width="100">
          <template #default="{ row }">
            <span class="sort-order">{{ row.sort_order || 0 }}</span>
          </template>
        </el-table-column>

        <el-table-column prop="status" label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'info'" size="small">
              {{ row.status === 1 ? '启用' : '禁用' }}
            </el-tag>
          </template>
        </el-table-column>

        <el-table-column prop="created_at" label="创建时间" width="170">
          <template #default="{ row }">
            <div class="meta-time">
              <el-icon size="14"><Clock /></el-icon>
              <span>{{ formatDate(row.created_at) }}</span>
            </div>
          </template>
        </el-table-column>

        <el-table-column label="操作" width="180">
          <template #default="{ row }">
            <div class="action-buttons">
              <el-button size="small" text type="primary" @click="$router.push(`/app/categories/${row.id}/edit`)">
                编辑
              </el-button>
              <el-popconfirm title="确认删除该分类？" @confirm="onDelete(row)" width="200">
                <template #reference>
                  <el-button size="small" text type="danger">删除</el-button>
                </template>
              </el-popconfirm>
            </div>
          </template>
        </el-table-column>
      </el-table>

      <div class="table-footer">
        <div class="batch-actions" v-if="selectedCategories.length > 0">
          <span class="selected-info">已选择 {{ selectedCategories.length }} 个分类</span>
          <el-button size="small" @click="batchEnable">批量启用</el-button>
          <el-button size="small" @click="batchDisable">批量禁用</el-button>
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
import { categoriesApi } from '@/api/modules/categories'
import { ElMessage } from 'element-plus'
import { Search, Plus, Refresh, FolderOpened, Clock } from '@element-plus/icons-vue'

const list = ref([])
const loading = ref(false)
const selectedCategories = ref([])
const query = reactive({ page: 1, per_page: 10, search: '' })
const pagination = reactive({ total: 0 })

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

async function fetchList() {
  loading.value = true
  try {
    const { data } = await categoriesApi.list(query)
    if (Array.isArray(data)) {
      list.value = data
      pagination.total = data.length || 0
    } else {
      list.value = data?.items || []
      pagination.total = data?.total || 0
    }
  } catch (error) {
    ElMessage.error('获取分类列表失败')
    console.error('获取分类列表失败:', error)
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
  selectedCategories.value = selection
}

async function batchUpdateStatus(status) {
  if (selectedCategories.value.length === 0) {
    ElMessage.warning('请先选择分类')
    return
  }
  loading.value = true
  try {
    await Promise.all(selectedCategories.value.map((row) => categoriesApi.update(row.id, { status })))
    ElMessage.success(status === 1 ? '批量启用成功' : '批量禁用成功')
    selectedCategories.value = []
    fetchList()
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || '批量操作失败')
  } finally {
    loading.value = false
  }
}

async function onDelete(row) {
  try {
    await categoriesApi.remove(row.id)
    ElMessage.success('删除成功')
    fetchList()
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || '删除失败')
    console.error('删除分类失败:', error)
  }
}

function batchEnable() {
  batchUpdateStatus(1)
}

function batchDisable() {
  batchUpdateStatus(0)
}

onMounted(fetchList)
</script>

<style scoped>
.category-list-page {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.category-info {
  display: flex;
  align-items: center;
  gap: 10px;
}

.category-icon {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 36px;
  height: 36px;
  border-radius: 10px;
  color: var(--paper-primary);
  background: rgba(70, 165, 107, 0.14);
  border: 1px solid rgba(52, 133, 87, 0.2);
}

.category-name {
  font-weight: 600;
  color: var(--paper-text);
}

.category-desc {
  font-size: 12px;
  color: var(--paper-text-muted);
}

.sort-order {
  display: inline-flex;
  min-width: 28px;
  justify-content: center;
  padding: 2px 8px;
  border-radius: 999px;
  border: 1px solid rgba(52, 133, 87, 0.2);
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
</style>
