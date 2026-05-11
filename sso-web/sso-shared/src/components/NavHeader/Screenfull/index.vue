<template>
  <div class="screenfull">
    <svg-icon :icon-class="isFullscreen ? 'exit-fullscreen' : 'fullscreen'" @click="toggle" />
  </div>
</template>

<script setup>
import { useFullscreen } from '@vueuse/core'

const { isFullscreen, toggle } = useFullscreen()
</script>

<style lang='scss' scoped>
.screenfull {
  height: 100%;
  display: flex;
  align-items: center;
  cursor: pointer;

  svg {
    width: 22px;
    height: 22px;
  }
}
</style>