#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""过审体检（app-review-check）：App Store / Google Play 提审前自查。

只读、离线、只用 Python 标准库：不改任何文件，不联网。

用法：
  python3 review_check.py [项目目录]             中文报告
  python3 review_check.py . --json               机器可读结果
  python3 review_check.py . --strict             高危也算拦下（退出码 2）
  python3 review_check.py . --meta 目录或文件     同时检查商店文案（fastlane 目录或 JSON）
  python3 review_check.py . --region cn|global   中国区检查：默认自动判断
  python3 review_check.py --rules                列出全部规则

退出码：0 = 没有必拒，2 = 拦下（有必拒；--strict 时高危也算），1 = 用法或运行错误。

确认是误报时：
  - 同一行或上一行写注释：   // review-check: ignore PRM-02
  - 项目根目录 .review-check.json：
      {"ignore": ["CFG-03"], "ignore_paths": ["Demo/"], "region": "cn",
       "done": {"CN-01": "已用备案大模型并完成登记"}}

判断思路：先列出 App「用了什么」（能力、SDK、后台模式、登录、付费、AI……），
再去配置、隐私清单和代码里找「该有的凭证」（用途说明、理由码、恢复购买、注销账号……），
缺了就报，并给出文件和行号、苹果条款、后果和修法。
"""
import json
import os
import plistlib
import re
import sys
import time
from bisect import bisect_right

VERSION = '1.0.0'

LEVELS = ('必拒', '高危', '卡点', '提醒')
LEVEL_EN = {'必拒': 'reject', '高危': 'high', '卡点': 'blocker', '提醒': 'notice'}
RANK = {lv: i for i, lv in enumerate(LEVELS)}

MAX_BYTES = 600_000
MAX_HITS = 30
SHOW_PER_RULE = 6

# Google Play 每年 8 月底把 targetSdk 要求 +1：2024→34，2025→35，2026→36。以 Play 后台提示为准。
PLAY_MIN_TARGET = 36

# ------------------------------------------------------------------ 规则表
# id: (级别, 条款, 标题, 后果, 怎么修)。标题和后果里的 {x} 由发现时填入。
RULES = {
    'PRV-01': ('必拒', 'Apple 5.1.1 / ITMS-91053', '用了「要写明理由」的系统接口（{x}），但项目里没有隐私清单',
               '上传到 App Store Connect 就会被退回（ITMS-91053），进不了审核。',
               '新建 PrivacyInfo.xcprivacy 并加进 App 的编译目标，把用到的每类接口和理由码写进去（模板见 fixes.md）。'),
    'PRV-02': ('必拒', 'Apple 5.1.1 / ITMS-91053', '隐私清单漏写了正在用的一类接口：{x}',
               '漏写的类别同样会让上传被退回。',
               '在 NSPrivacyAccessedAPITypes 里补上这一类，并至少填一个理由码。'),
    'PRV-03': ('高危', 'ITMS-91053', '隐私清单里的理由码不对：{x}',
               '理由码写错或留空等于没写，上传同样会被退回。',
               '换成这一类下苹果列出的理由码（对照表见 fixes.md）。'),
    'PRV-04': ('提醒', 'Apple 5.1.1', '通过第三方库间接用到了要写明理由的接口：{x}',
               '库自带隐私清单就没事；库版本太老时会算到你头上。',
               '把这个库升级到 2024 年 5 月以后的版本；拿不准就在自己的隐私清单里也写上。'),
    'PRV-05': ('高危', 'Apple 5.1.2', '接了广告或追踪 SDK，但追踪授权没做全：缺{x}',
               '审核会按 5.1.2 拒：没征得同意就追踪用户。',
               '加 NSUserTrackingUsageDescription，并在 SDK 读取广告标识前调用 ATTrackingManager.requestTrackingAuthorization；不需要追踪就去掉这个 SDK。'),
    'PRM-01': ('必拒', 'Apple 5.1.1 / 2.1', '用了{x}，但没写用途说明',
               '{crash}',
               '在 Info.plist 加 {key}，写一句具体的话：在哪个功能里、用来做什么（例句见 fixes.md）。'),
    'PRM-02': ('高危', 'Apple 5.1.1', '权限用途说明是空的、占位文字或太短：{x}',
               '审核员看不出为什么要这个权限，这是很常见的拒审理由。',
               '改成完整的一句话，说清楚在哪个功能里、用来做什么。'),
    'PRM-03': ('提醒', 'Apple 5.1.1', '权限用途说明太笼统：{x}',
               '只说「需要访问」没说用来干什么，审核常要求补充。',
               '补上用途，比如「用于识别你说的单词，帮你练发音」。'),
    'PRM-04': ('提醒', 'Apple 5.1.1', 'App 是中文的，但权限用途说明只有英文',
               '中文用户和中国区审核员看到英文弹窗，容易被认为说明不清。',
               '加 zh-Hans.lproj/InfoPlist.strings（或 InfoPlist.xcstrings）写上中文说明。'),
    'BG-01': ('高危', 'Apple 2.5.4', '声明了后台模式「{x}」，但代码里看不出在用',
              '后台模式只能给真正需要的功能用，审核会要求说明，说不清就拒。',
              '没用就从 UIBackgroundModes 里删掉；确实在用，就在审核备注里写清楚是哪个功能、怎么触发。'),
    'BG-02': ('必拒', 'Apple 2.1', '后台任务标识没有登记在 Info.plist 里：{x}',
              '注册后台任务时 App 会直接闪退。',
              '把这个标识加进 Info.plist 的 BGTaskSchedulerPermittedIdentifiers。'),
    'ACC-01': ('必拒', 'Apple 4.8', '有第三方登录（{x}），但没有「通过 Apple 登录」',
               '审核按 4.8 拒。',
               '在同一个登录页加「通过 Apple 登录」。只用自己的账号体系、手机号或邮箱登录不算第三方登录。'),
    'ACC-02': ('必拒', 'Apple 5.1.1(v)', '能注册账号，但 App 里没有注销账号',
               '审核按 5.1.1(v) 拒：能注册就必须能在 App 内删除账号。',
               '在设置页加「注销账号」，真正删除账号和数据，不能只是退出登录。'),
    'ACC-03': ('提醒', 'Apple 2.1', '有登录功能：审核需要演示账号',
               '审核员登不进去就会按 2.1 拒（信息不全）。',
               '在 App Store Connect →「App 审核信息」里填演示账号，并写清登录后怎么走到各个功能。'),
    'PAY-01': ('必拒', 'Apple 3.1.1', '有内购，但没有「恢复购买」',
               '审核按 3.1.1 拒。',
               '在付费页或设置页放一个看得见的「恢复购买」按钮，调用 AppStore.sync()（StoreKit 2）或所用 SDK 的 restore 方法。'),
    'PAY-02': ('高危', 'Apple 3.1.2', '订阅页没有{x}链接',
               '审核按 3.1.2 拒：订阅前必须能看到服务条款和隐私政策。',
               '在付费页上直接放两个链接：服务条款（可以用苹果标准 EULA）和隐私政策。'),
    'PAY-03': ('高危', 'Apple 3.1.2', '订阅页没写自动续订说明',
               '用户付款前必须看清价格、周期和自动续订规则，缺了会按 3.1.2 拒。',
               '在购买按钮附近写清：价格、周期、到期自动续订、怎么取消。'),
    'PAY-04': ('高危', 'Apple 3.1.1', '接了外部支付（{x}），但没有苹果内购',
               '卖会员、虚拟币这类数字内容必须走苹果内购，否则按 3.1.1 拒。',
               '数字内容改走内购；卖实物或线下服务可以用外部支付，确认后忽略这条。'),
    'PAY-05': ('提醒', 'Apple 3.1.1 / 3.1.3', 'App 里引导用户去网页购买',
               '除美国区等少数例外，引导到外部购买会被拒。',
               '删掉这类文案和链接，或只在允许的地区显示。'),
    'AI-01': ('高危', 'Apple 5.1.1(i) / 5.1.2(i)', '把用户内容发给第三方 AI，但没告知用户',
              '审核指南明确要求：数据发给第三方 AI 之前，要说清发给谁并取得用户同意。',
              '第一次用 AI 功能前弹窗说明发给哪家 AI、发什么，用户同意后再发；隐私政策里也写上。'),
    'AI-02': ('提醒', 'Apple 1.2', 'AI 或用户发布的内容没有举报、屏蔽入口',
              '有用户发布内容的 App 必须能举报和屏蔽；AI 聊天类审核也常追问怎么处理不良内容。',
              '在内容旁加「举报」；有用户之间互动的，再加「屏蔽用户」，并说明会过滤不良内容。'),
    'NET-01': ('必拒', 'Apple 2.1', '正式代码里写死了开发环境地址',
               '审核员的手机连不上你电脑上的服务，功能打不开，按 2.1 拒。',
               '换成线上地址；开发地址放进 #if DEBUG / __DEV__ 里。'),
    'NET-02': ('高危', 'Apple 2.5 / ATS', '全局关闭了 HTTPS 保护（NSAllowsArbitraryLoads）',
               '审核会要求说明理由，说不清会被拒。',
               '删掉 NSAllowsArbitraryLoads，只给确实需要 http 的域名加 NSExceptionDomains。'),
    'NET-03': ('提醒', 'ATS', '代码里有 http:// 明文地址：{x}',
               '系统默认会拦截明文请求，相关功能在审核机上可能打不开。',
               '改成 https://。'),
    'NET-04': ('高危', '安全', '把线上密钥直接写进了 App 代码',
               '不一定被拒，但 App 一上线密钥就等于公开，可能被盗刷。',
               '先到服务商后台作废这个密钥，再把调用挪到自己的服务器上。只从代码里删掉没有用。'),
    'BLD-01': ('必拒', 'ITMS-90809', '还在用已淘汰的 UIWebView',
               '上传会被直接退回。',
               '换成 WKWebView，并升级还在用它的第三方库。'),
    'BLD-02': ('高危', 'Apple 2.5.1', '调用了苹果私有接口',
               '审核按 2.5.1 拒，严重的会被下架。',
               '换成公开接口。'),
    'BLD-03': ('高危', 'Apple 2.1', '正式代码里有占位内容或绕过登录、付费的开关',
               '审核看到占位内容会按 2.1 拒；绕过付费的开关上线后会被白嫖。',
               '删掉，或放进 #if DEBUG / __DEV__ 里。'),
    'BLD-04': ('提醒', 'Apple 2.1', '界面上有「敬请期待」这类未完成功能入口',
               '审核会认为 App 不完整，按 2.1 拒。',
               '没做完的功能先把入口藏起来，做完再上。'),
    'BLD-05': ('提醒', 'Apple 2.2', '界面上出现 Beta、测试版这类字样',
               '测试版应该走 TestFlight，正式审核看到会按 2.2 拒。',
               '删掉这些字样。'),
    'BLD-06': ('提醒', 'Apple 2.3.10', 'App 里提到了其他平台（安卓、Google Play 等）',
               '审核按 2.3.10 拒：App 里不能出现其他移动平台。',
               '删掉，或换成中性说法（比如「其他设备」）。'),
    'CFG-01': ('卡点', '出口合规', '没声明是否使用加密（ITSAppUsesNonExemptEncryption）',
               '不会被拒，但每次上传都要手动回答出口合规问题，构建会卡在「缺少合规证明」。',
               '只用 HTTPS 等系统加密的话，在 Info.plist 加 ITSAppUsesNonExemptEncryption = NO。'),
    'CFG-02': ('提醒', 'Apple 2.4.1', '没配置启动屏',
               'App 可能无法全屏显示，或者上传时报错。',
               '在 Info.plist 加 UILaunchScreen（或 UILaunchStoryboardName）。'),
    'CFG-03': ('卡点', 'ITMS-90474', '支持 iPad，但 iPad 没有支持全部四个方向',
               '上传时可能报 ITMS-90474（iPad 多任务需要四个方向）。',
               '只做 iPhone 就把 TARGETED_DEVICE_FAMILY 改成 1；要上 iPad 就给 iPad 加上四个方向。'),
    'CFG-04': ('卡点', 'ITMS-90717 / 90022', 'App 图标有问题：{x}',
               '上传会被退回。',
               '准备一张 1024×1024、不透明（没有 Alpha 通道）的 PNG 放进 AppIcon。'),
    'CN-01': ('高危', '中国区', '有生成式 AI 功能：中国区上架要提供大模型备案或登记信息',
              '没有备案或登记信息，中国区审核会拒，已上架的也可能被下架。',
              '接入已备案的大模型并完成登记，或自己做生成式 AI 服务备案；已经办好就在 .review-check.json 的 done 里记一笔。'),
    'CN-02': ('高危', '中国区', 'AI 生成的内容没有标注「AI 生成」',
              '《人工智能生成合成内容标识办法》（2025 年 9 月 1 日起施行）要求显著标识，缺了有合规风险。',
              '在 AI 回复、AI 生成的图片和音频旁标注「AI 生成」。'),
    'CN-03': ('提醒', '中国区', '看起来像游戏：中国区上架游戏需要版号',
              '没有版号的游戏不能在中国区上架。',
              '不是游戏就忽略这条；是游戏就先办版号，或者不在中国区上架。'),
    'GP-01': ('高危', 'Google Play', 'targetSdk 是 {x}，低于 Google Play 现在的要求（{need}）',
              '新应用和更新都提交不了。',
              '把 targetSdk 升到 {need}，并按新系统的行为变化测一遍。'),
    'GP-02': ('高危', 'Google Play', '用了要在 Play 后台填声明的权限：{x}',
              '不填声明，或用途不符合政策，审核会拒。',
              '在 Play Console →「应用内容」里填写对应声明；用不到就删掉这个权限。'),
    'GP-03': ('高危', 'Google Play', '特殊用途前台服务没写用途属性',
              'specialUse 类型的前台服务要在清单里写明用途，缺了审核会拒。',
              '在对应的 <service> 里加 <property android:name="android.app.PROPERTY_SPECIAL_USE_FGS_SUBTYPE" android:value="一句话用途"/>。'),
    'GP-04': ('提醒', '国内安卓商店', '申请了悬浮窗权限',
              '国内应用商店常要求先说明用途，不能一打开就索要。',
              '用户点相关功能时再申请，申请前先弹一句说明。'),
    'GP-05': ('提醒', 'Google Play / 安全', '允许明文 HTTP（usesCleartextTraffic）',
              '有被中间人篡改的风险，部分商店会追问。',
              '改成 https，并删掉 usesCleartextTraffic="true"。'),
    'META-01': ('卡点', 'App Store Connect', '商店文字超出长度：{x}',
                'App Store Connect 保存不了。',
                '名称和副标题最多 30 个字符，关键词最多 100 个，推广文本最多 170 个，描述最多 4000 个。'),
    'META-02': ('高危', 'Apple 2.3.10', '商店文字提到了其他平台：{x}',
                '审核按 2.3.10 拒。', '删掉其他平台的名字。'),
    'META-03': ('提醒', 'Apple 2.3.7 / 广告法', '商店文字里有「第一」「最好」这类说法：{x}',
                '没有依据的排名说法会被拒；中国区还涉及广告法极限词。', '换成具体、可核实的说法。'),
    'META-04': ('高危', 'Apple 5.1.1', '缺{x}，或链接格式不对',
                '所有 App 都必须有能打开的隐私政策和技术支持链接。', '填上 https 链接，并在无痕窗口里确认不登录也能打开。'),
    'META-05': ('高危', 'Apple 2.3.7', '名称或副标题里写了价格：{x}',
                '审核按 2.3.7 拒：名称和副标题里不能写价格。', '把「免费」「限免」这类字样挪到描述里。'),
}

# 人工清单分三组：两端通用、只对 iOS、只对 Android
MANUAL_COMMON = [
    '用真机和一个全新的测试账号走一遍：购买成功、删掉重装后「恢复购买」也成功。',
    '不登录也能看到 App 的基本内容；只有账号相关的功能才要求登录（Apple 5.1.1）。',
    'App 有自己的实际价值，不是模板换皮或网页套壳（Apple 4.2 / 4.3）。',
    '商店截图和预览视频就是这个版本，没有画出还没做的功能（Apple 2.3）。',
    '隐私政策和技术支持链接在无痕窗口里能打开，不需要登录，内容和 App 一致。',
]
MANUAL_IOS = [
    '演示账号能登录，并且能走到每个需要登录或付费的页面；账号密码直接填进 App Store Connect，不要发给 AI。',
    'App Store Connect 里的「App 隐私」问卷和 App 实际收集的数据一致，包括第三方 SDK（见下方隐私标签提示）。',
    '用最新的正式版 Xcode 打包：苹果每年春天会提高最低 SDK 要求。',
]
MANUAL_ANDROID = [
    'Play Console 的「数据安全」表单和 App 实际收集的数据一致，包括第三方 SDK。',
    '需要登录才能用的，在 Play Console「应用访问权限」里填测试账号；账号密码不要发给 AI。',
]
MANUAL_CHECKS = MANUAL_COMMON + MANUAL_IOS  # 兼容旧名字
MANUAL_CN = [
    '中国区：App Store Connect 里填好 App 备案号（ICP 备案）。',
    '中国区：有生成式 AI 的，准备好大模型备案或登记信息；是游戏的，准备好版号。',
]
MANUAL_ANDROID_CN = [
    '国内安卓商店：首次启动先弹隐私政策，用户同意之前不初始化第三方 SDK、不读取设备信息。',
    '国内安卓商店：隐私政策里列出第三方 SDK 清单；权限在用到时再申请，申请前先说明用途。',
]

# ------------------------------------------------------------------ 扫描范围
SKIP_DIRS = {
    'node_modules', 'Pods', 'Carthage', 'DerivedData', '.build', '.git', '.svn', 'vendor', 'venv', '.venv',
    '.gradle', '.idea', '.vscode', '.expo', '.dart_tool', '__pycache__', '.next', '.nuxt', 'coverage',
    '.swiftpm', 'SourcePackages', '.fvm', 'ephemeral', '.cxx', '.externalNativeBuild', 'xcuserdata',
}
SKIP_DIR_RE = re.compile(r'^(?:build|dist|out|outputs|intermediates|generated|release|debug)(?:[-_].*)?$', re.I)
SKIP_SUFFIXES = ('.framework', '.xcframework', '.xcarchive', '.app', '.bundle', '.dsym', '.xcworkspace',
                 '.playground', '.ipa', '.apk', '.lproj_disabled')
SIDE_DIR_NAMES = {
    'server', 'servers', 'backend', 'functions', 'cloudfunctions', 'cloud-functions', 'supabase', 'worker',
    'workers', 'proxy', 'scripts', 'script', 'docs', 'doc', 'fastlane', 'tools', 'ci', '.github', 'website',
    'web', 'site', 'landing', 'examples', 'example', 'demo', 'demos', 'sample', 'samples', 'admin', 'dashboard',
}
SIDE_DIR_HINT = re.compile(r'proxy|server|backend|worker|cloudfunction', re.I)
TEST_DIR_RE = re.compile(r'^(?:tests?|__tests__|__mocks__|e2e|integration_test|fixtures|spec|androidtest|'
                         r'test-results|.*uitests|.*tests)$', re.I)
TEST_FILE_RE = re.compile(r'(?:Tests?\.(?:swift|m|mm|kt|java)|\.(?:test|spec)\.[cm]?[jt]sx?|_test\.dart)$')
TOOL_CONFIG_RE = re.compile(r'^(?:babel|metro|jest|webpack|tailwind|eslint|prettier|vite|rollup|postcss|'
                            r'tsconfig|commitlint|lint-staged|karma|gulpfile|gruntfile)\b', re.I)
LANG_BY_EXT = {
    '.swift': 'swift', '.m': 'objc', '.mm': 'objc', '.h': 'objc', '.c': 'objc', '.cpp': 'objc',
    '.js': 'js', '.jsx': 'js', '.ts': 'js', '.tsx': 'js', '.mjs': 'js', '.cjs': 'js',
    '.dart': 'dart', '.kt': 'kotlin', '.java': 'java',
}
NATIVE = {'swift', 'objc'}
I18N_DIRS = {'locales', 'locale', 'i18n', 'lang', 'langs', 'l10n', 'translations', 'messages'}

# ------------------------------------------------------------------ 特征
# (名字, 正则, 在哪找, 选项)
#   在哪找：c = App 代码（注释和调试代码已去掉）  l = 代码里的字符串和本地化文件里的界面文字
#           s = 也查服务端目录（只用于 AI）
#   选项：  i = 不分大小写  n = 只查 Swift / ObjC
SIGNALS = [
    # 受保护的能力
    ('camera', r'\bAVCaptureDevice\b|\bAVCaptureSession\b|\bDataScannerViewController\b|\bVNDocumentCameraViewController\b|'
               r'sourceType\s*=\s*\.camera\b|UIImagePickerControllerSourceTypeCamera|expo-camera|react-native-vision-camera|'
               r'launchCameraAsync|ImageSource\.camera|package:camera/|\bmobile_scanner\b', 'c', ''),
    ('photos_read', r'\bPHPhotoLibrary\.(?:shared|requestAuthorization|authorizationStatus)|\bPHAsset\.fetchAssets|'
                    r'\bPHFetchResult\b|expo-media-library|@react-native-camera-roll|\bphoto_manager\b', 'c', ''),
    ('photos_add', r'\bUIImageWriteToSavedPhotosAlbum\b|\bUISaveVideoAtPathToSavedPhotosAlbum\b|\bPHAssetChangeRequest\b|'
                   r'\bPHAssetCreationRequest\b|image_gallery_saver|saveToLibraryAsync|CameraRoll\.save', 'c', ''),
    ('location', r'\bCLLocationManager\b|\bCLLocationUpdate\b|expo-location|\bgeolocator\b|react-native-geolocation|'
                 r'@react-native-community/geolocation|navigator\.geolocation', 'c', ''),
    ('location_always', r'requestAlwaysAuthorization|requestBackgroundPermissionsAsync', 'c', ''),
    ('microphone', r'\bAVAudioRecorder\b|requestRecordPermission|\.inputNode\b|requestRecordingPermissionsAsync|'
                   r'Audio\.Recording|react-native-audio-recorder|\bflutter_sound\b|package:record/', 'c', ''),
    ('speech', r'\bSFSpeechRecognizer\b|\bspeech_to_text\b|@react-native-voice/voice|expo-speech-recognition', 'c', ''),
    ('contacts', r'\bCNContactStore\b|expo-contacts|react-native-contacts|flutter_contacts|contacts_service', 'c', ''),
    ('calendar', r'\bEKEventStore\b|expo-calendar|device_calendar|react-native-calendar-events', 'c', ''),
    ('bluetooth', r'\bCBCentralManager\b|\bCBPeripheralManager\b|react-native-ble|flutter_blue|flutter_reactive_ble', 'c', ''),
    ('faceid', r'\bLAContext\b|expo-local-authentication|react-native-biometrics|\blocal_auth\b', 'c', ''),
    ('health', r'\bHKHealthStore\b|react-native-health|package:health/', 'c', ''),
    ('motion', r'\bCMMotionActivityManager\b|\bCMPedometer\b|\bCMAltimeter\b|\bCMHeadphoneMotionManager\b', 'c', ''),
    ('local_network', r'\bNWBrowser\b|\bNetServiceBrowser\b|\bDNSServiceBrowse\b|react-native-zeroconf|\bNWListener\b', 'c', ''),
    ('nfc', r'\bNFCNDEFReaderSession\b|\bNFCTagReaderSession\b|react-native-nfc-manager|\bnfc_manager\b', 'c', ''),
    ('media_library', r'\bMPMediaLibrary\b|\bMPMediaQuery\b|\bMusicLibraryRequest\b|MusicAuthorization\.request', 'c', ''),
    ('homekit', r'\bHMHomeManager\b', 'c', ''),
    ('siri', r'requestSiriAuthorization', 'c', ''),
    ('att_request', r'requestTrackingAuthorization|requestTrackingPermissionsAsync|app_tracking_transparency|'
                    r'react-native-tracking-transparency', 'c', ''),
    ('tracking_sdk', r'AppsFlyerLib|react-native-appsflyer|appsflyer_sdk|\bAdjust(?:Sdk|Config)\b|\bADJConfig\b|'
                     r'react-native-adjust|FBSDKCoreKit|FBSDKAppEvents|ASIdentifierManager|advertisingIdentifier|'
                     r'GoogleMobileAds|GADMobileAds|google-mobile-ads|google_mobile_ads|AppLovinSDK|\bALSdk\b|IronSource|'
                     r'\bBUAdSDK\b|\bCSJAdSDK\b|\bGDTMobSDK\b|\bKSAdSDK\b|UnityAds|VungleSDK|ChartboostSDK|BranchSDK|'
                     r'react-native-branch', 'c', ''),
    ('crash_sdk', r'\bSentrySDK\b|@sentry/|\bCrashlytics\b|firebase_crashlytics|\bBugly\b', 'c', ''),
    ('analytics_sdk', r'FirebaseAnalytics|Analytics\.logEvent|@react-native-firebase/analytics|firebase_analytics|'
                      r'\bUMConfigure\b|\bUMCommon\b|\bMixpanel\b|\bAmplitude\b|\bPostHog\b|TalkingData|GrowingIO|'
                      r'SensorsAnalytics|TelemetryDeck', 'c', ''),
    # 要写明理由的系统接口
    ('rr_UserDefaults', r'\bUserDefaults\b|\bNSUserDefaults\b|@AppStorage\b', 'c', 'n'),
    ('rr_UserDefaults_lib', r'@react-native-async-storage|\bAsyncStorage\b|\bshared_preferences\b|'
                            r'SharedPreferences\.getInstance|react-native-mmkv|react-native-default-preference', 'c', ''),
    ('rr_FileTimestamp', r'\bcontentModificationDateKey\b|\bcreationDateKey\b|FileAttributeKey\.(?:creationDate|modificationDate)|'
                         r'\[\s*\.(?:creationDate|modificationDate)\s*\]|\bNSFileModificationDate\b|\bNSFileCreationDate\b|'
                         r'\bfileModificationDate\(\)|\bfileCreationDate\(\)|\bf?getattrlist\w*\s*\(|'
                         r'(?<![\w.])(?:f|l)?stat(?:at)?\s*\(', 'c', 'n'),
    ('rr_SystemBootTime', r'\bsystemUptime\b|\bmach_absolute_time\b|\bKERN_BOOTTIME\b|kern\.boottime', 'c', 'n'),
    ('rr_DiskSpace', r'\bvolumeAvailableCapacity\w*Key\b|\bvolumeTotalCapacityKey\b|\bNSFileSystemFreeSize\b|'
                     r'\bNSFileSystemSize\b|\bsystemFreeSize\b|(?<![\w.])f?statv?fs\s*\(', 'c', 'n'),
    ('rr_ActiveKeyboards', r'\bactiveInputModes\b', 'c', 'n'),
    # 后台模式的证据
    ('bg_audio', r'\bAVAudioPlayer\b|\bAVPlayer\b|\bAVQueuePlayer\b|\bAVAudioEngine\b|\bAVAudioSession\b|'
                 r'\bAVSpeechSynthesizer\b|expo-av|expo-audio|react-native-track-player|just_audio|audioplayers|'
                 r'react-native-sound', 'c', ''),
    ('bg_location', r'allowsBackgroundLocationUpdates|startMonitoringSignificantLocationChanges|startMonitoringVisits|'
                    r'CLBackgroundActivitySession|\bCLMonitor\b|startLocationUpdatesAsync', 'c', ''),
    ('bg_voip', r'\bPKPushRegistry\b|\bCXProvider\b|react-native-callkeep|react-native-voip', 'c', ''),
    ('bg_fetch', r'\bBGAppRefreshTask\w*\b|setMinimumBackgroundFetchInterval|performFetchWithCompletionHandler|'
                 r'expo-background-fetch|expo-background-task|react-native-background-fetch|\bworkmanager\b|'
                 r'background_fetch', 'c', ''),
    ('bg_processing', r'\bBGProcessingTask\w*\b|\bBGContinuedProcessingTask\w*\b|expo-background-task|'
                      r'expo-task-manager|\bworkmanager\b', 'c', ''),
    ('bg_remote_notification', r'registerForRemoteNotifications|didReceiveRemoteNotification|expo-notifications|'
                               r'firebase_messaging|@react-native-firebase/messaging|\bJPUSHService\b|\bGeTuiSdk\b', 'c', ''),
    ('bg_bluetooth_peripheral', r'\bCBPeripheralManager\b', 'c', ''),
    ('bg_external_accessory', r'\bEAAccessoryManager\b', 'c', ''),
    ('bg_nearby', r'\bNISession\b', 'c', ''),
    ('bg_ptt', r'\bPTChannelManager\b', 'c', ''),
    ('bg_task_any', r'\bBGTaskScheduler\b', 'c', ''),
    # 账号
    ('social_login', r'\bGIDSignIn\b|\bGoogleSignIn\b|@react-native-google-signin|\bgoogle_sign_in\b|FBSDKLoginKit|'
                     r'\bLoginManager\(\)\.logIn|react-native-fbsdk|flutter_facebook_auth|\bSendAuthReq\b|authByWeChat|'
                     r'sendWeChatAuth|\bTencentOAuth\b|\bWBAuthorizeRequest\b|\bDouyinOpenSDKAuthRequest\b|KakaoSDKAuth|'
                     r'\bLineSDK\b|TwitterKit', 'c', ''),
    ('siwa', r'ASAuthorizationAppleIDProvider|ASAuthorizationAppleIDButton|SignInWithAppleButton|'
             r'expo-apple-authentication|\bsign_in_with_apple\b|react-native-apple-authentication|\bappleAuth\b|'
             r'AppleAuthenticationButton', 'c', ''),
    ('signup', r'createUserWithEmailAndPassword|Auth\.auth\(\)\.createUser|\.auth\.signUp\s*\(|\bsignUp\s*\(|'
               r'\bregisterAccount\b|\bregisterUser\s*\(|/(?:register|signup|sign-up)\b', 'c', ''),
    ('signup_ui', r'注册账号|立即注册|注册新账号|手机号注册|邮箱注册|创建账号|创建账户|\bSign ?up\b|'
                  r'\bCreate (?:an |your )?account\b', 'l', ''),
    ('login', r'\bsignIn\w*\s*\(|\blog[iI]n\s*\(|\b(?:Login|SignIn)(?:View|Screen|Page|ViewController)\b|'
              r'Auth\.auth\(\)|supabase\.auth|signInWith\w+', 'c', ''),
    ('login_ui', r'登录|登入|\bSign in\b|\bLog in\b', 'l', ''),
    ('delete_account', r'delete_?account|account_?deletion|remove_?account|\bdeleteUser\b|currentUser\??\.delete\(|'
                       r'\buser\??\.delete\(\)|注销账号|注销账户|删除账号|删除账户|账号注销|账户注销|'
                       r'delete (?:my |your )?account', 'cl', 'i'),
    # 付费
    ('iap', r'\bSKPaymentQueue\b|\bSKProductsRequest\b|\bSubscriptionStoreView\b|\bStoreView\s*\(|\bProductView\s*\(|'
            r'Product\.products\s*\(|\bTransaction\.(?:currentEntitlements|updates|unfinished)\b|RevenueCat|'
            r'\bPurchases\.(?:shared|configure)|react-native-purchases|purchases_flutter|react-native-iap|expo-iap|'
            r'\bin_app_purchase\b|requestPurchase\s*\(|purchasePackage\s*\(|\bAdapty\b|\bQonversion\b|\bSuperwall\b',
     'c', ''),
    ('subscription', r'\.autoRenewable\b|subscriptionPeriod|SubscriptionStoreView|getOfferings|\bOfferings\b|'
                     r'requestSubscription|subscriptionGroup', 'c', ''),
    ('subscription_ui', r'自动续(?:订|费)|连续包(?:月|年)|订阅|包月|包年|\bSubscribe\b|\bsubscription\b', 'l', 'i'),
    ('restore', r'restorePurchases?\b|AppStore\.sync\s*\(|restoreCompletedTransactions|\brestoreTransactions\b|'
                r'\.restorePurchases\b|恢复购买|恢复订阅|Restore Purchases?', 'cl', 'i'),
    ('terms', r'服务条款|用户协议|使用条款|服务协议|terms[-_ ]?of[-_ ]?(?:use|service)|\bEULA\b|stdeula|/terms\b', 'cl', 'i'),
    ('privacy_link', r'隐私政策|隐私协议|隐私条款|privacy[-_ ]?policy|/privacy\b', 'cl', 'i'),
    ('autorenew_text', r'自动续(?:订|费)|到期(?:前|后)?自动|随时取消|auto-?renew|renews? automatically|'
                       r'automatically renews?|cancel (?:at )?any ?time', 'l', 'i'),
    ('ext_payment', r'\bStripe\b|@stripe/|stripe-react-native|flutter_stripe|\bPayPal\b|\bBraintree\b|\bRazorpay\b|'
                    r'\bPaddle\b|LemonSqueezy|\bAlipaySDK\b|\bPayReq\b|\btobias\b|\bUPPaymentControl\b|\bPingpp\b', 'c', ''),
    ('web_purchase', r'去官网(?:购买|开通|充值)|网页(?:版)?(?:购买|开通|充值)|官网更便宜|buy (?:it )?on (?:our|the) '
                     r'(?:website|web)|purchase on (?:our|the) web', 'l', 'i'),
    # AI
    ('ai_provider', r'api\.openai\.com|api\.anthropic\.com|generativelanguage\.googleapis\.com|aiplatform\.googleapis\.com|'
                    r'openrouter\.ai|api\.deepseek\.com|dashscope(?:-intl)?\.aliyuncs\.com|ark\.cn-[a-z]+\.volces\.com|'
                    r'api\.moonshot\.(?:cn|ai)|open\.bigmodel\.cn|qianfan\.baidubce\.com|aip\.baidubce\.com|'
                    r'hunyuan\.tencentcloudapi\.com|api\.minimaxi?\.(?:chat|com)|api\.x\.ai|api\.groq\.com|'
                    r'api\.mistral\.ai|api\.siliconflow\.cn|api\.lingyiwanwu\.com|spark-api\.xf-yun\.com|'
                    r'@anthropic-ai/sdk|@google/generative-ai|@google/genai|from\s+["\']openai["\']|'
                    r'require\(\s*["\']openai["\']\s*\)|\bimport OpenAI\b|chat/completions|/v1/messages\b|:generateContent',
     'cs', ''),
    ('ugc', r'chat/completions|/v1/messages\b|:?generateContent|messages\.create\b|chat\.completions|'
            r'\b(?:create|submit|publish|upload)(?:Post|Comment)\b|\b(?:post|add|submit|create)Comment\b', 'cs', ''),
    ('ai_consent', r'ai[_-]?consent|data[_-]?sharing[_-]?consent|(?:发送|提交|上传|传)(?:给|至|到).{0,10}'
                   r'(?:AI|人工智能|大模型|模型服务)|第三方\s?(?:AI|人工智能|大模型)|AI\s?服务商|'
                   r'(?:sent|shared|transmitted) (?:to|with) (?:a )?(?:third[- ]party )?(?:AI|OpenAI|Anthropic|Google|DeepSeek)|'
                   r'third[- ]party AI|AI provider', 'cl', 'i'),
    ('ai_label', r'AI\s?生成|由\s?AI|人工智能生成|AI\s?合成|内容由.{0,6}(?:AI|人工智能|大模型)|generated by AI|AI-generated',
     'l', 'i'),
    ('moderation', r'举报|屏蔽|拉黑|不良信息|内容审核|敏感词|report[_ ]?(?:content|user|post|message|abuse)|'
                   r'block[_ ]?user|flag[_ ]?(?:content|message)|\bmoderat\w+|content[_ ]?filter', 'cl', 'i'),
    # 网络、残留
    ('dev_host', r'(?:https?|wss?)://(?:localhost|127\.0\.0\.1|0\.0\.0\.0|10\.0\.2\.2|192\.168\.\d{1,3}\.\d{1,3}|'
                 r'10\.\d{1,3}\.\d{1,3}\.\d{1,3}|172\.(?:1[6-9]|2\d|3[01])\.\d{1,3}\.\d{1,3})(?![\w.])|'
                 r'[\w-]+\.ngrok(?:-free)?\.(?:io|app|dev)\b|[\w-]+\.loca\.lt\b|[\w-]+\.trycloudflare\.com\b|'
                 r'["\'`](?:localhost|127\.0\.0\.1):\d{2,5}', 'c', ''),
    ('http_url', r'http://([A-Za-z0-9][A-Za-z0-9.-]*\.[A-Za-z]{2,})', 'c', ''),
    ('secret', r'\bsk-(?:proj-|svcacct-)?[A-Za-z0-9_-]{32,}|\bsk-ant-[A-Za-z0-9_-]{32,}|\b[sr]k_live_[0-9A-Za-z]{20,}|'
               r'\bAKIA[0-9A-Z]{16}\b|\bAIza[0-9A-Za-z_-]{35}\b|\bghp_[A-Za-z0-9]{36}\b|\bgithub_pat_[A-Za-z0-9_]{40,}|'
               r'\bxox[abprs]-[A-Za-z0-9-]{20,}|-----BEGIN (?:RSA |EC |OPENSSH )?PRIVATE KEY-----|'
               r'\bLTAI[0-9A-Za-z]{12,24}\b|\bAKID[0-9A-Za-z]{13,40}\b', 'c', ''),
    ('uiwebview', r'\bUIWebView\b', 'c', 'n'),
    ('private_api', r'NSSelectorFromString\(\s*@?"_\w+|Selector\(\(?\s*"_\w+|valueForKey:\s*@"_\w+|'
                    r'value\(forKey:\s*"_\w+|forKey:\s*@?"statusBar(?:Window)?"|\bLSApplicationWorkspace\b|'
                    r'\bMobileGestalt\b|\b_UIStatusBar\w*', 'c', 'n'),
    ('placeholder', r'lorem ipsum|占位(?:文字|文本|内容)|此处(?:为|填写)|待补充|测试数据|假数据', 'l', 'i'),
    ('bypass', r'\b(?:skip_?login|bypass_?(?:paywall|login|auth)|debug_?unlock|force_?vip|fake_?purchase|unlock_?all)\b',
     'c', 'i'),
    ('coming_soon', r'敬请期待|即将上线|即将推出|功能开发中|正在开发中|coming soon|under construction', 'l', 'i'),
    ('beta_words', r'(?<![A-Za-z])Beta(?![A-Za-z])|测试版|内测版|TestFlight|演示版', 'l', ''),
    ('other_platform', r'安卓|Google Play|谷歌商店|应用宝|华为应用市场|小米应用商店|\bAndroid (?:版|用户|手机|app|App|device)',
     'l', ''),
    ('game', r'\bSKScene\b|\bUnityFramework\b|\bcocos2d\b|\bcc\.director\b|package:flame/|\bPhaser\.Game\b', 'c', ''),
]
SIGNAL_RE = {name: re.compile(p, re.I if 'i' in opt else 0) for name, p, _, opt in SIGNALS}

try:
    import re._parser as _sre_parse  # Python 3.11+
except ImportError:  # pragma: no cover
    import sre_parse as _sre_parse


def _required_runs(seq):
    """一段正则里一定会出现的连续字面文字。只往短里算，所以用来预筛不会漏。"""
    runs, cur = [], []

    def flush():
        if cur:
            runs.append(''.join(cur))
            cur.clear()

    for op, av in seq:
        name = str(op)
        if name == 'LITERAL':
            cur.append(chr(av))
        elif name == 'SUBPATTERN':
            flush()
            runs.extend(_required_runs(av[-1]))
        elif name in ('MAX_REPEAT', 'MIN_REPEAT', 'POSSESSIVE_REPEAT'):
            flush()
            if av[0] >= 1:
                runs.extend(_required_runs(av[2]))
        else:
            flush()
    flush()
    return runs


def _gate(pattern, flags):
    """预筛关键字：每个「或」分支取一段必有的文字（小写）。取不出来就返回 None，表示不预筛。"""
    try:
        parsed = _sre_parse.parse(pattern, flags)
    except Exception:
        return None
    items = list(parsed)
    branches = items[0][1][1] if len(items) == 1 and str(items[0][0]) == 'BRANCH' else [items]
    keys = set()
    for br in branches:
        runs = _required_runs(br)
        best = max(runs, key=len) if runs else ''
        if len(best) < 3:
            return None
        keys.add(best.lower())
    return tuple(keys)


SIGNAL_GATE = {name: _gate(p, re.I if 'i' in opt else 0) for name, p, _, opt in SIGNALS}

# 能力 → (中文名, 可接受的用途说明键, 缺了会不会闪退)
PERMISSIONS = [
    ('camera', '相机', ('NSCameraUsageDescription',), True),
    ('photos_read', '相册（读取）', ('NSPhotoLibraryUsageDescription',), True),
    ('photos_add', '相册（保存）', ('NSPhotoLibraryAddUsageDescription', 'NSPhotoLibraryUsageDescription'), True),
    ('location', '定位', ('NSLocationWhenInUseUsageDescription', 'NSLocationAlwaysAndWhenInUseUsageDescription'), False),
    ('location_always', '后台定位', ('NSLocationAlwaysAndWhenInUseUsageDescription',), False),
    ('microphone', '麦克风', ('NSMicrophoneUsageDescription',), True),
    ('speech', '语音识别', ('NSSpeechRecognitionUsageDescription',), True),
    ('contacts', '通讯录', ('NSContactsUsageDescription',), True),
    ('calendar', '日历或提醒事项', ('NSCalendarsFullAccessUsageDescription', 'NSCalendarsWriteOnlyAccessUsageDescription',
                              'NSCalendarsUsageDescription', 'NSRemindersFullAccessUsageDescription',
                              'NSRemindersUsageDescription'), True),
    ('bluetooth', '蓝牙', ('NSBluetoothAlwaysUsageDescription',), True),
    ('faceid', '面容 ID', ('NSFaceIDUsageDescription',), False),
    ('health', '健康数据', ('NSHealthShareUsageDescription', 'NSHealthUpdateUsageDescription'), True),
    ('motion', '运动与健身', ('NSMotionUsageDescription',), True),
    ('local_network', '本地网络', ('NSLocalNetworkUsageDescription',), False),
    ('nfc', 'NFC', ('NFCReaderUsageDescription',), False),
    ('media_library', '音乐资料库', ('NSAppleMusicUsageDescription',), True),
    ('homekit', '家庭', ('NSHomeKitUsageDescription',), True),
    ('siri', 'Siri', ('NSSiriUsageDescription',), True),
    ('att_request', '追踪授权弹窗', ('NSUserTrackingUsageDescription',), True),
]

# 要写明理由的接口类别 → 苹果允许的理由码
RR_CODES = {
    'UserDefaults': {'CA92.1', '1C8F.1', 'C56D.1', 'AC6B.1'},
    'FileTimestamp': {'DDA9.1', 'C617.1', '3B52.1', '0A2A.1'},
    'SystemBootTime': {'35F9.1', '8FFB.1', '3D61.1'},
    'DiskSpace': {'85F4.1', 'E174.1', '7D9E.1', 'B728.1'},
    'ActiveKeyboards': {'3EC4.1', '54BD.1'},
}
RR_PREFIX = 'NSPrivacyAccessedAPICategory'

# 后台模式 → 证据特征
BG_EVIDENCE = {
    'audio': ('bg_audio',), 'location': ('bg_location',), 'voip': ('bg_voip',), 'fetch': ('bg_fetch',),
    'processing': ('bg_processing',), 'remote-notification': ('bg_remote_notification',),
    'bluetooth-central': ('bluetooth',), 'bluetooth-peripheral': ('bg_bluetooth_peripheral',),
    'external-accessory': ('bg_external_accessory',), 'nearby-interaction': ('bg_nearby',), 'push-to-talk': ('bg_ptt',),
}

EXPO_PLUGIN_KEYS = {
    'expo-camera': ('NSCameraUsageDescription', 'NSMicrophoneUsageDescription'),
    'expo-image-picker': ('NSPhotoLibraryUsageDescription', 'NSCameraUsageDescription', 'NSMicrophoneUsageDescription'),
    'expo-media-library': ('NSPhotoLibraryUsageDescription', 'NSPhotoLibraryAddUsageDescription'),
    'expo-location': ('NSLocationWhenInUseUsageDescription', 'NSLocationAlwaysAndWhenInUseUsageDescription'),
    'expo-contacts': ('NSContactsUsageDescription',),
    'expo-calendar': ('NSCalendarsUsageDescription', 'NSRemindersUsageDescription',
                      'NSCalendarsFullAccessUsageDescription', 'NSRemindersFullAccessUsageDescription'),
    'expo-av': ('NSMicrophoneUsageDescription',), 'expo-audio': ('NSMicrophoneUsageDescription',),
    'expo-local-authentication': ('NSFaceIDUsageDescription',),
    'expo-tracking-transparency': ('NSUserTrackingUsageDescription',),
    'expo-sensors': ('NSMotionUsageDescription',),
    'expo-speech-recognition': ('NSSpeechRecognitionUsageDescription', 'NSMicrophoneUsageDescription'),
    'react-native-vision-camera': ('NSCameraUsageDescription', 'NSMicrophoneUsageDescription'),
}

PLAY_DECLARE = {
    'MANAGE_EXTERNAL_STORAGE': '所有文件访问', 'QUERY_ALL_PACKAGES': '查询所有已安装应用',
    'REQUEST_INSTALL_PACKAGES': '安装其他应用', 'ACCESS_BACKGROUND_LOCATION': '后台定位',
    'READ_SMS': '短信', 'SEND_SMS': '短信', 'RECEIVE_SMS': '短信', 'READ_CALL_LOG': '通话记录',
    'WRITE_CALL_LOG': '通话记录', 'PROCESS_OUTGOING_CALLS': '拨出电话', 'USE_EXACT_ALARM': '精确闹钟',
    'USE_FULL_SCREEN_INTENT': '全屏通知', 'READ_MEDIA_IMAGES': '照片和视频', 'READ_MEDIA_VIDEO': '照片和视频',
}

HTTP_OK_HOSTS = {'www.w3.org', 'w3.org', 'www.apple.com', 'apple.com', 'schemas.android.com', 'ns.adobe.com',
                 'purl.org', 'xmlpull.org', 'schemas.microsoft.com', 'example.com', 'www.example.com',
                 'json-schema.org', 'schemas.xmlsoap.org', 'xml.org', 'www.xml.org'}
SECRET_PLACEHOLDER = re.compile(r'your|example|placeholder|xxxx|sample|dummy|redacted|0{8}', re.I)
PLACEHOLDER_USAGE = re.compile(r'\b(?:todo|tbd|fixme|placeholder|lorem)\b|待定|占位|^\s*(?:test|测试|xxx+|n/?a|-)\s*$', re.I)
VAGUE_USAGE = re.compile(r'^(?:请)?(?:允许)?.{0,12}(?:需要|想要|请求|将)(?:访问|使用|获取)(?:你|您)?的?.{0,8}?(?:权限)?[。.!！]?$|'
                         r'^(?:this )?app (?:needs|requires|would like|wants) (?:to )?(?:access|use)\b[^.]{0,30}\.?$', re.I)
PURPOSE_WORDS = re.compile(r'用于|以便|用来|为了|来|帮你|帮助|方便|\bto\b|\bfor\b|\bso\b', re.I)
CJK = re.compile(r'[\u3400-\u9fff]')
IGNORE_RE = re.compile(r'(?:review-check:\s*ignore|过审体检[:：]\s*忽略)\s+((?:[A-Z]{2,4}-\d{2}[\s,，]*)+|all)', re.I)


# ------------------------------------------------------------------ 读文件、去注释、去调试代码
def read_text(path, limit=MAX_BYTES):
    try:
        if os.path.getsize(path) > limit:
            return None
        with open(path, 'rb') as f:
            data = f.read()
    except OSError:
        return None
    if data.startswith((b'\xff\xfe', b'\xfe\xff')):
        try:
            return data.decode('utf-16')
        except UnicodeDecodeError:
            return None
    for enc in ('utf-8', 'utf-8-sig'):
        try:
            return data.decode(enc)
        except UnicodeDecodeError:
            pass
    return data.decode('latin-1', 'ignore')


def strip_code(text, lang):
    """返回 (去掉注释的代码, 注释和字符串内容都去掉的骨架, 字符串位置列表)。长度和换行都不变。"""
    n = len(text)
    code, skel, lits = list(text), list(text), []
    single_quote = lang in ('js', 'dart', 'kotlin', 'java', 'objc')
    triple = lang in ('swift', 'dart', 'kotlin', 'java')

    def blank(arr, a, b):
        for k in range(a, min(b, n)):
            if arr[k] != '\n':
                arr[k] = ' '

    i = 0
    while i < n:
        c = text[i]
        if c == '/' and i + 1 < n and text[i + 1] == '/':
            j = text.find('\n', i)
            j = n if j < 0 else j
            blank(code, i, j); blank(skel, i, j); i = j
            continue
        if c == '/' and i + 1 < n and text[i + 1] == '*':
            depth, j = 1, i + 2
            while j < n and depth:
                if lang == 'swift' and text.startswith('/*', j):
                    depth += 1; j += 2; continue
                if text.startswith('*/', j):
                    depth -= 1; j += 2; continue
                j += 1
            blank(code, i, j); blank(skel, i, j); i = j
            continue
        if c == '`' and lang == 'js':
            j = i + 1
            while j < n and text[j] != '`':
                j += 2 if text[j] == '\\' else 1
            lits.append((i + 1, min(j, n))); blank(skel, i + 1, j); i = j + 1
            continue
        if c == '"' or (c == "'" and single_quote):
            if triple and text.startswith(c * 3, i):
                j = text.find(c * 3, i + 3)
                j = n if j < 0 else j
                lits.append((i + 3, j)); blank(skel, i + 3, j); i = j + 3
                continue
            j = i + 1
            while j < n and text[j] != c and text[j] != '\n':
                j += 2 if text[j] == '\\' else 1
            lits.append((i + 1, min(j, n))); blank(skel, i + 1, j); i = j + 1
            continue
        i += 1
    return ''.join(code), ''.join(skel), lits


def match_brace(skel, i):
    depth = 0
    for j in range(i, len(skel)):
        ch = skel[j]
        if ch == '{':
            depth += 1
        elif ch == '}':
            depth -= 1
            if depth == 0:
                return j + 1
    return len(skel)


_DEBUG_COND = re.compile(r'\(?\s*(?:DEBUG|DEBUG\s*==\s*1|defined\s*\(\s*DEBUG\s*\)|targetEnvironment\s*\(\s*simulator\s*\))\s*\)?')
_NOT_DEBUG_COND = re.compile(r'!\s*\(?\s*(?:DEBUG|defined\s*\(\s*DEBUG\s*\)|targetEnvironment\s*\(\s*simulator\s*\))\s*\)?|'
                             r'DEBUG\s*==\s*0')


def debug_ranges(code, skel, lang):
    """只在开发时运行的代码范围：#if DEBUG、模拟器分支、SwiftUI 预览、__DEV__ / kDebugMode 分支。"""
    ranges = []
    if lang in NATIVE:
        stack, pos = [], 0
        for line in skel.split('\n'):
            s = line.strip()
            start, pos = pos, pos + len(line) + 1
            m = re.match(r'#\s*(if|ifdef|ifndef|elseif|elif|else|endif)\b(.*)', s)
            if m:
                kw, cond = m.group(1), m.group(2).strip()
                if kw in ('if', 'ifdef', 'ifndef'):
                    if kw == 'ifdef':
                        dbg, else_dbg = cond == 'DEBUG', False
                    elif kw == 'ifndef':
                        dbg, else_dbg = False, cond == 'DEBUG'
                    else:
                        dbg, else_dbg = bool(_DEBUG_COND.fullmatch(cond)), bool(_NOT_DEBUG_COND.fullmatch(cond))
                    stack.append({'cur': dbg, 'else': else_dbg})
                elif kw in ('elseif', 'elif') and stack:
                    stack[-1]['cur'] = bool(_DEBUG_COND.fullmatch(cond))
                elif kw == 'else' and stack:
                    stack[-1]['cur'] = stack[-1]['else']
                elif kw == 'endif' and stack:
                    stack.pop()
                ranges.append((start, pos))
                continue
            if any(f['cur'] for f in stack):
                ranges.append((start, pos))
    if lang == 'swift':
        for m in re.finditer(r'#Preview\b', skel):
            k = skel.find('{', m.end())
            if k >= 0:
                ranges.append((m.start(), match_brace(skel, k)))
        for m in re.finditer(r'\bstruct\s+\w+\s*:[^{]*\bPreviewProvider\b[^{]*\{', skel):
            ranges.append((m.start(), match_brace(skel, m.end() - 1)))
    if lang in ('js', 'dart'):
        for m in re.finditer(r'\bif\s*\(\s*(?:__DEV__|kDebugMode|process\.env\.NODE_ENV\s*[!=]==?\s*["\']development["\'])'
                             r'\s*\)\s*', code):
            k = m.end()
            if k < len(skel) and skel[k] == '{':
                ranges.append((m.start(), match_brace(skel, k)))
            else:
                e = code.find('\n', k)
                ranges.append((m.start(), len(code) if e < 0 else e))
        for m in re.finditer(r'(?:__DEV__|kDebugMode)\s*(?:\?(?![.?])|&&)', code):
            e = code.find('\n', m.start())
            ranges.append((m.start(), len(code) if e < 0 else e))
    return ranges


