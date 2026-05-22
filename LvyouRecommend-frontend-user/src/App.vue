<template>
  <div class="app-root">
    <NavBar />

    <main class="main-shell">
      <div class="container">
        <RouterView v-slot="{ Component }">
          <transition name="page" mode="out-in">
            <component :is="Component" />
          </transition>
        </RouterView>
      </div>
    </main>

    <footer class="site-footer">
      <div class="container footer-grid">
        <div class="footer-brand" @click="$router.push('/')">
          <div class="brand-badge">TR</div>
          <div>
            <div class="foot-title">旅游规划系统</div>
            <div class="foot-sub">发现景点、记录偏好、获取个性化旅行灵感</div>
          </div>
        </div>

        <div class="footer-links">
          <RouterLink to="/">首页</RouterLink>
          <RouterLink to="/items">景点库</RouterLink>
          <RouterLink to="/travel-plan">AI规划</RouterLink>
          <RouterLink to="/recommend">景点推荐</RouterLink>
          <RouterLink to="/forum">交流社区</RouterLink>
          <RouterLink to="/about">关于系统</RouterLink>
        </div>
      </div>
    </footer>
  </div>
</template>

<script setup>
import { onMounted } from 'vue'
import { RouterView, RouterLink } from 'vue-router'
import NavBar from './components/nav-bar.vue'
import { useUserStore } from './store/user'
import { getProfile } from './api/user'

const user = useUserStore()

onMounted(async () => {
  if (user.isAuthed && !user.profile) {
    try {
      const { data } = await getProfile()
      user.setProfile(data)
    } catch {
      // token 失效时忽略，后续由路由守卫处理
    }
  }
})
</script>

<style scoped>
.app-root {
  min-height: 100%;
  display: grid;
  grid-template-rows: auto 1fr auto;
}

.main-shell {
  padding: 20px 0 34px;
}

.footer-grid {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 14px;
  flex-wrap: wrap;
  padding: 18px 0;
}

.footer-brand {
  display: flex;
  align-items: center;
  gap: 12px;
  cursor: pointer;
  color: var(--theme-text);
}

.brand-badge {
  width: 42px;
  height: 42px;
  border-radius: 12px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  font-size: 14px;
  font-weight: 700;
  color: #fff;
  border: 1px solid rgba(236, 255, 244, 0.62);
  background: linear-gradient(135deg, #53be7f, #2f8e5d);
  box-shadow: 0 9px 18px rgba(34, 103, 68, 0.24);
}

.foot-title {
  font-size: 15px;
  font-weight: 700;
}

.foot-sub {
  margin-top: 3px;
  font-size: 13px;
  color: var(--theme-muted);
}

.footer-links {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 14px;
}

.footer-links a {
  color: var(--theme-muted);
}

.footer-links a:hover {
  color: var(--theme-primary);
}
</style>
