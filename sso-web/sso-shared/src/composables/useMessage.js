import { ref } from 'vue'
import { ElMessage, ElMessageBox, ElNotification, ElLoading } from 'element-plus'

/**
 * 消息提示 Composable
 *
 * 用法：
 * const message = useMessage()
 *
 * message.success('操作成功')
 * message.error('操作失败')
 * const confirmed = await message.confirm('确定删除吗？')
 */
export function useMessage() {
  const loadingInstance = ref(null)

  function success(content, options = {}) {
    ElMessage.success({ message: content, ...options })
  }

  function error(content, options = {}) {
    ElMessage.error({ message: content, ...options })
  }

  function warning(content, options = {}) {
    ElMessage.warning({ message: content, ...options })
  }

  function info(content, options = {}) {
    ElMessage.info({ message: content, ...options })
  }

  function confirm(content, title = '提示', options = {}) {
    return ElMessageBox.confirm(content, title, {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning',
      ...options
    })
  }

  function alert(content, title = '提示', options = {}) {
    return ElMessageBox.alert(content, title, {
      confirmButtonText: '确定',
      ...options
    })
  }

  function prompt(content, title = '提示', options = {}) {
    return ElMessageBox.prompt(content, title, {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      ...options
    })
  }

  function notifySuccess(content, options = {}) {
    ElNotification.success({ message: content, ...options })
  }

  function notifyError(content, options = {}) {
    ElNotification.error({ message: content, ...options })
  }

  function notifyWarning(content, options = {}) {
    ElNotification.warning({ message: content, ...options })
  }

  function notifyInfo(content, options = {}) {
    ElNotification.info({ message: content, ...options })
  }

  function loading(text = '加载中...', options = {}) {
    loadingInstance.value = ElLoading.service({
      lock: true,
      text,
      background: 'rgba(0, 0, 0, 0.7)',
      ...options
    })
  }

  function closeLoading() {
    if (loadingInstance.value) {
      loadingInstance.value.close()
      loadingInstance.value = null
    }
  }

  return {
    success,
    error,
    warning,
    info,
    confirm,
    alert,
    prompt,
    notifySuccess,
    notifyError,
    notifyWarning,
    notifyInfo,
    loading,
    closeLoading
  }
}