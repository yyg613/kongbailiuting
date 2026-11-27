# 背景音乐目录

以下三首录音可按各自的署名许可随仓库分发。文件仅重命名，音频内容未修改。

| 本地文件 | 曲目和来源 | 作者 | 许可 |
| --- | --- | --- | --- |
| `carefree.mp3` | [Carefree](https://incompetech.com/music/royalty-free/index.html?isrc=USUAN1400037) | Kevin MacLeod（incompetech.com） | [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/) |
| `porch-swing-days-slower.mp3` | [Porch Swing Days - slower](https://incompetech.com/music/royalty-free/index.html?isrc=USUAN1100715) | Kevin MacLeod（incompetech.com） | [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/) |
| `house-in-a-forest.ogg` | [House In a Forest Loop](https://opengameart.org/content/loop-house-in-a-forest) · [文件来源](https://github.com/godotengine/godot-demo-projects/tree/master/2d/dodge_the_creeps/art) | © 2012 HorrorPen | [CC BY 3.0](https://creativecommons.org/licenses/by/3.0/) |

在此目录放置 MP3 格式的音乐文件，然后在 `src/composables/useMusic.js` 中的 `playlist` 数组添加对应的音乐信息。

## 添加音乐步骤

1. 将 MP3 文件放入此目录
2. 编辑 `src/composables/useMusic.js`
3. 在 `playlist` 数组中添加音乐信息：

```javascript
{
  id: 5,  // 唯一ID
  title: '歌曲名称',
  artist: '艺术家',
  src: import.meta.env.BASE_URL + 'music/your-song.mp3',
  cover: null  // 可选：封面图片路径
}
```

## 支持的格式

- MP3（推荐，兼容性最好）
- WAV
- OGG
- AAC

## 注意事项

- 音乐文件会被打包到构建输出中
- 建议控制文件大小，避免影响加载速度
- 用户也可以通过播放器界面添加本地音乐文件
