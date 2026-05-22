<template>
  <div class="forest-shell">
    <div class="forest-layer forest-layer-grid"></div>
    <div class="forest-layer forest-layer-topo"></div>
    <div class="forest-glow forest-glow-a"></div>
    <div class="forest-glow forest-glow-b"></div>

    <div class="forest-content">
      <router-view />
      <el-backtop :right="24" :bottom="24" />
    </div>
  </div>
</template>

<script setup>
</script>

<style scoped>
.forest-shell {
  position: relative;
  min-height: 100vh;
  overflow: hidden;
}

.forest-layer {
  position: fixed;
  inset: 0;
  pointer-events: none;
}

.forest-layer-grid {
  z-index: 0;
  opacity: 0.3;
  background-image:
    linear-gradient(rgba(46, 125, 82, 0.08) 1px, transparent 1px),
    linear-gradient(90deg, rgba(46, 125, 82, 0.08) 1px, transparent 1px);
  background-size: 30px 30px;
}

.forest-layer-topo {
  z-index: 0;
  opacity: 0.5;
  background:
    radial-gradient(circle at 20% 10%, rgba(122, 204, 151, 0.24), transparent 38%),
    radial-gradient(circle at 80% 20%, rgba(103, 187, 138, 0.22), transparent 42%),
    radial-gradient(circle at 60% 88%, rgba(89, 171, 124, 0.2), transparent 46%);
}

.forest-glow {
  position: fixed;
  z-index: 0;
  border-radius: 999px;
  pointer-events: none;
  filter: blur(80px);
}

.forest-glow-a {
  top: -180px;
  left: -120px;
  width: 440px;
  height: 440px;
  background: rgba(82, 178, 120, 0.3);
}

.forest-glow-b {
  right: -180px;
  bottom: -160px;
  width: 520px;
  height: 520px;
  background: rgba(79, 167, 132, 0.26);
}

.forest-content {
  position: relative;
  z-index: 1;
}

:deep(.el-backtop) {
  color: #fff;
  border: 1px solid rgba(231, 250, 239, 0.72);
  background: linear-gradient(140deg, #52b578, #2d8253);
  box-shadow: 0 12px 20px rgba(30, 95, 62, 0.26);
}
</style>
