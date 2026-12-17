"""过审体检的测试：每条规则至少一个「该报」和一个「不该报」的小项目。

运行：python3 -I -m unittest discover -s tests
"""
import json
import os
import plistlib
import shutil
import struct
import sys
import tempfile
import unittest
import zlib

sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'scripts'))
import review_check as rc  # noqa: E402

BASE_PLIST = {
    'CFBundleIdentifier': 'com.example.demo', 'CFBundlePackageType': 'APPL',
    'CFBundleDevelopmentRegion': 'en', 'ITSAppUsesNonExemptEncryption': False,
    'UILaunchScreen': {}, 'UISupportedInterfaceOrientations': ['UIInterfaceOrientationPortrait'],
}
FULL_MANIFEST = {'NSPrivacyAccessedAPITypes': [
    {'NSPrivacyAccessedAPIType': 'NSPrivacyAccessedAPICategoryUserDefaults', 'NSPrivacyAccessedAPITypeReasons': ['CA92.1']},
]}


def png(path, w, h, alpha):
    def chunk(t, d):
        return struct.pack('>I', len(d)) + t + d + struct.pack('>I', zlib.crc32(t + d) & 0xffffffff)
    ctype = 6 if alpha else 2
    row = b'\x00' + (b'\x00' * (4 if alpha else 3)) * w
    data = b'\x89PNG\r\n\x1a\n' + chunk(b'IHDR', struct.pack('>IIBBBBB', w, h, 8, ctype, 0, 0, 0)) + \
        chunk(b'IDAT', zlib.compress(row * h)) + chunk(b'IEND', b'')
    with open(path, 'wb') as f:
        f.write(data)


class Case(unittest.TestCase):
    def setUp(self):
        self.root = tempfile.mkdtemp(prefix='rc-')

    def tearDown(self):
        shutil.rmtree(self.root, ignore_errors=True)

    def write(self, rel, text):
        p = os.path.join(self.root, rel)
        os.makedirs(os.path.dirname(p), exist_ok=True)
        with open(p, 'w', encoding='utf-8') as f:
            f.write(text)

    def plist(self, rel='App/Info.plist', **extra):
        d = dict(BASE_PLIST)
        d.update(extra)
        p = os.path.join(self.root, rel)
        os.makedirs(os.path.dirname(p), exist_ok=True)
        with open(p, 'wb') as f:
            plistlib.dump(d, f)

    def manifest(self, data=None, rel='App/PrivacyInfo.xcprivacy'):
        p = os.path.join(self.root, rel)
        os.makedirs(os.path.dirname(p), exist_ok=True)
        with open(p, 'wb') as f:
            plistlib.dump(data if data is not None else FULL_MANIFEST, f)

    def app(self, swift='', **plist_extra):
        """一个基本合规的 iOS 小项目，再加一段 Swift。"""
        self.plist(**plist_extra)
        self.manifest()
        self.write('App/Main.swift', 'import SwiftUI\nlet d = UserDefaults.standard\n' + swift)

    def scan(self, region='global', meta=None):
        return rc.scan(self.root, meta=meta, region=region)

    def ids(self, region='global', meta=None):
        return [f['id'] for f in self.scan(region, meta)['findings']]


class TestBaseline(Case):
    def test_clean_app_passes(self):
        self.app('struct V: View { var body: some View { Text("Hello") } }\n')
        r = self.scan()
        self.assertEqual(r['findings'], [], [f['id'] for f in r['findings']])
        self.assertEqual(rc.verdict(r)[0], '通过')

    def test_no_project_found(self):
        self.write('notes.txt', 'hi')
        r = self.scan()
        self.assertEqual(r['platforms'], [])
        self.assertIn('没找到', rc.format_text(r))


