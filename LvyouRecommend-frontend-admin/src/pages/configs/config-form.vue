<template>
  <div class="card form-page">
    <div class="page-header">
      <div>
        <h2 class="page-title">{{ isEdit ? '编辑配置' : '新增配置' }}</h2>
        <p class="page-desc">维护系统参数键值与说明信息</p>
      </div>
      <div class="page-actions">
        <el-button @click="$router.back()">返回</el-button>
      </div>
    </div>

    <el-form :model="form" label-width="100px" ref="formRef" class="form-shell">
      <el-row :gutter="16">
        <el-col :span="12">
          <el-form-item label="配置键" prop="config_key" :rules="[{ required: true, message: '请输入配置键' }]">
            <el-input v-model="form.config_key" :disabled="isEdit" />
          </el-form-item>
        </el-col>

        <el-col :span="12">
          <el-form-item label="类型">
            <el-input v-model="form.config_type" placeholder="string / number / boolean / json" />
          </el-form-item>
        </el-col>

        <el-col :span="24">
          <el-form-item label="配置值">
            <el-input type="textarea" v-model="form.config_value" :rows="4" />
          </el-form-item>
        </el-col>

        <el-col :span="24">
          <el-form-item label="说明">
            <el-input v-model="form.description" />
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
import { configsApi } from '@/api/modules/configs'
import { ElMessage } from 'element-plus'

const route = useRoute()
const router = useRouter()
const id = computed(() => route.params.id)
const isEdit = computed(() => Boolean(id.value))
const formRef = ref()
const submitting = ref(false)
const getDefaultForm = () => ({ config_key: '', config_value: '', config_type: '', description: '' })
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
    const { data } = await configsApi.get(id.value)
    form.value = { ...getDefaultForm(), ...data }
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || '获取配置详情失败')
  }
}

async function onSubmit() {
  if (submitting.value) return
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) {
    ElMessage.warning('请先完善必填项')
    return
  }

  submitting.value = true
  try {
    if (isEdit.value) {
      const payload = { ...form.value }
      delete payload.id
      await configsApi.update(id.value, payload)
      ElMessage.success('更新成功')
    } else {
      await configsApi.create(form.value)
      ElMessage.success('创建成功')
    }
    router.push('/app/configs')
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || '保存失败')
  } finally {
    submitting.value = false
  }
}

watch(() => id.value, loadDetail, { immediate: true })
</script>

<style scoped>
.form-page {
  padding: 22px;
}
</style>
