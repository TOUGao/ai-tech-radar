// PM2 Ecosystem — 生产进程管理
// 使用: pm2 start ecosystem.config.cjs

module.exports = {
  apps: [
    {
      name: 'techradar-api',
      cwd: '/opt/ai-tech-radar/backend',
      script: 'src/server.js',
      interpreter: 'node',
      env: {
        NODE_ENV: 'production',
        PORT: 8080,
        // AI 处理 (可选 — 不设则跳过)
        LLM_API_KEY: '',
        LLM_BASE_URL: 'https://api.deepseek.com/v1',
        LLM_MODEL: 'deepseek-chat',
        MAX_AI_BATCH: 5,
      },
      // 自动重启
      autorestart: true,
      max_restarts: 10,
      restart_delay: 3000,
      // 日志
      error_file: '/var/log/techradar/api-error.log',
      out_file: '/var/log/techradar/api-out.log',
      log_date_format: 'YYYY-MM-DD HH:mm:ss',
      // 资源限制
      max_memory_restart: '500M',
    },
  ],
}
