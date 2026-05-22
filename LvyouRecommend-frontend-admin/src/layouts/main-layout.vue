<template>
  <div class="console-shell">
    <aside class="console-aside">
      <div class="brand" @click="goDashboard">
        <div class="brand-mark">
          <span class="mark-hill"></span>
          <span class="mark-sun"></span>
        </div>
        <div class="brand-copy">
          <div class="brand-title">旅游规划系统</div>
          <div class="brand-subtitle">运营管理台</div>
        </div>
      </div>

      <NavMenu class="aside-menu" />

      <div class="aside-footer">
        <span class="footer-label">当前模块</span>
        <strong class="footer-value">{{ getCurrentPageTitle() }}</strong>
      </div>
    </aside>

    <section class="console-main">
      <header class="main-header">
        <div class="header-left">
          <el-breadcrumb separator=">">
            <el-breadcrumb-item>旅游运营后台</el-breadcrumb-item>
            <el-breadcrumb-item>{{ getCurrentPageTitle() }}</el-breadcrumb-item>
          </el-breadcrumb>
          <p class="header-note">围绕景点、互动与运营配置的一体化工作台</p>
        </div>

        <div class="header-right">
          <span class="meta-chip">
            <el-icon><Calendar /></el-icon>
            {{ dateLabel }}
          </span>
          <span class="meta-chip is-online">
            <el-icon><Location /></el-icon>
            服务在线
          </span>

          <el-dropdown class="user-dropdown" @command="handleCommand">
            <div class="user-chip">
              <el-avatar :size="34" :src="getUserAvatar()">
                <el-icon><User /></el-icon>
              </el-avatar>
              <div class="user-meta">
                <span class="user-name">{{ auth.user?.username || '管理员' }}</span>
                <span class="user-role">运营账号</span>
              </div>
              <el-icon class="dropdown-icon"><CaretBottom /></el-icon>
            </div>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="dashboard">
                  <el-icon><Bell /></el-icon>
                  <span>数据总览</span>
                </el-dropdown-item>
                <el-dropdown-item divided command="logout" class="logout-item">
                  <el-icon><SwitchButton /></el-icon>
                  <span>退出登录</span>
                </el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </header>

      <main class="main-content">
        <router-view v-slot="{ Component }">
          <transition name="fade" mode="out-in">
            <component :is="Component" />
          </transition>
        </router-view>
      </main>
    </section>
  </div>
</template>

<script setup>
import NavMenu from '@/components/nav-menu.vue'
import { useAuthStore } from '@/stores/auth'
import { useRouter, useRoute } from 'vue-router'
import { User, Bell, CaretBottom, SwitchButton, Calendar, Location } from '@element-plus/icons-vue'

const auth = useAuthStore()
const router = useRouter()
const route = useRoute()

const dateLabel = new Date().toLocaleDateString('zh-CN', {
  year: 'numeric',
  month: '2-digit',
  day: '2-digit',
  weekday: 'short'
})

async function handleCommand(command) {
  if (command === 'logout') {
    await onLogout()
  } else if (command === 'dashboard') {
    goDashboard()
  }
}

async function onLogout() {
  await auth.logout()
  router.replace({ name: 'login' })
}

function goDashboard() {
  router.push('/app/dashboard')
}

function getUserAvatar() {
  return auth.user?.avatar || ''
}

function getCurrentPageTitle() {
  const path = route.path
  const titleMap = {
    '/app/dashboard': '数据总览',
    '/app/users': '用户管理',
    '/app/categories': '目的地分类',
    '/app/items': '景点内容',
    '/app/comments': '评论管理',
    '/app/forum/posts': '游记交流',
    '/app/banners': '首页横幅',
    '/app/configs': '系统配置'
  }

  for (const [key, title] of Object.entries(titleMap)) {
    if (path.startsWith(key)) return title
  }

  return '运营后台'
}
</script>

<style scoped>
.console-shell {
  height: 100vh;
  display: grid;
  grid-template-columns: 286px 1fr;
  gap: 14px;
  padding: 14px;
  overflow: hidden;
}

.console-aside {
  display: flex;
  flex-direction: column;
  gap: 14px;
  padding: 18px 14px 14px;
  border-radius: 24px;
  border: 1px solid rgba(47, 132, 88, 0.3);
  background: linear-gradient(165deg, rgba(246, 253, 249, 0.96), rgba(230, 245, 235, 0.9));
  box-shadow: 0 16px 32px rgba(31, 92, 61, 0.18);
}

