<template>
  <div class="card detail-page" v-loading="loading">
    <div class="page-header">
      <div>
        <h2 class="page-title">用户详情</h2>
        <p class="page-desc">查看账号资料与状态信息</p>
      </div>
      <div class="page-actions">
        <el-button @click="$router.back()">返回</el-button>
        <el-button type="primary" @click="$router.push(`/app/users/${id}/edit`)">编辑</el-button>
      </div>
    </div>

    <div class="profile-overview">
      <el-avatar :size="72" :src="img(data.avatar)" class="profile-avatar" />
      <div class="profile-text">
        <h3>{{ data.username || '-' }}</h3>
        <p>{{ data.email || '-' }}</p>
      </div>
      <el-tag :type="data.status === 1 ? 'success' : 'info'" size="large">
        {{ data.status === 1 ? '正常' : '禁用' }}
      </el-tag>
    </div>

    <el-descriptions :column="2" border>
      <el-descriptions-item label="用户 ID">{{ data.id }}</el-descriptions-item>
      <el-descriptions-item label="用户名">{{ data.username }}</el-descriptions-item>
      <el-descriptions-item label="邮箱">{{ data.email }}</el-descriptions-item>
      <el-descriptions-item label="手机号">{{ data.phone || '-' }}</el-descriptions-item>
      <el-descriptions-item label="昵称">{{ data.nickname || '-' }}</el-descriptions-item>
      <el-descriptions-item label="角色">{{ data.role === 'admin' ? '管理员' : '普通用户' }}</el-descriptions-item>
      <el-descriptions-item label="账号状态">
        <el-tag :type="data.status === 1 ? 'success' : 'info'">
          {{ data.status === 1 ? '正常' : '禁用' }}
        </el-tag>
      </el-descriptions-item>
      <el-descriptions-item label="头像">
        <el-avatar :size="48" :src="img(data.avatar)" />
      </el-descriptions-item>
    </el-descriptions>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { usersApi } from '@/api/modules/users'
import { resolveFileUrl } from '@/utils/file'
import { ElMessage } from 'element-plus'

const route = useRoute()
const id = route.params.id
const data = ref({})
const loading = ref(false)
const img = (v) => resolveFileUrl(v)

async function fetchDetail() {
  loading.value = true
  try {
    const { data: d } = await usersApi.get(id)
    data.value = d
  } catch (error) {
    data.value = {}
    ElMessage.error(error?.response?.data?.message || '获取用户详情失败')
  } finally {
    loading.value = false
  }
}

onMounted(fetchDetail)
</script>

<style scoped>
.detail-page {
  display: flex;
  flex-direction: column;
  gap: 18px;
}

.profile-overview {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 14px;
  border-radius: 14px;
  border: 1px solid rgba(52, 133, 87, 0.2);
  background: rgba(232, 247, 237, 0.56);
}

.profile-avatar {
  border: 2px solid rgba(52, 133, 87, 0.24);
}

.profile-text h3 {
  margin: 0;
  font-size: 20px;
  color: var(--paper-text);
}

.profile-text p {
  margin: 4px 0 0;
  font-size: 13px;
  color: var(--paper-text-muted);
}
</style>
