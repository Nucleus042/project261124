<template>
  <div class="auth-page">
    <div class="auth-panel">
      <div class="auth-visual">
        <router-link to="/" class="back">← 返回首页</router-link>
        <div class="visual-inner">
          <span class="kicker">BOOKTALK</span>
          <h1>书语</h1>
          <p>找一本好书，写一段书评，遇见同好。<br />这里不收录正文，只聊书。</p>
          <div class="quote">“我们读书，然后就不孤单。”</div>
        </div>
      </div>

      <div class="auth-form">
        <h2>登录</h2>
        <p class="muted small">欢迎回来，继续你的阅读清单</p>

        <el-form ref="formRef" :model="form" :rules="rules" label-position="top" @submit.prevent="submit">
          <el-form-item label="用户名" prop="username">
            <el-input v-model="form.username" size="large" placeholder="请输入用户名" />
          </el-form-item>
          <el-form-item label="密码" prop="password">
            <el-input
              v-model="form.password"
              size="large"
              type="password"
              show-password
              placeholder="请输入密码"
              @keyup.enter="submit"
            />
          </el-form-item>
          <el-button type="primary" size="large" class="submit" :loading="loading" @click="submit">
            登录
          </el-button>
        </el-form>

        <div class="auth-links">
          <span class="muted small">还没有账号？<router-link to="/register">立即注册</router-link></span>
        </div>

        <div class="demo-tip">
          <strong>演示账号</strong>
          <div>管理员：admin / admin123</div>
          <div>书友：alice / 123456（bob、carol 同密码）</div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import { useUserStore } from '@/stores/user'

const route = useRoute()
const router = useRouter()
const store = useUserStore()

const formRef = ref<FormInstance>()
const loading = ref(false)
const form = reactive({ username: '', password: '' })
const rules: FormRules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

async function submit() {
  if (!formRef.value) return
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  loading.value = true
  try {
    await store.login({ username: form.username, password: form.password })
    ElMessage.success('登录成功')
    const redirect = route.query.redirect ? String(route.query.redirect) : '/'
    router.replace(redirect)
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.auth-page {
  min-height: 100vh;
  display: grid;
  place-items: center;
  background: radial-gradient(circle at 20% 20%, #eef4f0, transparent 45%),
    radial-gradient(circle at 90% 10%, #f0e9dc, transparent 40%), var(--paper);
  padding: 30px 16px;
}

.auth-panel {
  width: min(920px, 100%);
  display: grid;
  grid-template-columns: 1.05fr 1fr;
  background: var(--card);
  border-radius: 20px;
  overflow: hidden;
  box-shadow: var(--shadow-md);
  border: 1px solid var(--line);
}

.auth-visual {
  background: linear-gradient(150deg, #2b5f52, #1d3b34);
  color: #eef4f0;
  padding: 28px 34px 38px;
  display: flex;
  flex-direction: column;
  position: relative;
}

.back {
  font-size: 13px;
  color: rgba(255, 255, 255, 0.7);
}

.visual-inner {
  margin: auto 0;
}

.kicker {
  font-size: 11px;
  letter-spacing: 0.32em;
  opacity: 0.65;
}

.auth-visual h1 {
  color: #fdfaf2;
  font-size: 48px;
  letter-spacing: 0.2em;
  margin: 12px 0 18px;
}

.auth-visual p {
  font-size: 14px;
  line-height: 1.9;
  opacity: 0.82;
}

.quote {
  margin-top: 26px;
  font-family: 'Noto Serif SC', 'Songti SC', serif;
  font-size: 13px;
  opacity: 0.7;
  border-left: 2px solid rgba(255, 255, 255, 0.35);
  padding-left: 12px;
}

.auth-form {
  padding: 44px 42px;
}

.auth-form h2 {
  font-size: 26px;
  margin-bottom: 4px;
}

.submit {
  width: 100%;
  margin-top: 6px;
}

.auth-links {
  display: flex;
  justify-content: space-between;
  margin-top: 18px;
  gap: 10px;
  flex-wrap: wrap;
}

.auth-links a {
  color: var(--primary);
}

.demo-tip {
  margin-top: 26px;
  padding: 12px 14px;
  border-radius: 10px;
  background: #f7f4ec;
  border: 1px dashed var(--line);
  font-size: 12px;
  color: var(--muted);
  line-height: 1.8;
}

.demo-tip strong {
  color: var(--ink);
}

@media (max-width: 760px) {
  .auth-panel {
    grid-template-columns: 1fr;
  }
  .auth-visual {
    display: none;
  }
  .auth-form {
    padding: 30px 24px;
  }
}
</style>