.brand {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 8px;
  border-radius: 16px;
  cursor: pointer;
  background: rgba(255, 255, 255, 0.56);
}

.brand-mark {
  position: relative;
  width: 48px;
  height: 48px;
  border-radius: 14px;
  border: 1px solid rgba(228, 249, 237, 0.84);
  background: linear-gradient(145deg, #53ba7d, #2a8152);
  overflow: hidden;
}

.mark-hill {
  position: absolute;
  left: 8px;
  right: 8px;
  bottom: 9px;
  height: 16px;
  border-radius: 14px 14px 8px 8px;
  background: linear-gradient(180deg, rgba(220, 248, 231, 0.95), rgba(189, 233, 206, 0.9));
}

.mark-sun {
  position: absolute;
  right: 8px;
  top: 8px;
  width: 11px;
  height: 11px;
  border-radius: 50%;
  background: #f6ffc4;
}

.brand-title {
  font-size: 18px;
  font-weight: 700;
  color: var(--paper-text);
}

.brand-subtitle {
  margin-top: 2px;
  font-size: 12px;
  color: var(--paper-text-muted);
}

.aside-menu {
  flex: 1;
  min-height: 0;
}

.aside-footer {
  padding: 10px 12px;
  border-radius: 14px;
  border: 1px solid rgba(66, 143, 99, 0.24);
  background: rgba(239, 250, 244, 0.82);
  display: grid;
  gap: 2px;
}

.footer-label {
  font-size: 12px;
  color: var(--paper-text-subtle);
}

.footer-value {
  font-size: 14px;
  color: var(--paper-text);
}

.console-main {
  display: flex;
  flex-direction: column;
  min-width: 0;
  overflow: hidden;
  border-radius: 24px;
  border: 1px solid rgba(47, 132, 88, 0.24);
  background: linear-gradient(155deg, rgba(255, 255, 255, 0.92), rgba(239, 250, 243, 0.88));
  box-shadow: 0 18px 36px rgba(29, 84, 57, 0.12);
}

.main-header {
  position: sticky;
  top: 0;
  z-index: 8;
  padding: 16px 20px;
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 14px;
  border-bottom: 1px solid rgba(48, 126, 84, 0.14);
  backdrop-filter: blur(12px);
  background: rgba(245, 252, 248, 0.86);
}

.header-left {
  display: grid;
  gap: 6px;
}

.header-note {
  margin: 0;
  font-size: 13px;
  color: var(--paper-text-muted);
}

.header-right {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
  justify-content: flex-end;
}

.meta-chip {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  padding: 6px 10px;
  border-radius: 999px;
  border: 1px solid rgba(64, 145, 97, 0.24);
  background: rgba(234, 248, 239, 0.84);
  font-size: 12px;
  color: var(--paper-text-muted);
}

.meta-chip.is-online {
  border-color: rgba(43, 138, 87, 0.3);
  color: var(--paper-primary-deep);
  background: rgba(212, 244, 224, 0.78);
}

.user-dropdown {
  cursor: pointer;
}

.user-chip {
  display: flex;
  align-items: center;
  gap: 9px;
  padding: 7px 10px;
  border-radius: 12px;
  border: 1px solid rgba(53, 130, 88, 0.24);
  background: rgba(255, 255, 255, 0.9);
}

.user-meta {
  display: grid;
  line-height: 1.2;
}

.user-name {
  font-size: 13px;
  font-weight: 600;
  color: var(--paper-text);
}

.user-role {
  font-size: 11px;
  color: var(--paper-text-subtle);
}

.dropdown-icon {
  color: var(--paper-text-subtle);
}

.main-content {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  padding: 20px;
}

@media (max-width: 1100px) {
  .console-shell {
    grid-template-columns: 250px 1fr;
    padding: 10px;
    gap: 10px;
  }

  .main-content {
    padding: 14px;
  }
}

@media (max-width: 920px) {
  .console-shell {
    grid-template-columns: 1fr;
    height: auto;
    overflow: visible;
  }

  .console-aside {
    min-height: auto;
  }

  .main-header {
    flex-direction: column;
    align-items: flex-start;
  }

  .header-right {
    justify-content: flex-start;
  }

  .main-content {
    max-height: none;
    overflow: visible;
  }
}
</style>
