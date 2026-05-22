<template>
  <div class="card form-page">
    <div class="page-header">
      <div>
        <h2 class="page-title">{{ isEdit ? '编辑用户' : '新建用户' }}</h2>
        <p class="page-desc">维护用户基础信息与账号状态</p>
      </div>
      <div class="page-actions">
        <el-button @click="$router.back()">返回</el-button>
      </div>
    </div>

    <el-form :model="form" label-width="96px" ref="formRef" class="form-shell">
      <el-row :gutter="16">
        <el-col :span="12">
          <el-form-item
            label="用户名"
            prop="username"
            :rules="[
              { required: true, message: '请输入用户名', trigger: 'blur' },
              { min: 3, message: '用户名至少 3 个字符', trigger: 'blur' }
            ]"
          >
            <el-input v-model="form.username" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item
            label="邮箱"
            prop="email"
            :rules="[
              { required: true, message: '请输入邮箱', trigger: 'blur' },
              { type: 'email', message: '请输入正确的邮箱格式', trigger: ['blur', 'change'] }
            ]"
          >
            <el-input v-model="form.email" />
          </el-form-item>
        </el-col>

        <el-col :span="12">
          <el-form-item
            v-if="!isEdit"
            label="密码"
            prop="password"
            :rules="[
              { required: true, message: '请输入密码', trigger: 'blur' },
              { min: 6, message: '密码至少 6 位', trigger: 'blur' }
            ]"
          >
            <el-input v-model="form.password" type="password" show-password />
          </el-form-item>
          <el-form-item
            v-else
            label="重置密码"
            prop="password"
            :rules="[{ validator: validatePassword, trigger: 'blur' }]"
          >
            <el-input v-model="form.password" type="password" show-password placeholder="留空则不修改" />
          </el-form-item>
        </el-col>

        <el-col :span="12">
          <el-form-item label="手机号" prop="phone" :rules="[{ validator: validatePhone, trigger: 'blur' }]">
            <el-input v-model="form.phone" />
          </el-form-item>
        </el-col>

        <el-col :span="12">
          <el-form-item label="昵称">
            <el-input v-model="form.nickname" />
          </el-form-item>
        </el-col>

        <el-col :span="12">
          <el-form-item label="角色">
            <el-select v-model="form.role" style="width: 100%">
              <el-option label="管理员" value="admin" />
              <el-option label="普通用户" value="user" />
            </el-select>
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
import { usersApi } from '@/api/modules/users'
import { ElMessage } from 'element-plus'

const route = useRoute()
const router = useRouter()
const id = computed(() => route.params.id)
const isEdit = computed(() => Boolean(id.value))
const formRef = ref()
const submitting = ref(false)
const getDefaultForm = () => ({ username: '', email: '', phone: '', nickname: '', role: 'user', status: 1, password: '' })
const form = ref(getDefaultForm())

function resetForm() {
  form.value = getDefaultForm()
  formRef.value?.clearValidate?.()
}

function validatePhone(_rule, value, callback) {
  if (!value) {
    callback()
    return
  }
  const ok = /^1\d{10}$/.test(String(value).trim())
  callback(ok ? undefined : new Error('请输入 11 位手机号'))
}

function validatePassword(_rule, value, callback) {
  if (!value) {
    callback()
    return
  }
  callback(String(value).length >= 6 ? undefined : new Error('密码至少 6 位'))
}

async function loadDetail() {
  if (!isEdit.value) {
    resetForm()
    return
  }
  try {
    const { data } = await usersApi.get(id.value)
    form.value = { ...getDefaultForm(), ...data }
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || '获取用户详情失败')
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
        if (!payload.password) delete payload.password
        await usersApi.update(id.value, payload)
        ElMessage.success('更新成功')
      } else {
        await usersApi.create(form.value)
        ElMessage.success('创建成功')
      }
      router.push('/app/users')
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
