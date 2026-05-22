<template>
  <div class="card form-page">
    <div class="page-header">
      <div>
        <h2 class="page-title">{{ isEdit ? '编辑横幅' : '新增横幅' }}</h2>
        <p class="page-desc">配置首页焦点横幅信息</p>
      </div>
      <div class="page-actions">
        <el-button @click="$router.back()">返回</el-button>
      </div>
    </div>

    <el-form :model="form" label-width="96px" ref="formRef" class="form-shell">
      <el-row :gutter="16">
        <el-col :span="12">
          <el-form-item label="标题" prop="title" :rules="[{ required: true, message: '请输入标题' }]">
            <el-input v-model="form.title" />
          </el-form-item>
        </el-col>

        <el-col :span="12">
          <el-form-item label="排序">
            <el-input-number v-model="form.sort_order" :min="0" style="width:100%" />
          </el-form-item>
        </el-col>

        <el-col :span="12">
          <el-form-item label="跳转链接">
            <el-input v-model="form.link_url" />
          </el-form-item>
        </el-col>

        <el-col :span="12">
          <el-form-item label="状态">
            <el-switch v-model="form.status" :active-value="1" :inactive-value="0" />
          </el-form-item>
        </el-col>

        <el-col :span="24">
          <el-form-item label="横幅图片">
            <el-upload
              :action="uploadUrl"
              :headers="uploadHeaders"
              :show-file-list="false"
              accept="image/*"
              :before-upload="beforeImageUpload"
              :on-error="onUploadError"
              :on-success="onUploadSuccess"
            >
              <el-button>上传图片</el-button>
            </el-upload>
            <div v-if="form.image_path" class="preview-box">
              <el-image :src="img(form.image_path)" class="banner-preview" fit="cover" />
            </div>
          </el-form-item>
        </el-col>
      </el-row>

      <div class="form-actions">
        <el-button type="primary" :loading="submitting" @click="onSubmit">保存</el-button>
        <el-button @click="$router.back()">取消</el-button>
      </div>
    </el-form>
  </div>
</template>

<script setup>
import { ref, watch, computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { bannersApi } from '@/api/modules/banners'
import { ElMessage } from 'element-plus'
import { useAuthStore } from '@/stores/auth'
import { resolveFileUrl } from '@/utils/file'

const auth = useAuthStore()
const route = useRoute()
const router = useRouter()
const id = computed(() => route.params.id)
const isEdit = computed(() => Boolean(id.value))
const formRef = ref()
const submitting = ref(false)
const getDefaultForm = () => ({ title: '', image_path: '', link_url: '', sort_order: 0, status: 1 })
const form = ref(getDefaultForm())
const img = (v) => resolveFileUrl(v)

function resetForm() {
  form.value = getDefaultForm()
  formRef.value?.clearValidate?.()
}

const uploadUrl = `${(import.meta.env.VITE_FILE_BASE || '').replace(/\/$/, '')}/api/admin/upload`
const uploadHeaders = { Authorization: `Bearer ${auth.token}` }
const resolveUploadUrl = (res) => res?.url || res?.data?.url || res?.path || res?.file_path || res?.image_path || ''

function beforeImageUpload(file) {
  if (!String(file?.type || '').startsWith('image/')) {
    ElMessage.error('仅支持上传图片文件')
    return false
  }
  return true
}

function onUploadSuccess(res) {
  const path = resolveUploadUrl(res)
  if (!path) {
    ElMessage.error('上传失败：未返回图片地址')
    return
  }
  form.value.image_path = path
  ElMessage.success('图片上传成功')
}

function onUploadError() {
  ElMessage.error('图片上传失败，请重试')
}

async function loadDetail() {
  if (!isEdit.value) {
    resetForm()
    return
  }
  try {
    const { data } = await bannersApi.get(id.value)
    form.value = { ...getDefaultForm(), ...data }
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || '获取横幅详情失败')
  }
}

async function onSubmit() {
  await formRef.value.validate(async (valid) => {
    if (!valid) return
    submitting.value = true
    try {
      if (isEdit.value) {
        const payload = { ...form.value }
        delete payload.id
        await bannersApi.update(id.value, payload)
        ElMessage.success('更新成功')
      } else {
        await bannersApi.create(form.value)
        ElMessage.success('创建成功')
      }
      router.push('/app/banners')
    } catch (error) {
      ElMessage.error(error?.response?.data?.message || '保存失败')
    } finally {
      submitting.value = false
    }
  })
}

watch(() => id.value, loadDetail, { immediate: true })
</script>

<style scoped>
.form-page {
  padding: 22px;
}

.preview-box {
  margin-top: 10px;
}

.banner-preview {
  width: 220px;
  height: 124px;
  border-radius: 10px;
  border: 1px solid rgba(52, 133, 87, 0.24);
}
</style>
