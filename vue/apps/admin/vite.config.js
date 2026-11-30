import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
import { resolve } from 'path'

export default defineConfig({
  // 管理端部署在 /admin/ 子路径下（与路由 history base 保持一致）
  base: '/admin/',
  // 复用用户端的静态图片（景点/美食/文化封面等），避免管理端表格里出现 404
  publicDir: resolve(__dirname, '../web/public'),
  plugins: [vue()],
  resolve: {
    alias: {
      '@': resolve(__dirname, 'src')
    }
  },
  server: {
    port: 5174,
    open: true,
    proxy: {
      '/api': {
        target: 'http://localhost:8080',
        changeOrigin: true
      },
      '/files': {
        target: 'http://localhost:8080',
        changeOrigin: true
      }
    }
  },
  preview: {
    port: 5174
  }
})
