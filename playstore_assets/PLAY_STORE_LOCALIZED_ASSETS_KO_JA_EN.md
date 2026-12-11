# 🌍 Google Play Store 다국어 출시 애셋 가이드 (한국어 · 日本語 · English)

Google Play Console에 바로 복사·붙여넣기 할 수 있도록 **글자 수 제한(앱 이름 30자 / 간단한 설명 80자 / 자세한 설명 4,000자 / 출시 노트 500자)**에 맞춰 정리했습니다.

---

## 1. 기본 스토어 설정 (공통)

| 항목 | 입력 값 |
| :--- | :--- |
| **패키지명 (Application ID)** | `com.minsoojun.kakaostickerstudio` |
| **최신 번들 (AAB)** | `kakao-sticker-studio-v6.0-playstore.aab` (`versionCode: 20`, `versionName: 6.0`, `targetSdk: 36`) |
| **기본 언어** | `한국어 (대한민국) — ko-KR` 또는 `English (United States) — en-US` |
| **추가 번역 언어** | `한국어 (ko-KR)`, `日本語 (ja-JP)`, `English (en-US)` |
| **카테고리** | `사진` (Photography) 또는 `엔터테인먼트` (Entertainment) |
| **앱 가격** | 무료 (인앱 구매 포함: 자발적 후원 `support_coffee_2200`) |
| **광고 포함 여부** | **아니요 (광고 없음)** |
| **개인정보처리방침 URL** | https://minsoojun-cloud.github.io/KakaoTalk-emoticons/privacy-policy.html |
| **데이터 보안 (Data Safety)** | 외부 개발자 서버로 사진/API 키를 수집·저장하지 않음 (기기 내 저장 + Google Gemini API 직접 호출 + 온디바이스 ML Kit 배경 제거) |

---

## 2. 🇰🇷 한국어 (ko-KR) 텍스트 애셋

### 앱 이름 *(최대 30자 — 현재 12자)*
```text
AI 이모티콘 스튜디오
```

### 간단한 설명 *(최대 80자 — 현재 54자)*
```text
내 사진 한 장으로 나만의 AI 메신저 이모티콘·스티커를 1분 만에! 무료 배경 제거 · 다양한 테마 지원
```

### 자세한 설명 *(최대 4,000자)*
```text
내 사진 한 장으로 세상에 하나뿐인 나만의 AI 이모티콘·스티커 세트를 만들어 보세요!

AI 이모티콘 스튜디오는 스마트폰 사진(갤러리 선택 또는 카메라 직접 촬영)을 바탕으로, 원하는 분위기와 테마, 문구에 맞춰 고품질 메신저 스티커를 생성하고 자동으로 잘라 저장해 주는 올인원 스티커 제작 앱입니다.

✨ 주요 기능
• 4단계 간편 마법사: [1. 사진 선택] → [2. 테마 선택] → [3. 문구·포즈 수정] → [4. 결과 확인·저장]까지 직관적인 탭으로 누구나 쉽게 제작
• 온디바이스 무료 배경 제거 (ML Kit): 추가 API 비용 없이 스마트폰 내부 AI로 인물(1명 또는 전원)을 깔끔하게 분리
• 다채로운 테마 & 화풍:
  - 📸 실사 처럼 (실제 얼굴 표정 변화 + 귀여운 2등신 캐릭터 합성)
  - 💬 기본 일상 / 🥰 귀엽게 / 🎉 발랄하게 / 🧐 진지하게 / 🤪 코믹 / 💼 직장인 / 🌷 감성 / 💖 러블리 / 😎 힙
  - 💪 GYM 헬스 테마 (근육운동 · 유산소운동 · 혼합 선택)
  - 🎣 낚시 테마 (광어·참돔·돌돔·갈치·문어·부리 인증샷 포즈)
  - ✈️ 여행 테마 (출발·인증샷·맛집·힐링)
• 자유로운 개수 및 커스터마이징: 1~15개 원하는 개수 지정, 문구 및 포즈 프롬프트 직접 편집, 문구만 입력하면 AI가 포즈를 자동 작성
• 프리셋 저장/불러오기: 자주 쓰는 문구·포즈 세트를 저장해 언제든 재사용
• 오프라인 흰색/투명 배경(PNG) 즉시 전환 & 원본 사이즈 1장씩 확인 & ZIP 일괄 저장/공유
• 투명한 비용 관리: 최신 Gemini 이미지/텍스트 모델을 직접 선택하고, 실시간 및 월 누적 예상 요금을 설정에서 확인

🔑 안전한 개인 API Key 방식 (BYOK)
• 외부 중계 서버 없이 본인의 Google Gemini API Key로 직접 연결됩니다.
• 앱 내 [쉬운 API Key 발급 가이드]를 따라 1분 만에 무료로 발급·붙여넣기 할 수 있습니다.
• 모든 사진과 키는 기기 내부에만 안전하게 보관되며, 광고나 강제 구독이 전혀 없습니다.
```

