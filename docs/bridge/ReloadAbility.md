# ReloadAbility

Reloads the current page in any `LampsWebView`, including game and embedded WebViews.

## Method

`lamps.common.reload`

No parameters.

Success callback:

```JSON
{
  "code": 0,
  "msg": "",
  "data": {}
}
```

This calls `WebView.reload()` on the current WebView URL.
