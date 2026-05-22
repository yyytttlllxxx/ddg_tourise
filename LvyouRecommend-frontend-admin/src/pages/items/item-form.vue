<template>
  <div class="card form-page">
    <div class="page-header">
      <div>
        <h2 class="page-title">{{ isEdit ? '编辑景点' : '新建内容' }}</h2>
        <p class="page-desc">维护景点基础信息、景点详情和素材</p>
      </div>
      <div class="page-actions">
        <el-button @click="$router.back()">返回</el-button>
      </div>
    </div>

    <el-form :model="form" label-width="96px" ref="formRef" class="form-shell">
      <el-row :gutter="16">
        <el-col :span="12">
          <el-form-item label="景点名称" prop="name" :rules="[{ required: true, message: '请输入名称' }]">
            <el-input v-model="form.name" />
          </el-form-item>
        </el-col>

        <el-col :span="12">
          <el-form-item label="分类" prop="category_id" :rules="[{ required: true, message: '请选择分类' }]">
            <el-select v-model="form.category_id" style="width:100%">
              <el-option v-for="c in categories" :key="c.id" :label="c.name" :value="c.id" />
            </el-select>
          </el-form-item>
        </el-col>

        <el-col :span="24">
          <el-form-item label="景点简介">
            <el-input type="textarea" v-model="form.summary" :rows="3" />
          </el-form-item>
        </el-col>

        <el-col :span="24">
          <el-form-item label="景点详情">
            <div class="wang-editor-container">
              <Toolbar :editor="editorRef" :defaultConfig="toolbarConfig" class="wang-editor-toolbar" />
              <Editor v-model="form.detail" :defaultConfig="editorConfig" @onCreated="handleCreated" class="wang-editor-content" />
            </div>
          </el-form-item>
        </el-col>

        <el-col :span="12">
          <el-form-item label="封面图片">
            <el-upload
              :action="uploadUrl"
              :headers="uploadHeaders"
              :show-file-list="false"
              accept="image/*"
              :before-upload="beforeImageUpload"
              :on-error="onUploadError"
              :on-success="onCoverUploadSuccess"
            >
              <el-button>上传封面</el-button>
            </el-upload>
            <div v-if="form.cover_image" class="preview-box">
              <el-image :src="img(form.cover_image)" class="cover-preview" fit="cover" />
            </div>
          </el-form-item>
        </el-col>

        <el-col :span="12">
          <el-form-item label="资料附件">
            <el-upload
              :action="uploadUrl"
              :headers="uploadHeaders"
              :show-file-list="false"
              accept="image/*"
              :before-upload="beforeImageUpload"
              :on-error="onUploadError"
              :on-success="onAttachmentUploadSuccess"
            >
              <el-button>上传附件</el-button>
            </el-upload>
            <div v-if="form.file_path" class="file-path">{{ form.file_path }}</div>
          </el-form-item>
        </el-col>

        <el-col :span="8">
          <el-form-item label="状态">
            <el-switch v-model="form.status" :active-value="1" :inactive-value="0" />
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
import { ref, watch, onMounted, computed, onBeforeUnmount, shallowRef } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { itemsApi } from '@/api/modules/items'
import { categoriesApi } from '@/api/modules/categories'
import { ElMessage } from 'element-plus'
import { resolveFileUrl } from '@/utils/file'
import { Editor, Toolbar } from '@wangeditor/editor-for-vue'
import '@wangeditor/editor/dist/css/style.css'
import { useAuthStore } from '@/stores/auth'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
const id = computed(() => route.params.id)
const isEdit = computed(() => Boolean(id.value))
const formRef = ref()
const submitting = ref(false)
const getDefaultForm = () => ({
  name: '',
  category_id: null,
  summary: '',
  detail: '<p></p>',
  cover_image: '',
  file_path: '',
  price: null,
  status: 1
})
const form = ref(getDefaultForm())
const categories = ref([])
const img = (v) => resolveFileUrl(v)

function resetForm() {
  form.value = getDefaultForm()
  formRef.value?.clearValidate?.()
}

const editorRef = shallowRef(null)
const toolbarConfig = {}
const editorConfig = { placeholder: '请输入景点详情...' }
const handleCreated = (editor) => { editorRef.value = editor }
onBeforeUnmount(() => {
  const editor = editorRef.value
  if (editor) editor.destroy()
})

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

