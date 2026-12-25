# 空白流汀

Vue 3 + Vite 保留了天津、盘锦的实拍封面。拖动太阳切换昼夜，右下角切换画面，左下角控制音乐。生活碎片、作品集和个人介绍随前端一起发布。随笔、评论和留言由 Spring Boot 4 + JDBC 写入 MySQL 8。

| 入口 | 使用方式 |
| --- | --- |
| `/#/essays` | 按发布时间倒序读随笔，点开正文即可评论 |
| `/#/essays/write` | 输入作者密钥后发布纯文本随笔。解锁后在详情页编辑或删除文章，在评论区或留言板删除留言 |
| `/#/#guestbook` | 自定义昵称并填写邮箱后即可留言。往期精选和旧 GitHub 讨论区入口保留 |

作者密钥只在当前页面内存中保存，刷新或退出作者模式后需要重新输入。草稿保存在当前浏览器，发布成功后清除。删除随笔会一并删除该篇评论。邮箱仅校验格式，未经验证，保存在数据库中，不随公开接口返回。

## 背景与导航

桌面点击顶部的图片图标，手机从菜单选择「更换背景」。可以预览 JPG、PNG、WebP 或 AVIF，调节模糊和亮度。保留首页城市封面与内页页头的原插画。首页滑动时，导航下划线跟随正在阅读的内容。

- 「保存到本机」仅写入当前浏览器的 IndexedDB，不上传。选择「跟随全站」或「恢复默认」后保存即可清除个人覆盖。
- 「博主 · 全站背景」用作者密钥解锁，确认发布后全站可见。图片在浏览器中转为长边最多 2048 像素、最多 1 MiB 的 JPEG，保存在 MySQL 的 `site_background` 单行表。服务内存只缓存当前版本，浏览器可通过 ETag 复用图片。恢复全站默认会使用 `public/images/sea-glass.webp`。

## 本地开发

使用 Node.js 20.19+ 或 22.12+、JDK 17 或 21、Maven 3.9 和 MySQL 8.0.18+。从仓库根目录操作。已有测试库时先核对库名，下面的初始化脚本只用于新库。运行单元和接口测试无需安装 MySQL，测试使用隔离的 H2。

```powershell
mvn -f backend/pom.xml test
mysql -u root -p -e "source deploy/init.sql"
```

保存 MySQL 显示的应用账号随机密码。在 PowerShell 7 的第一个窗口启动后端，密钥输入一串自己保存的随机十六进制字符，至少 32 位。缺失或过短会禁用作者接口。开发时保持 `TRUST_LOCAL_PROXY=false`。

```powershell
$env:DB_PASSWORD = Read-Host 'journal 账号密码' -MaskInput
$env:AUTHOR_KEY = Read-Host '本地作者密钥' -MaskInput
mvn -f backend/pom.xml spring-boot:run
```

第二个窗口启动前端。

```powershell
npm ci
npm run dev
```

浏览器打开 `http://localhost:5173/`。Vite 会将 `/api` 代理到 `http://127.0.0.1:8080`。端口冲突时请同步修改后端的 `PORT` 和 `vite.config.js` 中的代理目标。

## 发布

[阿里云 2 核 2G 部署与回滚](deploy/README.md) 说明如何复用现有 HTTPS 站点，配置数据库、systemd、Nginx 反向代理和限流。

- `npm run build` 输出站点根目录版本到 `dist/`，采用 Hash 路由。
- `mvn -f backend/pom.xml package` 输出 `backend/target/journal.jar`。
- GitHub Actions 由 Vite 检测 `GITHUB_ACTIONS`，以 `/kongbailiuting/` 为资源前缀 向 GitHub Pages 发布静态页面。Pages 无法运行 Spring Boot，随笔和留言需要访问已接入同域 `/api` 的站点。已配置 blog-sync 的服务器从 gh-pages 同步静态文件。后端 JAR、数据库和 Nginx 配置仍需单独部署。

## 内容维护

- `src/data/moments.json` 保存动态。`id` 必须唯一，`date` 使用 `YYYY-MM-DD`。动态页支持文字、地点、日期搜索和月份筛选。
- `src/data/gallery.json` 保存作品与画面收藏。请在标题或描述中保留原作者署名。
- `src/data/guestbook.json` 保存静态精选留言。历史 GitHub 留言没有自动导入 MySQL。
- `src/data/contact.js` 配置收件邮箱和邮件主题。`src/views/HomeView.vue` 包含个人介绍、社交链接及点击后加载的 B 站视频。
- `public/images/avatar.jpg` 是个人头像。`src/assets/previews/` 保存与 B 站文件名对应的本地 WebP 预览，大图使用原链接。
- `src/components/JournalCover.vue` 负责动态封面，换照片时同步更新 `src/data/skyline.js` 中的裁切路径。`public/type/` 包含 Noto Serif CJK SC Black 的四字子集与 SIL OFL 许可。
- `src/style.css` 和 `src/journal.css` 管理主题与响应式布局。`src/composables/useMusic.js` 配置播放列表。添加的本地音乐仅在当前会话有效，点赞和口袋收藏保存在本机。
