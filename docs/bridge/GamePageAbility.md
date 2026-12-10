# GamePageAbility

## Method

`lamps.game.open`

打开游戏页。H5 调用后由原生创建游戏 WebView 容器并加载指定 URL，通过页面跳转展示。

### 入参 `data`

| 字段 | 类型 | 必填 | 说明 |
|---|---|---|---|
| `url` | string | 是 | 游戏页地址，须为完整 `http(s)` URL |

```JSON
{
  "url": "https://game.example.com/play"
}
```

## 返回值

通过 invoke 回调（`callbackSig`）返回。

成功：

```JSON
{
  "msg": "success"
}
```

失败：

```JSON
{
  "msg": "url 无效，须为完整 http(s) URL"
}
```

## 操作栏

游戏页容器的操作栏默认隐藏。H5 可通过 `lamps.game.actionBar` 控制显隐：

```JSON
{
  "visible": true
}
```

将 `visible` 设为 `false` 即隐藏。参数缺失或不是布尔值时返回 code 801；非游戏页容器调用也返回 code 801。成功时返回格式与其他通用 ability 一致。
