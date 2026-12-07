<script setup lang="ts">
import BasicLayout from '@/layouts/BasicLayout.vue'

const theme = {
  token: {
    colorPrimary: '#d28aa3',
    colorInfo: '#d28aa3',
    colorLink: '#c97896',
    colorLinkHover: '#b96584',
    colorText: '#604a53',
    colorTextSecondary: '#927883',
    colorBorder: '#efd5de',
    colorBgBase: '#fffafb',
    borderRadius: 12,
  },
}
</script>

<template>
  <a-config-provider :theme="theme">
    <BasicLayout />
  </a-config-provider>
</template>

<style>
/* 全局样式优化 */
* {
  box-sizing: border-box;
}

body {
  margin: 0;
  padding: 0;
  min-height: 100vh;
  color: #604a53;
  background:
    radial-gradient(circle at 10% 0%, rgba(248, 210, 222, 0.75), transparent 34%),
    radial-gradient(circle at 90% 12%, rgba(237, 218, 241, 0.7), transparent 30%),
    linear-gradient(180deg, #fffafb 0%, #fff4f7 55%, #fcecf1 100%);
  font-family:
    -apple-system, BlinkMacSystemFont, 'Segoe UI', 'Roboto', 'Oxygen', 'Ubuntu', 'Cantarell',
    'Fira Sans', 'Droid Sans', 'Helvetica Neue', sans-serif;
  -webkit-font-smoothing: antialiased;
  -moz-osx-font-smoothing: grayscale;
  overflow-x: hidden;
}

html {
  overflow-x: hidden;
  background: #fff7fa;
}

#app {
  min-height: 100vh;
}

::selection {
  color: #604a53;
  background: #f5d4df;
}
</style>