def merge_ranges(ranges):
    out = []
    for a, b in sorted(ranges):
        if out and a <= out[-1][1]:
            out[-1][1] = max(out[-1][1], b)
        else:
            out.append([a, b])
    return out


def apply_mask(code, ranges):
    """把范围内除换行外的字符换成空格。返回 (新代码, 合并后的范围)。"""
    merged = merge_ranges(ranges)
    if not merged:
        return code, []
    parts, last = [], 0
    for a, b in merged:
        b = min(b, len(code))
        parts.append(code[last:a])
        parts.append(re.sub(r'[^\n]', ' ', code[a:b]))
        last = b
    parts.append(code[last:])
    return ''.join(parts), merged


def in_ranges(pos, merged):
    i = bisect_right(merged, [pos, float('inf')]) - 1
    return i >= 0 and merged[i][0] <= pos < merged[i][1]


# ------------------------------------------------------------------ 项目上下文
class Hit:
    __slots__ = ('rel', 'line', 'text', 'platform')

    def __init__(self, rel, line, text, platform):
        self.rel, self.line, self.text, self.platform = rel, line, text, platform


class Ctx:
    def __init__(self, root, cfg):
        self.root = root
        self.cfg = cfg
        self.files_scanned = 0
        self.hits = {}            # 特征名 → [Hit]
        self.ignores = {}         # rel → {行号: {规则}}
        self.plists = []          # (rel, dict, 是否 App 主 plist)
        self.manifests = []       # (rel, dict) 隐私清单
        self.pbx = {}             # INFOPLIST_KEY_ 生成的键 → 值
        self.pbx_raw = ''
        self.extra_keys = set()   # app.json / project.yml 里出现的键
        self.app_json = None
        self.app_json_text = ''
        self.localized_usage = {}  # 语言 → 键集合
        self.icon_sets = []       # (rel, 目录绝对路径)
        self.android_manifests = []  # (rel, text, 模块目录)
        self.has_ios = False
        self.has_android = False
        self.stacks = set()
        self.cjk_literals = 0
        self.bg_ids_code = []     # (rel, line, id)

    # 查询
    def get(self, name, platform='ios'):
        out = self.hits.get(name, [])
        if platform:
            out = [h for h in out if h.platform in (platform, 'shared', 'side')]
        return out

    def first(self, name, platform='ios'):
        h = self.get(name, platform)
        return h[0] if h else None

    def has(self, name, platform='ios'):
        return bool(self.get(name, platform))

    def main_plists(self):
        return [(r, d) for r, d, main in self.plists if main]

    def has_key(self, *keys):
        for _, d in self.main_plists():
            if any(k in d for k in keys):
                return True
        return any(k in self.pbx or k in self.extra_keys for k in keys)

    def key_values(self):
        """(键, 值, 文件, 行号)：主 plist 和 pbxproj 里能读到的字符串值。"""
        out = []
        for rel, d in self.main_plists():
            raw = read_text(os.path.join(self.root, rel)) or ''
            for k, v in d.items():
                line = 1
                idx = raw.find('<key>%s</key>' % k)
                if idx >= 0:
                    line = raw.count('\n', 0, idx) + 1
                out.append((k, v, rel, line))
        for k, v in self.pbx.items():
            idx = self.pbx_raw.find('INFOPLIST_KEY_' + k)
            out.append((k, v, self.pbx_rel, self.pbx_raw.count('\n', 0, idx) + 1 if idx >= 0 else 1))
        return out


