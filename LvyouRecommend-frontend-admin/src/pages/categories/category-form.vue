<template>
  <div class="card form-page">
    <div class="page-header">
      <div>
        <h2 class="page-title">{{ isEdit ? '编辑分类' : '新建分类' }}</h2>
        <p class="page-desc">设置分类名称、排序与状态</p>
      </div>
      <div class="page-actions">
        <el-button @click="$router.back()">返回</el-button>
      </div>
    </div>

    <el-form :model="form" label-width="96px" ref="formRef" class="form-shell">
      <el-row :gutter="16">
        <el-col :span="12">
          <el-form-item label="分类名称" prop="name" :rules="[{ required: true, message: '请输入名称' }]">
            <el-input v-model="form.name" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="排序">
            <el-input-number v-model="form.sort_order" :min="0" style="width: 100%" />
          </el-form-item>
        </el-col>
        <el-col :span="24">
          <el-form-item label="描述">
            <el-input type="textarea" v-model="form.description" :rows="4" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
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
import { ref, watch, computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { categoriesApi } from '@/api/modules/categories'
import { ElMessage } from 'element-plus'

const route = useRoute()
const router = useRouter()
const id = computed(() => route.params.id)
const isEdit = computed(() => Boolean(id.value))
const formRef = ref()
const submitting = ref(false)

const getDefaultForm = () => ({ name: '', description: '', sort_order: 0, status: 1 })
const form = ref(getDefaultForm())

function resetForm() {
  form.value = getDefaultForm()
  formRef.value?.clearValidate?.()
}

async function loadDetail() {
  if (!isEdit.value) {
    resetForm()
    return
  }
  try {
    const { data } = await categoriesApi.get(id.value)
    form.value = { ...getDefaultForm(), ...data }
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || '获取分类详情失败')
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
        await categoriesApi.update(id.value, payload)
        ElMessage.success('更新成功')
      } else {
        await categoriesApi.create(form.value)
        ElMessage.success('创建成功')
      }
      router.push('/app/categories')
    } catch (error) {
      ElMessage.error(error?.response?.data?.message || (isEdit.value ? '更新失败' : '创建失败'))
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
</style>
