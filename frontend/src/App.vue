<template>
  <router-view v-if="route.name === 'login'" />
  <div v-else class="shell">
    <!-- 深綠側邊欄 -->
    <aside class="sidebar">
      <div class="brand" @click="go('documents')">
        <div class="title">文件管理系統</div>
        <div class="sub">DOCUMENT MANAGEMENT</div>
      </div>
      <nav class="nav">
        <a :class="{ active: route.name === 'documents' }" @click="go('documents')">
          <el-icon :size="16"><Folder /></el-icon><span>文件管理</span>
        </a>
        <a :class="{ active: route.name === 'search' }" @click="go('search')">
          <el-icon :size="16"><Search /></el-icon><span>全文搜尋</span>
        </a>
      </nav>
      <div class="flex-fill" />
      <div class="user-card">
        <div class="avatar">{{ initial }}</div>
        <div class="user-info">
          <div class="uid">{{ auth.userId }}</div>
          <div class="logout" @click="logout">登出</div>
        </div>
      </div>
    </aside>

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
function logout() {
  auth.clear()
  router.push({ name: 'login' })
}
</script>

<style scoped>
.shell { height: 100%; display: flex; }

.sidebar {
  width: 232px; flex-shrink: 0;
  background: var(--eg-sidebar);
  display: flex; flex-direction: column;
}

.brand { padding: 26px 22px 22px; cursor: pointer; }
.brand .title { color: #fff; font-size: 17px; font-weight: 700; letter-spacing: 1px; }
.brand .sub { color: #6f9385; font-size: 10px; letter-spacing: 3px; margin-top: 4px; }

.nav { padding: 8px 12px; display: flex; flex-direction: column; gap: 4px; }
.nav a {
  display: flex; align-items: center; gap: 10px;
  padding: 10px 12px; border-radius: 8px;
  color: #a7c4b8; font-size: 14px;
  cursor: pointer; user-select: none;
  transition: background 0.2s, color 0.2s;
}
.nav a:hover { background: rgba(255, 255, 255, 0.06); color: #fff; }
.nav a.active { background: rgba(255, 255, 255, 0.10); color: #fff; font-weight: 500; }

.flex-fill { flex: 1; }

.user-card {
  margin: 16px; padding: 12px; border-radius: 8px;
  background: rgba(255, 255, 255, 0.06);
  display: flex; align-items: center; gap: 10px;
}
.avatar {
  width: 32px; height: 32px; border-radius: 50%; flex-shrink: 0;
  background: var(--eg-primary); color: #fff;
  display: flex; align-items: center; justify-content: center;
  font-size: 12px; font-weight: 700;
}
.user-info { flex: 1; min-width: 0; }
.uid {
  color: #fff; font-size: 13px; font-weight: 500;
  white-space: nowrap; overflow: hidden; text-overflow: ellipsis;
}
.logout { color: #7fa799; font-size: 12px; cursor: pointer; width: fit-content; }
.logout:hover { color: #fff; }

.page { flex: 1; min-width: 0; overflow: auto; padding: 24px 28px; }
</style>
