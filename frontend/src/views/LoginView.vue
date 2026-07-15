<template>
  <div class="login-wrap">
    <div class="deco deco-a" />
    <div class="deco deco-b" />
    <div class="login-card">
      <div class="brand">
        <div class="logo"><el-icon :size="26"><Files /></el-icon></div>
        <h1>文件管理系統</h1>
        <p>Document Management System</p>
      </div>
      <el-form :model="form" label-position="top" size="large" @submit.prevent="doLogin">
        <el-form-item label="帳號">
          <el-input v-model="form.userId" placeholder="請輸入帳號（USER_ID）" autofocus>
            <template #prefix><el-icon><User /></el-icon></template>
          </el-input>
        </el-form-item>
        <el-form-item label="密碼">
          <el-input v-model="form.password" type="password" show-password
                    placeholder="開發階段不驗證密碼" @keyup.enter="doLogin">
            <template #prefix><el-icon><Lock /></el-icon></template>
          </el-input>
        </el-form-item>
        <el-button type="primary" size="large" class="w100" :loading="loading" @click="doLogin">
          登　入
        </el-button>
      </el-form>
    </div>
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
  position: relative; width: 100%; height: 100vh; overflow: hidden;
  display: flex; align-items: center; justify-content: center;
  background: linear-gradient(135deg, var(--eg-green-deeper) 0%, var(--eg-green-dark) 50%, var(--eg-green) 100%);
}

/* 背景裝飾圓 */
.deco { position: absolute; border-radius: 50%; pointer-events: none; }
.deco-a {
  width: 480px; height: 480px; top: -140px; right: -120px;
  background: radial-gradient(circle, rgba(255,255,255,0.08) 0%, transparent 70%);
}
.deco-b {
  width: 560px; height: 560px; bottom: -220px; left: -160px;
  background: radial-gradient(circle, rgba(255,255,255,0.06) 0%, transparent 70%);
}

.login-card {
  width: 400px; padding: 40px 36px 32px;
  background: #fff; border-radius: 16px;
  box-shadow: 0 24px 60px rgba(4, 32, 23, 0.35);
}

.brand { text-align: center; margin-bottom: 28px; }
.brand .logo {
  width: 56px; height: 56px; margin: 0 auto 14px;
  border-radius: 14px;
  display: flex; align-items: center; justify-content: center;
  background: linear-gradient(135deg, var(--eg-green) 0%, var(--eg-green-dark) 100%);
  color: #fff;
  box-shadow: 0 8px 18px rgba(0, 122, 83, 0.35);
}
.brand h1 { margin: 0; font-size: 20px; font-weight: 700; color: var(--eg-green-ink); letter-spacing: 2px; }
.brand p { margin: 4px 0 0; font-size: 12px; color: #8aa79b; letter-spacing: 1px; }

.w100 { width: 100%; margin-top: 4px; }
</style>
