# 🏪 Google Play Store 등록용 아셋 및 스토어 등록정보 패키지 (`v4.8`)

> [!IMPORTANT]
> 아래 모든 그래픽 아셋(규격 100% 충족)과 텍스트 등록정보는 Google Play Console에 그대로 업로드·복사하여 사용하실 수 있으며, **[kakao_sticker](https://drive.google.com/drive/folders/1s2XkXUlTNyQTuBr3v-g1flY3Os29TP56?resourcekey=0-oh022pCQ9Q5c8WKEj4EyJA)** 구글 드라이브 폴더에도 함께 업로드됩니다.

---

## 1. 시각 아셋 규격 및 미리보기

| 아셋 항목 | 파일명 | 실제 해상도 (규격) | 용량 | 필수 여부 |
| :--- | :--- | :---: | :---: | :---: |
| **앱 아이콘 (App Icon)** | [`playstore_app_icon_512x512.png`](file:///usr/local/google/home/minsoojun/work/kakao_sticker_android_app/playstore_assets/playstore_app_icon_512x512.png) | `512 × 512 px` (32-bit PNG) | `9 KB` *(제한 1024 KB)* | **필수** |
| **그래픽 이미지 (Feature Graphic)** | [`playstore_feature_graphic_1024x500.png`](file:///usr/local/google/home/minsoojun/work/kakao_sticker_android_app/playstore_assets/playstore_feature_graphic_1024x500.png) | `1024 × 500 px` (PNG) | `63 KB` *(제한 15 MB)* | **필수** |
| **휴대전화 스크린샷 #1** | [`screenshot_1_photo.png`](file:///usr/local/google/home/minsoojun/work/kakao_sticker_android_app/playstore_assets/screenshot_1_photo.png) | `1080 × 1920 px` (9:16 PNG) | `95 KB` | **필수 (최소 2장)** |
| **휴대전화 스크린샷 #2** | [`screenshot_2_theme.png`](file:///usr/local/google/home/minsoojun/work/kakao_sticker_android_app/playstore_assets/screenshot_2_theme.png) | `1080 × 1920 px` (9:16 PNG) | `114 KB` | **필수 (최소 2장)** |
| **휴대전화 스크린샷 #3** | [`screenshot_3_edit.png`](file:///usr/local/google/home/minsoojun/work/kakao_sticker_android_app/playstore_assets/screenshot_3_edit.png) | `1080 × 1920 px` (9:16 PNG) | `108 KB` | 권장 |
| **휴대전화 스크린샷 #4** | [`screenshot_4_settings_result.png`](file:///usr/local/google/home/minsoojun/work/kakao_sticker_android_app/playstore_assets/screenshot_4_settings_result.png) | `1080 × 1920 px` (9:16 PNG) | `122 KB` | 권장 |

### 앱 아이콘 (`512×512`) & 그래픽 이미지 (`1024×500`) 미리보기
![앱 아이콘 512x512](/usr/local/google/home/minsoojun/.gemini/jetski/brain/3aa83940-c71f-479d-84d3-a17713be7b59/playstore_app_icon_512x512.png)
![그래픽 이미지 1024x500](/usr/local/google/home/minsoojun/.gemini/jetski/brain/3aa83940-c71f-479d-84d3-a17713be7b59/playstore_feature_graphic_1024x500.png)

---

## 2. 스토어 등록정보 입력 텍스트 (복사·붙여넣기용)

### ① 앱 기본 정보
- **패키지명 (Application ID)**: `com.minsoojun.kakaostickerstudio`
- **앱 이름 (30자 이내)**: `AI 카카오톡 이모티콘 스튜디오` *(16자)*
- **카테고리**: `예술/디자인` (Art & Design) 또는 `사진` (Photography)
- **태그 (최대 5개)**: `이모티콘`, `스티커`, `AI 이미지`, `사진 편집`, `메신저`
- **개인정보처리방침 URL**: `https://github.com/minsoojun-cloud/KakaoTalk-emoticons/blob/main/PRIVACY_POLICY.md`
- **개발자 연락처 이메일**: `jamesa75@gmail.com`

### ② 간단한 설명 (80자 이내)
> 내 사진 1장으로 나만의 실사풍·2D 이모티콘 1~15종을 스마트폰에서 바로 제작! 글자→모습 AI 자동생성과 투명 PNG 변환 지원. *(74자)*

### ③ 자세한 설명 (4,000자 이내)
```text
사진 한 장만 있으면 나만의 개성 넘치는 메신저 이모티콘을 스마트폰에서 바로 완성할 수 있습니다!

AI 카카오톡 이모티콘 스튜디오는 별도 외부 서버 없이 사용자의 Gemini API 키로 스마트폰에서 100% 독립 실행되는 AI 이모티콘 제작 앱입니다.

✨ 주요 기능
1. 간편한 4단계 탭 마법사
   - 1단계(사진): 갤러리에서 선택하거나 카메라로 바로 촬영 (여러 명이 찍힌 사진은 '한 명만' 또는 '전원 함께' 선택 가능)
   - 2단계(테마): 1~15개 제작 개수 자유 선택(기본 3개), '실사 처럼' · '낚시(광어·참돔·돌돔·갈치·문어·부리)' · '여행' 등 11종 화풍·테마 지원
   - 3단계(상세 수정): 한국어·English·日本語·中文·Español 5개국어 자동 전환, 출력 글자만 입력하면 테마에 맞는 모습(포즈) 프롬프트를 AI가 자동 생성! 자주 쓰는 글자·모습 세트 저장 및 재사용 가능
   - 4단계(결과·공유): 개별 이모티콘 원본 사이즈 1개씩 크게 확인, 흰색↔투명 배경(PNG) 오프라인 즉시 전환, ZIP 저장 및 이메일/메신저 일괄 공유

2. 최신 Gemini LLM 분리 설정 & 투명한 요금 확인
   - 설정 메뉴에서 이미지 생성용 LLM(Nano Banana 3 등)과 프롬프트·텍스트용 LLM(최신 Gemini 3.x 시리즈, API 키 연결 시 최신 모델 자동 조회)을 분리하여 선택할 수 있습니다.
   - 직전 생성 요금과 이번 달 누적 요금을 설정 메뉴에서 실시간으로 확인할 수 있습니다.

3. 100% 기기 내 처리로 안전한 개인정보 보호
   - 개발자 백엔드 서버를 운영하지 않으며, 사진과 API 키는 오직 사용자 기기 내부에서만 관리됩니다.
```

---

## 3. Google Play Console [앱 콘텐츠] 체크리스트
- **광고 포함 여부**: `아니요, 내 앱에는 광고가 포함되어 있지 않습니다.`
- **앱 액세스 권한**: `특별한 액세스 권한 없이 모든 기능을 사용할 수 있습니다.` *(참고: 사용자가 본인 Gemini API 키 입력)*
- **콘텐츠 등급**: 전체이용가 (`만 3세 이상` / `Everyone`)
- **타겟층**: 만 13세 이상
- **데이터 보안 (Data Safety)**:
  - 개발자 서버로 데이터 수집·공유 여부: **아니요** (개발자가 서버를 운영하지 않음)
  - 암호화 전송: **예** (모든 API 통신은 HTTPS `usesCleartextTraffic="false"`)
  - 데이터 삭제 방법: 앱 내 설정에서 API 키 삭제 또는 앱 삭제 시 즉시 영구 삭제
