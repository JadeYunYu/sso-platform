<template>
  <div class="app-card" @click="handleClick">
    <!-- 背景光效 -->
    <div class="app-card-glow"></div>

    <!-- 顶部装饰条 -->
    <div class="app-card-accent"></div>

    <!-- 卡片主体 -->
    <div class="app-card-body">
      <!-- 图标区域 -->
      <div class="app-card-icon">
        <el-image
          v-if="app.logo"
          :src="logoUrl(app.logo)"
          fit="contain"
          class="app-icon-image"
        >
          <template #error>
            <div class="app-icon-fallback">
              <span class="app-icon-text">{{ appIconText }}</span>
            </div>
          </template>
        </el-image>
        <div v-else class="app-icon-fallback">
          <span class="app-icon-text">{{ appIconText }}</span>
        </div>
      </div>

      <!-- 信息区域 -->
      <div class="app-card-info">
        <div class="app-card-header">
          <h3 class="app-card-name">{{ app.appName || app.name }}</h3>
          <div class="app-card-badge" v-if="app.status === 1">
            <span class="badge-dot"></span>
            运行中
          </div>
        </div>
        <p class="app-card-desc" v-if="app.description">{{ app.description }}</p>
              </div>
    </div>

    
    <!-- 底部渐变 -->
    <div class="app-card-footer">
      <span class="footer-text">点击访问</span>
      <el-icon class="footer-icon"><ArrowRight /></el-icon>
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { ArrowRight } from '@element-plus/icons-vue'

const props = defineProps({
  app: {
    type: Object,
    required: true,
    default: () => ({
      appCode: '',
      appName: '',
      logo: '',
      description: '',
      homeUrl: '',
      status: 1
    })
  }
})

const emit = defineEmits(['click'])

function handleClick() {
  emit('click', props.app)
}

// 处理logo URL
function logoUrl(logo) {
  if (!logo) return ''
  if (logo.startsWith('http://') || logo.startsWith('https://')) {
    return logo
  }
  return import.meta.env.VITE_APP_BASE_API + logo
}

// 生成应用图标文字（取应用名称首字母）
const appIconText = computed(() => {
  const name = props.app.appName || props.app.name || ''
  if (name.length <= 2) return name
  return name.substring(0, 2)
})
</script>

<style scoped>
.app-card {
  position: relative;
  display: flex;
  flex-direction: column;
  padding: 0;
  background: linear-gradient(145deg, rgba(248, 250, 252, 0.95), rgba(232, 244, 255, 0.85));
  backdrop-filter: blur(20px);
  -webkit-backdrop-filter: blur(20px);
  border-radius: 20px;
  cursor: pointer;
  transition: all 0.4s cubic-bezier(0.4, 0, 0.2, 1);
  border: 1px solid rgba(64, 158, 255, 0.12);
  box-shadow:
    0 4px 24px rgba(64, 158, 255, 0.08),
    0 1px 2px rgba(0, 0, 0, 0.02);
  overflow: hidden;
}

/* 背景光效 */
.app-card-glow {
  position: absolute;
  top: -50%;
  left: -50%;
  width: 200%;
  height: 200%;
  background: radial-gradient(circle at 30% 30%, rgba(64, 158, 255, 0.12) 0%, transparent 60%);
  opacity: 0;
  transition: opacity 0.4s ease;
  pointer-events: none;
}

.app-card:hover .app-card-glow {
  opacity: 1;
}

/* 顶部装饰条 */
.app-card-accent {
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  height: 4px;
  background: linear-gradient(90deg,
    var(--el-color-primary) 0%,
    var(--el-color-primary-light-3) 50%,
    var(--el-color-primary-light-5) 100%);
  opacity: 0;
  transition: opacity 0.3s ease;
}

/* 悬停效果 */
.app-card:hover {
  transform: translateY(-8px);
  border-color: rgba(64, 158, 255, 0.3);
  box-shadow:
    0 20px 40px rgba(64, 158, 255, 0.18),
    0 4px 12px rgba(0, 0, 0, 0.06);
}

.app-card:hover .app-card-accent {
  opacity: 1;
}

/* 卡片主体 */
.app-card-body {
  display: flex;
  align-items: flex-start;
  gap: 16px;
  padding: 24px 16px 16px;
}

/* 图标区域 */
.app-card-icon {
  flex-shrink: 0;
  width: 76px;
  height: 76px;
  margin-left: -4px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(145deg, #fff, rgba(232, 244, 255, 0.6));
  border-radius: 18px;
  transition: all 0.4s cubic-bezier(0.4, 0, 0.2, 1);
  box-shadow:
    0 4px 12px rgba(64, 158, 255, 0.1),
    inset 0 1px 1px rgba(255, 255, 255, 0.8);
}

.app-card:hover .app-card-icon {
  transform: scale(1.08) rotate(-2deg);
  box-shadow:
    0 8px 24px rgba(64, 158, 255, 0.2),
    inset 0 1px 1px rgba(255, 255, 255, 0.8);
}

.app-icon-image {
  width: 52px;
  height: 52px;
  object-fit: contain;
}

.app-icon-fallback {
  width: 100%;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(145deg, var(--el-color-primary), var(--el-color-primary-light-3));
  border-radius: 18px;
}

.app-icon-text {
  font-size: 24px;
  font-weight: 700;
  color: #fff;
  letter-spacing: 1px;
  text-shadow: 0 2px 4px rgba(0, 0, 0, 0.1);
}

/* 信息区域 */
.app-card-info {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.app-card-header {
  display: flex;
  align-items: center;
  gap: 10px;
}

.app-card-name {
  font-size: 30px;
  font-weight: 700;
  color: #1a1a2e;
  margin: 0;
  line-height: 1.3;
  letter-spacing: 0.5px;
  overflow: hidden;
  text-overflow: ellipsis;
  word-break: break-all;
}

.app-card-badge {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  padding: 2px 8px;
  font-size: 11px;
  font-weight: 500;
  color: #10b981;
  background: rgba(16, 185, 129, 0.1);
  border-radius: 20px;
}

.badge-dot {
  width: 6px;
  height: 6px;
  background: #10b981;
  border-radius: 50%;
  animation: pulse 2s infinite;
}

@keyframes pulse {
  0%, 100% { opacity: 1; }
  50% { opacity: 0.5; }
}

.app-card-desc {
  font-size: 13px;
  color: #6b7280;
  line-height: 1.5;
  margin: 0;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}


/* 底部区域 */
.app-card-footer {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 6px;
  padding: 14px 20px;
  background: linear-gradient(180deg, transparent, rgba(64, 158, 255, 0.04));
  border-top: 1px solid rgba(64, 158, 255, 0.06);
  transition: all 0.3s ease;
}

.footer-text {
  font-size: 12px;
  font-weight: 500;
  color: #9ca3af;
  transition: color 0.3s ease;
}

.footer-icon {
  font-size: 14px;
  color: #9ca3af;
  transition: all 0.3s ease;
}

.app-card:hover .footer-text {
  color: var(--el-color-primary);
}

.app-card:hover .footer-icon {
  color: var(--el-color-primary);
  transform: translateX(4px);
}
</style>