class TestPrivacy(Case):
    def test_missing_manifest(self):
        self.plist()
        self.write('App/Main.swift', 'let d = UserDefaults.standard\n')
        self.assertIn('PRV-01', self.ids())

    def test_category_missing_from_manifest(self):
        self.app('let free = try? url.resourceValues(forKeys: [.volumeAvailableCapacityForImportantUsageKey])\n')
        self.assertIn('PRV-02', self.ids())

    def test_bad_reason_code(self):
        self.app()
        self.manifest({'NSPrivacyAccessedAPITypes': [
            {'NSPrivacyAccessedAPIType': 'NSPrivacyAccessedAPICategoryUserDefaults',
             'NSPrivacyAccessedAPITypeReasons': ['ZZZZ.1']}]})
        self.assertIn('PRV-03', self.ids())

    def test_comment_does_not_count(self):
        self.plist()
        self.write('App/Main.swift', '// UserDefaults 以后再用\n/* systemUptime */\nlet x = 1\n')
        self.assertNotIn('PRV-01', self.ids())

    def test_tracking_sdk_without_att(self):
        self.app('import AppsFlyerLib\nAppsFlyerLib.shared().start()\n')
        self.assertIn('PRV-05', self.ids())

    def test_tracking_sdk_with_att(self):
        self.app('import AppsFlyerLib\nATTrackingManager.requestTrackingAuthorization { _ in }\n',
                 NSUserTrackingUsageDescription='用于衡量广告效果，不会出售你的个人信息。')
        self.assertNotIn('PRV-05', self.ids())


class TestPermissions(Case):
    def test_microphone_missing(self):
        self.app('AVAudioApplication.requestRecordPermission { _ in }\n')
        r = self.scan()
        f = [x for x in r['findings'] if x['id'] == 'PRM-01'][0]
        self.assertIn('麦克风', f['title'])
        self.assertIn('闪退', f['why'])

    def test_microphone_present(self):
        self.app('AVAudioApplication.requestRecordPermission { _ in }\n',
                 NSMicrophoneUsageDescription='长按说话时用麦克风录下你的声音，用来识别单词。')
        self.assertNotIn('PRM-01', self.ids())

    def test_key_from_build_settings(self):
        self.app('let s = AVCaptureSession()\n')
        self.write('Demo.xcodeproj/project.pbxproj',
                   'INFOPLIST_KEY_NSCameraUsageDescription = "拍下书页上的单词，加入生词本";\n')
        self.assertNotIn('PRM-01', self.ids())

    def test_expo_plugin_provides_key(self):
        self.write('app.json', json.dumps({'expo': {'plugins': ['expo-camera'],
                                                    'ios': {'config': {'usesNonExemptEncryption': False}}}}))
        self.write('src/Cam.tsx', "import { CameraView } from 'expo-camera';\n")
        self.assertNotIn('PRM-01', self.ids())

    def test_placeholder_usage(self):
        self.app(NSCameraUsageDescription='TODO')
        self.assertIn('PRM-02', self.ids())

    def test_vague_usage(self):
        self.app(NSCameraUsageDescription='需要访问你的相机权限')
        self.assertIn('PRM-03', self.ids())

    def test_english_only_usage_in_chinese_app(self):
        self.app('let t = "开始学习"\n', CFBundleDevelopmentRegion='zh-Hans',
                 NSCameraUsageDescription='Takes photos of book pages to add words.')
        self.assertIn('PRM-04', self.ids(region='auto'))

    def test_debug_only_code_ignored(self):
        self.app('#if DEBUG\nlet s = AVCaptureSession()\n#endif\n')
        self.assertNotIn('PRM-01', self.ids())

    def test_preview_ignored(self):
        self.app('#Preview {\n  CameraPreview(session: AVCaptureSession())\n}\n')
        self.assertNotIn('PRM-01', self.ids())


class TestBackground(Case):
    def test_unused_mode(self):
        self.app(UIBackgroundModes=['audio'])
        self.assertIn('BG-01', self.ids())

    def test_used_mode(self):
        self.app('let p = AVAudioPlayer()\n', UIBackgroundModes=['audio'])
        self.assertNotIn('BG-01', self.ids())

    def test_task_id_not_permitted(self):
        self.app('BGTaskScheduler.shared.register(forTaskWithIdentifier: "com.a.refresh", using: nil) { t in\n'
                 '  (t as! BGAppRefreshTask).setTaskCompleted(success: true) }\n',
                 UIBackgroundModes=['fetch'], BGTaskSchedulerPermittedIdentifiers=['com.a.other'])
        self.assertIn('BG-02', self.ids())

    def test_task_id_permitted(self):
        self.app('BGTaskScheduler.shared.register(forTaskWithIdentifier: "com.a.refresh", using: nil) { t in\n'
                 '  (t as! BGAppRefreshTask).setTaskCompleted(success: true) }\n',
                 UIBackgroundModes=['fetch'], BGTaskSchedulerPermittedIdentifiers=['com.a.refresh'])
        self.assertNotIn('BG-02', self.ids())


