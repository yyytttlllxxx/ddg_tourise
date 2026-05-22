<template>
  <div class="config-list-page">
    <div class="page-header">
      <div>
        <h2 class="page-title">参数配置</h2>
        <p class="page-desc">管理系统参数与运行配置项</p>
      </div>
      <div class="page-actions">
        <el-input
          v-model="query.search"
          placeholder="搜索配置键 / 说明"
          class="search-input"
          clearable
          @clear="onSearch"
          @keyup.enter="onSearch"
        >
          <template #prefix>
            <el-icon><Search /></el-icon>
          </template>
        </el-input>
        <el-select v-model="query.type" placeholder="类型筛选" class="type-filter" @change="onSearch">
          <el-option label="全部" value="" />
          <el-option label="字符串" value="string" />
          <el-option label="数字" value="number" />
          <el-option label="布尔值" value="boolean" />
          <el-option label="JSON" value="json" />
        </el-select>
        <el-button type="primary" :icon="Plus" @click="$router.push('/app/configs/create')">新增配置</el-button>
      </div>
    </div>

    <div class="card table-card">
      <div class="card-header">
        <div class="table-info">
          <span class="total-count">共 {{ pagination.total || 0 }} 项配置</span>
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

        <el-table-column label="配置信息" min-width="250">
          <template #default="{ row }">
            <div class="config-info">
              <div class="config-header">
                <div class="config-key">{{ row.config_key }}</div>
                <el-tag size="small" :type="getTypeTagType(row.config_type)">{{ getTypeLabel(row.config_type) }}</el-tag>
              </div>
              <div class="config-desc" v-if="row.description">{{ row.description }}</div>
            </div>
          </template>
        </el-table-column>

        <el-table-column label="配置值" min-width="220">
          <template #default="{ row }">
            <div class="config-value">
              <div class="value-display" :class="{ 'is-json': row.config_type === 'json' }">
                {{ formatValue(row.config_value, row.config_type) }}
              </div>
              <el-button size="small" text type="primary" @click="copyValue(row.config_value)">
                <el-icon><CopyDocument /></el-icon>
              </el-button>
            </div>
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
              <el-button size="small" text type="primary" @click="$router.push(`/app/configs/${row.id}/edit`)">编辑</el-button>
              <el-popconfirm title="确认删除该配置？" @confirm="onDelete(row)" width="200">
                <template #reference>
                  <el-button size="small" text type="danger">删除</el-button>
                </template>
              </el-popconfirm>
            </div>
          </template>
        </el-table-column>
      </el-table>

      <div class="table-footer">
        <div class="batch-actions" v-if="selectedConfigs.length > 0">
          <span class="selected-info">已选择 {{ selectedConfigs.length }} 项配置</span>
          <el-button size="small" @click="exportConfigs">导出配置</el-button>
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
import { configsApi } from '@/api/modules/configs'
import { ElMessage } from 'element-plus'
import { Search, Plus, Refresh, CopyDocument, Clock } from '@element-plus/icons-vue'

const list = ref([])
const loading = ref(false)
const selectedConfigs = ref([])
const query = reactive({ page: 1, per_page: 10, search: '', type: '' })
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

function getTypeTagType(type) {
  const typeMap = {
    string: 'primary',
    number: 'success',
    boolean: 'warning',
    json: 'info'
  }
  return typeMap[type] || 'primary'
}

function getTypeLabel(type) {
  const labelMap = {
    string: '字符串',
    number: '数字',
    boolean: '布尔值',
    json: 'JSON'
  }
  return labelMap[type] || type
}

function formatValue(value, type) {
  if (!value && value !== 0 && value !== false) return '-'

  if (type === 'json') {
    try {
      return JSON.stringify(JSON.parse(value), null, 2)
    } catch (e) {
      return value
    }
  }

  if (type === 'boolean') {
    return value === true || value === 'true' ? '是' : '否'
  }

  if (typeof value === 'string' && value.length > 100) {
    return value.substring(0, 100) + '...'
  }

  return value
}

