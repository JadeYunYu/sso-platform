import vue from '@vitejs/plugin-vue'
import autoImport from 'unplugin-auto-import/vite'
import setupExtend from 'unplugin-vue-setup-extend-plus/vite'
import createSvgIcon from './svg-icon'
import createCompression from './compression'

export default function createVitePlugins(viteEnv, isBuild = false) {
  const vitePlugins = [vue()]
  vitePlugins.push(autoImport({
    imports: ['vue', 'vue-router', 'pinia'],
    dts: false
  }))
  vitePlugins.push(setupExtend())
  vitePlugins.push(createSvgIcon(isBuild))
  isBuild && vitePlugins.push(...createCompression(viteEnv))
  return vitePlugins
}