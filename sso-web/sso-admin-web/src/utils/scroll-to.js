/**
 * 滚动到指定位置
 * @param {number} to - 目标位置（y坐标）
 * @param {number} duration - 滚动动画时长（毫秒）
 * @param {string} elementId - 可选，指定滚动的元素ID
 */
export function scrollTo(to, duration, elementId) {
  // 获取滚动容器
  const element = elementId ? document.getElementById(elementId) : document.body

  if (!element) return

  // 如果 duration 为 0 或不支持 requestAnimationFrame，直接跳转
  if (duration <= 0 || !window.requestAnimationFrame) {
    element.scrollTop = to
    return
  }

  const start = element.scrollTop
  const change = to - start
  const increment = 20
  let currentTime = 0

  // 缓动函数（easeInOutQuad）
  function easeInOutQuad(t, b, c, d) {
    t /= d / 2
    if (t < 1) return c / 2 * t * t + b
    t--
    return -c / 2 * (t * (t - 2) - 1) + b
  }

  function animateScroll() {
    currentTime += increment
    const val = easeInOutQuad(currentTime, start, change, duration)
    element.scrollTop = val
    if (currentTime < duration) {
      window.requestAnimationFrame(animateScroll)
    } else {
      element.scrollTop = to
    }
  }

  animateScroll()
}