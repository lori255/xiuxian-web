<script setup lang="ts">
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { api, type PlayerProfile } from '../services/api'

const router = useRouter()
const emit = defineEmits<{
  authenticated: [player: PlayerProfile]
}>()
const mode = ref<'login' | 'register'>('login')
const username = ref('test_player')
const password = ref('123456')
const nickname = ref('韩立')
const spiritRoot = ref('MIXED')
const error = ref('')
const loading = ref(false)

const submit = async () => {
  error.value = ''
  loading.value = true
  try {
    const result = mode.value === 'login'
      ? await api.login(username.value, password.value)
      : await api.register(username.value, password.value, nickname.value, spiritRoot.value)
    emit('authenticated', result.player)
    const redirect = typeof router.currentRoute.value.query.redirect === 'string'
      ? router.currentRoute.value.query.redirect
      : '/'
    if (mode.value === 'login') {
      await router.push(redirect)
    } else {
      await router.push('/')
    }
  } catch (err) {
    error.value = err instanceof Error ? err.message : '操作失败'
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="auth-container">
    <div class="auth-card">
      <div class="auth-header">
        <h1>仙途茫茫</h1>
        <p>{{ mode === 'login' ? '再次踏上长生大道' : '结成仙缘，开启修真岁月' }}</p>
      </div>

      <form class="auth-form" @submit.prevent="submit">
        <label class="form-group">
          <span class="text-label">修仙玉牌 (账号)</span>
          <input class="auth-input" v-model="username" autocomplete="username" placeholder="输入账号..." required />
        </label>

        <label class="form-group">
          <span class="text-label">真言秘钥 (密码)</span>
          <input class="auth-input" v-model="password" type="password" autocomplete="current-password" placeholder="输入密码..." required />
        </label>

        <template v-if="mode === 'register'">
          <label class="form-group slide-down">
            <span class="text-label">道号 (昵称)</span>
            <input class="auth-input" v-model="nickname" placeholder="例如：韩老魔" required />
          </label>
          <label class="form-group slide-down">
            <span class="text-label">先天灵根</span>
            <select class="auth-input" v-model="spiritRoot">
              <option value="MIXED">四属性灵根 (均衡)</option>
              <option value="WOOD">木灵根 (生机)</option>
              <option value="FIRE">火灵根 (破坏)</option>
              <option value="THUNDER">雷灵根 (异变)</option>
            </select>
          </label>
        </template>

        <div v-if="error" class="global-toast auth-error">{{ error }}</div>

        <button class="btn btn-primary auth-submit" type="submit" :disabled="loading">
          {{ loading ? '连接天道中...' : (mode === 'login' ? '叩开仙门' : '凝聚真灵') }}
        </button>
      </form>

      <div class="auth-footer">
        <button class="btn btn-ghost btn-small" type="button" @click="mode = mode === 'login' ? 'register' : 'login'">
          {{ mode === 'login' ? '初入修仙界？点此注册' : '已有机缘？点此登入' }}
        </button>
      </div>
    </div>
  </div>
</template>

<style scoped>
.auth-container {
  display: flex;
  align-items: center;
  justify-content: center;
  min-height: 100vh;
  width: 100vw;
  background: radial-gradient(circle at center, var(--color-surface-muted) 0%, var(--color-background) 100%);
}

.auth-card {
  width: 100%;
  max-width: 400px;
  padding: 40px;
  background: var(--color-surface);
  border: 1px solid var(--color-border);
  border-radius: 16px;
  box-shadow: 0 10px 30px rgba(0, 0, 0, 0.2);
  display: flex;
  flex-direction: column;
  gap: 32px;
  animation: fade-in-up 0.6s cubic-bezier(0.16, 1, 0.3, 1) both;
}

.auth-header {
  text-align: center;
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.auth-header h1 {
  font-size: 28px;
  font-weight: 600;
  letter-spacing: 2px;
  color: var(--color-primary);
  margin: 0;
}

.auth-header p {
  font-size: 14px;
  color: var(--color-muted);
  margin: 0;
}

.auth-form {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.form-group {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.auth-input {
  padding: 12px 16px;
  background: var(--color-background);
  border: 1px solid var(--color-border);
  border-radius: 8px;
  color: var(--color-text);
  font-size: 15px;
  transition: all 0.2s ease;
  outline: none;
}

.auth-input:focus {
  border-color: var(--color-primary);
  box-shadow: 0 0 0 3px color-mix(in srgb, var(--color-primary) 20%, transparent);
}

.auth-submit {
  padding: 14px;
  font-size: 16px;
  font-weight: 500;
  border-radius: 8px;
  margin-top: 8px;
  justify-content: center;
}

.auth-footer {
  text-align: center;
  margin-top: -16px;
}

.auth-error {
  position: static;
  transform: none;
  background: var(--color-danger);
  border-radius: 6px;
  padding: 10px;
  font-size: 13px;
  margin-top: 4px;
  animation: shake 0.4s ease-in-out;
}

.slide-down {
  animation: slide-down 0.3s cubic-bezier(0.16, 1, 0.3, 1) both;
}

@keyframes slide-down {
  from { opacity: 0; transform: translateY(-10px); }
  to { opacity: 1; transform: translateY(0); }
}

@keyframes shake {
  0%, 100% { transform: translateX(0); }
  25% { transform: translateX(-4px); }
  75% { transform: translateX(4px); }
}
</style>
