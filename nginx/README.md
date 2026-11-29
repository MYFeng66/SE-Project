# nginx 反向代理（单服务器）

## 一、它做什么

```
浏览器
  │  http://127.0.0.1/login.html
  ├──────────────────────────────> nginx:80 ──> 本地静态文件（html/css/js）
  │  http://127.0.0.1/api/auth/login
  └──────────────────────────────> nginx:80 ──> Spring Boot 127.0.0.1:8080
```

- 只做两件事：托管前端静态页面 + 把 `/api/*` 转给后端
- 单实例部署：`upstream` 里只有一个后端地址，不做负载均衡
- 前后端同源（都走 80 端口），所以**后端不需要配 CORS**

## 二、两种装法挑一种

| | Windows 原生（推荐） | Docker 容器 |
|---|---|---|
| 有没有 exe | 有，`D:\DevTools\nginx\nginx.exe` | 没有，二进制在镜像里 |
| 启动 | `start nginx` / 双击 nginx.exe | `docker-compose up -d` |
| 配置位置 | `D:\DevTools\nginx\conf\nginx.conf` | `nginx/conf.d/resale.conf` |
| 资源占用 | 几 MB | 多一层容器 |
| 对应文件 | `nginx/windows/` | `nginx/nginx.conf` + `conf.d/` + `compose.yaml` |

两套配置**不要同时开**，都监听 80 会冲突。

## 三、Windows 原生版（当前已装好并运行）

安装位置：`D:\DevTools\nginx`（从 nginx.org 下的 1.28.3 稳定版）

```
D:\DevTools\nginx\
├── nginx.exe          主程序
├── conf\nginx.conf    配置（已替换成本项目配置）
├── logs\              日志（resale-access.log / resale-error.log）
├── html\              默认页，本项目不用
└── temp\
```

配置文件来源：`nginx\windows\nginx.conf`，改完记得复制回去或直接编辑安装目录那份。

### 常用命令

```powershell
cd D:\DevTools\nginx

nginx -t              # 检查配置语法
start nginx           # 启动（也可以直接双击 nginx.exe）
nginx -s reload       # 改完配置后热加载
nginx -s quit         # 优雅停止
taskkill /f /im nginx.exe   # 强制停止
```

或者用仓库里的脚本：

```powershell
cd D:\Study\Projects\SEProject\nginx\windows
.\start.ps1    # 先 nginx -t，再启动/重载
.\stop.ps1     # nginx -s quit，残留进程强制结束
```

### 生效的配置

| 项 | 值 |
|---|---|
| 监听 | 80 |
| 前端目录 | `D:/Study/Projects/SEProject/ResalePlatform/src/main/resources/static` |
| 接口转发 | `/api/*` -> `127.0.0.1:8080` |
| 上传上限 | 10m，`/api/upload/` 为 20m |
| 静态缓存 | css/js/图片 7 天，html 不缓存 |

## 四、Docker 版（备选）

```powershell
cd D:\Study\Projects\SEProject\nginx
docker-compose up -d          # 本机没有 docker compose 插件，用独立版
docker exec resale-nginx nginx -t
docker logs -f resale-nginx
docker-compose down
```

Docker 版里后端地址写的是 `host.docker.internal:8080`（容器访问宿主机）；
原生版写的是 `127.0.0.1:8080`。换装法时注意这行差别。

## 五、启动后端

```powershell
cd D:\Study\Projects\SEProject\ResalePlatform
mvn spring-boot:run
```

后端默认 8080。注意 8080 之前被 `nacos` 容器占着，已确认现在空闲；如果又冲突：

```powershell
docker stop nacos
docker update --restart=no nacos
```

## 六、验证

| 请求 | 预期 |
|---|---|
| `http://127.0.0.1/login.html` | 200，登录页 |
| `http://127.0.0.1/` | 200，落到 login.html |
| `http://127.0.0.1/admin.html` | 200，管理后台 |
| `http://127.0.0.1/nginx-health` | 200 `ok` |
| `http://127.0.0.1/.git/config` | 403（隐藏文件拦截）|
| `http://127.0.0.1/api/auth/me` 后端未启动 | 502 + 中文提示页 |
| `http://127.0.0.1/api/auth/me` 后端已启动 | 后端真实响应 |

## 七、常见改动

| 想改什么 | 原生版改哪 | Docker 版改哪 |
|---|---|---|
| 后端端口 8080 -> 8081 | `conf/nginx.conf` 的 `upstream` | `conf.d/resale.conf` 的 `upstream` |
| 换前端目录 | `conf/nginx.conf` 的 `root` | `compose.yaml` 的挂载路径 |
| 上传大小 | `client_max_body_size` | 同 |
| 监听端口 80 -> 8000 | `listen 80;` | `compose.yaml` 的 `"80:80"` |

## 八、Windows 原生版的注意事项

| 项 | 说明 |
|---|---|
| 没注册成服务 | 关机就退出，重启电脑要手动再启一次 |
| 开机自启 | 需要的话把 `start.ps1` 放进任务计划程序 |
| 端口 80 权限 | 通常无需管理员；若报绑定失败，用管理员身份运行一次 |
| 进程数 | 任务管理器会看到 2 个 nginx.exe（master + worker），正常 |
| 配置文件编码 | 必须 UTF-8，中文路径/注释不要用 GBK 保存 |

## 九、以后要加的（现在没做）

| 项 | 时机 |
|---|---|
| HTTPS + 证书 | 有域名之后 |
| `limit_req` 限流 | 压测 REQ-031 时 |
| 多后端 upstream | 真要多实例才需要 |
| 前端 `api.js` 替换 `mock.js` | 接后端时 |
