<template>
  <div class="forum-list-page">
    <div class="page-header">
      <div>
        <h2 class="page-title">游记帖子</h2>
        <p class="page-desc">管理游记帖子内容与可见状态</p>
      </div>
      <div class="page-actions">
        <el-input
          v-model="query.search"
          placeholder="搜索标题 / 用户"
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
          <el-option label="显示" :value="1" />
          <el-option label="隐藏" :value="0" />
        </el-select>
      </div>
    </div>

    <div class="card table-card">
      <div class="card-header">
        <div class="table-info">
          <span class="total-count">共 {{ pagination.total || 0 }} 篇帖子</span>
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

        <el-table-column label="帖子信息" min-width="260">
          <template #default="{ row }">
            <div class="post-info">
              <div class="post-title">{{ row.title }}</div>
              <div class="post-meta">
                <el-tag size="small" type="info">{{ row.category || '未分类' }}</el-tag>
                <span>by {{ row.user?.nickname || row.user?.username || `用户${row.user_id || ''}` }}</span>
              </div>
              <div class="post-content" v-if="row.content">
                {{ row.content.substring(0, 100) }}{{ row.content.length > 100 ? '...' : '' }}
              </div>
            </div>
          </template>
        </el-table-column>

        <el-table-column label="互动数据" min-width="160">
          <template #default="{ row }">
            <div class="stats-info">
              <div class="stat-item"><el-icon><View /></el-icon><span>浏览 {{ row.view_count || 0 }}</span></div>
              <div class="stat-item"><el-icon><ChatDotRound /></el-icon><span>回复 {{ row.reply_count || 0 }}</span></div>
              <div class="stat-item"><el-icon><Star /></el-icon><span>点赞 {{ row.like_count || 0 }}</span></div>
            </div>
          </template>
        </el-table-column>

        <el-table-column prop="status" label="状态" width="86">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'warning'" size="small">
              {{ row.status === 1 ? '显示' : '隐藏' }}
            </el-tag>
          </template>
        </el-table-column>

        <el-table-column prop="created_at" label="发布时间" width="150">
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
              <el-button size="small" text type="primary" @click="$router.push(`/app/forum/posts/${row.id}`)">详情</el-button>
              <el-button size="small" text type="success" @click="setStatus(row, 1)" v-if="row.status !== 1">显示</el-button>
              <el-button size="small" text type="warning" @click="setStatus(row, 0)" v-if="row.status !== 0">隐藏</el-button>
              <el-popconfirm title="确认删除该帖子？" @confirm="onDelete(row)" width="200">
                <template #reference>
                  <el-button size="small" text type="danger">删除</el-button>
                </template>
              </el-popconfirm>
            </div>
          </template>
        </el-table-column>
      </el-table>

      <div class="table-footer">
        <div class="batch-actions" v-if="selectedPosts.length > 0">
          <span class="selected-info">已选择 {{ selectedPosts.length }} 篇帖子</span>
          <el-button size="small" @click="batchShow">批量显示</el-button>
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
import { forumApi } from '@/api/modules/forum'
import { ElMessage } from 'element-plus'
import { Search, Refresh, View, ChatDotRound, Star, Clock } from '@element-plus/icons-vue'

const list = ref([])
const loading = ref(false)
const selectedPosts = ref([])
const query = reactive({ page: 1, per_page: 10, search: '', status: '' })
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
    const params = {
      ...query,
      status: query.status === '' ? undefined : query.status
    }
    const { data } = await forumApi.posts(params)
    if (Array.isArray(data)) {
      list.value = data
      pagination.total = data.length || 0
    } else {
      list.value = data?.posts || data?.items || []
      pagination.total = data?.total || 0
    }
  } catch (error) {
    ElMessage.error('获取帖子列表失败')
    console.error('获取帖子列表失败:', error)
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
  selectedPosts.value = selection
}

async function setStatus(row, status) {
  try {
    await forumApi.updatePost(row.id, { status })
    ElMessage.success('状态更新成功')
    fetchList()
  } catch (error) {
    ElMessage.error('状态更新失败')
    console.error('状态更新失败:', error)
  }
}

async function onDelete(row) {
  try {
    await forumApi.removePost(row.id)
    ElMessage.success('删除成功')
    fetchList()
  } catch (error) {
    ElMessage.error('删除失败')
    console.error('删除帖子失败:', error)
  }
}

function batchShow() {
  batchSetStatus(1)
}

function batchHide() {
  batchSetStatus(0)
}

async function batchSetStatus(status) {
  if (selectedPosts.value.length === 0) {
    ElMessage.warning('请先选择帖子')
    return
  }
  loading.value = true
  try {
    await Promise.all(selectedPosts.value.map((row) => forumApi.updatePost(row.id, { status })))
    ElMessage.success(status === 1 ? '批量显示成功' : '批量隐藏成功')
    selectedPosts.value = []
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
.forum-list-page {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.post-info {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.post-title {
  font-size: 15px;
  font-weight: 600;
  color: var(--paper-text);
}

.post-meta {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 12px;
  color: var(--paper-text-muted);
}

.post-content {
  padding: 10px 12px;
  border-radius: 10px;
  border: 1px solid rgba(52, 133, 87, 0.18);
  background: rgba(232, 247, 237, 0.5);
  color: var(--paper-text-muted);
  line-height: 1.5;
}

.stats-info {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.stat-item {
  display: inline-flex;
  align-items: center;
  gap: 6px;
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