### 출시 노트 (v6.0) *(최대 500자)*
```text
• 새로운 직관적 앱 아이콘 적용
• 한국어 / 일본어 / 영어 자동 언어 지원
• Gemini API Key 쉬운 발급 가이드 전용 페이지 추가 (원클릭 이동 및 붙여넣기)
• Android 온디바이스 ML Kit 무료 배경 제거 적용 (API 비용 약 50% 절감)
• GYM 헬스 테마(근육운동 · 유산소운동) 추가
• 자발적 후원(개발자에게 커피 사주기) 기능 추가
```

---

## 3. 🇯🇵 日本語 (ja-JP) 텍스트 애셋

### アプリ名 *(最大30文字 — 現在11文字)*
```text
AI スタンプスタジオ
```

### 簡単な説明 *(最大80文字 — 現在59文字)*
```text
写真1枚で自分だけのAIスタンプを簡単作成！無料オンデバイス背景透過・多彩なテーマ＆セリフ編集に対応
```

### 詳しい説明 *(最大4,000文字)*
```text
お気に入りの写真1枚から、世界にひとつだけのオリジナルAIスタンプ・ステッカーセットを作成しましょう！

「AI スタンプスタジオ」は、スマートフォンの写真（ギャラリー選択・カメラ撮影）をもとに、好みのテイスト・テーマ・セリフに合わせて高品質なメッセンジャー用スタンプを生成し、自動切り抜き＆保存まで完結するアプリです。

✨ 主な機能
• かんたん4ステップ：[1. 写真] → [2. テーマ] → [3. 編集] → [4. 結果] の分かりやすいタブ構成で誰でもすぐ作成可能
• オンデバイス無料背景透過（ML Kit）：追加APIコストなしで、スマホ内のAIが人物（1人だけ／全員）をきれいに切り抜き
• 豊富なテーマ＆テイスト：
  - 📸 リアル顔アニメ風（実際の顔と自然な表情＋かわいいSDボディ合成）
  - 💬 日常 / 🥰 かわいい / 🎉 ポップ / 🧐 真面目 / 🤪 コミック / 💼 ビジネス / 🌷 癒やし / 💖 ラブリー / 😎 トレンディ
  - 💪 GYM・フィットネス（筋トレ／有酸素運動／ミックス）
  - 🎣 釣りテーマ（ヒラメ・マダイ・イシダイ・タチウオ・タコ・ブリの大物ポーズ）
  - ✈️ 旅行テーマ（出発・記念撮影・グルメ・リラックス）
• 柔軟なカスタマイズ：作成個数（1〜15個）を自由に指定、セリフとポーズプロンプトを個別編集、セリフ入力だけでAIがポーズを自動提案
• プリセット保存＆再利用：お気に入りのセリフ・ポーズ構成を保存して何度でも再利用
• オフライン白背景／透過PNGワンタップ切替、1枚ずつの元サイズ確認、ZIP一括保存＆共有
• 安心の料金管理：最新のGemini画像・テキストモデルを自由に選択し、予想利用料金をリアルタイムで確認

🔑 安全な個人APIキー方式（BYOK）
• 外部中継サーバーを使わず、ご自身のGoogle Gemini APIキーで直接通信します。
• アプリ内の「簡単APIキー取得ガイド」に沿って約1分で取得・貼り付けが完了します。
• 強制広告やサブスクリプションは一切なく、写真やAPIキーは端末内のみに安全に保存されます。
```

### リリースノート (v6.0) *(最大500文字)*
```text
• 新しい直感的なアプリアイコンに変更
• 端末の言語設定に応じた日本語・韓国語・英語の自動切替に対応
• Gemini APIキー簡単取得ガイド専用ページを追加（ワンタップで開いて貼り付け可能）
• AndroidオンデバイスML Kitによる無料背景透過を導入（APIコストを約50%削減）
• GYMフィットネステーマ（筋トレ・有酸素運動）を追加
• 任意サポート機能（開発者にコーヒーを贈る）を追加
```

---

## 4. 🇺🇸 English (en-US) 텍스트 애셋

### App Name *(Max 30 chars — 17 chars)*
```text
AI Sticker Studio
```

### Short Description *(Max 80 chars — 76 chars)*
```text
Turn any photo into custom AI messenger stickers! Free on-device bg removal.
```