async function fetchList() {
  loading.value = true
  try {
    const params = {
      ...query,
      type: query.type === '' ? undefined : query.type
    }
    const { data } = await configsApi.list(params)
    if (Array.isArray(data)) {
      list.value = data
      pagination.total = data.length || 0
    } else {
      list.value = data?.items || []
      pagination.total = data?.total || 0
    }
  } catch (error) {
    ElMessage.error('获取配置列表失败')
    console.error('获取配置列表失败:', error)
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
  selectedConfigs.value = selection
}

async function onDelete(row) {
  try {
    await configsApi.remove(row.id)
    ElMessage.success('删除成功')
    fetchList()
  } catch (error) {
    ElMessage.error('删除失败')
    console.error('删除配置失败:', error)
  }
}

async function copyValue(value) {
  const text = String(value ?? '')
  try {
    if (navigator.clipboard?.writeText) {
      await navigator.clipboard.writeText(text)
      ElMessage.success('已复制到剪贴板')
      return
    }

    const textarea = document.createElement('textarea')
    textarea.value = text
    textarea.setAttribute('readonly', 'readonly')
    textarea.style.position = 'fixed'
    textarea.style.left = '-9999px'
    document.body.appendChild(textarea)
    textarea.select()

    const copied = document.execCommand('copy')
    document.body.removeChild(textarea)
    if (!copied) throw new Error('copy command failed')
    ElMessage.success('已复制到剪贴板')
  } catch (error) {
    try {
      const textarea = document.createElement('textarea')
      textarea.value = text
      textarea.setAttribute('readonly', 'readonly')
      textarea.style.position = 'fixed'
      textarea.style.left = '-9999px'
      document.body.appendChild(textarea)
      textarea.select()
      const copied = document.execCommand('copy')
      document.body.removeChild(textarea)
      if (copied) {
        ElMessage.success('已复制到剪贴板')
        return
      }
    } catch (_) {
      // ignore and show a final error message
    }
    ElMessage.error('复制失败，请手动复制')
  }
}

function exportConfigs() {
  const rows = selectedConfigs.value.length > 0 ? selectedConfigs.value : list.value
  if (rows.length === 0) {
    ElMessage.warning('暂无可导出的配置')
    return
  }

  try {
    const payload = rows.map((row) => ({
      id: row.id,
      config_key: row.config_key,
      config_value: row.config_value,
      config_type: row.config_type,
      description: row.description
    }))
    const blob = new Blob([JSON.stringify(payload, null, 2)], { type: 'application/json;charset=utf-8' })
    const url = URL.createObjectURL(blob)
    const link = document.createElement('a')
    link.href = url
    link.download = `system-configs-${new Date().toISOString().slice(0, 19).replace(/[:T]/g, '-')}.json`
    document.body.appendChild(link)
    link.click()
    link.remove()
    URL.revokeObjectURL(url)
    ElMessage.success('配置导出成功')
  } catch (error) {
    ElMessage.error('配置导出失败')
  }
}

onMounted(fetchList)
</script>

<style scoped>
.config-list-page {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.config-info {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.config-header {
  display: flex;
  align-items: center;
  gap: 8px;
}

.config-key {
  padding: 4px 8px;
  border-radius: 8px;
  border: 1px solid rgba(52, 133, 87, 0.2);
  background: rgba(232, 247, 237, 0.56);
  font-family: 'Consolas', 'Monaco', monospace;
  font-size: 12px;
  color: var(--paper-text);
}

.config-desc {
  font-size: 12px;
  color: var(--paper-text-muted);
}

.config-value {
  display: flex;
  align-items: flex-start;
  gap: 8px;
}

.value-display {
  flex: 1;
  max-height: 96px;
  overflow-y: auto;
  padding: 10px;
  border-radius: 10px;
  border: 1px solid rgba(52, 133, 87, 0.18);
  background: rgba(232, 247, 237, 0.5);
  font-family: 'Consolas', 'Monaco', monospace;
  font-size: 12px;
  color: var(--paper-text-muted);
  line-height: 1.5;
  word-break: break-all;
}

.value-display.is-json {
  white-space: pre-wrap;
}

.meta-time {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  font-size: 12px;
  color: var(--paper-text-muted);
}
</style>
