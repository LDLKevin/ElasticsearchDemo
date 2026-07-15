<template>
  <div class="login-wrap">
    <el-card class="login-card">
      <template #header>
        <div class="title">
          <el-icon size="24"><Files /></el-icon>
          <span>文件管理系統</span>
        </div>
      </template>
      <el-form :model="form" label-position="top" @submit.prevent="doLogin">
        <el-form-item label="帳號">
          <el-input v-model="form.userId" placeholder="請輸入帳號（USER_ID）" autofocus />
        </el-form-item>
        <el-form-item label="密碼">
          <el-input v-model="form.password" type="password" show-password
                    placeholder="開發階段不驗證密碼" @keyup.enter="doLogin" />
        </el-form-item>
        <el-button type="primary" class="w100" :loading="loading" @click="doLogin">登入</el-button>
      </el-form>
    </el-card>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { login } from '../api/dms'
import { useAuthStore } from '../stores/auth'

const router = useRouter()
const auth = useAuthStore()
const form = reactive({ userId: '', password: '' })
const loading = ref(false)

async function doLogin() {
  if (!form.userId.trim()) {
    ElMessage.warning('請輸入帳號')
    return
  }
  loading.value = true
  try {
    const res = await login(form.userId.trim(), form.password)
    auth.setAuth(res.token, res.userId)
    router.push({ name: 'documents' })
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-wrap {
  width: 100%; height: 100%;
  display: flex; align-items: center; justify-content: center;
  background: var(--el-fill-color-light);
}
.login-card { width: 380px; }
.title { display: flex; align-items: center; gap: 8px; font-size: 18px; font-weight: 600; }
.w100 { width: 100%; }
</style>
