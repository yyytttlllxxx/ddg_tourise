<template>
  <div class="card detail-page" v-loading="loading">
    <div class="page-header">
      <div>
        <h2 class="page-title">评论详情</h2>
        <p class="page-desc">查看评论内容并处理状态</p>
      </div>
      <div class="page-actions">
        <el-button @click="$router.back()">返回</el-button>
      </div>
    </div>

    <el-descriptions :column="2" border>
      <el-descriptions-item label="评论 ID">{{ data.id }}</el-descriptions-item>
      <el-descriptions-item label="用户 ID">{{ data.user_id }}</el-descriptions-item>
      <el-descriptions-item label="景点 ID">{{ data.item_id }}</el-descriptions-item>
      <el-descriptions-item label="评分">{{ data.rating }}</el-descriptions-item>
      <el-descriptions-item label="状态">
        <el-tag :type="data.status === 1 ? 'success' : 'info'">{{ data.status === 1 ? '通过' : '隐藏' }}</el-tag>
      </el-descriptions-item>
      <el-descriptions-item label="创建时间">{{ data.created_at || '-' }}</el-descriptions-item>
      <el-descriptions-item label="内容" :span="2">{{ data.content || '-' }}</el-descriptions-item>
    </el-descriptions>

    <div class="form-actions">
      <el-button type="primary" @click="updateStatus(1)">设为通过</el-button>
      <el-button type="warning" @click="updateStatus(0)">设为隐藏</el-button>
      <el-popconfirm title="确认删除该评论？" @confirm="remove()">
        <template #reference>
          <el-button type="danger">删除</el-button>
        </template>
      </el-popconfirm>
    </div>
  </div>
</template>

<script setup>
import { computed, ref, onMounted, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { commentsApi } from '@/api/modules/comments'
import { ElMessage } from 'element-plus'

const route = useRoute()
const router = useRouter()
const id = computed(() => route.params.id)
const data = ref({})
const loading = ref(false)

async function fetchDetail() {
  loading.value = true
  try {
    const { data: d } = await commentsApi.get(id.value)
    data.value = d
  } catch (error) {
    data.value = {}
    ElMessage.error('获取评论详情失败')
  } finally {
    loading.value = false
  }
}

async function updateStatus(status) {
  try {
    await commentsApi.update(id.value, { status })
    ElMessage.success('已更新状态')
    fetchDetail()
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || '更新状态失败')
  }
}

async function remove() {
  try {
    await commentsApi.remove(id.value)
    ElMessage.success('删除成功')
    router.push('/app/comments')
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || '删除失败')
  }
}

onMounted(fetchDetail)
watch(id, fetchDetail)
</script>

<style scoped>
.detail-page {
  display: flex;
  flex-direction: column;
  gap: 16px;
}
</style>
