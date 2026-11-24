/// <reference types="vite/client" />

declare module '*.vue' {
  import type { DefineComponent } from 'vue'
  const component: DefineComponent<{}, {}, any>
  export default component
}

interface ImportMetaEnv {
  /** 开发环境访问用户端（web）的地址，生产环境默认同源 '/' */
  readonly VITE_WEB_URL: string
}

interface ImportMeta {
  readonly env: ImportMetaEnv
}
