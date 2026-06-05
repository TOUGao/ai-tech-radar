# 🚀 阿里云轻量服务器部署指南

## 前提条件

- 阿里云轻量应用服务器（已领取免费试用）
- 系统：Alibaba Cloud Linux / CentOS 7+ / Ubuntu 20.04+

---

## 📦 方式一：一键脚本（推荐）

### 1. 上传项目文件

在**本地** `ai-tech-radar/` 目录下执行：

```bash
# 替换 你的服务器IP 为阿里云控制台显示的「公网IP」
scp -r backend frontend deploy root@你的服务器IP:/opt/ai-tech-radar/
```

> 💡 也可以在阿里云控制台 → 远程连接 → 文件管理 → 上传整个 `ai-tech-radar/` 目录

### 2. 执行部署脚本

SSH 登录服务器后：

```bash
ssh root@你的服务器IP

cd /opt/ai-tech-radar
chmod +x deploy/setup.sh
sudo ./deploy/setup.sh
```

脚本会自动完成：
- ✅ 安装 Node.js 20
- ✅ 安装 Nginx + PM2
- ✅ 构建前端 (Vue → 静态文件)
- ✅ 配置 Nginx 反向代理
- ✅ 启动后端 (PM2 守护)
- ✅ 开放 80 端口防火墙

### 3. 完成！

浏览器访问 `http://你的服务器IP` 即可看到系统。

---

## 🔧 方式二：手动部署

### Step 1 — 服务器环境

```bash
# 安装 Node.js 20
curl -fsSL https://rpm.nodesource.com/setup_20.x | sudo bash -
yum install -y nodejs nginx

# 安装 PM2
npm install -g pm2
```

### Step 2 — 上传 + 安装依赖

```bash
# 创建目录
mkdir -p /opt/ai-tech-radar

# 上传文件 (本地执行)
scp -r backend frontend deploy root@服务器IP:/opt/ai-tech-radar/

# 安装后端依赖
cd /opt/ai-tech-radar/backend
npm install --production

# 构建前端
cd /opt/ai-tech-radar/frontend
npm install
npm run build
```

### Step 3 — Nginx

```bash
cp /opt/ai-tech-radar/deploy/nginx.conf /etc/nginx/conf.d/techradar.conf
nginx -t                    # 测试配置
systemctl enable nginx
systemctl start nginx
```

### Step 4 — 启动后端

```bash
cd /opt/ai-tech-radar
pm2 start deploy/ecosystem.config.cjs
pm2 save
pm2 startup
```

### Step 5 — 防火墙

```bash
# 阿里云轻量服务器 → 控制台 → 防火墙 → 添加规则
# 协议: TCP   端口: 80   授权: 0.0.0.0/0
```

---

## 🛠️ 日常运维

```bash
# 查看状态
pm2 status

# 查看日志
pm2 logs techradar-api

# 重启
pm2 restart all

# 更新代码后
cd /opt/ai-tech-radar
git pull                                    # 或用 scp 重新上传
cd frontend && npm run build                # 重新构建前端
pm2 restart techradar-api                   # 重启后端
nginx -s reload                             # 重载 Nginx
```

---

## 🤖 AI 处理（可选）

编辑 PM2 配置中的 API Key：

```bash
# 编辑 /opt/ai-tech-radar/deploy/ecosystem.config.cjs
# 填入你的 LLM API Key 后重启
pm2 restart techradar-api
```

支持的 LLM 服务商：

| 服务 | LLM_BASE_URL | LLM_MODEL |
|---|---|---|
| DeepSeek | `https://api.deepseek.com/v1` | `deepseek-chat` |
| Kimi (月之暗面) | `https://api.moonshot.cn/v1` | `moonshot-v1-8k` |
| OpenAI | `https://api.openai.com/v1` | `gpt-4o-mini` |

---

## 📊 端口与安全

| 端口 | 用途 | 是否暴露 |
|---|---|---|
| 80 | Nginx (前端 + API) | ✅ 公网 |
| 8080 | Node.js 后端 | ❌ 仅 localhost |

后端只监听 `127.0.0.1:8080`（或通过防火墙限制），外部只能通过 Nginx 的 80 端口访问 API。

---

## 🔒 安全加固建议

```bash
# 1. 创建非 root 用户运行
useradd -m -s /bin/bash techradar
chown -R techradar:techradar /opt/ai-tech-radar

# 2. 更新 PM2 配置中的用户
# ecosystem.config.cjs 中 user: 'techradar'

# 3. 阿里云控制台 → 防火墙 → 仅开放 80/443 端口
```