def platform_of(rel, lang):
    parts = [p.lower() for p in rel.replace('\\', '/').split('/')]
    if 'android' in parts[:-1] or lang in ('kotlin', 'java'):
        return 'android'
    if 'ios' in parts[:-1] or lang in NATIVE:
        return 'ios'
    if len(parts) > 2 and parts[-3] == 'res' and parts[-2].startswith('values'):
        return 'android'
    return 'shared'


def is_side(rel_parts):
    if not rel_parts:
        return False
    top = rel_parts[0]
    return top.lower() in SIDE_DIR_NAMES or bool(SIDE_DIR_HINT.search(top))


def load_plist(path):
    try:
        with open(path, 'rb') as f:
            data = plistlib.load(f)
        return data if isinstance(data, dict) else None
    except Exception:
        return None


def collect(root, cfg):
    ctx = Ctx(root, cfg)
    ctx.pbx_rel = ''
    ignore_paths = [p.rstrip('/') + '/' for p in cfg.get('ignore_paths', [])]
    texts = []  # (rel, kind, lang, platform, raw)

    for dirpath, dirnames, filenames in os.walk(root):
        rel_dir = os.path.relpath(dirpath, root)
        rel_dir = '' if rel_dir == '.' else rel_dir.replace(os.sep, '/')
        keep = []
        for d in dirnames:
            low = d.lower()
            if d in SKIP_DIRS or SKIP_DIR_RE.match(d) or low.endswith(SKIP_SUFFIXES):
                continue
            if TEST_DIR_RE.match(d):
                continue
            full = os.path.join(dirpath, d)
            rel = (rel_dir + '/' + d) if rel_dir else d
            if any((rel + '/').startswith(p) for p in ignore_paths):
                continue
            if low.endswith('.xcodeproj'):
                pbx = os.path.join(full, 'project.pbxproj')
                raw = read_text(pbx, 3_000_000)
                if raw:
                    ctx.has_ios = True
                    ctx.pbx_raw += raw
                    ctx.pbx_rel = rel + '/project.pbxproj'
                continue
            if low.endswith('.xcassets'):
                for sub in os.listdir(full):
                    if sub.endswith('.appiconset') and sub.lower().startswith('appicon'):
                        ctx.icon_sets.append((rel + '/' + sub, os.path.join(full, sub)))
                continue
            keep.append(d)
        dirnames[:] = keep
        parts = rel_dir.split('/') if rel_dir else []
        side = is_side(parts)
        for fn in filenames:
            rel = (rel_dir + '/' + fn) if rel_dir else fn
            if any(rel.startswith(p) for p in ignore_paths):
                continue
            path = os.path.join(dirpath, fn)
            low = fn.lower()
            ext = os.path.splitext(low)[1]
            if fn == 'PrivacyInfo.xcprivacy':
                d = load_plist(path)
                if d is not None and not side:
                    ctx.manifests.append((rel, d))
                    ctx.has_ios = True
                continue
            if ext == '.plist' and (fn == 'Info.plist' or fn.endswith('-Info.plist')) and not side:
                d = load_plist(path)
                if d is not None:
                    main = 'NSExtension' not in d and d.get('CFBundlePackageType', 'APPL') in ('APPL', '$(PRODUCT_BUNDLE_PACKAGE_TYPE)')
                    ctx.plists.append((rel, d, main))
                    ctx.has_ios = True
                continue
            if fn == 'AndroidManifest.xml' and not side:
                raw = read_text(path)
                if raw:
                    ctx.android_manifests.append((rel, raw, dirpath))
                    ctx.has_android = True
                continue
            if low in ('app.json', 'app.config.js', 'app.config.ts') and not side:
                raw = read_text(path) or ''
                if '"expo"' in raw or 'expo' in raw[:2000]:
                    ctx.stacks.add('expo')
                    ctx.app_json_text += raw
                    if low == 'app.json':
                        try:
                            ctx.app_json = json.loads(raw)
                        except ValueError:
                            pass
                continue
            if low == 'project.yml' and not side:
                raw = read_text(path) or ''
                ctx.extra_keys.update(re.findall(r'\b(NS\w+UsageDescription|NFCReaderUsageDescription|'
                                                 r'ITSAppUsesNonExemptEncryption|UILaunchScreen|UILaunchStoryboardName)\s*:', raw))
                continue
            if low == 'pubspec.yaml' and not side:
                ctx.stacks.add('flutter')
                continue
            if low == 'package.json' and not side:
                raw = read_text(path) or ''
                if '"react-native"' in raw:
                    ctx.stacks.add('react-native')
                continue
            if ext == '.strings' or ext == '.xcstrings' or ext == '.arb' or \
                    (fn == 'strings.xml' and '/res/values' in '/' + rel) or \
                    (ext == '.json' and any(p.lower() in I18N_DIRS for p in parts)):
                if side:
                    continue
                raw = read_text(path)
                if raw is None:
                    continue
                if fn.startswith('InfoPlist.'):
                    _localized_usage(ctx, rel, raw, ext)
                texts.append((rel, 'text', None, platform_of(rel, None), raw))
                continue
            lang = LANG_BY_EXT.get(ext)
            if not lang:
                continue
            if TEST_FILE_RE.search(fn) or TOOL_CONFIG_RE.match(fn) or re.search(r'\.(?:min|bundle)\.m?js$|\.d\.ts$', low):
                continue
            raw = read_text(path)
            if raw is None:
                continue
            if len(raw) > 20000 and len(raw) / max(1, raw.count('\n') + 1) > 300:
                continue  # 压缩过的或打包产物
            kind = 'side' if side else 'code'
            texts.append((rel, kind, lang, 'side' if side else platform_of(rel, lang), raw))
            if not side:
                if lang == 'swift':
                    ctx.stacks.add('swiftui' if 'import SwiftUI' in raw else 'uikit')
                elif lang == 'objc':
                    ctx.stacks.add('objc')
                elif lang in ('kotlin', 'java'):
                    ctx.has_android = True

    if ctx.pbx_raw:
        for m in re.finditer(r'"?INFOPLIST_KEY_(\w+)(?:\[[^\]\n]*\])*"?\s*=\s*(?:"((?:\\.|[^"\\])*)"|([^;\n]*));', ctx.pbx_raw):
            ctx.pbx.setdefault(m.group(1), m.group(2) if m.group(2) is not None else (m.group(3) or '').strip())
    if ctx.app_json_text:
        ctx.has_ios = True
        ctx.extra_keys.update(re.findall(r'["\']?(NS\w+UsageDescription|NFCReaderUsageDescription|'
                                         r'ITSAppUsesNonExemptEncryption|UIBackgroundModes|UILaunchScreen)["\']?\s*:', ctx.app_json_text))
        if re.search(r'usesNonExemptEncryption', ctx.app_json_text):
            ctx.extra_keys.add('ITSAppUsesNonExemptEncryption')
        for plugin, keys in EXPO_PLUGIN_KEYS.items():
            if re.search(r'["\']%s["\']' % re.escape(plugin), ctx.app_json_text):
                ctx.extra_keys.update(keys)
        ctx.extra_keys.add('UILaunchScreen')
    if 'flutter' in ctx.stacks:
        ctx.extra_keys.add('UILaunchScreen')

    for rel, kind, lang, plat, raw in texts:
        _scan_text(ctx, rel, kind, lang, plat, raw)
        ctx.files_scanned += 1
    ctx.files_scanned += len(ctx.plists) + len(ctx.manifests) + len(ctx.android_manifests) + (1 if ctx.pbx_raw else 0)
    return ctx


