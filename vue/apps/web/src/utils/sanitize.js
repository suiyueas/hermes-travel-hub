// 统一从 shared-api 引入，避免 web / admin 两份实现不一致
export { escapeHtml, sanitizeHtml } from '@tourist/api/sanitize'
