<template>
  <router-view v-if="route.name === 'login'" />
  <div v-else class="shell">
    <header class="topbar">
      <div class="brand" @click="router.push({ name: 'documents' })">
        <div class="logo"><el-icon :size="18"><Files /></el-icon></div>
        <div class="brand-text">
          <span class="title">文件管理系統</span>
          <span class="sub">Document Management System</span>
        </div>
      </div>
      <nav class="nav">
        <a :class="{ active: route.name === 'documents' }" @click="go('documents')">
          <el-icon><Folder /></el-icon>文件管理
        </a>
        <a :class="{ active: route.name === 'search' }" @click="go('search')">
          <el-icon><Search /></el-icon>全文搜尋
        </a>
      </nav>
      <el-dropdown trigger="click" @command="onUserCmd">
        <span class="user-chip">
          <span class="avatar">{{ initial }}</span>
          <span class="uid">{{ auth.userId }}</span>
          <el-icon class="caret"><ArrowDown /></el-icon>
        </span>
        <template #dropdown>
          <el-dropdown-menu>
            <el-dropdown-item command="logout">
              <el-icon><SwitchButton /></el-icon>登出
            </el-dropdown-item>
          </el-dropdown-menu>
        </template>
      </el-dropdown>
    </header>
    <main class="page">
      <router-view />
    </main>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useAuthStore } from './stores/auth'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()

const initial = computed(() => (auth.userId || '?').charAt(0).toUpperCase())

function go(name) {
  router.push({ name })
}
function onUserCmd(cmd) {
  if (cmd === 'logout') {
    auth.clear()
    router.push({ name: 'login' })
  }
}
</script>

<style scoped>
.shell { height: 100%; display: flex; flex-direction: column; }

.topbar {
  height: 60px; flex-shrink: 0;
  display: flex; align-items: center; gap: 32px;
  padding: 0 28px;
  background: linear-gradient(90deg, var(--eg-green-deeper) 0%, var(--eg-green-dark) 55%, var(--eg-green) 100%);
  color: #fff;
  box-shadow: 0 2px 10px rgba(7, 63, 45, 0.25);
}

.brand { display: flex; align-items: center; gap: 12px; cursor: pointer; white-space: nowrap; }
.brand .logo {
  width: 36px; height: 36px; border-radius: 10px;
  display: flex; align-items: center; justify-content: center;
  background: rgba(255, 255, 255, 0.16);
  border: 1px solid rgba(255, 255, 255, 0.22);
}
.brand-text { display: flex; flex-direction: column; line-height: 1.2; }
.brand-text .title { font-size: 16px; font-weight: 700; letter-spacing: 1px; }
.brand-text .sub { font-size: 10.5px; opacity: 0.62; letter-spacing: 0.5px; }

.nav { flex: 1; display: flex; gap: 8px; }
.nav a {
  display: flex; align-items: center; gap: 6px;
  padding: 8px 16px; border-radius: 999px;
  font-size: 14px; color: rgba(255, 255, 255, 0.78);
  cursor: pointer; user-select: none;
  transition: background 0.2s, color 0.2s;
}
.nav a:hover { background: rgba(255, 255, 255, 0.1); color: #fff; }
.nav a.active { background: rgba(255, 255, 255, 0.18); color: #fff; font-weight: 600; }

.user-chip {
  display: flex; align-items: center; gap: 8px;
  padding: 5px 12px 5px 5px; border-radius: 999px;
  background: rgba(255, 255, 255, 0.1);
  border: 1px solid rgba(255, 255, 255, 0.16);
  color: #fff; cursor: pointer; outline: none;
  transition: background 0.2s;
}
.user-chip:hover { background: rgba(255, 255, 255, 0.18); }
.avatar {
  width: 28px; height: 28px; border-radius: 50%;
  display: flex; align-items: center; justify-content: center;
  background: #fff; color: var(--eg-green-dark);
  font-size: 13px; font-weight: 700;
}
.uid { font-size: 13px; }
.caret { font-size: 12px; opacity: 0.7; }

.page {
  flex: 1; overflow: auto;
  padding: 24px 28px;
}
</style>
