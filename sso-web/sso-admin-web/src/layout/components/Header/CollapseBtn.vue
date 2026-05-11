<template>
  <div class="sidebar-toggle" @click="toggleSidebar">
    <el-icon :size="20" class="toggle-icon">
      <Fold v-if="isActive" />
      <Expand v-else />
    </el-icon>
  </div>
</template>

<script setup>
import { Fold, Expand } from '@element-plus/icons-vue'

defineProps({
  isActive: {
    type: Boolean,
    default: false
  }
})

const emit = defineEmits(['toggle'])

function toggleSidebar() {
  emit('toggle')
}
</script>

<style lang="scss" scoped>
.sidebar-toggle {
  height: 100%;
  display: flex;
  align-items: center;
  padding: 0 15px;
  cursor: pointer;
  transition: background 0.3s;

  &:hover {
    background: rgba(0, 0, 0, 0.025);
  }

  .toggle-icon {
    transition: transform 0.3s ease;
    color: #5a5e66;
  }

  &:hover .toggle-icon {
    transform: scale(1.1);
  }
}
</style>