function onCoverUploadSuccess(res) {
  const path = resolveUploadUrl(res)
  if (!path) {
    ElMessage.error('封面上传失败：未返回文件地址')
    return
  }
  form.value.cover_image = path
  ElMessage.success('封面上传成功')
}

function onAttachmentUploadSuccess(res) {
  const path = resolveUploadUrl(res)
  if (!path) {
    ElMessage.error('附件上传失败：未返回文件地址')
    return
  }
  form.value.file_path = path
  ElMessage.success('附件上传成功')
}

function onUploadError() {
  ElMessage.error('上传失败，请稍后重试')
}

editorConfig.MENU_CONF = editorConfig.MENU_CONF || {}
editorConfig.MENU_CONF.uploadImage = {
  server: uploadUrl,
  fieldName: 'file',
  headers: uploadHeaders,
  maxFileSize: 10 * 1024 * 1024,
  onProgress(progress) {},
  onSuccess(file, res) {},
  onFailed(file, res) {
    console.error('WangEditor upload failed:', file?.name, res)
    ElMessage.error(res?.message || '图片上传失败')
  },
  onError(file, err, res) {
    console.error('WangEditor upload error:', file?.name, err, res)
    if (String(err)?.includes('exceeds maximum allowed size')) {
      ElMessage.error('图片过大，请选择不超过 10MB 的图片')
    } else {
      ElMessage.error('图片上传出错，请稍后重试')
    }
  },
  customInsert(res, insertFn) {
    try {
      const rawUrl = res?.url || res?.data?.url
      if (!rawUrl) return
      const fullUrl = resolveFileUrl(rawUrl)
      insertFn(fullUrl, res?.filename || '', fullUrl)
    } catch (e) {
      console.error('WangEditor customInsert error:', e)
    }
  },
}

async function loadDetail() {
  if (!isEdit.value) {
    resetForm()
    return
  }
  try {
    const response = await itemsApi.get(id.value)
    const payload = response?.data ?? response
    const data = payload?.data ?? payload?.item ?? payload
    form.value = {
      ...getDefaultForm(),
      ...(data || {}),
      price: data?.price ?? 0,
      detail: data?.detail ?? '<p></p>'
    }
  } catch (error) {
    console.error('Load Detail Error:', error)
    ElMessage.error(error?.response?.data?.message || '获取景点详情失败')
  }
}

async function loadCategories() {
  try {
    const { data } = await categoriesApi.list({ page: 1, per_page: 100 })
    categories.value = Array.isArray(data) ? data : (data?.items || data?.categories || [])
  } catch (error) {
    categories.value = []
    ElMessage.error(error?.response?.data?.message || '获取分类列表失败')
  }
}

async function onSubmit() {
  if (!formRef.value) return
  try {
    await formRef.value.validate()
  } catch {
    return
  }

  submitting.value = true
  try {
    if (isEdit.value) {
      const payload = { ...form.value }
      delete payload.id
      await itemsApi.update(id.value, payload)
      ElMessage.success('更新成功')
    } else {
      await itemsApi.create(form.value)
      ElMessage.success('创建成功')
    }
    router.push('/app/items')
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || '保存失败')
  } finally {
    submitting.value = false
  }
}

onMounted(() => {
  loadCategories()
})

watch(() => id.value, loadDetail, { immediate: true })
</script>

<style scoped>
.form-page {
  padding: 22px;
}

.wang-editor-container {
  width: 100%;
  border: 1px solid rgba(52, 133, 87, 0.24);
  border-radius: 12px;
  overflow: hidden;
  background: rgba(255, 251, 242, 0.95);
}

.wang-editor-toolbar {
  border: none !important;
  border-bottom: 1px solid rgba(52, 133, 87, 0.2) !important;
}

.wang-editor-content {
  border: none !important;
  height: 360px;
  min-height: 320px;
  width: 100%;
}

:deep(.w-e-text-container) {
  min-height: 320px !important;
}

:deep(.w-e-scroll) {
  min-height: 320px !important;
}

.preview-box {
  margin-top: 10px;
}

.cover-preview {
  width: 110px;
  height: 140px;
  border-radius: 10px;
  border: 1px solid rgba(52, 133, 87, 0.22);
}

.file-path {
  margin-top: 8px;
  font-size: 12px;
  color: var(--paper-text-muted);
  word-break: break-all;
}
</style>