def _localized_usage(ctx, rel, raw, ext):
    m = re.search(r'([\w-]+)\.lproj/', rel)
    if ext == '.strings' and m:
        keys = set(re.findall(r'"?(NS\w+UsageDescription)"?\s*=', raw))
        ctx.localized_usage.setdefault(m.group(1), set()).update(keys)
    elif ext == '.xcstrings':
        try:
            data = json.loads(raw)
        except ValueError:
            return
        for key, entry in (data.get('strings') or {}).items():
            for lang in ((entry or {}).get('localizations') or {}):
                ctx.localized_usage.setdefault(lang, set()).add(key)


def _scan_text(ctx, rel, kind, lang, plat, raw):
    line_starts = [0] + [m.end() for m in re.finditer('\n', raw)]

    def line_of(pos):
        return bisect_right(line_starts, pos)

    def line_text(ln):
        a = line_starts[ln - 1]
        b = line_starts[ln] - 1 if ln < len(line_starts) else len(raw)
        return raw[a:b].strip()[:140]

    ign = {}
    for m in IGNORE_RE.finditer(raw):
        ln = line_of(m.start())
        ids = {'*'} if m.group(1).lower() == 'all' else set(re.findall(r'[A-Z]{2,4}-\d{2}', m.group(1).upper()))
        for k in (ln, ln + 1):
            ign.setdefault(k, set()).update(ids)
    if ign:
        ctx.ignores[rel] = ign

    if kind == 'text':
        code, lit_spans, dbg = '', [(0, len(raw))], []
    else:
        code, skel, lit_spans = strip_code(raw, lang)
        code, dbg = apply_mask(code, debug_ranges(code, skel, lang))
        lit_spans = [(a, b) for a, b in lit_spans if not in_ranges(a, dbg)]
        if kind == 'code':
            ctx.cjk_literals += sum(1 for a, b in lit_spans if CJK.search(raw[a:b]))

    # 所有字符串拼成一段，每个特征只跑一次正则；拼接处用换行隔开，避免跨字符串误配
    lit_offsets, chunks, off = [], [], 0
    for a, b in lit_spans:
        lit_offsets.append(off)
        seg = raw[a:b].replace('\n', ' ')
        chunks.append(seg)
        off += len(seg) + 1
    lit_text = '\n'.join(chunks)

    def add(name, pos):
        lst = ctx.hits.setdefault(name, [])
        if len(lst) >= MAX_HITS:
            return
        ln = line_of(pos)
        if lst and lst[-1].rel == rel and lst[-1].line == ln:
            return
        lst.append(Hit(rel, ln, line_text(ln), plat))

    low_code = code.lower()
    low_lit = lit_text.lower()
    for name, _, where, opt in SIGNALS:
        rx = SIGNAL_RE[name]
        gate = SIGNAL_GATE[name]
        if gate:
            in_code = 'c' in where and kind in ('code', 'side') and any(g in low_code for g in gate)
            in_lit = 'l' in where and kind != 'side' and any(g in low_lit for g in gate)
            if not (in_code or in_lit):
                continue
        if kind == 'side':
            if 's' not in where:
                continue
        if 'n' in opt and lang not in NATIVE:
            continue
        if 'c' in where and kind in ('code', 'side'):
            for m in rx.finditer(code):
                add(name, m.start())
        if 'l' in where and kind != 'side' and lit_text:
            for m in rx.finditer(lit_text):
                k = bisect_right(lit_offsets, m.start()) - 1
                add(name, lit_spans[k][0] + (m.start() - lit_offsets[k]))

    if kind == 'code' and lang in NATIVE and 'BGTaskScheduler' in code:
        for m in re.finditer(r'(?:forTaskWithIdentifier:\s*@?"|registerForTaskWithIdentifier:\s*@")([^"]+)"', code):
            ctx.bg_ids_code.append((rel, line_of(m.start()), m.group(1)))