class TestAccounts(Case):
    def test_wechat_login_without_apple(self):
        self.app('let req = SendAuthReq()\n')
        self.assertIn('ACC-01', self.ids())

    def test_wechat_login_with_apple(self):
        self.app('let req = SendAuthReq()\nlet p = ASAuthorizationAppleIDProvider()\n')
        self.assertNotIn('ACC-01', self.ids())

    def test_signup_without_delete(self):
        self.app('Button("立即注册") { }\n')
        self.assertIn('ACC-02', self.ids())

    def test_signup_with_delete_in_strings_file(self):
        self.app('Button("立即注册") { }\n')
        self.write('App/zh-Hans.lproj/Localizable.strings', '"settings.delete" = "注销账号";\n')
        self.assertNotIn('ACC-02', self.ids())


class TestPayments(Case):
    def test_iap_without_restore(self):
        self.app('let ps = try await Product.products(for: ["pro"])\n')
        self.assertIn('PAY-01', self.ids())

    def test_iap_with_restore(self):
        self.app('let ps = try await Product.products(for: ["pro"])\ntry await AppStore.sync()\n')
        self.assertNotIn('PAY-01', self.ids())

    def test_review_prompt_is_not_iap(self):
        self.app('import StoreKit\nSKStoreReviewController.requestReview(in: scene)\n')
        self.assertNotIn('PAY-01', self.ids())

    def test_subscription_page_missing_terms_and_renewal(self):
        self.app('let ps = try await Product.products(for: ["pro"])\ntry await AppStore.sync()\n'
                 'Text("开通会员，连续包月")\n')
        ids = self.ids()
        self.assertIn('PAY-02', ids)
        self.assertIn('PAY-03', ids)

    def test_subscription_page_complete(self):
        self.app('let ps = try await Product.products(for: ["pro"])\ntry await AppStore.sync()\n'
                 'Text("连续包月，到期自动续订，可随时取消")\nLink("服务条款", destination: t)\n'
                 'Link("隐私政策", destination: p)\n')
        ids = self.ids()
        self.assertNotIn('PAY-02', ids)
        self.assertNotIn('PAY-03', ids)

    def test_external_payment_without_iap(self):
        self.app('let c = STPPaymentHandler.shared()\nimport Stripe\n')
        self.assertIn('PAY-04', self.ids())


class TestAI(Case):
    def test_ai_in_server_dir_without_consent(self):
        self.app('let url = URL(string: "https://proxy.example.com/chat")\n')
        self.write('CloudProxy/index.js', 'fetch("https://api.deepseek.com/chat/completions")\n')
        ids = self.ids(region='cn')
        self.assertIn('AI-01', ids)
        self.assertIn('CN-01', ids)
        self.assertIn('CN-02', ids)

    def test_ai_with_consent_and_label(self):
        self.app('Text("你的输入会发送给第三方 AI 服务商生成回复")\nText("AI 生成")\nButton("举报") {}\n')
        self.write('CloudProxy/index.js', 'fetch("https://api.deepseek.com/chat/completions")\n')
        ids = self.ids(region='cn')
        self.assertNotIn('AI-01', ids)
        self.assertNotIn('CN-02', ids)
        self.assertNotIn('AI-02', ids)

    def test_done_in_config(self):
        self.app()
        self.write('CloudProxy/index.js', 'fetch("https://api.deepseek.com/chat/completions")\n')
        self.write('.review-check.json', json.dumps({'done': {'CN-01': '已登记'}}, ensure_ascii=False))
        r = self.scan(region='cn')
        self.assertNotIn('CN-01', [f['id'] for f in r['findings']])
        self.assertIn('CN-01', rc.format_text(r))

    def test_server_secret_not_reported(self):
        self.app()
        self.write('server/main.js', 'const k = "sk-ant-' + 'a' * 40 + '"\n')
        self.assertNotIn('NET-04', self.ids())


