<template>
  <div class="post-detail-page">
    <div class="card" v-loading="loading">
      <div class="page-header">
        <div>
          <h2 class="page-title">帖子详情</h2>
          <p class="page-desc">查看帖子信息与状态</p>
        </div>
        <div class="page-actions">
          <el-button @click="$router.back()">返回</el-button>
          <el-button type="primary" @click="updateStatus(1)">显示</el-button>
          <el-button type="warning" @click="updateStatus(0)">隐藏</el-button>
          <el-popconfirm title="确认删除该帖子？" @confirm="remove()">
            <template #reference>
              <el-button type="danger">删除</el-button>
            </template>
          </el-popconfirm>
        </div>
      </div>

      <el-descriptions :column="2" border>
        <el-descriptions-item label="帖子 ID">{{ post.id }}</el-descriptions-item>
        <el-descriptions-item label="状态">
          <el-tag :type="post.status === 1 ? 'success' : 'info'">{{ post.status === 1 ? '显示' : '隐藏' }}</el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="标题" :span="2">{{ post.title }}</el-descriptions-item>
        <el-descriptions-item label="分类">{{ post.category || '-' }}</el-descriptions-item>
        <el-descriptions-item label="发布时间">{{ post.created_at || '-' }}</el-descriptions-item>
        <el-descriptions-item label="内容" :span="2">{{ post.content || '-' }}</el-descriptions-item>
      </el-descriptions>
    </div>

    <div class="card">
      <div class="card-header">
        <h3 class="section-title">回复列表</h3>
      </div>
      <el-table :data="replies" :loading="loadingReplies" class="modern-table">
        <el-table-column type="index" width="60" />
        <el-table-column prop="id" label="ID" width="90" />
        <el-table-column prop="content" label="内容" min-width="260" />
        <el-table-column prop="like_count" label="点赞" width="100" />
        <el-table-column prop="created_at" label="时间" width="180" />
      </el-table>
      <div class="table-footer">
        <div></div>
        <el-pagination
          background
          layout="prev, pager, next"
          :page-size="query.per_page"
          :current-page="query.page"
          @current-change="(p)=>{query.page=p; loadReplies()}"
        />
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, ref, reactive, onMounted, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { forumApi } from '@/api/modules/forum'
import { ElMessage } from 'element-plus'

const route = useRoute()
const router = useRouter()
const id = computed(() => route.params.id)
const post = ref({})
const loading = ref(false)
const replies = ref([])
const loadingReplies = ref(false)
const query = reactive({ page: 1, per_page: 10 })

async function loadDetail() {
  loading.value = true
  try {
    const { data } = await forumApi.postDetail(id.value)
    post.value = data
  } catch (error) {
    post.value = {}
    ElMessage.error('获取帖子详情失败')
  } finally {
    loading.value = false
  }
}

async function loadReplies() {
  loadingReplies.value = true
  try {
    const { data } = await forumApi.replies(id.value, query)
    replies.value = data?.replies || data || []
  } catch (error) {
    replies.value = []
    ElMessage.error('获取回复失败')
  } finally {
    loadingReplies.value = false
  }
}

async function updateStatus(status) {
  try {
    await forumApi.updatePost(id.value, { status })
    ElMessage.success('已更新状态')
    loadDetail()
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || '更新状态失败')
  }
}

async function remove() {
  try {
    await forumApi.removePost(id.value)
    ElMessage.success('删除成功')
    router.push('/app/forum/posts')
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || '删除失败')
  }
}

onMounted(() => {
  loadDetail()
  loadReplies()
})

watch(id, () => {
  query.page = 1
  loadDetail()
  loadReplies()
})
</script>

<style scoped>
.post-detail-page {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.section-title {
  margin: 0;
  font-size: 16px;
  color: var(--paper-text);
}
</style>
