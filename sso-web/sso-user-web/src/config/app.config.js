export default {
  /**
   * 网页标题
   */
  title: import.meta.env.VITE_APP_TITLE,

  /**
   * 布局类型
   * sidebar: 侧边菜单布局
   * mixed: 混合布局（左侧菜单 + 顶部菜单）
   * topnav: 顶部菜单布局
   * topSidebar: 顶侧组合布局（顶部 + 左侧菜单）
   * dualSidebar: 双栏侧边布局（左一级菜单 + 中二级菜单 + 右内容区）
   */
  layoutType: 'sidebar',

  /**
   * 侧边栏主题 深色主题theme-dark，浅色主题theme-light
   */
  sideTheme: 'theme-light',

  /**
   * 是否显示偏好设置按钮
   */
  showPreferenceButton: false,

  /**
   * 是否显示 tagsView
   */
  tagsView: true,

  /**
   * 是否显示logo
   */
  sidebarLogo: true,

  /**
   * 是否显示动态标题
   */
  dynamicTitle: false,

  /**
   * 默认主题颜色
   */
  theme: '#409EFF',

  /**
   * 是否显示页脚
   */
  footerVisible: false,

  /**
   * 页脚内容
   */
  footerContent: 'Copyright © 2018-2026 JMC SSO. All Rights Reserved.',

  /**
   * 顶部菜单最大显示数量（超过后显示"更多"）
   */
  topMenuMaxItems: 8
}