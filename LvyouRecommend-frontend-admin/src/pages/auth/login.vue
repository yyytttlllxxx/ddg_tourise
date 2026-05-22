<template>
  <div class="login-page">
    <div class="login-grid">
      <section class="brand-panel">
        <div class="brand-tag">旅游运营平台</div>
        <h1>旅游规划系统管理端</h1>
        <p>统一管理景点内容、用户互动、首页展示与系统参数，支撑日常运营决策。</p>

        <ul class="brand-highlights">
          <li>景点热度与目的地分布分析</li>
          <li>用户活跃与行为数据追踪</li>
          <li>评论与游记内容治理</li>
        </ul>
      </section>

      <section class="login-card">
        <div class="login-card-header">
          <h2>管理账号登录</h2>
          <p>请输入管理员账号信息</p>
        </div>

        <el-form
          ref="formRef"
          :model="form"
          class="login-form"
          @keyup.enter="onSubmit"
        >
          <el-form-item
            prop="username"
            :rules="[{ required: true, message: '请输入账号或邮箱' }]"
          >
            <el-input
              v-model="form.username"
              placeholder="账号 / 邮箱"
              size="large"
              clearable
            >
              <template #prefix>
                <el-icon><User /></el-icon>
              </template>
            </el-input>
          </el-form-item>

          <el-form-item
            prop="password"
            :rules="[{ required: true, message: '请输入密码' }]"
          >
            <el-input
              v-model="form.password"
              :type="showPwd ? 'text' : 'password'"
              placeholder="登录密码"
              size="large"
              clearable
            >
              <template #prefix>
                <el-icon><Lock /></el-icon>
              </template>
              <template #suffix>
                <el-icon @click="showPwd = !showPwd" class="password-toggle">
                  <View v-if="showPwd" />
                  <Hide v-else />
                </el-icon>
              </template>
            </el-input>
          </el-form-item>

          <el-button
            class="login-button"
            type="primary"
            size="large"
            :loading="loading"
            @click="onSubmit"
          >
            <span v-if="!loading">进入管理台</span>
            <span v-else>登录中...</span>
          </el-button>
        </el-form>
      </section>
    </div>

    <footer class="login-footer">© 旅游规划系统管理平台 All Rights Reserved</footer>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import { ElMessage } from 'element-plus'
import { User, Lock, View, Hide } from '@element-plus/icons-vue'

const formRef = ref()
const form = ref({ username: '', password: '' })
const loading = ref(false)
const showPwd = ref(false)
const router = useRouter()
const route = useRoute()
const auth = useAuthStore()

const onSubmit = async () => {
  await formRef.value.validate(async (valid) => {
    if (!valid) return
    loading.value = true
    try {
      await auth.login(form.value)
      ElMessage.success('登录成功')
      const redirect = route.query.redirect || '/app/dashboard'
      router.replace(String(redirect))
    } catch (e) {
      ElMessage.error(e?.response?.data?.message || '登录失败，请检查用户名和密码')
    } finally {
      loading.value = false
    }
  })
}
</script>

<style scoped>
.login-page {
  position: relative;
  min-height: 100vh;
  display: flex;
  flex-direction: column;
  justify-content: center;
  gap: 20px;
  padding: 34px 24px 24px;
}

.login-grid {
  width: 1100px;
  max-width: 100%;
  margin: 0 auto;
  display: grid;
  grid-template-columns: 1.08fr 0.92fr;
  gap: 24px;
}

.brand-panel,
.login-card {
  border-radius: 24px;
  border: 1px solid rgba(50, 132, 85, 0.26);
  box-shadow: 0 24px 48px rgba(31, 93, 62, 0.2);
}

.brand-panel {
  position: relative;
  padding: 36px 38px;
  color: #effaf3;
  background: linear-gradient(145deg, rgba(38, 121, 76, 0.96), rgba(69, 164, 112, 0.94));
  overflow: hidden;
}

.brand-panel::after {
  content: "";
  position: absolute;
  inset: 0;
  pointer-events: none;
  opacity: 0.48;
  background:
    radial-gradient(circle at 82% 18%, rgba(204, 249, 223, 0.5), transparent 32%),
    linear-gradient(120deg, transparent 28%, rgba(233, 255, 242, 0.2) 48%, transparent 68%);
}

.brand-tag,
.brand-panel h1,
.brand-panel p,
.brand-highlights {
  position: relative;
  z-index: 1;
}

.brand-tag {
  display: inline-flex;
  padding: 6px 12px;
  border-radius: 999px;
  border: 1px solid rgba(219, 251, 233, 0.62);
  background: rgba(220, 248, 231, 0.14);
  font-size: 12px;
  letter-spacing: 0.8px;
}

.brand-panel h1 {
  margin: 18px 0 10px;
  font-size: 36px;
  line-height: 1.2;
  color: #f4fff8;
}

.brand-panel p {
  margin: 0;
  color: rgba(232, 250, 239, 0.9);
}

.brand-highlights {
  margin: 24px 0 0;
  padding: 0;
  list-style: none;
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.brand-highlights li {
  padding: 10px 12px;
  border-radius: 12px;
  border: 1px solid rgba(214, 248, 228, 0.34);
  background: rgba(215, 244, 226, 0.12);
  font-size: 14px;
}

.login-card {
  padding: 34px 30px;
  background: linear-gradient(160deg, rgba(255, 255, 255, 0.97), rgba(238, 249, 242, 0.94));
}

.login-card-header h2 {
  margin: 0;
  font-size: 28px;
  color: var(--paper-text);
}

.login-card-header p {
  margin: 8px 0 0;
  color: var(--paper-text-muted);
}

.login-form {
  margin-top: 20px;
}

.login-form :deep(.el-form-item) {
  margin-bottom: 18px;
}

.password-toggle {
  cursor: pointer;
  color: var(--paper-text-subtle);
}

.login-button {
  width: 100%;
  height: 46px;
}

.login-footer {
  text-align: center;
  font-size: 13px;
  color: var(--paper-text-subtle);
}

@media (max-width: 980px) {
  .login-grid {
    grid-template-columns: 1fr;
  }

  .brand-panel {
    padding: 28px;
  }

  .login-card {
    padding: 28px 24px;
  }
}
</style>
