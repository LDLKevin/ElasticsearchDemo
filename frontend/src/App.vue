<template>
  <el-container v-if="route.name === 'login'" class="full">
    <router-view />
  </el-container>
  <el-container v-else class="full">
    <el-header class="app-header">
      <div class="brand">
        <el-icon size="22"><Files /></el-icon>
        <span>文件管理系統</span>
      </div>
      <el-menu mode="horizontal" :default-active="String(route.name)" :ellipsis="false"
               class="nav" @select="onNav">
        <el-menu-item index="documents">文件管理</el-menu-item>
        <el-menu-item index="search">全文搜尋</el-menu-item>
      </el-menu>
      <div class="user">
        <el-icon><User /></el-icon>
        <span>{{ auth.userId }}</span>
        <el-button link type="primary" @click="logout">登出</el-button>
      </div>
    </el-header>
    <el-main>
      <router-view />
    </el-main>
  </el-container>
</template>

<script setup>
import { useRoute, useRouter } from 'vue-router'
import { useAuthStore } from './stores/auth'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()

function onNav(index) {
  router.push({ name: index })
}
function logout() {
  auth.clear()
  router.push({ name: 'login' })
}
</script>

<style>
html, body, #app { height: 100%; margin: 0; }
.full { height: 100%; }
.app-header {
  display: flex; align-items: center; gap: 24px;
  border-bottom: 1px solid var(--el-border-color-light);
}
.app-header .brand {
  display: flex; align-items: center; gap: 8px;
  font-size: 18px; font-weight: 600; white-space: nowrap;
}
.app-header .nav { flex: 1; border-bottom: none; }
.app-header .user { display: flex; align-items: center; gap: 6px; white-space: nowrap; }
</style>