# ------------------------------------------------------------------ 规则
class Report:
    def __init__(self, ctx):
        self.ctx = ctx
        self.findings = []
        self.cfg_ignore = set(ctx.cfg.get('ignore', [])) | set((ctx.cfg.get('done') or {}).keys())

    def emit(self, rid, where=None, x='', **fmt):
        if rid in self.cfg_ignore:
            return
        rel, line, snippet = (where.rel, where.line, where.text) if isinstance(where, Hit) else (where or ('', 0, ''))
        ign = self.ctx.ignores.get(rel, {}).get(line, set())
        if rid in ign or '*' in ign:
            return
        level, guide, title, why, fix = RULES[rid]
        fmt = dict(fmt, x=x)
        f = {
            'id': rid, 'level': level, 'level_en': LEVEL_EN[level], 'guideline': guide,
            'title': title.format(**fmt) if '{' in title else title,
            'why': why.format(**fmt) if '{' in why else why,
            'fix': fix.format(**fmt) if '{' in fix else fix,
            'file': rel, 'line': line, 'code': snippet,
        }
        if not any(g['id'] == rid and g['title'] == f['title'] and g['file'] == rel and g['line'] == line
                   for g in self.findings):
            self.findings.append(f)


def run_rules(ctx, rep, region_cn):
    if ctx.has_ios:
        rules_privacy(ctx, rep)
        rules_permissions(ctx, rep, region_cn)
        rules_background(ctx, rep)
        rules_accounts(ctx, rep)
        rules_payments(ctx, rep)
        rules_ai(ctx, rep, region_cn)
        rules_build(ctx, rep)
        rules_config(ctx, rep)
    if ctx.has_android:
        rules_android(ctx, rep)
    if region_cn and ctx.has('game', None):
        rep.emit('CN-03', ctx.first('game', None))


