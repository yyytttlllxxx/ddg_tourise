<template>
  <div class="auth-wrap">
    <div class="card auth-card">
      <div class="auth-grid">
        <div class="intro">
          <span class="pill">欢迎回来</span>
          <h2>登录旅游规划系统</h2>
          <p class="muted">登录后可同步收藏、评分记录与社区互动内容，获得更贴合的推荐和规划结果。</p>
          <ul class="highlights">
            <li>同步个人清单与出行偏好</li>
            <li>查看专属推荐与热门榜单</li>
            <li>参与社区讨论</li>
          </ul>
        </div>

        <div class="form">
          <el-form :model="form" :rules="rules" ref="formRef" label-position="top">
            <el-form-item label="用户名或邮箱" prop="username">
              <el-input v-model="form.username" placeholder="请输入用户名或邮箱" clearable />
            </el-form-item>
            <el-form-item label="密码" prop="password">
              <el-input v-model="form.password" :type="showPwd ? 'text' : 'password'" placeholder="请输入密码" show-password />
            </el-form-item>
            <div class="row">
              <el-checkbox v-model="remember">记住登录状态</el-checkbox>
              <RouterLink to="/register">还没有账号？去注册</RouterLink>
            </div>
            <el-button type="primary" size="large" class="submit" :loading="loading" @click="onSubmit">登录</el-button>
          </el-form>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { ElMessage } from 'element-plus'
import { useRoute, useRouter } from 'vue-router'
import { login } from '../api/auth'
import { useUserStore } from '../store/user'

const router = useRouter()
const route = useRoute()
const user = useUserStore()

const formRef = ref()
const form = ref({ username: '', password: '' })
const remember = ref(true)
const showPwd = ref(false)
const loading = ref(false)

const rules = {
  username: [{ required: true, message: '请输入用户名/邮箱', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

async function onSubmit() {
  form.value.username = String(form.value.username || '').trim()

  try {
    await formRef.value?.validate()
  } catch {
    return
  }
  loading.value = true
  try {
    const payload = {
      username: form.value.username,
      password: form.value.password
    }
    const { data } = await login(payload)
    const { access_token, refresh_token, user: info } = data || {}
    user.setTokens(access_token, refresh_token)
    user.setProfile(info)
    const redirect = route.query.redirect || '/'
    ElMessage.success('登录成功')
    router.replace(String(redirect))
  } catch (e) {
    ElMessage.error(e?.response?.data?.message || '登录失败')
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.auth-wrap {
  min-height: calc(100vh - 140px);
  display: grid;
  place-items: center;
  padding: 30px 0;
}

.auth-card {
  width: min(920px, 96%);
  padding: 20px;
}

.auth-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 18px;
}

.intro {
  padding: 12px;
  border-right: 1px dashed rgba(53, 133, 88, 0.3);
}

.pill {
  display: inline-block;
  padding: 4px 10px;
  border-radius: 999px;
  border: 1px solid rgba(67, 172, 116, 0.28);
  background: rgba(67, 172, 116, 0.14);
  color: #2b8e5d;
  font-size: 12px;
  font-weight: 700;
}

.intro h2 {
  margin-top: 10px;
}

.muted {
  margin: 8px 0 0;
  color: var(--theme-muted);
  line-height: 1.75;
}

.highlights {
  margin: 10px 0 0;
  padding-left: 18px;
  line-height: 1.9;
  color: var(--theme-text);
}

.form {
  padding: 10px;
}

.row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin: 6px 0 16px;
}

.submit {
  width: 100%;
}

@media (max-width: 760px) {
  .auth-grid {
    grid-template-columns: 1fr;
  }

  .intro {
    border-right: none;
    border-bottom: 1px dashed rgba(53, 133, 88, 0.3);
    padding-bottom: 14px;
  }
}
</style>
