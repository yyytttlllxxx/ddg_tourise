<template>
  <div class="banner-list-page">
    <div class="page-header">
      <div>
        <h2 class="page-title">焦点横幅</h2>
        <p class="page-desc">管理首页横幅与展示顺序</p>
      </div>
      <div class="page-actions">
        <el-input
          v-model="query.search"
          placeholder="搜索横幅标题"
          class="search-input"
          clearable
          @clear="onSearch"
          @keyup.enter="onSearch"
        >
          <template #prefix>
            <el-icon><Search /></el-icon>
          </template>
        </el-input>
        <el-button type="primary" :icon="Plus" @click="$router.push('/app/banners/create')">
          新增横幅
        </el-button>
      </div>
    </div>

    <div class="card table-card">
      <div class="card-header">
        <div class="table-info">
          <span class="total-count">共 {{ pagination.total || 0 }} 条横幅</span>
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

        <el-table-column label="横幅信息" min-width="280">
          <template #default="{ row }">
            <div class="banner-info">
              <el-image
                :src="img(row.image_path)"
                class="image-preview"
                fit="cover"
                :preview-src-list="[img(row.image_path)]"
              />
              <div class="banner-main">
                <div class="banner-title">{{ row.title || '无标题' }}</div>
                <div class="banner-desc">{{ row.description || '暂无描述' }}</div>
                <div class="banner-link" v-if="row.link_url">
                  <el-icon size="12"><Link /></el-icon>
                  <el-link :href="row.link_url" target="_blank" type="primary">{{ row.link_url }}</el-link>
                </div>
              </div>
            </div>
          </template>
        </el-table-column>

        <el-table-column prop="sort_order" label="排序" width="90">
          <template #default="{ row }">
            <div class="sort-info">
              <span class="sort-number">{{ row.sort_order || 0 }}</span>
              <div class="sort-actions">
                <el-button size="small" text @click="moveUp(row)"><el-icon><ArrowUp /></el-icon></el-button>
                <el-button size="small" text @click="moveDown(row)"><el-icon><ArrowDown /></el-icon></el-button>
              </div>
            </div>
          </template>
        </el-table-column>

        <el-table-column prop="status" label="状态" width="88">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'info'" size="small">
              {{ row.status === 1 ? '启用' : '禁用' }}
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

        <el-table-column label="操作" width="160">
          <template #default="{ row }">
            <div class="action-buttons">
              <el-button size="small" text type="primary" @click="$router.push(`/app/banners/${row.id}/edit`)">编辑</el-button>
              <el-popconfirm title="确认删除该横幅？" @confirm="onDelete(row)" width="200">
                <template #reference>
                  <el-button size="small" text type="danger">删除</el-button>
                </template>
              </el-popconfirm>
            </div>
          </template>
        </el-table-column>
      </el-table>

      <div class="table-footer">
        <div class="batch-actions" v-if="selectedBanners.length > 0">
          <span class="selected-info">已选择 {{ selectedBanners.length }} 条横幅</span>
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
import { bannersApi } from '@/api/modules/banners'
import { resolveFileUrl } from '@/utils/file'
import { ElMessage } from 'element-plus'
import { Search, Plus, Refresh, Link, ArrowUp, ArrowDown, Clock } from '@element-plus/icons-vue'

const list = ref([])
const loading = ref(false)
const selectedBanners = ref([])
const query = reactive({ page: 1, per_page: 10, search: '' })
const pagination = reactive({ total: 0 })

const img = (v) => resolveFileUrl(v)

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
    const { data } = await bannersApi.list(query)
    if (Array.isArray(data)) {
      list.value = data
      pagination.total = data.length || 0
    } else {
      list.value = data?.items || []
      pagination.total = data?.total || 0
    }
  } catch (error) {
    ElMessage.error('获取横幅列表失败')
    console.error('获取横幅列表失败:', error)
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
  selectedBanners.value = selection
}

async function onDelete(row) {
  try {
    await bannersApi.remove(row.id)
    ElMessage.success('删除成功')
    fetchList()
  } catch (error) {
    ElMessage.error('删除失败')
    console.error('删除横幅失败:', error)
  }
}

function moveUp(row) {
  const index = list.value.findIndex((item) => item.id === row.id)
  if (index <= 0) {
    ElMessage.info('已经是第一条')
    return
  }
  swapSortOrder(index, index - 1)
}

function moveDown(row) {
  const index = list.value.findIndex((item) => item.id === row.id)
  if (index < 0 || index >= list.value.length - 1) {
    ElMessage.info('已经是最后一条')
    return
  }
  swapSortOrder(index, index + 1)
}

function batchEnable() {
  batchUpdateStatus(1)
}

function batchDisable() {
  batchUpdateStatus(0)
}

async function swapSortOrder(indexA, indexB) {
  const itemA = list.value[indexA]
  const itemB = list.value[indexB]
  if (!itemA || !itemB) return

  const sortA = Number(itemA.sort_order || 0)
  const sortB = Number(itemB.sort_order || 0)

  loading.value = true
  try {
    await Promise.all([
      bannersApi.update(itemA.id, { sort_order: sortB }),
      bannersApi.update(itemB.id, { sort_order: sortA })
    ])
    ElMessage.success('排序更新成功')
    fetchList()
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || '排序更新失败')
  } finally {
    loading.value = false
  }
}

async function batchUpdateStatus(status) {
  if (selectedBanners.value.length === 0) {
    ElMessage.warning('请先选择横幅')
    return
  }
  loading.value = true
  try {
    await Promise.all(selectedBanners.value.map((row) => bannersApi.update(row.id, { status })))
    ElMessage.success(status === 1 ? '批量启用成功' : '批量禁用成功')
    selectedBanners.value = []
    fetchList()
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || '批量操作失败')
  } finally {
    loading.value = false
  }
}

onMounted(fetchList)
</script>

<style scoped>
.banner-list-page {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.banner-info {
  display: flex;
  align-items: flex-start;
  gap: 12px;
}

.image-preview {
  width: 136px;
  height: 88px;
  border-radius: 10px;
  border: 1px solid rgba(52, 133, 87, 0.24);
}

.banner-main {
  flex: 1;
  min-width: 0;
}

.banner-title {
  font-size: 15px;
  font-weight: 600;
  color: var(--paper-text);
}

.banner-desc {
  margin-top: 6px;
  font-size: 12px;
  color: var(--paper-text-muted);
  line-height: 1.5;
}

.banner-link {
  margin-top: 8px;
  display: flex;
  align-items: center;
  gap: 4px;
}

.sort-info {
  display: flex;
  align-items: center;
  gap: 8px;
}

.sort-number {
  display: inline-flex;
  min-width: 28px;
  justify-content: center;
  padding: 2px 8px;
  border-radius: 999px;
  border: 1px solid rgba(52, 133, 87, 0.2);
  color: var(--paper-text-muted);
  font-size: 12px;
}

.sort-actions {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.sort-actions :deep(.el-button.is-text) {
  width: 24px;
  min-height: 24px;
  padding: 0;
  border-radius: 6px;
  color: var(--paper-primary-deep);
}

.sort-actions :deep(.el-button.is-text:hover) {
  background: rgba(70, 165, 107, 0.14);
}

.sort-actions :deep(.el-button .el-icon) {
  display: inline-flex;
  align-items: center;
  justify-content: center;
}

.meta-time {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  font-size: 12px;
  color: var(--paper-text-muted);
}
</style>
