# 被拒了怎么办：对号入座 + 申诉写法

## 拒审信里的条款号 → 去查什么

| 条款 | 常见原因 | 对应规则 / 去哪看 |
|---|---|---|
| 2.1 App Completeness | 闪退、功能打不开、连着开发地址、缺演示账号、占位内容 | NET-01、PRM-01、BG-02、BLD-03、BLD-04、ACC-03；让用户在真机上走一遍 |
| 2.1 Information Needed | 审核员要更多说明（后台模式、AI、硬件） | 写审核备注回复，不一定要改代码 |
| 2.2 Beta Testing | 界面写着测试版 | BLD-05 |
| 2.3.x Accurate Metadata | 截图和实际不符、文案夸大、提到其他平台、名称里写价格 | META-02、META-03、META-05；人工清单第 5 条 |
| 2.5.1 Software Requirements | 私有接口、UIWebView | BLD-01、BLD-02 |
| 2.5.4 Background | 声明了没在用的后台模式 | BG-01 |
| 3.1.1 In-App Purchase | 数字内容没走内购、缺恢复购买、引导去网页买 | PAY-01、PAY-04、PAY-05 |
| 3.1.2 Subscriptions | 订阅页缺条款链接、续订说明、价格不清楚 | PAY-02、PAY-03 |
| 4.2 Minimum Functionality | 功能太少、像网页套壳 | 扫描查不出；回复里讲清楚原生功能和使用场景，必要时加功能 |
| 4.3 Spam | 模板换皮、和已有 App 太像、同一功能拆成多个 App | 扫描查不出；只能实质性改动后再提交 |
| 4.8 Login Services | 有第三方登录没有 Apple 登录 | ACC-01 |
| 5.1.1 Data Collection | 权限说明不清、强制登录、没有注销 | PRM-01～04、ACC-02；人工清单第 3 条 |
| 5.1.1(v) Account Deletion | 没有 App 内注销 | ACC-02 |
| 5.1.2 Data Use and Sharing | 追踪没授权、数据发给第三方 AI 没告知 | PRV-05、AI-01 |
| 1.2 User-Generated Content | 没有举报、屏蔽、过滤 | AI-02 |
| ITMS-91053（上传邮件） | 隐私清单缺失或漏项 | PRV-01～03 |
| ITMS-90809 | UIWebView | BLD-01 |
| ITMS-90474 | iPad 方向 | CFG-03 |
| ITMS-90717 | 图标透明 | CFG-04 |

## 申诉 / 回复写法

原则：平和、具体、只写事实。一段对应一个条款：改了什么、在哪个构建；或者功能在哪、怎么走到。

英文模板（发给苹果），下面附中文对照给用户看：

```
Hello App Review Team,

Thank you for your feedback on build <版本号> (<构建号>).

Guideline 5.1.1 – Account Deletion
We have added an in-app account deletion option in build <新构建号>. To find it: open the app, tap "Me" > "Settings" > "Delete Account". Deleting the account removes the user's profile and all associated data from our servers.

Guideline 3.1.1 – Restore Purchases
The "Restore Purchases" button is located at the bottom of the subscription screen (tap "Pro" on the home screen). We have also added it to "Settings" in build <新构建号>.

Please let us know if you need any further information.

Best regards,
<开发者名字>
```

如果是审核员看错了，只写「功能在哪、怎么走到」，附上截图或屏幕录像，不要写「你们看错了」。

## 不要做的事

- 不争辩、不甩锅、不情绪化。
- 不承诺「下个版本再改」。
- 不写代码里没有的功能。
- 不在回复里放账号密码：演示账号填在 App Store Connect 的「App 审核信息」里。
- 同一个问题被拒两次以上，可以在回复里申请电话沟通，或者走 App Review Board 申诉。
