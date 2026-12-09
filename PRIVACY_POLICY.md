# 개인정보처리방침 (Privacy Policy)

**앱 이름 (App Name):** AI 카카오톡 이모티콘 스튜디오 (AI KakaoTalk Emoticon Studio)  
**패키지명 (Package Name):** `com.minsoojun.kakaostickerstudio`  
**개발자 문의 (Contact):** `jamesa75@gmail.com`  
**시행일 (Effective Date):** 2026년 12월 9일

---

## 🇰🇷 한국어 (Korean)

**AI 카카오톡 이모티콘 스튜디오**(이하 "앱")는 사용자의 개인정보를 소중히 여기며, Google Play 정책 및 관련 법령을 준수합니다. 본 앱은 **별도의 개발자 백엔드 서버를 운영하지 않는 100% 기기 내(On-Device) 독립 실행형 애플리케이션**입니다.

### 1. 수집 및 처리하는 정보
본 앱은 개발자 서버로 어떠한 개인정보도 수집·전송·저장하지 않습니다. 앱 기능 수행을 위해 사용자 기기 내에서만 아래 정보를 처리합니다.
- **인물 사진 (카메라 촬영 또는 앨범 선택 이미지):** 사용자가 직접 선택한 사진은 이모티콘 이미지를 생성하기 위한 입력값으로만 사용됩니다.
- **사용자 Gemini API 키:** 사용자가 Google AI Studio에서 직접 발급받아 입력한 API 키는 오직 사용자의 스마트폰 내부(`SharedPreferences`)에만 저장되며, 개발자나 제3자 서버로 전송되지 않습니다.
- **수신 이메일 주소(선택 입력):** 완성된 이모티콘을 공유/이메일 발송할 때 사용자가 선택한 이메일 앱(Gmail 등)의 수신자 필드를 자동 채우기 위한 용도로만 사용되며, 기기 내부에만 저장됩니다.

### 2. 외부 서비스(제3자 API) 연동
- 본 앱은 이모티콘 이미지를 생성하기 위해 사용자가 입력한 본인의 Gemini API 키를 사용하여 기기에서 **Google Gemini API (`https://generativelanguage.googleapis.com`)**로 이미지 및 텍스트 프롬프트를 직접 전송합니다.
- Google Gemini API의 데이터 처리 정책은 [Google 개인정보처리방침](https://policies.google.com/privacy) 및 [Gemini API 추가 서비스 약관](https://ai.google.dev/gemini-api/terms)을 따릅니다.

### 3. 앱 권한 사용 안내
- **카메라 (`CAMERA`):** 사용자가 직접 사진을 촬영하여 이모티콘을 생성할 때만 사용합니다.
- **사진 및 미디어 (`READ_MEDIA_IMAGES` / `READ_EXTERNAL_STORAGE`):** 기기 앨범에서 인물 사진을 선택할 때만 사용합니다.
- **인터넷 (`INTERNET`, `ACCESS_NETWORK_STATE`):** Google Gemini API 호출을 위해서만 사용합니다.

### 4. 데이터 보관 및 삭제
- 생성된 이모티콘 이미지 및 ZIP 파일은 사용자의 기기(`Downloads/KakaoStickers`)에만 저장됩니다.
- 기기 내부에 저장된 API 키 및 앱 설정은 앱 내 설정에서 직접 삭제하거나, 스마트폰에서 **앱 삭제 또는 앱 데이터 지우기**를 실행하면 즉시 영구 삭제됩니다.

### 5. 아동의 개인정보 보호
본 앱은 만 13세 미만 아동을 대상으로 개인정보를 의도적으로 수집하지 않습니다.

### 6. 문의처
개인정보처리방침과 관련한 문의 사항은 아래 이메일로 연락해 주시기 바랍니다.
- 이메일: `jamesa75@gmail.com`

---

## 🇺🇸 English

**AI KakaoTalk Emoticon Studio** ("the App") respects your privacy and complies with Google Play policies. The App is a **100% standalone on-device application** and **does not operate any developer-owned backend server**.

### 1. Information Processed
The developer does **not** collect, store, or transmit any personal data to developer servers. All data is processed strictly on your device:
- **User Photos (Camera / Gallery):** Photos you select or capture are used solely as input to generate your emoticon sticker sheet.
- **User Gemini API Key:** Your Google AI Studio Gemini API key is stored locally on your device (`SharedPreferences`) and is never sent to the developer.
- **Recipient Email Address (Optional):** Stored locally solely to pre-fill the recipient field when launching your device's email/share app.

### 2. Third-Party Services
- When generating stickers, the App sends your selected photo and prompt directly from your device to the **Google Gemini API (`https://generativelanguage.googleapis.com`)** using your own API key.
- Please refer to the [Google Privacy Policy](https://policies.google.com/privacy) and [Gemini API Additional Terms of Service](https://ai.google.dev/gemini-api/terms) for details on how Google processes API requests.

### 3. Permissions Used
- **Camera (`CAMERA`):** Used only when you choose to take a photo inside the App.
- **Photos / Media (`READ_MEDIA_IMAGES` / `READ_EXTERNAL_STORAGE`):** Used only when you choose an image from your gallery.
- **Internet (`INTERNET`, `ACCESS_NETWORK_STATE`):** Used solely to communicate with Google Gemini API.

### 4. Data Retention & Deletion
- Generated PNG stickers and ZIP bundles are saved locally to your device (`Downloads/KakaoStickers`).
- You can delete your locally stored API key and preferences at any time inside the App's Settings, or by clearing app data / uninstalling the App.

### 5. Children's Privacy
The App does not knowingly collect personal information from children under 13.

### 6. Contact Us
If you have any questions about this Privacy Policy, please contact:
- Email: `jamesa75@gmail.com`
