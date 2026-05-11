import { defineConfig, loadEnv } from 'vite'
import path from 'path'
import createVitePlugins from './vite/plugins'

export default defineConfig(({ mode }) => {
  const env = loadEnv(mode, process.cwd())
  const isBuild = mode === 'production'

  return {
    base: '/',
    plugins: createVitePlugins(env, isBuild),
    resolve: {
      alias: {
        '@': path.resolve(__dirname, 'src'),
        '~': path.resolve(__dirname, './')
      },
      extensions: ['.mjs', '.js', '.ts', '.jsx', '.tsx', '.json', '.vue']
    },
    server: {
      port: 3000,
      host: true,
      open: true,
      proxy: {
        // SSO 统一登录接口
        '/sso': {
          target: 'http://127.0.0.1:8080',
          changeOrigin: true,
          // 确保 Cookie 正确传递
          cookieDomainRewrite: {
            '*': ''
          }
        },
        // CAS 协议接口
        '/cas': {
          target: 'http://127.0.0.1:8080',
          changeOrigin: true,
          cookieDomainRewrite: {
            '*': ''
          }
        },
        // OAuth2 协议接口
        '/oauth2': {
          target: 'http://127.0.0.1:8080',
          changeOrigin: true,
          cookieDomainRewrite: {
            '*': ''
          }
        },
        // 系统 API（验证码、用户信息等）
        '/system': {
          target: 'http://127.0.0.1:8080',
          changeOrigin: true,
          cookieDomainRewrite: {
            '*': ''
          }
        },
        // 通用 API 代理（带 rewrite）
        '/api': {
          target: 'http://127.0.0.1:8080',
          changeOrigin: true,
          rewrite: (p) => p.replace(/^\/api/, ''),
          cookieDomainRewrite: {
            '*': ''
          }
        }
      }
    },
    build: {
      outDir: 'dist',
      assetsDir: 'assets',
      sourcemap: false,
      chunkSizeWarningLimit: 2000,
      rollupOptions: {
        output: {
          chunkFileNames: 'static/js/[name]-[hash].js',
          entryFileNames: 'static/js/[name]-[hash].js',
          assetFileNames: 'static/[ext]/[name]-[hash].[ext]'
        }
      }
    }
  }
})