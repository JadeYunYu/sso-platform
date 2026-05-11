<template>
  <div class="header-logo">
    <router-link class="logo-link" to="/">
      <img v-if="logo" :src="logo" class="logo-img" />
      <h1 class="logo-title">{{ title }}</h1>
    </router-link>
  </div>
</template>

<script setup>
import logo from '@/assets/logo/logo.svg'

const title = import.meta.env.VITE_APP_TITLE
</script>

<style lang="scss" scoped>
.header-logo {
  height: 100%;
  display: flex;
  align-items: center;

  .logo-link {
    display: flex;
    align-items: center;
    height: 100%;
    padding: 0 16px;

    .logo-img {
      width: 32px;
      height: 32px;
      margin-right: 12px;
    }

    .logo-title {
      font-size: 14px;
      font-weight: 600;
      color: var(--navbar-text);
      margin: 0;
      white-space: nowrap;
    }
  }
}
</style>