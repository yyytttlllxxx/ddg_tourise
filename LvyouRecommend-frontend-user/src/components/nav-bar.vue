<template>
  <header class="nav-shell">
    <div class="container nav-stack">
      <div class="brand-row">
        <div class="brand" @click="goHome">
          <div class="logo">
            <span class="logo-hill"></span>
            <span class="logo-sun"></span>
          </div>
          <div class="titles">
            <div class="title">{{ title }}</div>
            <div class="subtitle">{{ quote }}</div>
          </div>
        </div>

        <div class="actions">
          <template v-if="user.isAuthed">
            <el-dropdown>
              <span class="user-chip">
                <el-avatar :size="36" :src="avatarUrl" />
                <span class="name">{{ user.profile?.nickname || user.profile?.username || "用户" }}</span>
                <el-icon><ArrowDown /></el-icon>
              </span>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item @click="goProfile">个人中心</el-dropdown-item>
                  <el-dropdown-item @click="goCollections">我的收藏</el-dropdown-item>
                  <el-dropdown-item divided @click="onLogout">退出登录</el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
          </template>
          <template v-else>
            <el-button text type="primary" @click="goLogin">登录</el-button>
            <el-button type="primary" @click="goRegister">注册</el-button>
          </template>
        </div>
      </div>

      <div class="menu-row">
        <el-menu mode="horizontal" :default-active="active" :ellipsis="false" @select="onMenuSelect">
          <el-menu-item index="/">首页</el-menu-item>
          <el-menu-item index="/items">景点库</el-menu-item>
          <el-menu-item index="/travel-plan">AI规划</el-menu-item>
          <el-menu-item index="/recommend">景点推荐</el-menu-item>
          <el-menu-item index="/forum">交流社区</el-menu-item>
          <el-menu-item index="/collections" v-if="user.isAuthed">我的收藏</el-menu-item>
          <el-menu-item index="/profile">个人中心</el-menu-item>
          <el-menu-item index="/about">关于系统</el-menu-item>
          <el-menu-item index="/static/admin/index.html">管理端</el-menu-item>
        </el-menu>
      </div>

      <div class="search-row">
        <el-autocomplete
          v-model="keyword"
          :fetch-suggestions="querySearch"
          popper-class="nav-search-suggestion"
          placeholder="输入景点名称、分类或关键词"
          clearable
          value-key="name"
          size="large"
          @keyup.enter="onSearch"
          @select="onSelect"
        >
          <template #prefix>
            <el-icon><Search /></el-icon>
          </template>
          <template #suffix>
            <el-button link type="primary" @click="onSearch">搜索</el-button>
          </template>
        </el-autocomplete>
      </div>
    </div>
  </header>
</template>

<script setup>
import { computed, ref, watch } from "vue"
import { useRoute, useRouter } from "vue-router"
import { useUserStore } from "../store/user"
import { assetUrl } from "../api/http"
import { ArrowDown, Search } from "@element-plus/icons-vue"
import { searchItems } from "../api/items"

const title = import.meta.env.VITE_APP_TITLE || "旅游规划系统"
const quotes = [
  "从热门目的地到个性偏好，快速生成旅行灵感。",
  "收藏与评分会持续优化你的专属推荐结果。",
  "用更轻松的方式筛选景点、规划旅程。",
  "在社区交流真实体验，找到更适合你的路线。",
  "同步你的浏览与收藏记录，随时继续探索。"
]
const today = new Date()
const quote = quotes[(Math.floor((today - new Date(today.getFullYear(), 0, 0)) / 86400000)) % quotes.length]

const route = useRoute()
const router = useRouter()
const user = useUserStore()

const active = computed(() => {
  if (route.path.startsWith("/items")) return "/items"
  if (route.path.startsWith("/forum")) return "/forum"
  if (route.path.startsWith("/travel-plan")) return "/travel-plan"
  return route.path
})

const keyword = ref("")
watch(
  () => route.query.keyword,
  (v) => {
    keyword.value = typeof v === "string" ? v : ""
  },
  { immediate: true }
)

const avatarUrl = computed(() => assetUrl(user.profile?.avatar || ""))

function goHome() {
  router.push("/")
}

function goProfile() {
  router.push("/profile")
}

function goCollections() {
  router.push("/collections")
}

function goLogin() {
  router.push("/login")
}

function goRegister() {
  router.push("/register")
}

function onSearch() {
  const normalized = keyword.value.trim()
  router.push({ path: "/items", query: { keyword: normalized || undefined } })
}