class TestBuild(Case):
    def test_dev_host(self):
        self.app('let base = "http://192.168.1.20:8080"\n')
        self.assertIn('NET-01', self.ids())

    def test_dev_host_in_debug(self):
        self.app('#if DEBUG\nlet base = "http://localhost:8080"\n#else\nlet base = "https://api.a.com"\n#endif\n')
        self.assertNotIn('NET-01', self.ids())

    def test_js_dev_branch(self):
        self.write('app.json', json.dumps({'expo': {'ios': {'config': {'usesNonExemptEncryption': False}}}}))
        self.write('src/api.ts', "const base = __DEV__ ? 'http://localhost:3000' : 'https://api.a.com';\n"
                                 "if (__DEV__) {\n  fetch('http://10.0.2.2:3000')\n}\n")
        self.assertNotIn('NET-01', self.ids())

    def test_secret(self):
        self.app('let key = "sk-proj-' + 'A1b2' * 10 + '"\n')
        self.assertIn('NET-04', self.ids())

    def test_secret_placeholder(self):
        self.app('let key = "sk-your-key-here-xxxxxxxxxxxxxxxxxxxxxxxxxxxxxx"\n')
        self.assertNotIn('NET-04', self.ids())

    def test_http_xmlns_ignored(self):
        self.app('let ns = "http://www.w3.org/2000/svg"\n')
        self.assertNotIn('NET-03', self.ids())

    def test_ats_disabled(self):
        self.app(NSAppTransportSecurity={'NSAllowsArbitraryLoads': True})
        self.assertIn('NET-02', self.ids())

    def test_uiwebview_and_comment(self):
        self.app('// 以前用的 UIWebView 已经换掉\nlet w = WKWebView()\n')
        self.assertNotIn('BLD-01', self.ids())
        self.write('App/Old.swift', 'let w = UIWebView()\n')
        self.assertIn('BLD-01', self.ids())

    def test_ui_words(self):
        self.app('Text("该功能敬请期待")\nText("Beta")\nText("安卓用户请到应用宝下载")\n')
        ids = self.ids()
        for rid in ('BLD-04', 'BLD-05', 'BLD-06'):
            self.assertIn(rid, ids)

    def test_ignore_comment(self):
        self.app('Text("该功能敬请期待") // review-check: ignore BLD-04\n')
        self.assertNotIn('BLD-04', self.ids())

    def test_ignore_paths(self):
        self.app()
        self.write('Playground/Old.swift', 'let w = UIWebView()\n')
        self.write('.review-check.json', json.dumps({'ignore_paths': ['Playground/']}))
        self.assertNotIn('BLD-01', self.ids())

    def test_test_dirs_skipped(self):
        self.app()
        self.write('AppUITests/Flow.swift', 'let base = "http://localhost:8080"\n')
        self.assertNotIn('NET-01', self.ids())


class TestConfig(Case):
    def test_encryption_key_missing(self):
        d = dict(BASE_PLIST)
        del d['ITSAppUsesNonExemptEncryption']
        p = os.path.join(self.root, 'App/Info.plist')
        os.makedirs(os.path.dirname(p))
        with open(p, 'wb') as f:
            plistlib.dump(d, f)
        self.manifest()
        self.assertIn('CFG-01', self.ids())

    def test_ipad_orientations(self):
        self.app()
        self.write('Demo.xcodeproj/project.pbxproj', 'TARGETED_DEVICE_FAMILY = "1,2";\n')
        self.assertIn('CFG-03', self.ids())

    def test_iphone_only(self):
        self.app()
        self.write('Demo.xcodeproj/project.pbxproj', 'TARGETED_DEVICE_FAMILY = 1;\n')
        self.assertNotIn('CFG-03', self.ids())

    def _icon(self, alpha, size=1024):
        d = os.path.join(self.root, 'App/Assets.xcassets/AppIcon.appiconset')
        os.makedirs(d)
        with open(os.path.join(d, 'Contents.json'), 'w') as f:
            json.dump({'images': [{'filename': 'icon.png', 'idiom': 'universal', 'platform': 'ios',
                                   'size': '1024x1024'}]}, f)
        png(os.path.join(d, 'icon.png'), size, size, alpha)

    def test_icon_alpha(self):
        self.app()
        self._icon(alpha=True)
        self.assertIn('CFG-04', self.ids())

    def test_icon_ok(self):
        self.app()
        self._icon(alpha=False)
        self.assertNotIn('CFG-04', self.ids())