### Full Description *(Max 4,000 chars)*
```text
Turn a single photo into your own personalized AI sticker & emoticon pack in minutes!

AI Sticker Studio transforms your photos (from gallery or camera) into expressive, high-quality messenger stickers with customizable styles, themes, captions, and poses—then automatically slices, formats, and packages them right on your Android device.

✨ Key Features
• Simple 4-Step Wizard: [1. Photo] → [2. Theme] → [3. Edit] → [4. Result] in a clean, tabbed workflow
• Free On-Device Background Removal (ML Kit): Isolates a single main person or everyone in the photo locally on your phone with zero extra API cost
• Rich Themes & Art Styles:
  - 📸 Photorealistic Face + Chibi Body (keeps your real face with expressive emotions!)
  - 💬 Daily / 🥰 Cute / 🎉 Energetic / 🧐 Serious / 🤪 Comic / 💼 Office / 🌷 Warm / 💖 Lovely / 😎 Trendy
  - 💪 GYM & Fitness Theme (Weight Training, Cardio, or Mixed poses)
  - 🎣 Fishing Theme (casting, big-catch trophy poses, and multiple fish species)
  - ✈️ Travel Theme (airport, sightseeing, local food, relaxation)
• Full Customization: Choose 1–15 stickers per sheet, edit every caption & pose prompt, or tap AI Auto-Pose to generate matching poses from your text
• Reusable Presets: Save and reload your favorite caption & pose sets anytime
• Offline White / Transparent PNG Toggle, 1-by-1 original-resolution viewer, and 1-tap ZIP download & share
• Transparent Cost Tracking: Choose your preferred Gemini image & text models and monitor estimated per-run and monthly usage costs

🔑 Private & Ad-Free (Bring Your Own Gemini API Key)
• Connects directly from your device to Google Gemini API with no third-party relay servers.
• Built-in Step-by-Step API Key Setup Guide lets you get and paste your key in about 1 minute.
• No forced ads, no subscriptions—your photos and API key stay privately on your device.
```

### Release Notes (v6.0) *(Max 500 chars)*
```text
• Fresh, intuitive new app icon
• Automatic language support for English, Korean, and Japanese based on device locale
• Dedicated Step-by-Step Gemini API Key Setup Guide with 1-tap paste
• Free on-device ML Kit Subject Segmentation for background removal (~50% lower API cost)
• New GYM Fitness theme (Weight Training + Cardio modes)
• Added optional voluntary support ("Buy the developer a coffee")
```

---

## 5. ☕ 인앱 상품 등록 텍스트 (`support_coffee_2200`)

Play Console → **Play로 수익 창출 → 상품 → 인앱 상품 → 상품 만들기**

| 항목 | 한국어 (ko-KR) | 日本語 (ja-JP) | English (en-US) |
| :--- | :--- | :--- | :--- |
| **상품 ID** | `support_coffee_2200` | `support_coffee_2200` | `support_coffee_2200` |
| **기본 가격** | `₩2,200` (KRW) | *(KRW 기준 자동 환산 또는 ¥220~250)* | *(KRW 기준 자동 환산 또는 $1.99)* |
| **상품 이름** | `개발자에게 커피 사주기` | `開発者にコーヒーを贈る` | `Buy the Developer a Coffee` |
| **상품 설명** | `광고와 구독 없이 무료로 제공되는 앱 개발자를 커피 한 잔으로 응원합니다.` | `広告・サブスクなしの無料アプリ開発者をコーヒー1杯で応援します。` | `Support the ad-free, subscription-free development of this app with a cup of coffee.` |

---

## 6. 🖼️ 그래픽 애셋 체크리스트

| 애셋 | 규격 | 현재 상태 |
| :--- | :--- | :--- |
| **앱 아이콘** | `512 × 512 px` PNG (32-bit, 최대 1MB) | ✅ **준비 완료** ([app_icon_512x512.png](file:///usr/local/google/home/minsoojun/work/kakao_sticker_android_app/playstore_assets/app_icon_512x512.png) · Drive 업로드 완료) |
| **그래픽 이미지 (Feature Graphic)** | `1024 × 500 px` PNG/JPG | ✅ 기존 이미지 보유 ([playstore_feature_graphic_1024x500.png](file:///usr/local/google/home/minsoojun/.gemini/jetski/brain/3aa83940-c71f-479d-84d3-a17713be7b59/playstore_feature_graphic_1024x500.png)) — *새 아이콘(블루 테마)에 맞춰 새로 제작 원하시면 바로 생성해 드립니다!* |
| **휴대전화 스크린샷** | 최소 2장 ~ 최대 8장 (9:16 세로 권장, 최소 320px~3840px) | 📱 실제 폰에서 `v6.0` 설치 후 캡처 권장: ① 1단계 사진/인물선택, ② 2단계 테마(GYM/실사/낚시), ③ 3단계 문구·포즈 수정, ④ 4단계 완성 결과 & 원본 보기, ⑤ API Key 발급 가이드 |
| **태블릿 스크린샷 (선택)** | 7인치 / 10인치 (필수 아님) | 선택 사항 |