def _hit_of(rel, line=1, text=''):
    return Hit(rel, line, text, 'ios')


def rules_privacy(ctx, rep):
    used = {}
    for cat in RR_CODES:
        h = ctx.first('rr_' + cat)
        if h:
            used[cat] = h
    declared, bad = {}, []
    for rel, d in ctx.manifests:
        for e in d.get('NSPrivacyAccessedAPITypes') or []:
            if not isinstance(e, dict):
                continue
            cat = str(e.get('NSPrivacyAccessedAPIType') or '').replace(RR_PREFIX, '')
            if not cat:
                continue
            reasons = [str(r) for r in (e.get('NSPrivacyAccessedAPITypeReasons') or [])]
            declared[cat] = rel
            valid = RR_CODES.get(cat)
            if not reasons:
                bad.append((rel, '%s 没填理由码' % cat))
            elif valid:
                wrong = [r for r in reasons if r not in valid]
                if wrong:
                    bad.append((rel, '%s 的 %s 不在允许列表（可用：%s）' % (cat, '、'.join(wrong), '、'.join(sorted(valid)))))
    expo_manifest = 'privacyManifests' in ctx.app_json_text
    if used and not ctx.manifests and not expo_manifest:
        h = sorted(used.values(), key=lambda h: (h.rel, h.line))[0]
        rep.emit('PRV-01', h, x='、'.join(used))
    elif used and ctx.manifests:
        for cat, h in used.items():
            if cat not in declared:
                rep.emit('PRV-02', h, x=cat)
    for rel, msg in bad:
        rep.emit('PRV-03', _hit_of(rel), x=msg)
    if not used:
        h = ctx.first('rr_UserDefaults_lib')
        if h and not ctx.manifests:
            rep.emit('PRV-04', h, x='UserDefaults（%s）' % h.text[:40])
    h = ctx.first('tracking_sdk')
    if h:
        miss = []
        if not ctx.has_key('NSUserTrackingUsageDescription'):
            miss.append(' NSUserTrackingUsageDescription')
        if not ctx.has('att_request'):
            miss.append('追踪授权弹窗调用')
        if miss:
            rep.emit('PRV-05', h, x='、'.join(m.strip() for m in miss))