class TestAndroid(Case):
    def android(self, manifest_body, target=36):
        self.write('app/src/main/AndroidManifest.xml',
                   '<manifest xmlns:android="http://schemas.android.com/apk/res/android">\n%s\n</manifest>\n' % manifest_body)
        self.write('app/build.gradle.kts', 'android {\n  defaultConfig {\n    targetSdk = %d\n  }\n}\n' % target)
        self.write('app/src/main/java/com/a/Main.kt', 'class Main\n')

    def test_old_target(self):
        self.android('', target=34)
        self.assertIn('GP-01', self.ids())

    def test_special_use_fgs(self):
        self.android('<uses-permission android:name="android.permission.FOREGROUND_SERVICE_SPECIAL_USE"/>\n'
                     '<uses-permission android:name="android.permission.SYSTEM_ALERT_WINDOW"/>\n'
                     '<service android:name=".S" android:foregroundServiceType="specialUse"/>')
        ids = self.ids()
        for rid in ('GP-02', 'GP-03', 'GP-04'):
            self.assertIn(rid, ids)
        self.assertNotIn('GP-01', ids)

    def test_android_checklist_has_no_app_store_items(self):
        self.android('')
        manual = self.scan()['manual_checks']
        self.assertFalse(any('App Store Connect' in m or 'Xcode' in m for m in manual), manual)
        self.assertTrue(any('数据安全' in m for m in manual))

    def test_removed_permission_ignored(self):
        self.android('<uses-permission android:name="android.permission.QUERY_ALL_PACKAGES" tools:node="remove"/>')
        self.assertNotIn('GP-02', self.ids())


class TestMeta(Case):
    def test_meta_rules(self):
        self.app()
        meta = os.path.join(self.root, 'meta.json')
        with open(meta, 'w', encoding='utf-8') as f:
            json.dump({'zh-Hans': {'name': '最好的背单词 App 限免', 'subtitle': '安卓也能用',
                                   'keywords': 'a' * 120, 'privacy_url': 'http://a.com',
                                   'support_url': 'https://a.com/support'}}, f, ensure_ascii=False)
        ids = self.ids(meta=meta)
        for rid in ('META-01', 'META-02', 'META-03', 'META-04', 'META-05'):
            self.assertIn(rid, ids)


class TestCli(Case):
    def test_exit_codes_and_json(self):
        self.app('let s = AVCaptureSession()\n')
        from io import StringIO
        from contextlib import redirect_stdout
        buf = StringIO()
        with redirect_stdout(buf):
            code = rc.main([self.root, '--json', '--region', 'global'])
        self.assertEqual(code, 2)
        data = json.loads(buf.getvalue())
        self.assertEqual(data['verdict'], '拦下')

    def test_rules_listing(self):
        from io import StringIO
        from contextlib import redirect_stdout
        buf = StringIO()
        with redirect_stdout(buf):
            self.assertEqual(rc.main(['--rules']), 0)
        self.assertIn('PRV-01', buf.getvalue())

    def test_prefilter_never_changes_result(self):
        self.app('let s = AVCaptureSession()\nText("该功能敬请期待")\nlet b = "http://localhost:3000"\n')
        with_gate = self.ids()
        saved = dict(rc.SIGNAL_GATE)
        try:
            for k in rc.SIGNAL_GATE:
                rc.SIGNAL_GATE[k] = None
            self.assertEqual(self.ids(), with_gate)
        finally:
            rc.SIGNAL_GATE.update(saved)


if __name__ == '__main__':
    unittest.main()
