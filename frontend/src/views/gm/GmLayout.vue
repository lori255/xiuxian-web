<template>
  <div class="gm-container">
    <div class="gm-header">
      <h1>GM 管理后台</h1>
      <nav class="gm-nav">
        <router-link to="/gm/players" class="gm-nav-link">玩家管理</router-link>
        <router-link to="/admin/resources" class="gm-nav-link">配置后台</router-link>
        <router-link to="/admin/audit" class="gm-nav-link">审计日志</router-link>
      </nav>
    </div>
    <div class="gm-content">
      <router-view />
    </div>
  </div>
</template>

<script setup lang="ts">
</script>

<style scoped>
.gm-container {
  max-width: 1400px;
  margin: 0 auto;
  padding: 20px;
}

.gm-header {
  margin-bottom: 24px;
  padding-bottom: 16px;
  border-bottom: 1px solid #e0e0e0;
}

.gm-header h1 {
  margin: 0 0 16px;
  font-size: 24px;
  color: #333;
}

.gm-nav {
  display: flex;
  gap: 16px;
}

.gm-nav-link {
  padding: 8px 16px;
  border-radius: 4px;
  text-decoration: none;
  color: #666;
  transition: all 0.2s;
}

.gm-nav-link:hover,
.gm-nav-link.router-link-active {
  background: #f5f5f5;
  color: #333;
}

.gm-content {
  background: #fff;
  border-radius: 8px;
  padding: 24px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.05);
}
</style>
