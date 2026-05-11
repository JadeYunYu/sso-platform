/**
 * 日期工具函数
 *
 * 统一的日期处理方法，避免在各处重复实现日期逻辑
 */

/**
 * 日期格式化
 * @param {number|string|Date} time 时间
 * @param {string} pattern 格式模式，默认 '{y}-{m}-{d} {h}:{i}:{s}'
 * @returns {string|null} 格式化后的时间字符串
 */
export function parseTime(time, pattern) {
  if (arguments.length === 0 || !time) {
    return null
  }
  const format = pattern || '{y}-{m}-{d} {h}:{i}:{s}'
  let date
  if (typeof time === 'object') {
    date = time
  } else {
    if ((typeof time === 'string') && (/^[0-9]+$/.test(time))) {
      time = parseInt(time)
    } else if (typeof time === 'string') {
      time = time.replace(new RegExp(/-/gm), '/').replace('T', ' ').replace(new RegExp(/\.[\d]{3}/gm), '')
    }
    if ((typeof time === 'number') && (time.toString().length === 10)) {
      time = time * 1000
    }
    date = new Date(time)
  }
  const formatObj = {
    y: date.getFullYear(),
    m: date.getMonth() + 1,
    d: date.getDate(),
    h: date.getHours(),
    i: date.getMinutes(),
    s: date.getSeconds(),
    a: date.getDay()
  }
  const time_str = format.replace(/{(y|m|d|h|i|s|a)+}/g, (result, key) => {
    let value = formatObj[key]
    // Note: getDay() returns 0 on Sunday
    if (key === 'a') { return ['日', '一', '二', '三', '四', '五', '六'][value] }
    if (result.length > 0 && value < 10) {
      value = '0' + value
    }
    return value || 0
  })
  return time_str
}

/**
 * 格式化时间为相对时间格式
 * @param {number|string|Date} time 时间
 * @param {string} option 超过2天后显示的格式，如 '{h}:{i}'
 * @returns {string} 相对时间字符串（刚刚、X分钟前、X小时前、1天前等）
 */
export function formatTime(time, option) {
  if (!time) return ''

  // 处理不同格式的时间输入
  if (typeof time === 'object') {
    time = time.getTime()
  } else if (typeof time === 'string') {
    if (/^[0-9]+$/.test(time)) {
      // 纯数字字符串，当作时间戳处理
      time = parseInt(time)
    } else {
      // 日期字符串，将 '-' 替换为 '/' 以兼容各浏览器
      time = time.replace(/-/g, '/').replace('T', ' ').replace(/\.[\d]{3}/g, '')
      const d = new Date(time)
      if (d.toString() === 'Invalid Date') {
        return ''
      }
      time = d.getTime()
    }
  }

  // 秒级时间戳转毫秒级
  if (typeof time === 'number' && time.toString().length === 10) {
    time = time * 1000
  }

  const d = new Date(time)
  const now = Date.now()

  const diff = (now - d) / 1000

  if (diff < 30) {
    return '刚刚'
  } else if (diff < 3600) {
    return Math.ceil(diff / 60) + '分钟前'
  } else if (diff < 3600 * 24) {
    return Math.ceil(diff / 3600) + '小时前'
  } else if (diff < 3600 * 24 * 2) {
    return '1天前'
  }
  if (option) {
    return parseTime(time, option)
  } else {
    return (
      d.getMonth() +
      1 +
      '月' +
      d.getDate() +
      '日' +
      d.getHours() +
      '时' +
      d.getMinutes() +
      '分'
    )
  }
}

/**
 * 添加日期范围参数
 * @param {Object} params 查询参数对象
 * @param {Array} dateRange 日期范围数组
 * @param {string} propName 属性名前缀（可选）
 * @returns {Object} 处理后的参数对象
 */
export function addDateRange(params, dateRange, propName) {
  let search = params
  search.params = typeof (search.params) === 'object' && search.params !== null && !Array.isArray(search.params) ? search.params : {}
  dateRange = Array.isArray(dateRange) ? dateRange : []
  if (typeof (propName) === 'undefined') {
    search.params['beginTime'] = dateRange[0]
    search.params['endTime'] = dateRange[1]
  } else {
    search.params['begin' + propName] = dateRange[0]
    search.params['end' + propName] = dateRange[1]
  }
  return search
}