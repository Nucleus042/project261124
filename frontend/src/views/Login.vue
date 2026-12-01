<template>
  <div class="auth-page">
    <div class="auth-panel">
      <div class="auth-visual">
        <svg class="visual-art" viewBox="0 0 300 300" aria-hidden="true">
          <circle cx="220" cy="70" r="88" fill="none" stroke="rgba(216,182,121,0.18)" stroke-width="1" />
          <circle cx="220" cy="70" r="56" fill="none" stroke="rgba(255,255,255,0.12)" stroke-width="1" stroke-dasharray="4 4" />
        </svg>
        <router-link to="/" class="back">← 返回书语首页</router-link>
        <div class="visual-inner">
          <div class="emblem">书</div>
          <span class="kicker">BOOKTALK · LITERARY SALON</span>
          <h1>书语</h1>
          <p>找一本好书，写一段书评，遇见同好。<br />这里不收录正文，只聊书、评书、荐书。</p>
          <div class="quote">“我们读书，然后就不孤单。”</div>
        </div>
        <div class="visual-foot">只存书籍元数据与合法外链</div>
      </div>

      <div class="auth-form">
        <router-link to="/" class="mobile-back">← 返回书语首页</router-link>
        <div class="form-head">
          <span class="form-kicker">SIGN IN</span>
          <h2>欢迎回到书语</h2>
          <p class="muted small">登录后可管理阅读标记、发表书评与创建书单</p>
        </div>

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
          <el-button type="primary" size="large" round class="submit" :loading="loading" @click="submit">
            登录
          </el-button>
        </el-form>

        <div class="auth-links">
          <span class="muted small">还没有账号？<router-link to="/register">立即注册</router-link></span>
        </div>

        <div class="demo-tip">
          <div class="flex-between demo-head">
            <strong>演示账号（点击快速填入）</strong>
            <span class="tiny muted">支持课程演示</span>
          </div>
          <div class="demo-btns">
            <button type="button" class="demo-chip" @click="fillDemo('admin', 'admin123')">
              <span>管理员</span>
              <code>admin / admin123</code>
            </button>
            <button type="button" class="demo-chip" @click="fillDemo('alice', '123456')">
              <span>书友 alice</span>
              <code>alice / 123456</code>
            </button>
          </div>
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

function fillDemo(username: string, password: string) {
  form.username = username
  form.password = password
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
  background:
    radial-gradient(circle at 18% 18%, rgba(36, 92, 79, 0.1), transparent 46%),
    radial-gradient(circle at 88% 14%, rgba(184, 131, 62, 0.12), transparent 42%),
    var(--paper);
  padding: 32px 16px;
}

.auth-panel {
  width: min(940px, 100%);
  display: grid;
  grid-template-columns: 1.04fr 1fr;
  background: var(--card);
  border-radius: 22px;
  overflow: hidden;
  box-shadow: var(--shadow-md);
  border: 1px solid var(--line);
}

.auth-visual {
  background: linear-gradient(155deg, #245c4f 0%, #163b32 100%);
  color: #eef4f0;
  padding: 30px 36px;
  display: flex;
  flex-direction: column;
  position: relative;
  overflow: hidden;
}

.visual-art {
  position: absolute;
  top: 0;
  right: 0;
  width: 260px;
  height: 260px;
  pointer-events: none;
}

.back {
  position: relative;
  z-index: 1;
  font-size: 13px;
  color: rgba(255, 255, 255, 0.76);
  width: fit-content;
}

.back:hover {
  color: #fff;
}

.visual-inner {
  margin: auto 0;
  position: relative;
  z-index: 1;
}

.emblem {
  width: 44px;
  height: 44px;
  border-radius: 12px;
  background: rgba(255, 255, 255, 0.12);
  border: 1px solid rgba(216, 182, 121, 0.4);
  display: grid;
  place-items: center;
  font-family: var(--font-serif);
  font-size: 22px;
  color: #f8f2e4;
  margin-bottom: 18px;
}

.kicker {
  display: block;
  font-size: 11px;
  letter-spacing: 0.26em;
  color: #e2c895;
}

.auth-visual h1 {
  color: #fdfaf2;
  font-size: 46px;
  letter-spacing: 0.22em;
  margin: 10px 0 16px;
}

.auth-visual p {
  font-size: 14px;
  line-height: 1.9;
  color: rgba(244, 240, 230, 0.85);
}

.quote {
  margin-top: 26px;
  font-family: var(--font-serif);
  font-size: 13.5px;
  color: rgba(244, 240, 230, 0.78);
  border-left: 2px solid rgba(226, 200, 149, 0.55);
  padding-left: 12px;
}

.visual-foot {
  font-size: 11.5px;
  color: rgba(255, 255, 255, 0.55);
}

.auth-form {
  padding: 42px 42px 36px;
}

.mobile-back {
  display: none;
  font-size: 13px;
  color: var(--primary);
  margin-bottom: 14px;
}

.form-head {
  margin-bottom: 22px;
}

.form-kicker {
  font-size: 10.5px;
  font-weight: 600;
  letter-spacing: 0.2em;
  color: var(--accent);
}

.auth-form h2 {
  font-size: 26px;
  margin: 4px 0;
}

.auth-form p {
  margin: 0;
}

.submit {
  width: 100%;
  margin-top: 6px;
}

.auth-links {
  display: flex;
  justify-content: space-between;
  margin-top: 18px;
}

.auth-links a {
  color: var(--primary);
  font-weight: 500;
}

.demo-tip {
  margin-top: 24px;
  padding: 14px;
  border-radius: 12px;
  background: var(--paper-soft);
  border: 1px dashed var(--line-strong);
  font-size: 12px;
}

.demo-head {
  margin-bottom: 10px;
}

.demo-tip strong {
  color: var(--ink);
}

.demo-btns {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.demo-chip {
  display: flex;
  align-items: center;
  justify-content: space-between;
  width: 100%;
  padding: 8px 12px;
  border-radius: 8px;
  border: 1px solid var(--line);
  background: #fff;
  cursor: pointer;
  font-family: inherit;
  font-size: 12.5px;
  color: var(--ink-soft);
  transition: all 0.16s ease;
}

.demo-chip:hover {
  border-color: var(--primary);
  color: var(--primary-deep);
  background: var(--primary-soft);
}

.demo-chip code {
  font-family: ui-monospace, SFMono-Regular, Menlo, monospace;
  font-size: 11.5px;
  color: var(--muted);
}

@media (max-width: 780px) {
  .auth-panel {
    grid-template-columns: 1fr;
  }
  .auth-visual {
    display: none;
  }
  .mobile-back {
    display: inline-block;
  }
  .auth-form {
    padding: 32px 24px;
  }
}
</style>
