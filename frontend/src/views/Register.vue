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
          <span class="kicker">JOIN BOOKTALK</span>
          <h1>加入书语</h1>
          <p>建立你的私人阅读档案，与书友一起标记好书、留下真诚的阅读回响。</p>
          <ul class="perks">
            <li>记录想读 / 在读 / 读过</li>
            <li>撰写长短书评与评分</li>
            <li>策划公开或私密主题书单</li>
            <li>向平台推荐冷门好书入库</li>
          </ul>
        </div>
        <div class="visual-foot">只存书籍元数据与合法外链</div>
      </div>

      <div class="auth-form">
        <router-link to="/" class="mobile-back">← 返回书语首页</router-link>
        <div class="form-head">
          <span class="form-kicker">CREATE ACCOUNT</span>
          <h2>注册书友</h2>
          <p class="muted small">填写基本信息即可开启你的书斋</p>
        </div>

        <el-form ref="formRef" :model="form" :rules="rules" label-position="top">
          <el-form-item label="用户名" prop="username">
            <el-input v-model="form.username" placeholder="3-20 位字母、数字或下划线" />
          </el-form-item>
          <div class="grid-2">
            <el-form-item label="昵称" prop="nickname">
              <el-input v-model="form.nickname" placeholder="展示名称（选填）" />
            </el-form-item>
            <el-form-item label="邮箱" prop="email">
              <el-input v-model="form.email" placeholder="联系邮箱（选填）" />
            </el-form-item>
          </div>
          <div class="grid-2">
            <el-form-item label="密码" prop="password">
              <el-input v-model="form.password" type="password" show-password placeholder="6-32 位" />
            </el-form-item>
            <el-form-item label="确认密码" prop="confirm">
              <el-input v-model="form.confirm" type="password" show-password placeholder="再次输入" />
            </el-form-item>
          </div>
          <el-button type="primary" size="large" round class="submit" :loading="loading" @click="submit">
            注册并登录
          </el-button>
        </el-form>

        <div class="foot muted small">
          已有账号？<router-link to="/login">直接去登录</router-link>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import { register } from '@/api/auth'
import { useUserStore } from '@/stores/user'

const router = useRouter()
const store = useUserStore()
const formRef = ref<FormInstance>()
const loading = ref(false)

const form = reactive({ username: '', nickname: '', email: '', password: '', confirm: '' })

const rules: FormRules = {
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' },
    { pattern: /^[a-zA-Z0-9_]{3,20}$/, message: '3-20 位字母、数字或下划线', trigger: 'blur' }
  ],
  email: [{ type: 'email', message: '邮箱格式不正确', trigger: 'blur' }],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, max: 32, message: '密码长度需为 6-32 位', trigger: 'blur' }
  ],
  confirm: [
    { required: true, message: '请再次输入密码', trigger: 'blur' },
    {
      validator: (_rule, value, callback) => {
        if (!value) callback(new Error('请再次输入密码'))
        else if (value !== form.password) callback(new Error('两次输入的密码不一致'))
        else callback()
      },
      trigger: 'blur'
    }
  ]
}

async function submit() {
  if (!formRef.value) return
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  loading.value = true
  try {
    await register({
      username: form.username,
      password: form.password,
      nickname: form.nickname || undefined,
      email: form.email || undefined
    })
    await store.login({ username: form.username, password: form.password })
    ElMessage.success('注册成功，欢迎加入书语')
    router.replace('/')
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
  width: min(960px, 100%);
  display: grid;
  grid-template-columns: 0.96fr 1.1fr;
  background: var(--card);
  border-radius: 22px;
  overflow: hidden;
  box-shadow: var(--shadow-md);
  border: 1px solid var(--line);
}

.auth-visual {
  background: linear-gradient(155deg, #245c4f 0%, #163b32 100%);
  color: #eef4f0;
  padding: 30px 34px;
  display: flex;
  flex-direction: column;
  position: relative;
  overflow: hidden;
}

.visual-art {
  position: absolute;
  top: 0;
  right: 0;
  width: 240px;
  height: 240px;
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
  width: 42px;
  height: 42px;
  border-radius: 11px;
  background: rgba(255, 255, 255, 0.12);
  border: 1px solid rgba(216, 182, 121, 0.4);
  display: grid;
  place-items: center;
  font-family: var(--font-serif);
  font-size: 20px;
  color: #f8f2e4;
  margin-bottom: 16px;
}

.kicker {
  display: block;
  font-size: 11px;
  letter-spacing: 0.24em;
  color: #e2c895;
}

.auth-visual h1 {
  color: #fdfaf2;
  font-size: 34px;
  letter-spacing: 0.12em;
  margin: 8px 0 12px;
}

.auth-visual p {
  font-size: 13.5px;
  line-height: 1.85;
  color: rgba(244, 240, 230, 0.85);
}

.perks {
  margin: 22px 0 0;
  padding: 0;
  list-style: none;
  display: flex;
  flex-direction: column;
  gap: 8px;
  font-size: 13px;
  color: rgba(244, 240, 230, 0.88);
}

.perks li::before {
  content: '✦ ';
  color: #e2c895;
  margin-right: 4px;
}

.visual-foot {
  font-size: 11.5px;
  color: rgba(255, 255, 255, 0.55);
}

.auth-form {
  padding: 36px 40px 32px;
}

.mobile-back {
  display: none;
  font-size: 13px;
  color: var(--primary);
  margin-bottom: 14px;
}

.form-head {
  margin-bottom: 20px;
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

.grid-2 {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 14px;
}

.submit {
  width: 100%;
  margin-top: 8px;
}

.foot {
  margin-top: 18px;
  text-align: center;
}

.foot a {
  color: var(--primary);
  font-weight: 500;
}

@media (max-width: 820px) {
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
    padding: 30px 22px;
  }
  .grid-2 {
    grid-template-columns: 1fr;
    gap: 0;
  }
}
</style>
