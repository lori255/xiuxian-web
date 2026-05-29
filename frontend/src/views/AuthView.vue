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

const submit = async () => {
  error.value = ''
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
  }
}
</script>

<template>
  <section class="auth-shell">
    <article class="auth-panel">
      <div class="panel-title">
        <h2>{{ mode === 'login' ? '账号登录' : '角色创建' }}</h2>
        <button class="link-button" type="button" @click="mode = mode === 'login' ? 'register' : 'login'">
          {{ mode === 'login' ? '创建角色' : '返回登录' }}
        </button>
      </div>

      <form class="form-stack" @submit.prevent="submit">
        <label>
          <span>账号</span>
          <input v-model="username" autocomplete="username" />
        </label>
        <label>
          <span>密码</span>
          <input v-model="password" type="password" autocomplete="current-password" />
        </label>
        <label v-if="mode === 'register'">
          <span>昵称</span>
          <input v-model="nickname" />
        </label>
        <label v-if="mode === 'register'">
          <span>灵根</span>
          <select v-model="spiritRoot">
            <option value="MIXED">四属性灵根</option>
            <option value="WOOD">木灵根</option>
            <option value="FIRE">火灵根</option>
            <option value="THUNDER">雷灵根</option>
          </select>
        </label>
        <p v-if="error" class="form-error">{{ error }}</p>
        <button class="primary-button" type="submit">{{ mode === 'login' ? '登录' : '创建' }}</button>
      </form>
    </article>
  </section>
</template>
