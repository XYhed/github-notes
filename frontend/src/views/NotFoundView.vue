<template>
  <div class="not-found">
    <div class="code display">404</div>
    <h1 class="display">这条街暂时没有店</h1>
    <p class="muted">你访问的页面不存在，可能已经被端走了。</p>
    <router-link to="/">
      <el-button type="primary" size="large" round>回到首页</el-button>
    </router-link>
  </div>
</template>

<style scoped>
.not-found {
  display: grid;
  place-items: center;
  text-align: center;
  padding: 110px 20px;
}

.code {
  font-size: 120px;
  color: var(--brand);
  line-height: 1;
  opacity: 0.85;
}

h1 {
  margin: 14px 0 8px;
  font-size: 30px;
}

p {
  margin: 0 0 24px;
}
</style>