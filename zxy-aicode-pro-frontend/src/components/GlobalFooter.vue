<template>
  <a-layout-footer class="footer">
    <div class="footer-content">
      <p class="copyright">ZXY AI 应用生成平台</p>
    </div>
  </a-layout-footer>
</template>

<script setup lang="ts">
// 无需额外的响应式数据
</script>

<style scoped>
.footer {
  background: rgba(255, 248, 251, 0.82);
  backdrop-filter: blur(10px);
  text-align: center;
  padding: 20px;
  margin-top: 40px;
  border-top: 1px solid rgba(229, 180, 198, 0.45);
}

.copyright {
  margin: 0;
  color: #967b86;
  font-size: 14px;
}
</style>
