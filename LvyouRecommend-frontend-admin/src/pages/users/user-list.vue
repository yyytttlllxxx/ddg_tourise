<template>
  <div class="user-list-page">
    <div class="page-header">
      <div>
        <h2 class="page-title">用户管理</h2>
        <p class="page-desc">维护账号信息、角色权限与状态</p>
      </div>
      <div class="page-actions">
        <el-input
          v-model="query.search"
          placeholder="搜索用户名 / 邮箱"
          class="search-input"
          clearable
          @clear="onSearch"
          @keyup.enter="onSearch"
        >
          <template #prefix>
            <el-icon><Search /></el-icon>
          </template>
        </el-input>
        <el-button type="primary" :icon="Plus" @click="$router.push('/app/users/create')">
          新建用户
        </el-button>
      </div>
    </div>

    <div class="card table-card">
      <div class="card-header">
        <div class="table-info">
          <span class="total-count">共 {{ pagination.total || 0 }} 位用户</span>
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

        <el-table-column label="用户信息" min-width="200">
          <template #default="{ row }">
            <div class="user-info">
              <el-avatar :size="40" :src="img(row.avatar)" class="user-avatar">
                <el-icon><User /></el-icon>
              </el-avatar>
              <div class="user-details">
                <div class="user-name">{{ row.username }}</div>
                <div class="user-email">{{ row.email }}</div>
              </div>
            </div>
          </template>
        </el-table-column>

        <el-table-column prop="phone" label="手机号" width="126">
          <template #default="{ row }">
            <span class="phone-number">{{ row.phone || '-' }}</span>
          </template>
        </el-table-column>

        <el-table-column prop="role" label="角色" width="96">
          <template #default="{ row }">
            <el-tag :type="row.role === 'admin' ? 'danger' : 'primary'" size="small">
              {{ row.role === 'admin' ? '管理员' : '普通用户' }}
            </el-tag>
          </template>
        </el-table-column>

        <el-table-column prop="status" label="状态" width="90">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'info'" size="small">
              {{ row.status === 1 ? '正常' : '禁用' }}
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
              <el-button size="small" text type="primary" @click="$router.push(`/app/users/${row.id}`)">
                详情
              </el-button>
              <el-button size="small" text type="primary" @click="$router.push(`/app/users/${row.id}/edit`)">
                编辑
              </el-button>
              <el-popconfirm title="确认删除该用户？" @confirm="onDelete(row)" width="200">
                <template #reference>
                  <el-button size="small" text type="danger">删除</el-button>
                </template>
              </el-popconfirm>
            </div>
          </template>
        </el-table-column>
      </el-table>

      <div class="table-footer">
        <div class="batch-actions" v-if="selectedUsers.length > 0">
          <span class="selected-info">已选择 {{ selectedUsers.length }} 位用户</span>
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
import { usersApi } from '@/api/modules/users'
import { ElMessage } from 'element-plus'
import { resolveFileUrl } from '@/utils/file'
import { Search, Plus, Refresh, User, Clock } from '@element-plus/icons-vue'

const list = ref([])
const loading = ref(false)
const selectedUsers = ref([])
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
    const { data } = await usersApi.list(query)
    if (Array.isArray(data)) {
      list.value = data
      pagination.total = data.length || 0
    } else {
      list.value = data?.items || []
      pagination.total = data?.total || 0
    }
  } catch (error) {
    ElMessage.error('获取用户列表失败')
    console.error('获取用户列表失败:', error)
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
  selectedUsers.value = selection
}

async function batchUpdateStatus(status) {
  if (selectedUsers.value.length === 0) {
    ElMessage.warning('请先选择用户')
    return
  }
  loading.value = true
  try {
    await Promise.all(selectedUsers.value.map((row) => usersApi.update(row.id, { status })))
    ElMessage.success(status === 1 ? '批量启用成功' : '批量禁用成功')
    selectedUsers.value = []
    fetchList()
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || '批量操作失败')
  } finally {
    loading.value = false
  }
}

async function onDelete(row) {
  try {
    await usersApi.remove(row.id)
    ElMessage.success('删除成功')
    fetchList()
  } catch (error) {
    ElMessage.error('删除失败')
    console.error('删除用户失败:', error)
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
.user-list-page {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.user-info {
  display: flex;
  align-items: center;
  gap: 10px;
}

.user-avatar {
  border: 1px solid rgba(52, 133, 87, 0.25);
  background: rgba(245, 230, 203, 0.72);
}

.user-name {
  font-weight: 600;
  color: var(--paper-text);
}

.user-email {
  font-size: 12px;
  color: var(--paper-text-muted);
}

.phone-number {
  font-family: 'Consolas', 'Monaco', monospace;
  color: var(--paper-text-muted);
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