def rules_permissions(ctx, rep, region_cn):
    for sig, label, keys, crash in PERMISSIONS:
        h = ctx.first(sig)
        if not h or ctx.has_key(*keys):
            continue
        if sig == 'photos_read' and ctx.has_key('NSPhotoLibraryAddUsageDescription') and not ctx.has('photos_read'):
            continue
        why = ('一请求这个权限 App 就会闪退，审核直接拒。' if crash else '系统不会弹授权框，功能用不了，审核会拒。')
        rep.emit('PRM-01', h, x=label, crash=why, key=' 或 '.join(keys[:2]))
    usage = []
    for k, v, rel, line in ctx.key_values():
        if not (k.endswith('UsageDescription')) or not isinstance(v, str):
            continue
        v2 = v.strip().strip('"')
        if v2.startswith('$('):
            continue
        usage.append(v2)
        short = len(v2) < (6 if CJK.search(v2) else 16)
        if not v2 or PLACEHOLDER_USAGE.search(v2) or short:
            rep.emit('PRM-02', _hit_of(rel, line, '%s = "%s"' % (k, v2[:60])), x='%s「%s」' % (k, v2[:30]))
        elif VAGUE_USAGE.search(v2) and not PURPOSE_WORDS.search(v2):
            rep.emit('PRM-03', _hit_of(rel, line, '%s = "%s"' % (k, v2[:60])), x='%s「%s」' % (k, v2[:30]))
    if region_cn and usage and not any(CJK.search(u) for u in usage):
        zh = any(lang.lower().startswith('zh') for lang in ctx.localized_usage)
        if not zh:
            rel = ctx.main_plists()[0][0] if ctx.main_plists() else ctx.pbx_rel
            rep.emit('PRM-04', _hit_of(rel))


def _bg_modes(ctx):
    modes, where = set(), None
    for rel, d in ctx.main_plists():
        for m in d.get('UIBackgroundModes') or []:
            modes.add(str(m))
            where = rel
    v = ctx.pbx.get('UIBackgroundModes')
    if v:
        modes.update(v.replace('"', '').split())
        where = where or ctx.pbx_rel
    for m in re.findall(r'UIBackgroundModes["\']?\s*:\s*\[([^\]]*)\]', ctx.app_json_text):
        modes.update(re.findall(r'["\']([\w-]+)["\']', m))
        where = where or 'app.json'
    return modes, where


def rules_background(ctx, rep):
    modes, where = _bg_modes(ctx)
    for mode in sorted(modes):
        sigs = BG_EVIDENCE.get(mode)
        if sigs and not any(ctx.has(s) for s in sigs):
            rep.emit('BG-01', _hit_of(where or '', 1, 'UIBackgroundModes: %s' % mode), x=mode)
    permitted = set()
    for _, d in ctx.main_plists():
        permitted.update(str(x) for x in (d.get('BGTaskSchedulerPermittedIdentifiers') or []))
    if ctx.has('bg_task_any') and not permitted and not ctx.has_key('BGTaskSchedulerPermittedIdentifiers'):
        rep.emit('BG-02', ctx.first('bg_task_any'), x='Info.plist 里没有 BGTaskSchedulerPermittedIdentifiers')
    elif permitted:
        for rel, line, tid in ctx.bg_ids_code:
            if tid not in permitted and not any(p.endswith('*') and tid.startswith(p[:-1]) for p in permitted):
                rep.emit('BG-02', _hit_of(rel, line, tid), x=tid)


def rules_accounts(ctx, rep):
    h = ctx.first('social_login')
    if h and not ctx.has('siwa'):
        rep.emit('ACC-01', h, x=re.sub(r'\s+', ' ', h.text)[:40])
    signup = ctx.first('signup') or ctx.first('signup_ui')
    if signup and not ctx.has('delete_account'):
        rep.emit('ACC-02', signup)
    login = ctx.first('login') or ctx.first('login_ui') or signup or h
    if login:
        rep.emit('ACC-03', login)


def rules_payments(ctx, rep):
    iap = ctx.first('iap')
    if iap:
        if not ctx.has('restore'):
            rep.emit('PAY-01', iap)
        sub = ctx.first('subscription') or ctx.first('subscription_ui')
        if sub:
            miss = [n for n, s in (('服务条款', 'terms'), ('隐私政策', 'privacy_link')) if not ctx.has(s)]
            if miss:
                rep.emit('PAY-02', sub, x='、'.join(miss))
            if not ctx.has('autorenew_text'):
                rep.emit('PAY-03', sub)
    ext = ctx.first('ext_payment')
    if ext and not iap:
        rep.emit('PAY-04', ext, x=re.sub(r'\s+', ' ', ext.text)[:40])
    h = ctx.first('web_purchase')
    if h:
        rep.emit('PAY-05', h)


def rules_ai(ctx, rep, region_cn):
    ai = ctx.first('ai_provider', None)
    if ai and not ctx.has('ai_consent'):
        rep.emit('AI-01', ai)
    ugc = ctx.first('ugc', None)
    if ugc and not ctx.has('moderation'):
        rep.emit('AI-02', ugc)
    if region_cn and ai:
        rep.emit('CN-01', ai)
        if not ctx.has('ai_label'):
            rep.emit('CN-02', ai)


def rules_build(ctx, rep):
    for h in ctx.get('dev_host')[:SHOW_PER_RULE]:
        rep.emit('NET-01', h)
    for _, d in ctx.main_plists():
        ats = d.get('NSAppTransportSecurity') or {}
        if isinstance(ats, dict) and ats.get('NSAllowsArbitraryLoads') is True:
            rep.emit('NET-02', _hit_of(_, 1, 'NSAllowsArbitraryLoads = YES'))
    if re.search(r'NSAllowsArbitraryLoads["\']?\s*:\s*true', ctx.app_json_text):
        rep.emit('NET-02', _hit_of('app.json', 1, 'NSAllowsArbitraryLoads: true'))
    seen = set()
    for h in ctx.get('http_url'):
        m = re.search(r'http://([A-Za-z0-9][A-Za-z0-9.-]*\.[A-Za-z]{2,})', h.text)
        host = m.group(1).lower() if m else ''
        if not host or host in HTTP_OK_HOSTS or 'xmlns' in h.text or host in seen:
            continue
        seen.add(host)
        rep.emit('NET-03', h, x=host)
    for h in ctx.get('secret'):
        if not SECRET_PLACEHOLDER.search(h.text):
            rep.emit('NET-04', h)
    for sig, rid in (('uiwebview', 'BLD-01'), ('private_api', 'BLD-02')):
        h = ctx.first(sig)
        if h:
            rep.emit(rid, h)
    for sig in ('placeholder', 'bypass'):
        for h in ctx.get(sig)[:3]:
            rep.emit('BLD-03', h)
    for sig, rid in (('coming_soon', 'BLD-04'), ('beta_words', 'BLD-05'), ('other_platform', 'BLD-06')):
        for h in ctx.get(sig)[:3]:
            rep.emit(rid, h)


def _png_info(path):
    try:
        with open(path, 'rb') as f:
            head = f.read(64 * 1024)
    except OSError:
        return None
    if not head.startswith(b'\x89PNG\r\n\x1a\n') or head[12:16] != b'IHDR':
        return None
    w = int.from_bytes(head[16:20], 'big')
    h = int.from_bytes(head[20:24], 'big')
    ctype = head[25]
    alpha = ctype in (4, 6) or (ctype == 3 and b'tRNS' in head)
    return w, h, alpha


def rules_config(ctx, rep):
    main = ctx.main_plists()
    anchor = main[0][0] if main else (ctx.pbx_rel or 'Info.plist')
    if not (main or ctx.pbx or ctx.app_json_text):
        return
    if not ctx.has_key('ITSAppUsesNonExemptEncryption'):
        rep.emit('CFG-01', _hit_of(anchor))
    if not ctx.has_key('UILaunchScreen', 'UILaunchStoryboardName', 'UILaunchScreen_Generation'):
        rep.emit('CFG-02', _hit_of(anchor))
    # iPad 方向
    families = re.findall(r'TARGETED_DEVICE_FAMILY\s*=\s*"?([\d,]+)"?;', ctx.pbx_raw)
    ipad = any('2' in f.split(',') for f in families) or bool(re.search(r'"supportsTablet"\s*:\s*true', ctx.app_json_text))
    if ipad:
        full = any(d.get('UIRequiresFullScreen') is True for _, d in main) or \
            ctx.pbx.get('UIRequiresFullScreen', '').upper() == 'YES'
        orients = set()
        for _, d in main:
            orients.update(d.get('UISupportedInterfaceOrientations~ipad') or d.get('UISupportedInterfaceOrientations') or [])
        pv = ctx.pbx.get('UISupportedInterfaceOrientations_iPad') or ''
        orients.update(pv.replace('"', '').split())
        four = {'UIInterfaceOrientationPortrait', 'UIInterfaceOrientationPortraitUpsideDown',
                'UIInterfaceOrientationLandscapeLeft', 'UIInterfaceOrientationLandscapeRight'}
        if orients and not full and not four <= orients and 'expo' not in ctx.stacks:
            rep.emit('CFG-03', _hit_of(anchor, 1, '支持的方向：%s' % '、'.join(sorted(o.replace('UIInterfaceOrientation', '')
                                                                                for o in orients))))
    # 图标
    for rel, path in ctx.icon_sets:
        try:
            with open(os.path.join(path, 'Contents.json'), encoding='utf-8') as f:
                images = json.load(f).get('images') or []
        except (OSError, ValueError):
            continue
        big = [im for im in images if im.get('size') == '1024x1024' and im.get('filename')]
        if not big:
            rep.emit('CFG-04', _hit_of(rel + '/Contents.json'), x='没有 1024×1024 的大图')
            continue
        for im in big:
            if im.get('appearances'):
                continue  # 深色、着色图标允许透明
            info = _png_info(os.path.join(path, im['filename']))
            if info is None:
                continue
            w, h, alpha = info
            if (w, h) != (1024, 1024):
                rep.emit('CFG-04', _hit_of(rel + '/' + im['filename']), x='大图是 %d×%d，不是 1024×1024' % (w, h))
            elif alpha:
                rep.emit('CFG-04', _hit_of(rel + '/' + im['filename']), x='1024 大图带透明通道（Alpha）')


def rules_android(ctx, rep):
    for rel, raw, mdir in ctx.android_manifests:
        perms = set()
        for m in re.finditer(r'<uses-permission[\w-]*\s[^>]*?android:name="android\.permission\.([A-Z_]+)"[^>]*>', raw):
            if 'tools:node="remove"' in m.group(0):
                continue
            perms.add(m.group(1))

        def at(token):
            i = raw.find(token)
            return Hit(rel, raw.count('\n', 0, i) + 1 if i >= 0 else 1, token, 'android')

        for p in sorted(perms):
            if p in PLAY_DECLARE:
                rep.emit('GP-02', at(p), x='%s（%s）' % (p, PLAY_DECLARE[p]))
            elif p.startswith('FOREGROUND_SERVICE_'):
                rep.emit('GP-02', at(p), x='%s（前台服务：%s）' % (p, p[len('FOREGROUND_SERVICE_'):].lower()))
        if 'android:permission="android.permission.BIND_ACCESSIBILITY_SERVICE"' in raw:
            rep.emit('GP-02', at('BIND_ACCESSIBILITY_SERVICE'), x='无障碍服务')
        if 'specialUse' in raw and 'PROPERTY_SPECIAL_USE_FGS_SUBTYPE' not in raw:
            rep.emit('GP-03', at('specialUse'))
        if 'SYSTEM_ALERT_WINDOW' in perms:
            rep.emit('GP-04', at('SYSTEM_ALERT_WINDOW'))
        if re.search(r'usesCleartextTraffic="true"', raw):
            rep.emit('GP-05', at('usesCleartextTraffic'))
        # targetSdk：在清单所在模块的 build.gradle 里找
        d = mdir
        for _ in range(4):
            for name in ('build.gradle.kts', 'build.gradle'):
                p = os.path.join(d, name)
                if os.path.isfile(p):
                    g = read_text(p) or ''
                    m = re.search(r'targetSdk(?:Version)?\s*(?:=\s*|\s+)(\d+)', g)
                    if m and int(m.group(1)) < PLAY_MIN_TARGET:
                        grel = os.path.relpath(p, ctx.root).replace(os.sep, '/')
                        rep.emit('GP-01', Hit(grel, g.count('\n', 0, m.start()) + 1, m.group(0), 'android'),
                                 x=m.group(1), need=PLAY_MIN_TARGET)
                    break
            else:
                d = os.path.dirname(d)
                continue
            break


