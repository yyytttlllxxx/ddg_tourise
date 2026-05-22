<template>
  <div class="nav-menu-wrapper">
    <div class="menu-title">导航菜单</div>
    <el-menu class="nav-menu" router unique-opened>
      <el-menu-item index="/app/dashboard" class="menu-item">
        <div class="menu-item-content">
          <div class="menu-icon">
            <el-icon><DataAnalysis /></el-icon>
          </div>
          <span class="menu-text">数据总览</span>
        </div>
      </el-menu-item>

      <el-sub-menu index="users" class="sub-menu">
        <template #title>
          <div class="menu-item-content">
            <div class="menu-icon">
              <el-icon><UserFilled /></el-icon>
            </div>
            <span class="menu-text">用户管理</span>
          </div>
        </template>
        <el-menu-item index="/app/users" class="sub-menu-item">用户列表</el-menu-item>
        <el-menu-item index="/app/users/create" class="sub-menu-item">新增用户</el-menu-item>
      </el-sub-menu>

      <el-sub-menu index="categories" class="sub-menu">
        <template #title>
          <div class="menu-item-content">
            <div class="menu-icon">
              <el-icon><CollectionTag /></el-icon>
            </div>
            <span class="menu-text">目的地分类</span>
          </div>
        </template>
        <el-menu-item index="/app/categories" class="sub-menu-item">分类列表</el-menu-item>
        <el-menu-item index="/app/categories/create" class="sub-menu-item">新增分类</el-menu-item>
      </el-sub-menu>

      <el-sub-menu index="items" class="sub-menu">
        <template #title>
          <div class="menu-item-content">
            <div class="menu-icon">
              <el-icon><Place /></el-icon>
            </div>
            <span class="menu-text">景点内容</span>
          </div>
        </template>
        <el-menu-item index="/app/items" class="sub-menu-item">景点列表</el-menu-item>
        <el-menu-item index="/app/items/create" class="sub-menu-item">新增景点</el-menu-item>
      </el-sub-menu>

      <el-menu-item index="/app/comments" class="menu-item">
        <div class="menu-item-content">
          <div class="menu-icon">
            <el-icon><ChatDotSquare /></el-icon>
          </div>
          <span class="menu-text">评论管理</span>
        </div>
      </el-menu-item>

      <el-sub-menu index="forum" class="sub-menu">
        <template #title>
          <div class="menu-item-content">
            <div class="menu-icon">
              <el-icon><MessageBox /></el-icon>
            </div>
            <span class="menu-text">游记交流</span>
          </div>
        </template>
        <el-menu-item index="/app/forum/posts" class="sub-menu-item">帖子管理</el-menu-item>
      </el-sub-menu>

      <el-sub-menu index="banners" class="sub-menu">
        <template #title>
          <div class="menu-item-content">
            <div class="menu-icon">
              <el-icon><PictureFilled /></el-icon>
            </div>
            <span class="menu-text">首页横幅</span>
          </div>
        </template>
        <el-menu-item index="/app/banners" class="sub-menu-item">横幅列表</el-menu-item>
        <el-menu-item index="/app/banners/create" class="sub-menu-item">新增横幅</el-menu-item>
      </el-sub-menu>

      <el-sub-menu index="configs" class="sub-menu">
        <template #title>
          <div class="menu-item-content">
            <div class="menu-icon">
              <el-icon><Setting /></el-icon>
            </div>
            <span class="menu-text">系统配置</span>
          </div>
        </template>
        <el-menu-item index="/app/configs" class="sub-menu-item">配置列表</el-menu-item>
        <el-menu-item index="/app/configs/create" class="sub-menu-item">新增配置</el-menu-item>
      </el-sub-menu>
    </el-menu>
  </div>
</template>

<script setup>
import {
  DataAnalysis,
  UserFilled,
  Place,
  ChatDotSquare,
  MessageBox,
  PictureFilled,
  Setting,
  CollectionTag
} from '@element-plus/icons-vue'
</script>

<style scoped>
.nav-menu-wrapper {
  height: 100%;
  display: flex;
  flex-direction: column;
  min-height: 0;
}

.menu-title {
  padding: 4px 8px 10px;
  font-size: 12px;
  letter-spacing: 1px;
  color: var(--paper-text-subtle);
}

.nav-menu {
  border-right: none;
  background: transparent;
  overflow-y: auto;
  padding-right: 4px;
}

.menu-item-content {
  display: flex;
  align-items: center;
  gap: 10px;
  width: 100%;
  min-height: 26px;
}

.menu-icon {
  display: flex;
  flex: 0 0 22px;
  align-items: center;
  justify-content: center;
  width: 22px;
  height: 22px;
  border-radius: 0;
  color: #2f8f5f;
  background: transparent;
  border: none;
  box-shadow: none;
}

.menu-text {
  font-size: 14px;
  font-weight: 600;
}

:deep(.el-menu-item),
:deep(.el-sub-menu__title) {
  display: flex;
  align-items: center;
  height: 46px;
  margin-bottom: 6px;
  border-radius: 12px;
  color: var(--paper-text-muted);
  transition: all 0.2s ease;
}

:deep(.el-menu-item:hover),
:deep(.el-sub-menu__title:hover) {
  color: var(--paper-primary-deep) !important;
  background: rgba(65, 149, 96, 0.1) !important;
}

:deep(.el-menu-item.is-active) {
  color: #fff !important;
  border: 1px solid rgba(108, 195, 143, 0.7) !important;
  background: linear-gradient(135deg, #56bf83, #2b8758) !important;
}

:deep(.el-menu-item.is-active .menu-icon) {
  color: #fff;
  border: none;
  background: transparent;
  box-shadow: none;
}

:deep(.el-sub-menu.is-active .el-sub-menu__title) {
  color: var(--paper-primary-deep) !important;
  background: rgba(58, 142, 93, 0.08) !important;
}

:deep(.el-sub-menu__icon-arrow) {
  color: rgba(56, 126, 85, 0.72);
}

.sub-menu-item {
  height: 36px !important;
  margin: 0 0 4px 14px !important;
  border-radius: 8px !important;
  font-size: 13px !important;
}

:deep(.el-menu--inline) {
  margin-bottom: 6px;
  border-radius: 10px;
  background: rgba(239, 251, 243, 0.66) !important;
}

.nav-menu::-webkit-scrollbar {
  width: 5px;
}

.nav-menu::-webkit-scrollbar-thumb {
  border-radius: 999px;
  background: rgba(55, 133, 88, 0.45);
}
</style>
