# 在 2 核 2G 阿里云服务器上接入随笔和留言

示例假设 Linux 使用 systemd，现有 Nginx 已为 `www.hytrix.top` 提供 HTTPS，MySQL 8.0.18+ 和 Java 17 或 21 与 Nginx 位于同一台主机。如果裸域名跳转到 www，请修改实际提供页面的 www 站点，不要把 API 配置放在跳转规则内。以下命令从上传目录执行，涉及系统文件的操作使用管理员权限。若宝塔等面板接管 Nginx，请在面板对应的站点和主配置里增加片段，使用该实例的校验、重载功能。

### 1. 在开发机上构建，保留现网版本

```sh
npm ci
npm run build
mvn -f backend/pom.xml package
```

把 `dist/`、`backend/target/journal.jar`、`backend/src/main/resources/schema.sql` 与 `deploy/` 按相同目录结构上传到站点目录以外的私有目录。服务器无需常驻 Node、Maven 或 Redis。先备份原站点文件、Nginx 配置、已有 JAR 和服务配置，记录当前站点的 `root` 路径。

1. 核对 `/usr/bin/java -version`，用 `ss -lnt` 确认 18081 端口可用。数据库和 API 只需监听本机，阿里云安全组不用对公网开放 3306 或 18081。
2. 若服务器已有业务，先看 `free -h` 与现有 MySQL 的内存占用。服务文件中 Java 堆为 32–128 MiB，整个 Java 服务的 [systemd 内存上限](https://www.freedesktop.org/software/systemd/man/latest/systemd.resource-control.html#MemoryMax=bytes) 为 320 MiB。应用最多 12 个 Tomcat 工作线程、3 个数据库连接。
3. 仅在专用的新 MySQL 实例上，可以先用 `innodb_buffer_pool_size=256M`、`max_connections=30` 做起点。实际总内存还包含线程、缓存等。已有共享数据库按实际峰值调整。上线后用 `systemctl status journal`、`free -h` 观察，给系统和 Nginx 留余量。

### 2. 初始化 MySQL

仅在数据库 `journal` 和账号 `'journal'@'127.0.0.1'` 都未使用时执行一次。已有同名库或账号时请先确认归属，沿用已有博客库或调整库名、账号和 `DB_URL`。应用启动时不自动建表。

```sh
mysql -u root -p < deploy/init.sql
```

记下输出的 [应用账号随机密码](https://dev.mysql.com/doc/refman/8.0/en/password-management.html#random-password-generation)。应用账号只能在本机执行所需读写，不能建表，也没有读取 `comments.email` 的 [列权限](https://dev.mysql.com/doc/refman/8.0/en/grant.html)。邮箱以明文保存在库内，联系留言者需由有权限的管理账号操作。避免在站点日志中记录请求体或 Authorization 头。

从旧版双表结构升级时备份现有数据，不要重新创建账号。用管理账号在已有库中运行 `backend/src/main/resources/schema.sql` 补齐缺失表，再按 `init.sql` 授予应用账号对 `site_background` 的 SELECT、INSERT 和 DELETE 权限，同时更新 Nginx 上传限制。

### 3. 启动后端

首次安装时创建无登录权限的系统账号，环境文件仅由 root 读取。请确认没有同名账号或服务。

```sh
useradd --system --user-group --no-create-home --shell /usr/sbin/nologin journal
install -d -m 755 /opt/journal
install -d -m 700 /etc/journal
install -m 600 deploy/journal.env.example /etc/journal/journal.env
openssl rand -hex 32
```

将随机的 64 位十六进制字符串作为作者密钥，保存到密码管理器。编辑 `/etc/journal/journal.env`，填写 `AUTHOR_KEY` 和上一步的 `DB_PASSWORD`。不要加 `VITE_` 前缀或把密钥写入前端。保持 `TRUST_LOCAL_PROXY=true` 的前提是仅同机可信 Nginx 代理访问后端。更换端口时同步修改所有 `proxy_pass`。

```sh
install -m 644 backend/target/journal.jar /opt/journal/journal.jar
install -m 644 deploy/journal.service /etc/systemd/system/journal.service
systemd-analyze verify /etc/systemd/system/journal.service
systemctl daemon-reload
systemctl enable --now journal
systemctl status journal
curl -i http://127.0.0.1:18081/api/essays
```

等服务启动后应返回 200 和 JSON。失败时检查 `journalctl -u journal -n 80 --no-pager`、数据库权限、端口与 JDK。后续更换密钥或 JAR 后执行 `systemctl restart journal`，无需再次创建账号或覆盖环境文件。

### 4. 向现有 Nginx 增加两处 include

```sh
install -d -m 755 /etc/nginx/journal
install -m 644 deploy/nginx-*.conf /etc/nginx/journal/
```

在主配置的 `http {}` 内、载入站点之前加入一行。整个 Nginx 实例只加一次。

```nginx
include /etc/nginx/journal/nginx-http.conf;
```

在提供静态页面的 HTTPS `server {}` 内加入下面一行，保留证书、静态目录、现有 `location /` 和 HTTP 跳转。已有 `/api/` 规则时先合并，避免重复定义。

```nginx
include /etc/nginx/journal/nginx-site.conf;
```

[代理配置](https://nginx.org/en/docs/http/ngx_http_proxy_module.html#proxy_set_header) 会保留路径中的 `/api/`，用 Nginx 识别的客户端地址覆盖 `X-Real-IP`。站点前面若还有 CDN、WAF 或负载均衡器，请先按服务商提供的地址范围和请求头设置 [可信来源](https://nginx.org/en/docs/http/ngx_http_realip_module.html)，避免把所有访客识别成同一 IP。外层缓存需排除 `/api/*`。

```sh
nginx -t && systemctl reload nginx
curl -i https://www.hytrix.top/api/essays
curl -i https://www.hytrix.top/api/comments
curl -i https://www.hytrix.top/api/admin/check
```

前两项应返回 200 和 JSON，未携带密钥的第三项应返回 401。然后把 `dist/` 内的文件发布到新的静态目录，沿用原部署方式切换版本。若在原目录增量更新，先上传资源，最后替换 `index.html`，保留旧资源以支持回滚。访问 `https://www.hytrix.top/#/essays/write` 验证解锁，检查手机端浏览、留言与随笔评论。

### 5. 限流和备份

- [Nginx 限流](https://nginx.org/en/docs/http/ngx_http_limit_req_module.html) 只作用于 API。按 IP 平均每秒 8 次、全站 30 次，允许短暂突发。评论 POST 单独限制每个 IP 每秒 1 次，评论请求体最多 16 KiB，全站背景上传最多 1 MiB，其他 API 最多 256 KiB。
- Spring Boot 对留言和随笔评论共享滑动窗口。每个 IP 每秒 1 次、每分钟 10 次，全站每秒 6 次、每分钟 90 次。在解析评论和写库前检查，提交格式错误也会占一次额度。超限返回 429，后端触发的 429 带 `Retry-After`。窗口在内存中，重启清零，适用于单实例。多人共用校园网出口时可能共享额度，限流也不能替代上游流量防护。
- 定期备份并在升级前额外备份。使用有备份权限的管理账号，在非公开目录运行。备份含邮箱，请加密保存到异机并定期试恢复。

```sh
umask 077
mkdir -p /var/backups/journal
mysqldump -u root -p --single-transaction --no-tablespaces journal > "/var/backups/journal/$(date +%Y%m%d-%H%M%S).sql"
```

**回滚**　先切回旧静态目录或恢复旧 `index.html` 和对应资源。首次接入时撤去新增的两处 include，执行 `nginx -t && systemctl reload nginx`，再用 `systemctl disable --now journal` 停用新服务。后续版本则换回备份的 JAR 和配置，执行 `systemctl daemon-reload && systemctl restart journal`。保留现有数据。需要恢复备份时，先导入独立空库验证，再决定如何处理备份后的新增留言和随笔。

### 生活碎片和私有 OSS

已有旧版数据库先备份，再从仓库根目录进入 MySQL 管理员客户端执行一次 `SOURCE deploy/upgrade-moments.sql`。全新安装只运行 init.sql。同步更新 nginx-http.conf、nginx-site.conf 和 JAR。

北京 ECS 绑定以云服务器 ECS 为信任主体的实例角色，附加 oss-policy.json 中的自定义策略。桶保持私有并开启阻止公共访问。服务通过同地域内网访问 OSS，在 journal.env 追加以下配置并重启 journal。

```ini
JOURNAL_OSS_REGION=cn-beijing
JOURNAL_OSS_BUCKET=kongbailiuting
JOURNAL_OSS_ROLE=LiutingOssRole
```

北京轻量应用服务器使用同样的地域和桶名，省略 JOURNAL_OSS_ROLE。创建专用 RAM 用户，仅授予 oss-policy.json 中的权限。通过服务器本机终端将该用户的 AccessKey ID 和 Secret 分两行写入 /etc/journal/oss.credentials，属主 root，权限 0600。不要放进仓库或前端。用 systemctl edit journal 加入以下配置，执行 systemctl daemon-reload 和 systemctl restart journal。轮换凭据后也要重启服务。

```ini
[Service]
LoadCredential=journal-oss:/etc/journal/oss.credentials
```

本地开发可仅设置 JOURNAL_LOCAL_PHOTOS 指向测试目录。使用 HTTPS 打开 /#/studio，以随笔作者密钥登录。一次最多选九张图，浏览器压缩后逐张上传。旧版静态碎片保留只读。新碎片支持评论、置顶和管理。图片由博客提供公开访问，知道链接的人可以访问。删除碎片会删除关联评论，已上传的图片仍保留，清理时在 OSS 控制台确认无引用后手动操作。