# ------------------------------------------------------------------ 商店文案
META_LIMITS = {'name': 30, 'subtitle': 30, 'keywords': 100, 'promotional_text': 170, 'description': 4000}
META_NAMES = {'name': '名称', 'subtitle': '副标题', 'keywords': '关键词', 'promotional_text': '推广文本',
              'description': '描述', 'privacy_url': '隐私政策链接', 'support_url': '技术支持链接'}


def load_meta(path):
    """返回 {语言: {字段: 文本}}。支持 fastlane metadata 目录，或 JSON（单语言或按语言分组）。"""
    out = {}
    if os.path.isfile(path):
        with open(path, encoding='utf-8') as f:
            data = json.load(f)
        if any(isinstance(v, dict) for v in data.values()):
            return {k: v for k, v in data.items() if isinstance(v, dict)}
        return {'default': data}
    for loc in sorted(os.listdir(path)):
        d = os.path.join(path, loc)
        if not os.path.isdir(d):
            continue
        fields = {}
        for field in list(META_LIMITS) + ['privacy_url', 'support_url']:
            p = os.path.join(d, field + '.txt')
            if os.path.isfile(p):
                fields[field] = (read_text(p) or '').strip()
        if fields:
            out[loc] = fields
    return out


def rules_meta(rep, meta_path):
    try:
        meta = load_meta(meta_path)
    except (OSError, ValueError) as e:
        raise SystemExit('读不了商店文案：%s' % e)
    url_ok = re.compile(r'^https://[A-Za-z0-9-]+(?:\.[A-Za-z0-9-]+)+(?:[/?#]\S*)?$')
    for loc, f in meta.items():
        def hit(field):
            return Hit('%s/%s' % (loc, field), 1, (f.get(field) or '')[:80], 'ios')
        for field, limit in META_LIMITS.items():
            v = f.get(field) or ''
            if len(v) > limit:
                rep.emit('META-01', hit(field), x='%s %s 有 %d 个字符（上限 %d）' % (loc, META_NAMES[field], len(v), limit))
        for field in ('name', 'subtitle', 'keywords', 'promotional_text', 'description'):
            v = f.get(field) or ''
            m = re.search(r'安卓|Android|Google Play|谷歌商店|应用宝|华为应用市场', v, re.I)
            if m:
                rep.emit('META-02', hit(field), x='%s %s里的「%s」' % (loc, META_NAMES[field], m.group(0)))
            m = re.search(r'#\s?1\b|No\.\s?1\b|\bnumber one\b|排名第一|第一名|全网(?:最|第一)|最(?:好|佳|强|优)|顶级|国家级|世界级|史上最', v, re.I)
            if m:
                rep.emit('META-03', hit(field), x='%s %s里的「%s」' % (loc, META_NAMES[field], m.group(0)))
        for field in ('name', 'subtitle'):
            m = re.search(r'免费|限免|\bfree\b|[$¥￥]\s?\d|\d+\s?元|折扣|特价', f.get(field) or '', re.I)
            if m:
                rep.emit('META-05', hit(field), x='%s %s里的「%s」' % (loc, META_NAMES[field], m.group(0)))
        for field in ('privacy_url', 'support_url'):
            if field in f or loc == 'default':
                if not url_ok.match(f.get(field) or ''):
                    rep.emit('META-04', hit(field), x='%s %s' % (loc, META_NAMES[field]))


# ------------------------------------------------------------------ 隐私标签提示
LABEL_HINTS = [
    (('microphone', 'speech'), '音频数据（用户内容）'),
    (('camera', 'photos_read', 'photos_add'), '照片或视频（用户内容）'),
    (('contacts',), '通讯录'),
    (('location',), '位置（精确或粗略）'),
    (('health',), '健康与健身'),
    (('ai_provider', 'ugc'), '其他用户内容（发给 AI 或发布出去的文字）'),
    (('signup', 'signup_ui', 'login', 'social_login'), '联系信息（邮箱、手机号）和用户 ID'),
    (('iap',), '购买记录'),
    (('tracking_sdk',), '设备 ID、广告数据，并勾选「用于追踪」'),
    (('crash_sdk',), '崩溃数据（诊断）'),
    (('analytics_sdk',), '产品交互（使用数据）'),
]


def label_hints(ctx):
    out = []
    for sigs, label in LABEL_HINTS:
        if any(ctx.has(s, None) for s in sigs):
            out.append(label)
    return out


# ------------------------------------------------------------------ 主流程
def load_config(root):
    p = os.path.join(root, '.review-check.json')
    if not os.path.isfile(p):
        return {}
    try:
        with open(p, encoding='utf-8') as f:
            data = json.load(f)
        return data if isinstance(data, dict) else {}
    except (OSError, ValueError) as e:
        raise SystemExit('.review-check.json 格式不对：%s' % e)


def detect_cn(ctx):
    for _, d in ctx.main_plists():
        if str(d.get('CFBundleDevelopmentRegion', '')).lower().startswith('zh'):
            return True
    if re.search(r'developmentRegion\s*=\s*"?zh', ctx.pbx_raw):
        return True
    if any(lang.lower().startswith('zh') for lang in ctx.localized_usage):
        return True
    return ctx.cjk_literals >= 20


def scan(root, meta=None, region='auto'):
    root = os.path.abspath(root)
    if not os.path.isdir(root):
        raise SystemExit('找不到项目目录：%s' % root)
    cfg = load_config(root)
    t0 = time.time()
    ctx = collect(root, cfg)
    region = cfg.get('region', region) if region == 'auto' else region
    region_cn = detect_cn(ctx) if region == 'auto' else region == 'cn'
    rep = Report(ctx)
    run_rules(ctx, rep, region_cn)
    if meta:
        rules_meta(rep, meta)
    rep.findings.sort(key=lambda f: (RANK[f['level']], f['id'], f['file'], f['line']))
    counts = {lv: sum(1 for f in rep.findings if f['level'] == lv) for lv in LEVELS}
    manual = list(MANUAL_COMMON) + (MANUAL_IOS if ctx.has_ios or not ctx.has_android else []) + \
        (MANUAL_ANDROID if ctx.has_android else []) + \
        (MANUAL_CN if region_cn and ctx.has_ios else []) + \
        (MANUAL_ANDROID_CN if region_cn and ctx.has_android else [])
    return {
        'tool': 'app-review-check', 'version': VERSION, 'project': root,
        'platforms': [p for p, ok in (('iOS', ctx.has_ios), ('Android', ctx.has_android)) if ok],
        'stacks': sorted(ctx.stacks), 'region_cn': region_cn,
        'files_scanned': ctx.files_scanned, 'ms': int((time.time() - t0) * 1000),
        'counts': counts, 'findings': rep.findings, 'manual_checks': manual,
        'privacy_labels': label_hints(ctx) if ctx.has_ios else [],
        'done': cfg.get('done') or {},
    }


def verdict(result, strict=False):
    c = result['counts']
    if c['必拒'] or (strict and c['高危']):
        return '拦下', 2
    if c['高危'] or c['卡点']:
        return '有风险', 0
    return '通过', 0


def format_text(result, strict=False):
    v, _ = verdict(result, strict)
    c = result['counts']
    out = ['过审体检 %s · App 提审前自查' % result['version'],
           '项目：%s' % result['project'],
           '平台：%s　技术栈：%s　中国区检查：%s' % ('、'.join(result['platforms']) or '没认出来',
                                        '、'.join(result['stacks']) or '-', '开' if result['region_cn'] else '关'),
           '扫描 %d 个文件，用时 %.2f 秒' % (result['files_scanned'], result['ms'] / 1000),
           '结论：%s —— 必拒 %d · 高危 %d · 卡点 %d · 提醒 %d' % (v, c['必拒'], c['高危'], c['卡点'], c['提醒']), '']
    if not result['platforms']:
        out.append('没找到 iOS 或 Android 项目（Info.plist、.xcodeproj、app.json、AndroidManifest.xml）。确认目录对不对。')
        out.append('')
    shown = {}
    for f in result['findings']:
        shown[f['id']] = shown.get(f['id'], 0) + 1
        if shown[f['id']] > SHOW_PER_RULE:
            continue
        out.append('【%s】%s  %s' % (f['level'], f['id'], f['title']))
        out.append('  条款：%s' % f['guideline'])
        if f['file']:
            out.append('  位置：%s%s' % (f['file'], ':%d' % f['line'] if f['line'] else ''))
        if f['code']:
            out.append('  代码：%s' % f['code'])
        out.append('  后果：%s' % f['why'])
        out.append('  修法：%s' % f['fix'])
        out.append('')
    for rid, n in shown.items():
        if n > SHOW_PER_RULE:
            out.append('（%s 还有 %d 处没列出，用 --json 看全部）' % (rid, n - SHOW_PER_RULE))
    if result['done']:
        out.append('已登记办好的事项：')
        for k, v in result['done'].items():
            out.append('  %s：%s' % (k, v))
        out.append('')
    if result['privacy_labels']:
        out.append('隐私标签提示（App Store Connect →「App 隐私」里应该申报的数据）：')
        for x in result['privacy_labels']:
            out.append('  · %s' % x)
        out.append('')
    out.append('扫描证明不了、要人工确认的事：')
    for i, m in enumerate(result['manual_checks'], 1):
        out.append('  %d. %s' % (i, m))
    return '\n'.join(out)


def list_rules():
    lines = []
    for rid, (lv, guide, title, _, _) in RULES.items():
        lines.append('%-8s %s  %-24s %s' % (rid, lv, guide, re.sub(r'[：:]?\s*\{x\}|（\{x\}）|\{x\}', '', title)))
    return '\n'.join(lines)


def main(argv):
    args = list(argv)
    if '--version' in args:
        print('app-review-check', VERSION)
        return 0
    if '--rules' in args:
        print(list_rules())
        return 0
    want_json = '--json' in args
    strict = '--strict' in args
    meta = region = None
    rest = []
    i = 0
    while i < len(args):
        a = args[i]
        if a in ('--json', '--strict'):
            pass
        elif a in ('--meta', '--region'):
            if i + 1 >= len(args):
                print('%s 后面要跟参数' % a, file=sys.stderr)
                return 1
            if a == '--meta':
                meta = args[i + 1]
            else:
                region = args[i + 1]
            i += 1
        elif a in ('-h', '--help'):
            print(__doc__)
            return 0
        elif a.startswith('-'):
            print('不认识的参数：%s' % a, file=sys.stderr)
            return 1
        else:
            rest.append(a)
        i += 1
    if region not in (None, 'cn', 'global', 'auto'):
        print('--region 只能是 cn、global 或 auto', file=sys.stderr)
        return 1
    try:
        result = scan(rest[0] if rest else '.', meta=meta, region=region or 'auto')
    except SystemExit as e:
        print(str(e), file=sys.stderr)
        return 1
    v, code = verdict(result, strict)
    if want_json:
        result['verdict'] = v
        print(json.dumps(result, ensure_ascii=False, indent=2))
    else:
        print(format_text(result, strict))
    return code


if __name__ == '__main__':
    sys.exit(main(sys.argv[1:]))