async function querySearch(queryString, cb) {
  const normalized = queryString?.trim()
  if (!normalized) return cb([])
  try {
    const { data } = await searchItems({ keyword: normalized, page: 1, per_page: 10 })
    cb(data?.results || data?.items || [])
  } catch {
    cb([])
  }
}

function onSelect(item) {
  if (item?.id) router.push("/items/" + item.id)
}

function onLogout() {
  user.logout()
  router.push("/login")
}

function onMenuSelect(index) {
  if (typeof index === "string" && index.startsWith("/static/")) {
    window.open(index, "_blank")
  } else if (typeof index === "string") {
    router.push(index)
  }
}
</script>

<style scoped>
.nav-shell {
  position: relative;
  border-bottom: 1px solid var(--line);
  background: linear-gradient(180deg, rgba(249, 253, 249, 0.96), rgba(238, 246, 239, 0.94));
  box-shadow: 0 12px 24px rgba(32, 92, 61, 0.1);
  backdrop-filter: blur(8px);
}

.nav-stack {
  display: grid;
  gap: 12px;
  padding: 14px 0 16px;
}

.brand-row {
  display: grid;
  grid-template-columns: 1fr auto;
  gap: 14px;
  align-items: center;
}

.brand {
  display: flex;
  align-items: center;
  gap: 12px;
  cursor: pointer;
  min-width: 0;
}

.logo {
  position: relative;
  width: 56px;
  height: 56px;
  border-radius: 16px;
  border: 1px solid rgba(227, 248, 235, 0.84);
  background: linear-gradient(145deg, #4fbf81, #2f8f5d);
  box-shadow: 0 10px 18px rgba(37, 103, 70, 0.24);
  overflow: hidden;
}

.logo-hill {
  position: absolute;
  left: 9px;
  right: 9px;
  bottom: 10px;
  height: 18px;
  border-radius: 14px 14px 8px 8px;
  background: rgba(238, 255, 244, 0.92);
}

.logo-sun {
  position: absolute;
  right: 10px;
  top: 9px;
  width: 12px;
  height: 12px;
  border-radius: 50%;
  background: #f6ffca;
}

.titles {
  min-width: 0;
}

.titles .title {
  font-size: 28px;
  font-weight: 700;
  color: var(--theme-text);
  line-height: 1.15;
}

.titles .subtitle {
  margin-top: 4px;
  font-size: 13px;
  color: var(--theme-muted);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.actions {
  display: flex;
  align-items: center;
  gap: 10px;
}

.user-chip {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 8px 10px;
  border-radius: 12px;
  border: 1px solid rgba(60, 137, 92, 0.24);
  background: rgba(255, 255, 255, 0.9);
  cursor: pointer;
}

.name {
  max-width: 160px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-weight: 600;
  color: var(--theme-text);
}

.menu-row {
  padding: 7px 12px;
  border-radius: 14px;
  border: 1px solid rgba(64, 142, 96, 0.24);
  background: rgba(255, 255, 255, 0.9);
}

.menu-row :deep(.el-menu--horizontal) {
  background: transparent;
  display: flex;
  flex-wrap: wrap;
  row-gap: 4px;
  --el-menu-horizontal-height: 44px;
}

.menu-row :deep(.el-menu--horizontal > .el-menu-item) {
  margin-right: 4px;
  border-radius: 10px;
  padding: 0 14px;
  color: var(--theme-text);
  font-size: 14px;
  font-weight: 600;
}

.menu-row :deep(.el-menu--horizontal > .el-menu-item:hover) {
  background: rgba(65, 153, 102, 0.1);
}

.menu-row :deep(.el-menu--horizontal > .el-menu-item.is-active) {
  background: linear-gradient(135deg, rgba(73, 168, 111, 0.2), rgba(120, 202, 153, 0.2));
  color: var(--theme-primary-600) !important;
}

.search-row :deep(.el-autocomplete) {
  width: 100%;
}

@media (max-width: 1120px) {
  .brand-row {
    grid-template-columns: 1fr;
  }

  .actions {
    justify-content: flex-end;
  }
}

@media (max-width: 720px) {
  .titles .title {
    font-size: 22px;
  }

  .titles .subtitle {
    font-size: 12px;
  }

  .menu-row {
    padding: 6px 8px;
    overflow-x: auto;
    overflow-y: hidden;
    -webkit-overflow-scrolling: touch;
  }

  .menu-row :deep(.el-menu--horizontal) {
    flex-wrap: nowrap;
    min-width: max-content;
    row-gap: 0;
  }

  .menu-row :deep(.el-menu--horizontal > .el-menu-item) {
    flex: 0 0 auto;
    padding: 0 10px;
  }
}
</style>
