import mitt from 'mitt'

// 创建事件总线
const emitter = mitt()

// 事件类型常量
export const EVENT_TYPES = {
  REFRESH_UNREAD: 'refresh:unread',  // 刷新未读数
  OPEN_SETTINGS: 'open:settings'      // 打开设置面板
}

export default emitter