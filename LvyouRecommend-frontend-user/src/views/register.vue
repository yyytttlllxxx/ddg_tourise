<template>
  <div class="auth-wrap">
    <div class="card auth-card">
      <div class="auth-grid">
        <div class="intro">
          <span class="pill">创建账号</span>
          <h2>加入旅游规划系统</h2>
          <p class="muted">注册后可建立个人清单、参与社区交流，并持续优化你的个性化推荐与规划结果。</p>
          <ul class="highlights">
            <li>收藏感兴趣的景点</li>
            <li>记录评分并同步出行偏好</li>
            <li>在社区发布讨论和回复</li>
          </ul>
        </div>

        <div class="form">
          <el-form :model="form" :rules="rules" ref="formRef" label-position="top">
            <el-form-item label="用户名" prop="username">
              <el-input v-model="form.username" placeholder="3-50个字符" clearable />
            </el-form-item>
            <el-form-item label="邮箱" prop="email">
              <el-input v-model="form.email" placeholder="请输入邮箱" clearable />
            </el-form-item>
            <el-form-item label="密码" prop="password">
              <el-input v-model="form.password" type="password" show-password placeholder="至少6位" />
            </el-form-item>
            <el-form-item label="昵称" prop="nickname">
              <el-input v-model="form.nickname" placeholder="可选" />
            </el-form-item>
            <el-form-item label="手机号" prop="phone">
              <el-input v-model="form.phone" placeholder="可选" />
            </el-form-item>
            <el-button type="primary" size="large" class="submit" :loading="loading" @click="onSubmit">注册并登录</el-button>
          </el-form>
          <div class="to-login">已有账号？<RouterLink to="/login">去登录</RouterLink></div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { ElMessage } from 'element-plus'
import { useRouter } from 'vue-router'
import { register } from '../api/auth'
import { useUserStore } from '../store/user'

const router = useRouter()
const user = useUserStore()

const formRef = ref()
const form = ref({ username: '', email: '', password: '', nickname: '', phone: '' })
const loading = ref(false)

const rules = {
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' },
    { min: 3, max: 50, message: '3-50个字符', trigger: 'blur' }
  ],
  email: [
    { required: true, message: '请输入邮箱', trigger: 'blur' },
    { type: 'email', message: '邮箱格式不正确', trigger: 'blur' }
  ],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, message: '至少6位', trigger: 'blur' }
  ]
}

async function onSubmit() {
  form.value.username = String(form.value.username || '').trim()
  form.value.email = String(form.value.email || '').trim()
  form.value.nickname = String(form.value.nickname || '').trim()
  form.value.phone = String(form.value.phone || '').trim()

  try {
    await formRef.value?.validate()
  } catch {
    return
  }
  loading.value = true
  try {
    const payload = {
      username: form.value.username,
      email: form.value.email,
      password: form.value.password,
      nickname: form.value.nickname || undefined,
      phone: form.value.phone || undefined
    }
    const { data } = await register(payload)
    const { access_token, refresh_token, user: info } = data || {}
    user.setTokens(access_token, refresh_token)
    user.setProfile(info)
    ElMessage.success('注册成功，已自动登录')
    router.replace('/')
  } catch (e) {
    ElMessage.error(e?.response?.data?.message || '注册失败')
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
  width: min(960px, 96%);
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

.submit {
  width: 100%;
}

.to-login {
  text-align: center;
  margin-top: 10px;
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
