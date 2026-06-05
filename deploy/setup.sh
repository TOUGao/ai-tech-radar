#!/bin/bash
# ============================================================
# AI Tech Radar — 阿里云轻量服务器一键部署脚本
# 
# 使用:
#   chmod +x setup.sh
#   sudo ./setup.sh
#
# 前置条件: 阿里云轻量服务器 (CentOS 7+ / Ubuntu 20.04+ / Alibaba Cloud Linux)
# ============================================================

set -e

RED='\033[0;31m'; GREEN='\033[0;32m'; YELLOW='\033[1;33m'; NC='\033[0m'
log()  { echo -e "${GREEN}[✓]${NC} $1"; }
warn() { echo -e "${YELLOW}[!]${NC} $1"; }
err()  { echo -e "${RED}[✗]${NC} $1"; exit 1; }

APP_DIR="/opt/ai-tech-radar"
NODE_VERSION="20"

echo "============================================"
echo "  AI Tech Radar — 服务器部署"
echo "============================================"
echo ""

# ── 1. 检测系统 ─────────────────────────────────────
if [ -f /etc/os-release ]; then
    . /etc/os-release
    OS=$ID
else
    err "无法检测操作系统"
fi
log "检测到系统: $OS"

# ── 2. 安装 Node.js 20 ──────────────────────────────
if command -v node &>/dev/null; then
    CURRENT_NODE=$(node -v | cut -d'v' -f2 | cut -d'.' -f1)
    if [ "$CURRENT_NODE" -ge "$NODE_VERSION" ]; then
        log "Node.js $(node -v) 已安装"
    else
        warn "Node.js 版本过低，安装 v${NODE_VERSION}..."
        install_node
    fi
else
    log "安装 Node.js ${NODE_VERSION}..."
    install_node
fi

install_node() {
    case $OS in
        centos|rhel|alinux|alibaba)
            curl -fsSL https://rpm.nodesource.com/setup_${NODE_VERSION}.x | sudo bash -
            yum install -y nodejs
            ;;
        ubuntu|debian)
            curl -fsSL https://deb.nodesource.com/setup_${NODE_VERSION}.x | sudo bash -
            apt-get install -y nodejs
            ;;
        *)
            err "不支持的系统: $OS"
            ;;
    esac
    log "Node.js $(node -v) 安装完成"
}

# ── 3. 安装 Nginx ───────────────────────────────────
if command -v nginx &>/dev/null; then
    log "Nginx 已安装"
else
    log "安装 Nginx..."
    case $OS in
        centos|rhel|alinux|alibaba) yum install -y nginx ;;
        ubuntu|debian) apt-get install -y nginx ;;
    esac
fi

# ── 4. 安装 PM2 ─────────────────────────────────────
if command -v pm2 &>/dev/null; then
    log "PM2 已安装"
else
    log "安装 PM2..."
    npm install -g pm2
fi

# ── 5. 创建目录结构 ─────────────────────────────────
log "创建项目目录..."
mkdir -p "$APP_DIR"
mkdir -p /var/log/techradar

# ── 6. 提示上传文件 ─────────────────────────────────
echo ""
echo -e "${YELLOW}============================================${NC}"
echo -e "${YELLOW}  请将以下目录上传到服务器:${NC}"
echo -e "${YELLOW}============================================${NC}"
echo ""
echo -e "  本地执行 (在 ai-tech-radar/ 目录下):"
echo ""
echo -e "  ${GREEN}scp -r backend frontend deploy root@你的服务器IP:/opt/ai-tech-radar/${NC}"
echo ""
echo -e "${YELLOW}  或者用阿里云控制台的「远程连接」→「文件管理」上传${NC}"
echo ""
read -p "  上传完成后按 Enter 继续... "

# ── 7. 确认文件存在 ─────────────────────────────────
if [ ! -f "$APP_DIR/backend/package.json" ]; then
    err "未找到 $APP_DIR/backend/package.json — 请先上传文件"
fi

# ── 8. 安装后端依赖 ─────────────────────────────────
log "安装后端依赖..."
cd "$APP_DIR/backend"
npm install --production

# ── 9. 构建前端 ─────────────────────────────────────
log "构建前端..."
cd "$APP_DIR/frontend"
npm install
npm run build
log "前端构建完成 → $APP_DIR/frontend/dist/"

# ── 10. 配置 Nginx ──────────────────────────────────
log "配置 Nginx..."
cp "$APP_DIR/deploy/nginx.conf" /etc/nginx/conf.d/techradar.conf

# 测试配置
if nginx -t 2>/dev/null; then
    log "Nginx 配置语法正确"
else
    err "Nginx 配置有误，请检查 /etc/nginx/conf.d/techradar.conf"
fi

# 启动/重载 Nginx
if systemctl is-active nginx &>/dev/null; then
    systemctl reload nginx
else
    systemctl enable nginx
    systemctl start nginx
fi
log "Nginx 已启动"

# ── 11. 启动后端 (PM2) ──────────────────────────────
log "启动后端服务..."
cd "$APP_DIR"
pm2 delete techradar-api 2>/dev/null || true
pm2 start deploy/ecosystem.config.cjs
pm2 save
pm2 startup systemd -u root --hp /root 2>/dev/null || true
log "后端已启动 (PM2)"

# ── 12. 防火墙 ──────────────────────────────────────
log "配置防火墙..."
if command -v firewall-cmd &>/dev/null; then
    firewall-cmd --add-service=http --permanent 2>/dev/null || true
    firewall-cmd --reload 2>/dev/null || true
elif command -v ufw &>/dev/null; then
    ufw allow 80/tcp 2>/dev/null || true
fi
log "已开放 80 端口"

# ── 13. 验证 ────────────────────────────────────────
sleep 2
echo ""
echo -e "${GREEN}============================================${NC}"
echo -e "${GREEN}  部署完成！${NC}"
echo -e "${GREEN}============================================${NC}"
echo ""

# 健康检查
if curl -s http://localhost:80/api/v1/health | grep -q OK; then
    log "后端 API 正常"
else
    warn "后端 API 似乎未响应，请检查: pm2 logs techradar-api"
fi

if curl -s -o /dev/null -w "%{http_code}" http://localhost:80/ | grep -q 200; then
    log "前端页面正常"
else
    warn "前端页面未响应"
fi

echo ""
echo -e "  访问地址: ${GREEN}http://$(curl -s ifconfig.me 2>/dev/null || echo '你的服务器IP')${NC}"
echo ""
echo -e "  管理命令:"
echo -e "    pm2 status              — 查看进程状态"
echo -e "    pm2 logs techradar-api  — 查看日志"
echo -e "    pm2 restart all         — 重启服务"
echo ""
