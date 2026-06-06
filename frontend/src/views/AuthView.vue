<script setup lang="ts">
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { api, type PlayerProfile } from '../services/api'

const router = useRouter()
const emit = defineEmits<{
  authenticated: [player: PlayerProfile]
}>()
const mode = ref<'login' | 'register'>('login')
const username = ref('')
const password = ref('')
const nickname = ref('')
const error = ref('')
const loading = ref(false)

const submit = async () => {
  error.value = ''
  loading.value = true
  try {
    const result = mode.value === 'login'
      ? await api.login(username.value, password.value)
      : await api.register(username.value, password.value, nickname.value)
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
          <input class="auth-input" v-model="password" type="password" :autocomplete="mode === 'register' ? 'new-password' : 'current-password'" placeholder="输入密码..." required />
        </label>

        <template v-if="mode === 'register'">
          <label class="form-group slide-down">
            <span class="text-label">道号 (昵称)</span>
            <input class="auth-input" v-model="nickname" autocomplete="nickname" placeholder="输入道号..." maxlength="20" required />
          </label>
          <div class="spirit-root-roll slide-down" aria-live="polite">
            <span class="text-label">先天灵根</span>
            <strong>注册时随机觉醒</strong>
            <small>杂灵根最常见，单灵根较少，异灵根、天灵根和混沌灵根概率更低。</small>
          </div>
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
  background: radial-gradient(circle at center, var(--color-surface-muted) 0%, var(--color-bg) 100%);
}

.auth-card {
  width: 100%;
  max-width: 400px;
  padding: 32px 36px;
  background: var(--color-surface);
  border: 1px solid var(--color-border);
  border-radius: 12px;
  box-shadow: 0 4px 24px rgba(0, 0, 0, 0.08);
  display: flex;
  flex-direction: column;
  gap: 24px;
  animation: fade-in-up 0.6s cubic-bezier(0.16, 1, 0.3, 1) both;
}

.auth-header {
  text-align: center;
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.auth-header h1 {
  font-size: 22px;
  font-weight: 600;
  letter-spacing: 1.5px;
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
  background: var(--color-bg);
  border: 1px solid var(--color-border);
  border-radius: 8px;
  color: var(--color-text);
  font-size: 15px;
  transition: all 0.2s ease;
  outline: 2px solid transparent;
  outline-offset: 2px;
}

.auth-input:focus {
  border-color: var(--color-primary);
  box-shadow: 0 0 0 3px color-mix(in srgb, var(--color-primary) 20%, transparent);
}

.auth-input:focus-visible {
  outline-color: color-mix(in srgb, var(--color-primary) 42%, transparent);
}

.spirit-root-roll {
  display: grid;
  gap: 5px;
  padding: 12px 14px;
  border: 1px solid color-mix(in srgb, var(--color-primary) 34%, var(--color-border));
  border-radius: 8px;
  background:
    linear-gradient(135deg, color-mix(in srgb, var(--color-primary) 10%, transparent), transparent 58%),
    var(--color-bg);
}

.spirit-root-roll strong {
  color: var(--color-text);
  font-size: 14px;
}

.spirit-root-roll small {
  color: var(--color-muted);
  font-size: 12px;
  line-height: 1.5;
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
