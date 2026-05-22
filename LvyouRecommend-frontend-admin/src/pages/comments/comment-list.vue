<template>
  <div class="comment-list-page">
    <div class="page-header">
      <div>
        <h2 class="page-title">评论管理</h2>
        <p class="page-desc">审核评论内容并维护展示状态</p>
      </div>
      <div class="page-actions">
        <el-input
          v-model="query.search"
          placeholder="搜索评论内容 / 用户"
          class="search-input"
          clearable
          @clear="onSearch"
          @keyup.enter="onSearch"
        >
          <template #prefix>
            <el-icon><Search /></el-icon>
          </template>
        </el-input>
        <el-select v-model="query.status" placeholder="状态筛选" class="status-filter" @change="onSearch">
          <el-option label="全部" value="" />
          <el-option label="已通过" :value="1" />
          <el-option label="已隐藏" :value="0" />
        </el-select>
      </div>
    </div>

    <div class="card table-card">
      <div class="card-header">
        <div class="table-info">
          <span class="total-count">共 {{ pagination.total || 0 }} 条评论</span>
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

        <el-table-column label="评论信息" min-width="260">
          <template #default="{ row }">
            <div class="comment-info">
              <div class="comment-header">
                <div class="user-info">
                  <el-avatar :size="32" class="user-avatar">
                    <el-icon><User /></el-icon>
                  </el-avatar>
                  <span class="username">{{ getUserName(row.user_id) }}</span>
                </div>
                <el-rate :model-value="toRateValue(row.rating)" disabled size="small" show-score text-color="#d39b54" />
              </div>
              <div class="comment-content">{{ row.content || '暂无内容' }}</div>
            </div>
          </template>
        </el-table-column>

        <el-table-column label="关联景点" min-width="150">
          <template #default="{ row }">
            <el-link v-if="row.item_id" type="primary" @click="$router.push(`/app/items/${row.item_id}`)">
              {{ getItemName(row.item_id) }}
            </el-link>
            <span v-else class="muted">-</span>
          </template>
        </el-table-column>

        <el-table-column prop="status" label="状态" width="86">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'warning'" size="small">
              {{ row.status === 1 ? '通过' : '隐藏' }}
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
              <el-button size="small" text type="primary" @click="$router.push(`/app/comments/${row.id}`)">详情</el-button>
              <el-button size="small" text type="success" @click="setStatus(row, 1)" v-if="row.status !== 1">通过</el-button>
              <el-button size="small" text type="warning" @click="setStatus(row, 0)" v-if="row.status !== 0">隐藏</el-button>
              <el-popconfirm title="确认删除该评论？" @confirm="onDelete(row)" width="200">
                <template #reference>
                  <el-button size="small" text type="danger">删除</el-button>
                </template>
              </el-popconfirm>
            </div>
          </template>
        </el-table-column>
      </el-table>

      <div class="table-footer">
        <div class="batch-actions" v-if="selectedComments.length > 0">
          <span class="selected-info">已选择 {{ selectedComments.length }} 条评论</span>
          <el-button size="small" @click="batchApprove">批量通过</el-button>
          <el-button size="small" @click="batchHide">批量隐藏</el-button>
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
import { commentsApi } from '@/api/modules/comments'
import { usersApi } from '@/api/modules/users'
import { itemsApi } from '@/api/modules/items'
import { ElMessage } from 'element-plus'
import { Search, Refresh, User, Clock } from '@element-plus/icons-vue'

const list = ref([])
const users = ref([])
const items = ref([])
const loading = ref(false)
const selectedComments = ref([])
const query = reactive({ page: 1, per_page: 10, search: '', status: '' })
const pagination = reactive({ total: 0 })

function getUserName(userId) {
  if (!userId) return '匿名用户'
  const user = users.value.find(u => u.id === userId)
  return user?.username || user?.nickname || '匿名用户'
}

function getItemName(itemId) {
  if (!itemId) return '未知景点'
  const item = items.value.find(i => i.id === itemId)
  return item?.name || '未知景点'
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

function toRateValue(value) {
  const n = Number(value)
  return Number.isFinite(n) ? n : 0
}

async function fetchUsers() {
  try {
    const { data } = await usersApi.list({ per_page: 1000 })
    if (Array.isArray(data)) {
      users.value = data
    } else {
      users.value = data?.items || []
    }
  } catch (error) {
    console.error('获取用户列表失败:', error)
  }
}

async function fetchItems() {
  try {
    const { data } = await itemsApi.list({ per_page: 1000 })
    if (Array.isArray(data)) {
      items.value = data
    } else {
      items.value = data?.items || []
    }
  } catch (error) {
    console.error('获取景点列表失败:', error)
  }
}

async function fetchList() {
  loading.value = true
  try {
    const params = {
      ...query,
      status: query.status === '' ? undefined : query.status
    }
    const { data } = await commentsApi.list(params)
    if (Array.isArray(data)) {
      list.value = data
      pagination.total = data.length || 0
    } else {
      list.value = data?.items || []
      pagination.total = data?.total || 0
    }
  } catch (error) {
    ElMessage.error('获取评论列表失败')
    console.error('获取评论列表失败:', error)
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
  selectedComments.value = selection
}

async function setStatus(row, status) {
  try {
    await commentsApi.update(row.id, { status })
    ElMessage.success('状态更新成功')
    fetchList()
  } catch (error) {
    ElMessage.error('状态更新失败')
    console.error('状态更新失败:', error)
  }
}

async function onDelete(row) {
  try {
    await commentsApi.remove(row.id)
    ElMessage.success('删除成功')
    fetchList()
  } catch (error) {
    ElMessage.error('删除失败')
    console.error('删除评论失败:', error)
  }
}

function batchApprove() {
  batchSetStatus(1)
}

function batchHide() {
  batchSetStatus(0)
}

async function batchSetStatus(status) {
  if (selectedComments.value.length === 0) {
    ElMessage.warning('请先选择评论')
    return
  }
  loading.value = true
  try {
    await Promise.all(selectedComments.value.map((row) => commentsApi.update(row.id, { status })))
    ElMessage.success(status === 1 ? '批量通过成功' : '批量隐藏成功')
    selectedComments.value = []
    fetchList()
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || '批量操作失败')
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  fetchUsers()
  fetchItems()
  fetchList()
})
</script>

<style scoped>
.comment-list-page {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.comment-info {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.comment-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.user-info {
  display: flex;
  align-items: center;
  gap: 8px;
}

.user-avatar {
  border: 1px solid rgba(52, 133, 87, 0.24);
  background: rgba(245, 230, 203, 0.72);
}

.username {
  font-size: 13px;
  font-weight: 600;
  color: var(--paper-text);
}

.comment-content {
  padding: 10px 12px;
  border-radius: 10px;
  border: 1px solid rgba(52, 133, 87, 0.18);
  background: rgba(232, 247, 237, 0.5);
  color: var(--paper-text-muted);
  line-height: 1.5;
}

.meta-time {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  font-size: 12px;
  color: var(--paper-text-muted);
}

.muted {
  color: var(--paper-text-subtle);
}
</style>
