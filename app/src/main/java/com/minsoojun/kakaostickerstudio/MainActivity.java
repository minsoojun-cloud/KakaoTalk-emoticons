package com.minsoojun.kakaostickerstudio;

import android.Manifest;
import android.accounts.AccountManager;
import android.app.Activity;
import android.app.ActivityManager;
import android.app.AlertDialog;
import android.app.ApplicationExitInfo;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.GridLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.android.billingclient.api.BillingClient;
import com.android.billingclient.api.BillingClientStateListener;
import com.android.billingclient.api.BillingFlowParams;
import com.android.billingclient.api.BillingResult;
import com.android.billingclient.api.ConsumeParams;
import com.android.billingclient.api.ConsumeResponseListener;
import com.android.billingclient.api.PendingPurchasesParams;
import com.android.billingclient.api.ProductDetails;
import com.android.billingclient.api.ProductDetailsResponseListener;
import com.android.billingclient.api.Purchase;
import com.android.billingclient.api.PurchasesResponseListener;
import com.android.billingclient.api.PurchasesUpdatedListener;
import com.android.billingclient.api.QueryProductDetailsParams;
import com.android.billingclient.api.QueryProductDetailsResult;
import com.android.billingclient.api.QueryPurchasesParams;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 100% Pure Native Android UI Activity (Zero WebView, Zero Cloud Run dependency).
 * Version 4.0 (Google Play Store Release Ready - targetSdk 35 / AAB):
 * - Dedicated Settings Menu (⚙️ 설정): Gemini API Key, Model Selection, App Font Size Scale (85%/100%/115%/130%),
 *   and Default Recipient Email / Output Preferences.
 * - Clean 4-Step Tabbed Wizard UI (instead of a single long scrolling page):
 *   Tab 0: 1. 📷 사진 (Upload / Camera -> auto-advances to Step 2)
 *   Tab 1: 2. 🎭 테마 (10 Moods + Fishing/Travel Themes + 6 Fishing Species)
 *   Tab 2: 3. ✏️ 상세수정 (5 Languages + 15 Editable Phrases & Pose Prompts + BG/Size/Email)
 *   Tab 3: 4. 🎨 결과 (Preview Grid, Offline White/Transparent Toggle, ZIP Save, Re-open Share Screen)
 */
public class MainActivity extends AppCompatActivity {

    private static final String PREFS_NAME = "kakao_sticker_native_prefs";
    private static final String KEY_GEMINI_API_KEY = "gemini_api_key";
    private static final String KEY_PREFERRED_MODEL = "preferred_model";
    private static final String KEY_PREFERRED_TEXT_MODEL = "preferred_text_model";
    private static final String KEY_FONT_SCALE = "app_font_scale";
    private static final String KEY_SENDER_EMAIL = "sender_email_address";
    private static final String KEY_DEFAULT_EMAIL = "default_recipient_email";
    private static final String KEY_DEFAULT_BG = "default_bg_mode";
    private static final String KEY_DEFAULT_SIZE = "default_sticker_size";
    private static final String KEY_DEFAULT_EMOJI_MODE = "default_emoji_mode";
    private static final String KEY_LAST_PHRASES_JSON = "last_phrases_json";
    private static final String KEY_LAST_SCENES_JSON = "last_scenes_json";
    private static final String KEY_LAST_MASTER_PROMPT = "last_master_prompt";
    private static final String KEY_LAST_AUTO_PROMPT = "last_auto_prompt_checked";
    private static final String KEY_LAST_VIBE_TEXT = "last_ai_vibe_text";
    private static final String KEY_LAST_CUSTOM_MOOD = "last_custom_mood_text";
    private static final String KEY_LAST_THEME_ID = "last_theme_id";
    private static final String KEY_LAST_MOOD_ID = "last_mood_id";
    private static final String KEY_LAST_SUBJECT_MODE = "last_subject_mode";
    private static final String KEY_LAST_LANG_ID = "last_sticker_lang_id";
    private static final String KEY_STICKER_FONT_PREFIX = "sticker_font_id_";
    private static final String KEY_LAST_CRASH_LOG = "last_crash_diagnostic_log";
    private final java.util.Map<String, Typeface> typefaceCache = new java.util.concurrent.ConcurrentHashMap<>();
    private static final String KEY_SAVED_PRESETS_JSON = "saved_sticker_presets_json";
    private static final String KEY_LAST_STICKER_COUNT = "last_sticker_count";
    private static final String KEY_LAST_RUN_USD = "last_run_cost_usd";
    private static final String KEY_COFFEE_SUPPORT_COUNT = "coffee_support_count";
    private static final String COFFEE_PRODUCT_ID = "support_coffee_2200";
    private static final String KEY_LAST_RUN_TOKENS = "last_run_tokens";
    private static final String KEY_LAST_RUN_MODEL = "last_run_model";
    private static final String KEY_LAST_RUN_TIME = "last_run_time";

    private static final double KRW_PER_USD = 1400.0;

    private static final String VERSION_CHECK_URL =
            "https://raw.githubusercontent.com/minsoojun-cloud/KakaoTalk-emoticons/main/version.json";

    private static final int TAG_BASE_SP = 0x7F0A0001;

    private static final int REQ_NATIVE_CAMERA = 1002;
    private static final int REQ_NATIVE_GALLERY = 1003;
    private static final int REQ_PICK_ACCOUNT = 1004;
    private static final int REQ_PERMISSIONS = 2001;

    private static final int TAB_PHOTO = 0;
    private static final int TAB_THEME = 1;
    private static final int TAB_EDIT = 2;
    private static final int TAB_RESULT = 3;

    private static final int COLOR_KAKAO_YELLOW = Color.parseColor("#FEE500");
    private static final int COLOR_KAKAO_BROWN = Color.parseColor("#3C1E1E");
    private static final int COLOR_BG_GRAY = Color.parseColor("#F7F8FA");
    private static final int COLOR_BORDER = Color.parseColor("#E2E8F0");
    private static final int COLOR_TEXT_MAIN = Color.parseColor("#191919");
    private static final int COLOR_TEXT_SUB = Color.parseColor("#64748B");

    // 1. Default Daily 15 scene compositions
    public static final String[] DEFAULT_SCENES = new String[]{
            "배를 잡고 눈물 나게 웃기",
            "지친 상대의 어깨를 따뜻하게 토닥여주기",
            "큰 땀방울을 흘리며 시무룩하게 고개 숙여 사과하기",
            "큰 하트와 함께 엄지척",
            "불타는 불꽃 오라와 함께 팔 근육 불끈 파이팅",
            "하트 눈으로 손하트를 날리며 주변에 분홍 하트 띄우기",
            "땀을 뻘뻘 흘리며 하늘색 아이스크림 하드 들기",
            "푹신한 흰 베개에 누워 하품하기",
            "머리에 귀여운 왕관을 쓰고 양손 엄지척과 반짝이",
            "폭죽이 터지는 배경에서 양팔 들고 신나게 점프",
            "반짝이와 함께 밝게 손 흔들며 인사",
            "한 손엔 응원봉, 한 손엔 깃발을 들고 신나게 응원",
            "포크와 맛있는 도시락을 들고 행복해하기",
            "스마트폰을 들고 체크 표시와 OK",
            "꿀단지에서 꿀을 떠먹으며 눈이 반짝이는 모습"
    };

    // 2. Fishing Theme 15 scene compositions
    public static final String[] FISHING_SCENES = new String[]{
            "구명조끼와 낚시 모자를 쓰고 낚싯대와 아이스박스를 메고 신나게 낚시하러 출조하는 모습",
            "물가에서 낚싯대를 두 손으로 잡고 초릿대 끝을 진지하게 응시하며 입질을 기다리는 낚시 모습",
            "낚싯대가 활처럼 크게 휘어지며 대물 입질에 힘차게 챔질(히트!)하며 파이팅하는 역동적인 낚시 모습",
            "잡아 올린 아주 큰 대물 광어를 두 손으로 번쩍 들고 카메라를 보며 자랑스럽게 인증 사진 포즈 잡는 모습",
            "붉고 영롱한 큰 대물 참돔을 품에 안고 환호하며 카메라를 향해 인증 사진 포즈 잡는 모습",
            "선명한 검은 줄무늬의 큰 대물 돌돔을 한 손에 높이 들고 엄지척하며 당당하게 사진 포즈 잡는 모습",
            "길고 은빛으로 반짝이는 큰 대물 갈치를 높이 들어 올리며 신나게 인증 사진 포즈 잡는 모습",
            "다리가 굵은 큰 대왕 문어를 들어 올리며 깜짝 놀라고 기뻐하며 인증 사진 포즈 잡는 모습",
            "몸집만 한 거대한 부리(대방어/부시리)를 두 팔로 힘껏 안아 들고 위풍당당하게 사진 포즈 잡는 모습",
            "큰 물고기가 수면 위로 올라와 땀을 뻘뻘 흘리며 다급하게 뜰채를 외치며 낚시하는 모습",
            "광어·참돔·돌돔·갈치·문어·부리가 가득 찬 만쿨 아이스박스 옆에서 왕관을 쓰고 양손 엄지척 포즈",
            "바늘털이로 큰 물고기를 눈앞에서 놓치고 무릎을 꿇으며 눈물 흘리는 아쉬운 모습",
            "낚시 의자에 앉아 커피를 마시며 여유롭게 낚싯줄을 드리우고 평화롭게 힐링 낚시하는 모습",
            "낚싯배 위에서 큰 생선을 들고 하트와 반짝이 속에서 선장님께 쌍따봉 사진 포즈 잡는 모습",
            "직접 잡은 싱싱한 생선회 한 접시와 초장을 들고 행복하게 건배하는 모습"
    };

    // 3. Travel Theme 15 scene compositions
    public static final String[] TRAVEL_SCENES = new String[]{
            "캐리어를 끌고 여권과 비행기 탑승권을 흔들며 설레는 표정으로 공항으로 출발하는 모습",
            "비행기 창가 좌석에 앉아 창밖 구름을 보며 두근두근 설레는 미소를 짓는 모습",
            "야자수와 맑은 하늘 아래 선글라스를 끼고 양팔을 벌려 여행지 바람을 만끽하는 모습",
            "유명 여행지 랜드마크 앞에서 카메라를 메고 멋지게 브이(V) 인증샷 사진 포즈 잡는 모습",
            "식탁 가득 차려진 맛있는 현지 음식을 들고 하트 눈으로 행복해하는 모습",
            "여행 지도를 들고 땀방울을 흘리며 어리둥절하게 길을 찾는 귀여운 모습",
            "양손 가득 기념품과 쇼핑백을 들고 선글라스를 낀 채 신나게 걸어가는 모습",
            "휴양지 해변 파라솔 아래 선베드에 누워 시원한 음료를 마시며 여유롭게 힐링하는 모습",
            "스마트폰으로 방금 찍은 여행 사진을 확인하며 반짝이와 함께 엄지척 감탄하는 모습",
            "하루 종일 여행하고 지쳐서 숙소 침대에 털썩 엎드려 쉬는 모습",
            "반짝이는 밤하늘과 아름다운 야경 불빛을 바라보며 두 손을 모으고 감동하는 모습",
            "시원한 음료/맥주잔을 높이 들고 폭죽이 터지는 배경에서 신나게 건배하는 모습",
            "예쁜 여행지 기념품 상자를 품에 안고 사랑스러운 윙크와 손하트를 보내는 모습",
            "귀국길에 캐리어를 꼭 끌어안고 돌아가기 싫어 눈물을 흘리는 코믹한 모습",
            "추억이 담긴 여행 사진들을 들고 밝게 손 흔들며 다음 여행을 기약하는 모습"
    };

    public static final String[] FISHING_SPECIES = new String[]{
            "전체 (광어·참돔·돌돔·갈치·문어·부리)",
            "광어",
            "참돔",
            "돌돔",
            "갈치",
            "문어",
            "부리"
    };

    // 4. GYM Theme 15 scene compositions (근육운동 + 유산소운동)
    public static final String[] GYM_SCENES = new String[]{
            "운동복과 무선 이어폰을 착용하고 헬스장 가방을 메고 불타는 의지로 헬스장에 출근하는 모습",
            "양손에 묵직한 덤벨을 들고 이를 악물며 힘차게 이두박근 덤벨 컬 근육운동을 하는 모습",
            "러닝머신(트레드밀) 위에서 땀방울을 흩날리며 힘차게 전력 질주 유산소운동을 하는 모습",
            "어깨에 바벨을 짊어지고 완벽한 자세로 하체 스쿼트 근육운동을 하며 불꽃 오라가 뿜어지는 모습",
            "실내 사이클(스피닝) 페달을 폭풍처럼 빠르게 밟으며 상쾌하게 유산소운동을 하는 모습",
            "벤치프레스에 누워 무거운 바벨을 힘껏 밀어 올리며 가슴 근육운동을 하는 역동적인 모습",
            "줄넘기를 신나게 넘으며 통통 튀는 에너지와 반짝이 이펙트가 터지는 유산소운동 모습",
            "철봉에 매달려 등 근육에 힘을 주고 멋지게 턱걸이(풀업) 근육운동을 해내는 모습",
            "천국의 계단(스텝밀)을 오르며 땀을 뻘뻘 흘리고 영혼이 살짝 나간 코믹한 유산소운동 모습",
            "바닥 매트 위에서 부들부들 떨면서도 끝까지 버티며 복근 플랭크 근육운동을 하는 모습",
            "거대한 바벨 데드리프트를 번쩍 들어 올리며 위풍당당하게 근육운동 성공을 외치는 모습",
            "버피테스트를 마치고 바닥에 대자로 뻗어 땀을 식히며 뿌듯해하는 유산소운동 모습",
            "헬스장 거울 앞에서 양팔 이두박근을 불끈 쥐고 자랑스럽게 득근 인증샷 사진 포즈 잡는 모습",
            "운동 후 프로틴 쉐이커 통을 높이 들고 반짝이는 눈으로 시원하게 단백질 원샷하는 모습",
            "땀에 젖은 수건을 목에 걸고 엄지척하며 폭죽과 함께 오운완(오늘 운동 완료) 인증샷 포즈 잡는 모습"
    };

    public static final String[] GYM_STRENGTH_SCENES = new String[]{
            "운동 장갑과 리프팅 벨트를 착용하고 의욕 넘치게 웨이트 존으로 입장하는 근육운동 모습",
            "양손에 묵직한 덤벨을 들고 힘차게 이두박근 덤벨 컬 근육운동을 하는 모습",
            "벤치프레스에서 바벨을 힘껏 밀어 올리며 가슴 펌핑 근육운동을 하는 모습",
            "어깨에 바벨을 메고 깊은 자세로 하체 스쿼트 근육운동을 하는 불꽃 오라 모습",
            "거대한 원판이 끼워진 바벨 데드리프트를 힘차게 들어 올리는 근육운동 모습",
            "철봉에 매달려 힘차게 턱걸이(풀업) 등 근육운동을 성공하는 모습",
            "덤벨을 머리 위로 힘차게 밀어 올리며 숄더프레스 어깨 근육운동을 하는 모습",
            "케이블 머신을 양손으로 힘껏 당기며 등·가슴 근육에 집중하는 모습",
            "레그프레스 머신을 다리로 힘껏 밀어내며 하체 근력을 불태우는 모습",
            "바닥 매트 위에서 부들부들 떨면서도 버티는 복근 플랭크 근육운동 모습",
            "케틀벨을 역동적으로 스윙하며 전신 근력을 폭발시키는 근육운동 모습",
            "세트 사이 땀을 닦으며 묵직한 덤벨을 바라보고 다시 의지를 다지는 모습",
            "거울 앞에서 양팔 알통(이두박근)을 불끈 자랑하며 득근 인증샷 포즈 잡는 모습",
            "운동 직후 프로틴 쉐이커를 흔들며 행복하게 단백질 보충하는 모습",
            "수건을 목에 걸고 덤벨을 든 채 엄지척하며 오운완(득근 완료) 인증 포즈 잡는 모습"
    };

    public static final String[] GYM_CARDIO_SCENES = new String[]{
            "러닝화와 스마트워치를 세팅하고 상쾌하게 유산소 워밍업 스트레칭을 하는 모습",
            "러닝머신(트레드밀) 위에서 땀방울을 날리며 힘차게 달리는 유산소운동 모습",
            "실내 사이클(스피닝) 페달을 신나게 밟으며 바람을 가르는 유산소운동 모습",
            "줄넘기를 리듬감 있게 넘으며 음표와 반짝이가 튀는 유산소운동 모습",
            "천국의 계단(스텝밀)을 오르며 땀을 뻘뻘 흘리는 코믹한 유산소운동 모습",
            "로잉머신 손잡이를 힘차게 당기며 전신 유산소 에너지를 불태우는 모습",
            "역동적으로 팔다리를 벌려 뛰는 점핑잭 유산소운동을 신나게 하는 모습",
            "버피테스트 점프를 하며 불꽃 칼로리가 활활 타오르는 유산소운동 모습",
            "복싱 글러브를 끼고 샌드백에 펀치를 날리며 스트레스를 푸는 유산소운동 모습",
            "일립티컬 머신 위에서 활기차게 팔다리를 교차하며 땀 흘리는 유산소운동 모습",
            "스마트워치의 칼로리 소모 기록을 보며 눈이 반짝이며 감탄하는 모습",
            "유산소 폭주 후 땀을 뻘뻘 흘리며 물병을 벌컥벌컥 마시는 시원한 모습",
            "매트 위에서 시원하게 전신 쿨다운 스트레칭을 하며 개운해하는 모습",
            "땀에 젖은 상쾌한 얼굴로 하늘을 향해 양팔을 들고 환호하는 유산소 완료 모습",
            "수건을 목에 걸고 브이(V)를 그리며 오운완(유산소 완료) 인증샷 포즈 잡는 모습"
    };

    public static final String[] GYM_WORKOUT_TYPES = new String[]{
            "전체 (근육운동 + 유산소운동)",
            "🏋️ 근육운동 집중 (웨이트)",
            "🏃 유산소운동 집중 (카디오)"
    };

    public static class MoodPreset {
        public final String id;
        public final String icon;
        public final String label;
        public final String subtitle;
        public final String badge;
        public final String stylePrompt;

        public MoodPreset(String id, String icon, String label, String subtitle, String badge, String stylePrompt) {
            this.id = id;
            this.icon = icon;
            this.label = label;
            this.subtitle = subtitle;
            this.badge = badge;
            this.stylePrompt = stylePrompt;
        }
    }

    public static class LanguagePreset {
        public final String id;
        public final String flag;
        public final String label;
        public final String fontInstruction;
        public final String[] defaultPhrases;
        public final String[] fishingPhrases;
        public final String[] travelPhrases;
        public final String[] gymPhrases;

        public LanguagePreset(
                String id,
                String flag,
                String label,
                String fontInstruction,
                String[] defaultPhrases,
                String[] fishingPhrases,
                String[] travelPhrases,
                String[] gymPhrases) {
            this.id = id;
            this.flag = flag;
            this.label = label;
            this.fontInstruction = fontInstruction;
            this.defaultPhrases = defaultPhrases;
            this.fishingPhrases = fishingPhrases;
            this.travelPhrases = travelPhrases;
            this.gymPhrases = gymPhrases;
        }

        public String[] getPhrasesForTheme(String themeId) {
            if ("fishing".equals(themeId)) return fishingPhrases;
            if ("travel".equals(themeId)) return travelPhrases;
            if ("gym".equals(themeId)) return gymPhrases;
            return defaultPhrases;
        }
    }

    private static final List<MoodPreset> MOOD_PRESETS = Arrays.asList(
            new MoodPreset("real_face_bighead", "📸", "실사 처럼", "실제 얼굴 표정 변화 + 귀여운 몸통", "NEW 실사",
                    "얼굴 부분은 절대 애니메이션이나 만화 그림체로 바꾸지 말고, 첨부한 사진 속 실제 인물의 사진 얼굴(Photorealistic Real Face: 실제 눈·코·입·피부 질감·헤어·안경/선글라스)을 그대로 유지하면서 각 이모티콘 프롬프트와 상황에 맞게 실제 사람의 자연스럽고 생생한 표정(활짝 웃기, 울상, 놀람, 윙크, 진지함, 뿌듯함 등)으로 변경해줘. 얼굴은 실사 사진 그대로 살리면서 머리를 크게 강조한 귀여운 약 1.8~2등신 비율의 작은 몸통·포즈·소품·이펙트를 조화롭게 합성해 고품질 메신저 이모티콘으로 완성해줘."),
            new MoodPreset("cute", "🥰", "귀엽게", "동글동글 친근한 일상 SD", "인기 1위",
                    "귀엽고 친근한 2D 메신저 SD 스타일(동글동글한 2.5등신 비율과 발그레한 볼터치)로 표현해줘. 전체적으로 밝고 사랑스럽고 친근한 데일리 메신저 이모티콘 느낌으로 완성해줘."),
            new MoodPreset("energetic", "🎉", "발랄하게", "하이텐션 & 리액션 폭발", "텐션 업",
                    "발랄하고 에너지가 넘치는 하이텐션 2D 메신저 SD 스타일로 표현해줘. 역동적인 점프와 활기찬 손동작, 반짝이·폭죽·음표·팝아트 효과를 풍성하게 넣어 통통 튀고 신나는 분위기로 완성해줘."),
            new MoodPreset("serious", "🧐", "진지하게", "결연한 눈빛 & 반전 매력", "반전 개그",
                    "진지하고 비장미 넘치는 표정(진한 눈썹, 결연한 눈빛, 살짝 힘준 입매)과 귀여운 2.5등신 SD 비율이 대비되는 반전 매력 메신저 이모티콘 스타일로 표현해줘."),
            new MoodPreset("comic", "🤪", "코믹/익살스럽게", "과장된 표정 & 개그 유머", "웃음 보장",
                    "코믹하고 익살스러운 개그 만화풍 2D 메신저 SD 스타일로 표현해줘. 표정 근육과 눈코입을 아주 크고 익살스럽게 과장하고 유쾌한 코믹 이펙트를 적극 활용해줘."),
            new MoodPreset("office", "💼", "직장인 공감", "예의 바른 사회생활 필수템", "단톡방 추천",
                    "직장인·팀 채팅방에서 쓰기 좋은 깔끔하고 센스 있는 2D 메신저 SD 스타일로 표현해줘. 정중하면서도 공감 가는 리액션이 한눈에 들어오도록 완성해줘."),
            new MoodPreset("warm", "🌷", "따뜻하고 감성적으로", "포근한 파스텔 힐링 무드", "힐링 감성",
                    "따뜻하고 포근한 파스텔 톤 감성 2D 메신저 SD 일러스트 스타일로 표현해줘. 부드러운 색감과 온화한 미소, 포근한 꽃잎·별빛 효과로 다정한 느낌을 강조해줘."),
            new MoodPreset("lovely", "💖", "애교 가득 러블리", "하트 뿜뿜 커플·가족용", "러블리",
                    "애교가 넘치고 사랑스러운 러블리 2D 메신저 SD 스타일로 표현해줘. 초롱초롱한 눈망울과 핑크빛 볼터치, 하트와 리본 효과를 풍성하게 담아줘."),
            new MoodPreset("hip", "😎", "힙 & 트렌디하게", "MZ 감성 스트릿 팝 스타일", "트렌디",
                    "힙하고 트렌디한 팝 일러스트 감성의 2D 메신저 SD 스타일로 표현해줘. 선명하고 감각적인 컬러감과 쿨하고 당당한 제스처로 세련된 메신저 스티커 느낌을 살려줘."),
            new MoodPreset("fishing", "🎣", "낚시 테마", "낚시 모습 & 대물 인증샷 포즈", "강태공 필수",
                    "열정 넘치고 생동감 있는 낚시꾼(강태공) 2D 메신저 SD 이모티콘 스타일로 표현해줘. 구명조끼·낚시 모자·낚시 조끼 차림으로 낚싯대 캐스팅과 입질 대기, 짜릿한 챔질(히트!) 하는 모습과 광어·참돔·돌돔·갈치·문어·부리(대방어/부시리) 등 큰 생선을 잡았을 때 두 손으로 들고 자랑스럽게 사진 포즈(인증샷 포즈)를 잡는 모습을 역동적이고 유쾌하게 완성해줘."),
            new MoodPreset("travel", "✈️", "여행 테마", "설레는 출발·인증샷·맛집·힐링", "여행 필수",
                    "설레고 자유로운 여행자 감성의 2D 메신저 SD 이모티콘 스타일로 표현해줘. 캐리어·여권·카메라·선글라스·배낭 등 여행 소품과 함께 공항 출발, 유명 명소 인증샷 포즈, 현지 맛집 탐방, 휴양지 힐링 등 즐겁고 생생한 여행 리액션으로 완성해줘."),
            new MoodPreset("gym", "💪", "GYM 헬스 테마", "근육운동·유산소·오운완 포즈", "오운완 필수",
                    "열정 넘치고 건강한 헬스/피트니스 2D 메신저 SD 이모티콘 스타일로 표현해줘. 운동복·헤드밴드·수건·프로틴 쉐이커 차림으로 덤벨·벤치프레스·스쿼트·데드리프트·풀업 등 근육운동(웨이트)과 러닝머신·사이클·줄넘기·천국의 계단·버피 등 유산소운동, 그리고 득근·오운완 인증샷 포즈를 생동감 넘치게 완성해줘.")
    );

    // Supported languages: Korean (ko), Japanese (ja), English (en). All other phone locales default to English.
    private static final List<LanguagePreset> LANGUAGE_PRESETS = Arrays.asList(
            new LanguagePreset(
                    "ko", "🇰🇷", "한국어",
                    "글씨는 굵고 가독성 높은 둥근 한글 손글씨/고딕 폰트 스타일로 정확하고 또렷하게 써줘.",
                    new String[]{"ㅋㅋㅋㅋ", "오늘도 고생 많았어요", "미안해요", "좋아요", "힘내요", "사랑해요", "더워요", "피곤해요", "최고", "오예", "안녕", "응원해요", "맛점하세요", "확인완료", "꿀잼"},
                    new String[]{"출조 가즈아!", "입질 온다 집중!", "히트다 히트!", "대물 광어 잡았다!", "참돔 손맛 최고!", "전설의 돌돔 인증!", "은빛 갈치 대박!", "대왕 문어 히트!", "몬스터 부리 제압!", "뜰채 빨리 가져와!", "오늘 만쿨 확정!", "놓쳤다 아까비..", "힐링 낚시 중~", "선장님 포인트 최고!", "오늘 저녁은 회 파티!"},
                    new String[]{"여행 출발!", "비행기 탑승 완료", "도착! 날씨 최고", "여긴 꼭 찍어야 해", "현지 맛집 대성공", "길 잃었어 어디지?", "쇼핑 플렉스!", "완전 힐링 중~", "인생샷 건졌다!", "체력 방전 숙소로..", "야경 너무 예쁘다", "건배! 여행 최고", "선물 사갈게!", "돌아가기 싫어요", "다음에 또 가자!"},
                    new String[]{"헬스장 출근!", "득근 가즈아!", "유산소 폭주!", "하체 불태우는 중", "사이클 전력 질주!", "가슴 펌핑 최고!", "칼로리 순삭!", "등 근육 찢었다!", "천국의 계단 살려줘..", "플랭크 1분만 더!", "3대 중량 갱신!", "버피 탈진 완료..", "오늘 펌핑 미쳤다!", "단백질 충전!", "오운완 인증!"}
            ),
            new LanguagePreset(
                    "ja", "🇯🇵", "日本語",
                    "文字は太くて読みやすい丸ゴシック・手書き風の日本語フォントで、キャラクターの頭上に正確かつ鮮明に配置してください。",
                    new String[]{"wwww", "今日もお疲れ様！", "ごめんね", "いいね！", "ファイト！", "大好き！", "暑い〜", "疲れた…", "最高！", "やったー！", "こんにちは！", "応援してるよ！", "ランチ楽しんで！", "確認完了！", "超ウケる！"},
                    new String[]{"釣りに出発！", "アタリ待ち集中！", "ヒット！きたー！", "座布団ヒラメ釣れた！", "大物マダイ最高！", "幻のイシダイ！", "銀太刀魚大漁！", "大ダコゲット！", "巨大ブリ制覇！", "タモ網お願い！", "クーラー満タン！", "バラした悔しい…", "のんびり釣り中♪", "船長ポイント最高！", "今夜は刺身パーティー！"},
                    new String[]{"旅行に出発！", "搭乗完了！", "到着！天気最高", "ここで記念撮影！", "ご当地グルメ最高", "道に迷った…", "爆買いモード！", "最高の癒やし〜", "神ショット撮れた！", "体力ゼロでホテルへ", "夜景がキレイ！", "乾杯！最高の旅", "お土産買ったよ！", "帰りたくない〜", "また行こうね！"},
                    new String[]{"ジム出勤！", "筋トレ最高！", "有酸素全開！", "脚トレ燃える！", "バイク全力疾走！", "胸パンプ最高！", "カロリー消費！", "懸垂クリア！", "階段マシン限界…", "プランク耐えろ！", "重量更新！", "バーピー撃沈…", "筋肉いい感じ！", "プロテイン補給！", "今日のトレ完了！"}
            ),
            new LanguagePreset(
                    "en", "🇺🇸", "English",
                    "Write the English text in bold, cute, rounded comic lettering with high legibility above each character.",
                    new String[]{"LOL", "Great job today!", "So sorry!", "Love it!", "You got this!", "Love you!", "So hot!", "So tired...", "The Best!", "Oh Yeah!", "Hello!", "Cheering for you!", "Enjoy lunch!", "Checked!", "So fun!"},
                    new String[]{"Gone Fishing!", "Wait for the bite!", "FISH ON! HIT!", "Huge Flounder!", "Red Seabream!", "Monster Rockbream!", "Silver Hairtail!", "Giant Octopus!", "Big Amberjack!", "Get the net!", "Full Cooler!", "It got away..", "Chill Fishing~", "Best Captain!", "Sashimi Party!"},
                    new String[]{"Trip Time!", "On Board!", "Arrived! Sunny!", "Photo Spot!", "Yummy Local Food!", "Where am I?", "Shopping Spree!", "Pure Healing~", "Best Shot Ever!", "So Exhausted..", "Amazing Night View!", "Cheers! Best Trip!", "Got Souvenirs!", "Don't wanna leave", "Let's go again!"},
                    new String[]{"Gym Time!", "Lift Heavy!", "Cardio Mode!", "Leg Day Fire!", "Spin Fast!", "Chest Pump!", "Burn Calories!", "Pull-Up King!", "Stairmaster Help..", "Hold That Plank!", "New PR Today!", "Burpee KO..", "Flexing Gains!", "Protein Shake!", "Workout Done!"}
            )
    );

    private static final String[] MODEL_IDS = new String[]{
            "gemini-nano-banana-3",
            "gemini-3-pro-image-preview",
            "gemini-3.1-flash-image-preview",
            "gemini-2.5-flash-image",
            "gemini-2.0-flash-exp-image-generation"
    };

    private static final String[] MODEL_LABELS = new String[]{
            "🍌 gemini-nano-banana-3 (Nano Banana 3 · 기본 추천)",
            "✨ gemini-3-pro-image-preview (고품질 한글)",
            "⚡ gemini-3.1-flash-image-preview (고속 생성)",
            "🚀 gemini-2.5-flash-image (기본 이미지 모델)",
            "🧪 gemini-2.0-flash-exp-image-generation (호환용)"
    };

    private static final String[] TEXT_MODEL_IDS = new String[]{
            "gemini-3.8-flash",
            "gemini-3.7-flash",
            "gemini-3.6-flash",
            "gemini-3.5-flash",
            "gemini-3.5-flash-lite",
            "gemini-3.1-pro-preview",
            "gemini-3.1-flash-lite",
            "gemini-3-flash-preview",
            "gemini-2.5-flash"
    };

    private static final String[] TEXT_MODEL_LABELS = new String[]{
            "⚡ gemini-3.8-flash (최신 플래그십 Flash · 추천)",
            "✨ gemini-3.7-flash (고정밀 Flash)",
            "🚀 gemini-3.6-flash (안정형 Flash)",
            "⚡ gemini-3.5-flash (고속 Flash)",
            "💨 gemini-3.5-flash-lite (초저비용 고속)",
            "🧠 gemini-3.1-pro-preview (고품질 창의적 추론)",
            "💨 gemini-3.1-flash-lite (경량 고속)",
            "🧪 gemini-3-flash-preview (Gemini 3 프리뷰)",
            "🔄 gemini-2.5-flash (호환용)"
    };

    private static class StickerFontPreset {
        final String id;
        final String label;
        final String assetFileName; // null = AI draws text; non-null = real TTF rendered on-device!
        final String promptInstruction;

        StickerFontPreset(String id, String label, String assetFileName, String promptInstruction) {
            this.id = id;
            this.label = label;
            this.assetFileName = assetFileName;
            this.promptInstruction = promptInstruction;
        }
    }

    private static final List<StickerFontPreset> KO_FREE_FONTS = Arrays.asList(
            new StickerFontPreset("tteokbokki", "학교안심 떡볶이체 (KERIS · 실제 TTF 적용)", "fonts/HakgyoansimTteokbokkiB.ttf", ""),
            new StickerFontPreset("bm_jua", "배달의민족 주아체 (BM JUA · 실제 TTF 적용)", "fonts/Jua-Regular.ttf", ""),
            new StickerFontPreset("bm_dohyeon", "배달의민족 도현체 (BM DOHYEON · 실제 TTF 적용)", "fonts/DoHyeon-Regular.ttf", ""),
            new StickerFontPreset("nanum_pen", "나눔손글씨 펜 (Nanum Pen · 실제 TTF 적용)", "fonts/NanumPenScript-Regular.ttf", ""),
            new StickerFontPreset("black_han_sans", "검은고딕 (Black Han Sans · 실제 TTF 적용)", "fonts/BlackHanSans-Regular.ttf", ""),
            new StickerFontPreset("ai_auto", "🤖 AI 자동 손글씨 (AI가 직접 글자 그리기)", null,
                    "글씨는 굵고 가독성 높은 둥근 한글 손글씨/고딕 폰트 스타일로 정확하고 또렷하게 써줘.")
    );

    private static final List<StickerFontPreset> JA_FREE_FONTS = Arrays.asList(
            new StickerFontPreset("yusei_magic", "Yusei Magic (油性マジック手書き · 実TTF適用)", "fonts/YuseiMagic-Regular.ttf", ""),
            new StickerFontPreset("hachi_maru_pop", "Hachi Maru Pop (ゆるかわ手書き · 実TTF適用)", "fonts/HachiMaruPop-Regular.ttf", ""),
            new StickerFontPreset("dela_gothic", "Dela Gothic One (極太インパクト · 実TTF適用)", "fonts/DelaGothicOne-Regular.ttf", ""),
            new StickerFontPreset("kiwi_maru", "Kiwi Maru (やさしい丸文字 · 実TTF適用)", "fonts/KiwiMaru-Medium.ttf", ""),
            new StickerFontPreset("ai_auto", "🤖 AI自動手書き（AIが文字を直接描画）", null,
                    "文字は太くて読みやすい丸ゴシック・手書き風の日本語フォントで、キャラクターの頭上に正確かつ鮮明に配置してください。")
    );

    private static final List<StickerFontPreset> EN_FREE_FONTS = Arrays.asList(
            new StickerFontPreset("lilita_one", "Lilita One (Chunky Rounded · Real TTF)", "fonts/LilitaOne-Regular.ttf", ""),
            new StickerFontPreset("bangers", "Bangers (Comic Book Pop · Real TTF)", "fonts/Bangers-Regular.ttf", ""),
            new StickerFontPreset("patrick_hand", "Patrick Hand (Marker Script · Real TTF)", "fonts/PatrickHand-Regular.ttf", ""),
            new StickerFontPreset("caveat_brush", "Caveat Brush (Brush Lettering · Real TTF)", "fonts/CaveatBrush-Regular.ttf", ""),
            new StickerFontPreset("ai_auto", "🤖 AI Auto Lettering (AI draws text)", null,
                    "Write the English text in bold, cute, rounded comic lettering with high legibility above each character.")
    );

    private Button stickerFontPickerBtn;
    private TextView stickerFontLangHintTv;
    private String selectedStickerFontId = "bm_jua";

    private final List<String> activeImageModelIds = new ArrayList<>(Arrays.asList(MODEL_IDS));
    private final List<String> activeImageModelLabels = new ArrayList<>(Arrays.asList(MODEL_LABELS));
    private final List<String> activeTextModelIds = new ArrayList<>(Arrays.asList(TEXT_MODEL_IDS));
    private final List<String> activeTextModelLabels = new ArrayList<>(Arrays.asList(TEXT_MODEL_LABELS));
    private ArrayAdapter<String> imageSpinnerAdapter;
    private ArrayAdapter<String> textSpinnerAdapter;

    private static final float[] FONT_SCALES = new float[]{0.85f, 1.0f, 1.15f, 1.30f};
    private static final String[] FONT_SCALE_LABELS = new String[]{"작게 (85%)", "보통 (100%)", "크게 (115%)", "아주 크게 (130%)"};

    // State
    private String appUiLang = "en"; // Phone locale: "ko", "ja", or "en" (default for all other locales)
    private int currentTab = TAB_PHOTO;
    private boolean isSettingsOpen = false;
    private boolean isApiKeyGuideOpen = false;
    private float currentFontScale = 1.0f;

    private String selectedMoodId = "cute";
    private String selectedThemeId = "default";
    private String selectedFishTarget = FISHING_SPECIES[0];
    private String selectedGymWorkoutType = GYM_WORKOUT_TYPES[0];
    private String selectedLanguageId = "ko";
    private String selectedBgMode = "white";
    private int selectedStickerSize = 108;
    private boolean selectedEmojiMode = false;
    private LinearLayout emojiModeCard;
    private int selectedStickerCount = 3; // Default 3 (range 1..15)
    private String selectedSubjectMode = "single"; // "single" (default: 1 person) or "all" (all people in photo)
    private byte[] selectedPhotoBytes = null;
    private byte[] originalSelectedPhotoBytes = null;
    private boolean hasUserManualCropOrSelection = false;
    private boolean isPhotoAlreadyWhiteIsolated = false;
    private boolean isUpdatingPhrasesProgrammatically = false;
    private boolean isPasswordVisible = false;

    private Uri cameraPhotoUri;
    private File cameraPhotoFile;
    private boolean pendingNativeCameraLaunch = false;

    // Cached generation results
    private Bitmap lastRawSheetBitmap = null;
    private List<String> lastPhrases = new ArrayList<>();
    private int lastStickerCount = 3;
    private String lastMoodLabel = "귀엽게";
    private String lastLanguageLabel = "한국어";
    private String lastUsedModel = "gemini-nano-banana-3";
    private OnDeviceStickerEngine.SliceResult lastSliceResult = null;

    // Root & Navigation Views
    private LinearLayout rootScreen;
    private TextView settingsToggleBtn;
    private TextView apiMissingBanner;
    private LinearLayout mainWizardContainer;
    private ScrollView settingsScreenView;
    private ScrollView apiKeyGuideView;
    private EditText guideApiKeyInput;
    private EditText aiVibeInput;

    private final TextView[] stepTabButtons = new TextView[4];
    private final ScrollView[] stepPageViews = new ScrollView[4];

    // Bottom Navigation Bar Views
    private Button bottomPrevBtn;
    private Button bottomNextBtn;

    // Settings Menu Views
    private EditText apiKeyInput;
    private Spinner modelSpinner;
    private Spinner textModelSpinner;
    private TextView apiKeyStatusView;
    private TextView billingSummaryTextView;
    private final Map<Float, TextView> fontScaleBtnViews = new LinkedHashMap<>();
    private EditText settingsSenderEmailInput;
    private EditText settingsDefaultEmailInput;

    // Live run billing accumulator
    private final Object billingLock = new Object();
    // Google Play In-App Voluntary Coffee Support
    private BillingClient playBillingClient;
    private ProductDetails coffeeProductDetails;
    private String coffeeFormattedPrice = "₩2,200";
    private Button settingsCoffeeBtn;
    private TextView settingsCoffeeStatusTv;
    private Button resultCoffeeBtn;
    private double activeRunCostUsd = 0.0;
    private int activeRunTokens = 0;
    private String activeRunModel = "";

    // Step 0 (Photo) Views
    private ImageView photoPreviewImage;
    private TextView photoPlaceholderText;
    private TextView photoReadyBadge;
    private LinearLayout photoEditToolsRow;
    private LinearLayout photoSinglePersonBtn;
    private LinearLayout photoAllPeopleBtn;

    // Step 1 (Theme & Mood) Views
    private TextView stickerCountValueTv;
    private final Map<Integer, TextView> countQuickChipViews = new LinkedHashMap<>();
    private LinearLayout themeSinglePersonBtn;
    private LinearLayout themeAllPeopleBtn;
    private final Map<String, LinearLayout> moodCardViews = new LinkedHashMap<>();
    private EditText customMoodInput;
    private final Map<String, TextView> themeTabViews = new LinkedHashMap<>();
    private LinearLayout fishingSpeciesContainer;
    private final Map<String, TextView> fishingSpeciesChipViews = new LinkedHashMap<>();
    private LinearLayout gymWorkoutContainer;
    private final Map<String, TextView> gymWorkoutChipViews = new LinkedHashMap<>();

    // Step 2 (Detail Edit) Views
    private final Map<String, TextView> langTabViews = new LinkedHashMap<>();
    private final EditText[] phraseInputs = new EditText[15];
    private final EditText[] sceneInputs = new EditText[15];
    private final LinearLayout[] phraseCells = new LinearLayout[15];
    private GridLayout phrasesGrid;
    private boolean isSingleColumnPoseEditMode = false;
    private CheckBox autoPromptCheckBox;
    private EditText promptEditText;
    private LinearLayout bgWhiteCard;
    private LinearLayout bgTransparentCard;
    private final Map<Integer, TextView> sizeBtnViews = new LinkedHashMap<>();
    private EditText emailInput;

    // Step 3 (Result) Views
    private LinearLayout resultEmptyStateBox;
    private LinearLayout resultContentCard;
    private TextView resultTitleTv;
    private TextView resultMetaBadge;
    private TextView resultStatusBanner;
    private FrameLayout sheetPreviewContainer;
    private ImageView resultSheetImageView;
    private Button inspectOriginalBtn;
    private GridLayout resultStickersGrid;
    private EditText resendEmailInput;

    // Loading Dialog Views
    private AlertDialog progressDialog;
    private TextView progressTitleView;
    private TextView progressDescView;

    private String detectSystemAppLang() {
        String lang = Locale.getDefault().getLanguage();
        if ("ko".equalsIgnoreCase(lang)) return "ko";
        if ("ja".equalsIgnoreCase(lang)) return "ja";
        return "en";
    }

    private String t(String ko, String ja, String en) {
        if ("ko".equals(appUiLang)) return ko;
        if ("ja".equals(appUiLang)) return ja;
        return en;
    }

    private String getLocalizedMoodLabel(MoodPreset mp) {
        switch (mp.id) {
            case "real_face_bighead": return t("실사 처럼", "リアル顔アニメ風", "Real Face");
            case "cute": return t("귀엽게", "かわいい", "Cute");
            case "energetic": return t("발랄하게", "ポップ＆元気", "Energetic");
            case "serious": return t("진지하게", "真剣・ギャップ", "Serious");
            case "comic": return t("코믹/익살스럽게", "コミック・面白い", "Comic");
            case "office": return t("직장인 공감", "ビジネス・仕事", "Office");
            case "warm": return t("따뜻하고 감성적으로", "癒やし・パステル", "Warm");
            case "lovely": return t("애교 가득 러블리", "ラブリー", "Lovely");
            case "hip": return t("힙 & 트렌디하게", "トレンディ", "Trendy");
            case "fishing": return t("낚시 테마", "釣りテーマ", "Fishing");
            case "travel": return t("여행 테마", "旅行テーマ", "Travel");
            case "gym": return t("GYM 헬스 테마", "GYMフィットネス", "GYM Fitness");
            default: return mp.label;
        }
    }

    private String getLocalizedMoodSubtitle(MoodPreset mp) {
        switch (mp.id) {
            case "real_face_bighead": return t("실제 얼굴 표정 변화 + 귀여운 몸통", "実際の顔・表情＋かわいいミニボディ", "Real face expressions + cute chibi body");
            case "cute": return t("동글동글 친근한 일상 SD", "丸みのある親しみやすい日常SD", "Friendly rounded daily 2D SD");
            case "energetic": return t("하이텐션 & 리액션 폭발", "ハイテンション＆リアクション全開", "High-energy fun reactions");
            case "serious": return t("결연한 눈빛 & 반전 매력", "真剣な眼差しとギャップの魅力", "Dramatic gaze & funny contrast");
            case "comic": return t("과장된 표정 & 개그 유머", "大げさな表情とユーモア表現", "Exaggerated comic expressions");
            case "office": return t("예의 바른 사회생활 필수템", "丁寧で使いやすい仕事向けスタンプ", "Polite & relatable workplace reactions");
            case "warm": return t("포근한 파스텔 힐링 무드", "やさしいパステル癒やしテイスト", "Soft pastel cozy healing mood");
            case "lovely": return t("하트 뿜뿜 커플·가족용", "ハートいっぱい・カップル＆家族向け", "Heart-filled cute & sweet style");
            case "hip": return t("MZ 감성 스트릿 팝 스타일", "おしゃれなストリートポップ画風", "Cool vibrant street-pop vibe");
            case "fishing": return t("낚시 모습 & 대물 인증샷 포즈", "釣り＆大物記念ショットポーズ", "Casting & big-catch trophy poses");
            case "travel": return t("설레는 출발·인증샷·맛집·힐링", "出発・記念写真・グルメ・リラックス", "Trip departure, food & sightseeing");
            case "gym": return t("근육운동·유산소·오운완 포즈", "筋トレ・有酸素・トレ完了ポーズ", "Weights, cardio & workout-done poses");
            default: return mp.subtitle;
        }
    }

    private String getLocalizedMoodBadge(MoodPreset mp) {
        switch (mp.id) {
            case "real_face_bighead": return t("NEW 실사", "NEW リアル", "NEW Real");
            case "cute": return t("인기 1위", "人気No.1", "Top Pick");
            case "energetic": return t("텐션 업", "元気", "Hype");
            case "serious": return t("반전 개그", "ギャップ", "Dramatic");
            case "comic": return t("웃음 보장", "爆笑", "Funny");
            case "office": return t("단톡방 추천", "仕事向け", "Work");
            case "warm": return t("힐링 감성", "癒やし", "Cozy");
            case "lovely": return t("러블리", "ラブリー", "Sweet");
            case "hip": return t("트렌디", "おしゃれ", "Cool");
            case "fishing": return t("강태공 필수", "釣り好き", "Angler");
            case "travel": return t("여행 필수", "旅行", "Travel");
            case "gym": return t("오운완 필수", "ジム", "Fitness");
            default: return mp.badge;
        }
    }

    private String getLocalizedFishLabel(String sp) {
        if (sp == null) return "";
        if (sp.startsWith("전체")) return t("전체 (6종 혼합)", "すべて (6種ミックス)", "All (6 Species Mix)");
        if (sp.equals("광어")) return t("광어", "ヒラメ", "Flounder");
        if (sp.equals("참돔")) return t("참돔", "マダイ", "Red Seabream");
        if (sp.equals("돌돔")) return t("돌돔", "イシダイ", "Rockbream");
        if (sp.equals("갈치")) return t("갈치", "タチウオ", "Hairtail");
        if (sp.equals("문어")) return t("문어", "タコ", "Octopus");
        if (sp.startsWith("부리")) return t("부리(방어/부시리)", "ブリ・ヒラマサ", "Amberjack");
        return sp;
    }

    private String getLocalizedGymWorkoutLabel(String wt) {
        if (wt == null) return "";
        if (wt.startsWith("전체")) return t("전체 (근육운동 + 유산소운동)", "すべて (筋トレ＋有酸素)", "All (Weights + Cardio)");
        if (wt.contains("근육운동")) return t("🏋️ 근육운동 집중 (웨이트)", "🏋️ 筋トレ集中 (ウェイト)", "🏋️ Weight Training Focus");
        if (wt.contains("유산소운동")) return t("🏃 유산소운동 집중 (카디오)", "🏃 有酸素運動集中 (カーディオ)", "🏃 Cardio Focus");
        return wt;
    }

    private String getLocalizedFontScaleLabel(int idx) {
        switch (idx) {
            case 0: return t("작게 (85%)", "小 (85%)", "Small (85%)");
            case 1: return t("보통 (100%)", "標準 (100%)", "Normal (100%)");
            case 2: return t("크게 (115%)", "大 (115%)", "Large (115%)");
            default: return t("아주 크게 (130%)", "特大 (130%)", "Extra Large (130%)");
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        installCrashDiagnosticHandler();
        appUiLang = detectSystemAppLang();
        selectedLanguageId = appUiLang;
        loadInitialFontScaleOnly();
        buildNativeUi();
        loadSavedSettings();
        refreshMoodSelectionUi();
        refreshThemeTabsUi();
        refreshFishingSpeciesChipsUi();
        refreshGymWorkoutChipsUi();
        refreshLanguageTabsUi();
        refreshBgOptionUi();
        refreshSizeBtnUi();
        refreshStickerCountUi();
        refreshSubjectModeUi();
        rebuildPhrasesGridColumns();
        refreshFontScaleBtnUi();
        refreshPromptIfAuto();
        updateApiMissingBanner();
        setupUsageBillingListener();
        refreshBillingSummaryUi();
        refreshStickerFontSpinnerUi();
        switchToTab(TAB_PHOTO);
        requestInitialPermissionsIfNeeded();
        checkForAppUpdate(false);
        refreshLiveModelsSilentlyIfKeySaved();
        initCoffeeBilling();
    }

    @Override
    protected void onPause() {
        super.onPause();
        saveLastPhrasesAndScenes();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (playBillingClient != null) {
            try {
                playBillingClient.endConnection();
            } catch (Exception ignored) {
            }
        }
    }

    @Override
    public void onBackPressed() {
        if (isApiKeyGuideOpen) {
            setApiKeyGuideVisible(false);
            return;
        }
        if (isSettingsOpen) {
            setSettingsVisible(false);
            return;
        }
        if (currentTab > TAB_PHOTO) {
            switchToTab(currentTab - 1);
            return;
        }
        super.onBackPressed();
    }

    private int dp(int value) {
        return Math.round(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, value, getResources().getDisplayMetrics()));
    }

    private void setScaledSp(TextView tv, float baseSp) {
        tv.setTag(TAG_BASE_SP, baseSp);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, baseSp * currentFontScale);
    }

    private void applyFontScaleToViewTree(View v) {
        if (v == null || isFinishing() || isDestroyed()) return;
        try {
            if (v instanceof TextView) {
                Object tag = v.getTag(TAG_BASE_SP);
                if (tag instanceof Float) {
                    ((TextView) v).setTextSize(TypedValue.COMPLEX_UNIT_SP, ((Float) tag) * currentFontScale);
                }
            }
            if (v instanceof ViewGroup) {
                ViewGroup vg = (ViewGroup) v;
                for (int i = 0; i < vg.getChildCount(); i++) {
                    applyFontScaleToViewTree(vg.getChildAt(i));
                }
            }
        } catch (Throwable ignored) {
        }
    }

    private GradientDrawable roundedBox(int fillColor, int strokeColor, int strokeWidthDp, int radiusDp) {
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(fillColor);
        gd.setCornerRadius(dp(radiusDp));
        if (strokeWidthDp > 0) {
            gd.setStroke(dp(strokeWidthDp), strokeColor);
        }
        return gd;
    }

    private Drawable createCheckerboardDrawable() {
        return new Drawable() {
            private final Paint lightPaint = new Paint();
            private final Paint darkPaint = new Paint();
            {
                lightPaint.setColor(Color.WHITE);
                darkPaint.setColor(Color.parseColor("#E2E8F0"));
            }

            @Override
            public void draw(Canvas canvas) {
                int cell = dp(8);
                int w = getBounds().width();
                int h = getBounds().height();
                canvas.drawRect(getBounds(), lightPaint);
                for (int y = 0; y < h; y += cell) {
                    for (int x = 0; x < w; x += cell) {
                        if (((x / cell) + (y / cell)) % 2 == 1) {
                            canvas.drawRect(x, y, Math.min(w, x + cell), Math.min(h, y + cell), darkPaint);
                        }
                    }
                }
            }

            @Override
            public void setAlpha(int alpha) {}

            @Override
            public void setColorFilter(ColorFilter colorFilter) {}

            @Override
            public int getOpacity() {
                return PixelFormat.OPAQUE;
            }
        };
    }

    private void buildNativeUi() {
        rootScreen = new LinearLayout(this);
        rootScreen.setOrientation(LinearLayout.VERTICAL);
        rootScreen.setBackgroundColor(COLOR_BG_GRAY);
        rootScreen.setFitsSystemWindows(true);
        rootScreen.setLayoutParams(new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        // 1. Top Native App Header Bar (Modern Royal Blue + ⚙️ Settings)
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setBackgroundColor(Color.parseColor("#2563EB"));
        header.setPadding(dp(14), dp(10), dp(14), dp(10));

        TextView logoBadge = new TextView(this);
        logoBadge.setText("✨");
        logoBadge.setTextColor(Color.parseColor("#2563EB"));
        setScaledSp(logoBadge, 16);
        logoBadge.setTypeface(Typeface.DEFAULT_BOLD);
        logoBadge.setGravity(Gravity.CENTER);
        logoBadge.setBackground(roundedBox(Color.WHITE, 0, 0, 10));
        LinearLayout.LayoutParams logoLp = new LinearLayout.LayoutParams(dp(34), dp(34));
        logoLp.rightMargin = dp(10);
        header.addView(logoBadge, logoLp);

        LinearLayout titleCol = new LinearLayout(this);
        titleCol.setOrientation(LinearLayout.VERTICAL);
        TextView titleTv = new TextView(this);
        titleTv.setText(t("AI 이모티콘 스튜디오", "AI スタンプスタジオ", "AI Sticker Studio"));
        titleTv.setTextColor(Color.WHITE);
        setScaledSp(titleTv, 15.5f);
        titleTv.setTypeface(Typeface.DEFAULT_BOLD);
        TextView subTv = new TextView(this);
        subTv.setText(t(
                "단계별 탭 마법사 · v7.1 (실제 무료 TTF 폰트 적용)",
                "ステップウィザード · v7.1 (実TTF無料フォント適用)",
                "Step Wizard · v7.1 (Real Free TTF Fonts)"
        ));
        subTv.setTextColor(Color.parseColor("#DBEAFE"));
        setScaledSp(subTv, 10.5f);
        titleCol.addView(titleTv);
        titleCol.addView(subTv);
        header.addView(titleCol, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        settingsToggleBtn = new TextView(this);
        settingsToggleBtn.setText(t("⚙️ 설정", "⚙️ 設定", "⚙️ Settings"));
        settingsToggleBtn.setTextColor(Color.parseColor("#1E3A8A"));
        setScaledSp(settingsToggleBtn, 12.5f);
        settingsToggleBtn.setTypeface(Typeface.DEFAULT_BOLD);
        settingsToggleBtn.setPadding(dp(12), dp(7), dp(12), dp(7));
        settingsToggleBtn.setBackground(roundedBox(Color.WHITE, 0, 0, 99));
        settingsToggleBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (isApiKeyGuideOpen) {
                    setApiKeyGuideVisible(false);
                } else {
                    setSettingsVisible(!isSettingsOpen);
                }
            }
        });
        header.addView(settingsToggleBtn);

        rootScreen.addView(header, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // Optional slim API key missing notice banner (tapping opens dedicated API Key Guide page)
        apiMissingBanner = new TextView(this);
        apiMissingBanner.setText(t(
                "🔑 Gemini API 키가 없습니다. 여기를 눌러 [📖 쉬운 발급 가이드]를 따라 설정해 보세요 →",
                "🔑 Gemini APIキーが未設定です。ここをタップして[📖 簡単取得ガイド]を見る →",
                "🔑 Gemini API Key is not set. Tap here for the [📖 Easy Setup Guide] →"
        ));
        apiMissingBanner.setTextColor(Color.parseColor("#92400E"));
        apiMissingBanner.setBackgroundColor(Color.parseColor("#FEF3C7"));
        setScaledSp(apiMissingBanner, 11.5f);
        apiMissingBanner.setTypeface(Typeface.DEFAULT_BOLD);
        apiMissingBanner.setPadding(dp(14), dp(9), dp(14), dp(9));
        apiMissingBanner.setGravity(Gravity.CENTER_VERTICAL);
        apiMissingBanner.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                setApiKeyGuideVisible(true);
            }
        });
        rootScreen.addView(apiMissingBanner, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // 2. Main Body Container (switches cleanly between Wizard Tabs and Settings Menu)
        FrameLayout bodyFrame = new FrameLayout(this);

        // 2-A. Main 4-Step Wizard Container
        mainWizardContainer = new LinearLayout(this);
        mainWizardContainer.setOrientation(LinearLayout.VERTICAL);

        // Step Tab Bar
        LinearLayout tabBar = new LinearLayout(this);
        tabBar.setOrientation(LinearLayout.HORIZONTAL);
        tabBar.setBackgroundColor(Color.WHITE);
        tabBar.setPadding(dp(8), dp(8), dp(8), dp(8));
        String[] tabLabels = new String[]{"1. 📷 사진", "2. 🎭 테마", "3. ✏️ 상세수정", "4. 🎨 결과"};
        for (int i = 0; i < 4; i++) {
            final int tabIdx = i;
            TextView tabBtn = new TextView(this);
            tabBtn.setText(tabLabels[i]);
            tabBtn.setGravity(Gravity.CENTER);
            setScaledSp(tabBtn, 11.5f);
            tabBtn.setTypeface(Typeface.DEFAULT_BOLD);
            tabBtn.setPadding(dp(4), dp(9), dp(4), dp(9));
            tabBtn.setSingleLine(true);
            tabBtn.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    switchToTab(tabIdx);
                }
            });
            LinearLayout.LayoutParams tLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            if (i < 3) tLp.rightMargin = dp(5);
            tabBar.addView(tabBtn, tLp);
            stepTabButtons[i] = tabBtn;
        }
        mainWizardContainer.addView(tabBar, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // Thin divider
        View divider = new View(this);
        divider.setBackgroundColor(COLOR_BORDER);
        mainWizardContainer.addView(divider, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(1)));

        // Step Pages Frame
        FrameLayout pagesFrame = new FrameLayout(this);
        stepPageViews[TAB_PHOTO] = buildPhotoStepPage();
        stepPageViews[TAB_THEME] = buildThemeStepPage();
        stepPageViews[TAB_EDIT] = buildDetailEditStepPage();
        stepPageViews[TAB_RESULT] = buildResultStepPage();

        for (int i = 0; i < 4; i++) {
            pagesFrame.addView(stepPageViews[i], new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        }
        mainWizardContainer.addView(pagesFrame, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        // Sticky Step Navigation Bottom Bar
        LinearLayout bottomBar = new LinearLayout(this);
        bottomBar.setOrientation(LinearLayout.HORIZONTAL);
        bottomBar.setBackgroundColor(Color.WHITE);
        bottomBar.setPadding(dp(14), dp(10), dp(14), dp(10));

        bottomPrevBtn = new Button(this);
        bottomPrevBtn.setAllCaps(false);
        setScaledSp(bottomPrevBtn, 13.5f);
        bottomPrevBtn.setTypeface(Typeface.DEFAULT_BOLD);
        bottomPrevBtn.setTextColor(COLOR_TEXT_MAIN);
        bottomPrevBtn.setBackground(roundedBox(Color.parseColor("#F1F5F9"), Color.parseColor("#CBD5E1"), 1, 14));
        bottomPrevBtn.setPadding(dp(14), 0, dp(14), 0);
        LinearLayout.LayoutParams prevLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, dp(50));
        prevLp.rightMargin = dp(8);
        bottomBar.addView(bottomPrevBtn, prevLp);

        bottomNextBtn = new Button(this);
        bottomNextBtn.setAllCaps(false);
        setScaledSp(bottomNextBtn, 15f);
        bottomNextBtn.setTypeface(Typeface.DEFAULT_BOLD);
        bottomNextBtn.setTextColor(COLOR_KAKAO_BROWN);
        bottomNextBtn.setBackground(roundedBox(COLOR_KAKAO_YELLOW, COLOR_KAKAO_BROWN, 1, 14));
        bottomBar.addView(bottomNextBtn, new LinearLayout.LayoutParams(0, dp(50), 1f));

        mainWizardContainer.addView(bottomBar, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        bodyFrame.addView(mainWizardContainer, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        // 2-B. Dedicated Settings Menu Screen (⚙️ 설정)
        settingsScreenView = buildSettingsScreen();
        settingsScreenView.setVisibility(View.GONE);
        bodyFrame.addView(settingsScreenView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        // 2-C. Dedicated Step-by-Step Gemini API Key Guide Page (📖 발급 안내)
        apiKeyGuideView = buildApiKeyGuideScreen();
        apiKeyGuideView.setVisibility(View.GONE);
        bodyFrame.addView(apiKeyGuideView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        rootScreen.addView(bodyFrame, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        setContentView(rootScreen);
    }

    // ==================== DEDICATED GEMINI API KEY GUIDE PAGE ====================
    private ScrollView buildApiKeyGuideScreen() {
        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        sv.setBackgroundColor(COLOR_BG_GRAY);

        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(dp(14), dp(14), dp(14), dp(28));

        // Back bar
        Button backBtn = new Button(this);
        backBtn.setText(t("← 이전 화면으로 돌아가기", "← 前の画面に戻る", "← Back"));
        backBtn.setAllCaps(false);
        setScaledSp(backBtn, 13.5f);
        backBtn.setTypeface(Typeface.DEFAULT_BOLD);
        backBtn.setTextColor(Color.parseColor("#1E3A8A"));
        backBtn.setBackground(roundedBox(Color.WHITE, Color.parseColor("#2563EB"), 1, 12));
        backBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                setApiKeyGuideVisible(false);
            }
        });
        LinearLayout.LayoutParams bbLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(46));
        bbLp.bottomMargin = dp(12);
        list.addView(backBtn, bbLp);

        // Intro Card
        LinearLayout introCard = createSectionCard("#EFF6FF", "#3B82F6");
        introCard.addView(createSectionHeader("📖",
                t("Gemini API Key 쉬운 발급 가이드", "Gemini APIキー簡単取得ガイド", "Easy Gemini API Key Setup Guide"),
                t("약 1분 소요", "約1分で完了", "~1 min")));

        TextView introDesc = new TextView(this);
        introDesc.setText(t(
                "Google 계정만 있으면 누구나 무료로 API Key를 발급받을 수 있습니다.\n발급한 키는 외부 서버에 전송되지 않고 본인 스마트폰 내부에만 안전하게 저장됩니다.",
                "Googleアカウントがあれば誰でも無料でAPIキーを取得できます。\nキーは外部サーバーへ送信されず、お使いのスマートフォン内のみに安全に保存されます。",
                "Anyone with a Google account can get an API key for free.\nYour key is never sent to any third-party server and stays securely on your device."
        ));
        setScaledSp(introDesc, 12f);
        introDesc.setTextColor(Color.parseColor("#1E3A8A"));
        introCard.addView(introDesc);
        list.addView(introCard, cardMarginParams());

        // Step 1 Card
        LinearLayout s1 = createSectionCard("#FFFFFF", "#E5E8EB");
        s1.addView(createSectionHeader("1️⃣",
                t("Google AI Studio 열기", "Google AI Studioを開く", "Open Google AI Studio"),
                "aistudio.google.com"));
        TextView s1Desc = new TextView(this);
        s1Desc.setText(t(
                "아래 버튼을 눌러 Google 공식 API 키 발급 페이지로 이동한 뒤 Google 계정으로 로그인하세요.",
                "下のボタンからGoogle公式のAPIキー発行ページを開き、Googleアカウントでログインします。",
                "Tap the button below to open the official Google AI Studio page and sign in with your Google account."
        ));
        setScaledSp(s1Desc, 12f);
        s1Desc.setTextColor(COLOR_TEXT_SUB);
        s1.addView(s1Desc);

        Button openStudioBtn = new Button(this);
        openStudioBtn.setText(t(
                "🌐 Google AI Studio 바로 열기",
                "🌐 Google AI Studioを開く",
                "🌐 Open Google AI Studio"
        ));
        openStudioBtn.setAllCaps(false);
        setScaledSp(openStudioBtn, 13.5f);
        openStudioBtn.setTypeface(Typeface.DEFAULT_BOLD);
        openStudioBtn.setTextColor(Color.WHITE);
        openStudioBtn.setBackground(roundedBox(Color.parseColor("#2563EB"), 0, 0, 12));
        openStudioBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                try {
                    startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("https://aistudio.google.com/apikey")));
                } catch (Exception e) {
                    Toast.makeText(MainActivity.this,
                            t("브라우저를 열 수 없습니다.", "ブラウザを開けませんでした。", "Could not open browser."),
                            Toast.LENGTH_SHORT).show();
                }
            }
        });
        LinearLayout.LayoutParams osLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(46));
        osLp.topMargin = dp(10);
        s1.addView(openStudioBtn, osLp);
        list.addView(s1, cardMarginParams());

        // Step 2 Card
        LinearLayout s2 = createSectionCard("#FFFFFF", "#E5E8EB");
        s2.addView(createSectionHeader("2️⃣",
                t("API 키 만들기 및 복사", "APIキーを作成してコピー", "Create & Copy Your API Key"),
                "AIza..."));
        TextView s2Desc = new TextView(this);
        s2Desc.setText(t(
                "① 화면의 [Create API key (API 키 만들기)] 버튼을 누릅니다.\n"
                        + "② 프로젝트를 선택(또는 자동 생성)하면 'AIza...'로 시작하는 키가 생성됩니다.\n"
                        + "③ 오른쪽 [Copy (복사)] 버튼을 눌러 키를 복사한 뒤 이 앱으로 돌아오세요.",
                "① 画面の「Create API key (APIキーを作成)」ボタンをタップします。\n"
                        + "② プロジェクトを選択（または作成）すると「AIza...」で始まるキーが発行されます。\n"
                        + "③ 右側の「Copy (コピー)」ボタンでキーをコピーし、このアプリに戻ってください。",
                "1. Tap the [Create API key] button on the page.\n"
                        + "2. Select or create a Google Cloud project to generate a key starting with 'AIza...'.\n"
                        + "3. Tap [Copy] and return to this app."
        ));
        setScaledSp(s2Desc, 12f);
        s2Desc.setTextColor(COLOR_TEXT_MAIN);
        s2.addView(s2Desc);
        list.addView(s2, cardMarginParams());

        // Step 3 Card: Direct Paste & Save
        LinearLayout s3 = createSectionCard("#ECFDF5", "#10B981");
        s3.addView(createSectionHeader("3️⃣",
                t("여기에 붙여넣고 바로 저장!", "ここに貼り付けて保存！", "Paste & Save Right Here!"),
                t("설정 완료", "設定完了", "Done")));

        guideApiKeyInput = new EditText(this);
        guideApiKeyInput.setHint(t(
                "복사한 Gemini API 키 붙여넣기 (AIza...)",
                "コピーしたGemini APIキーを貼り付け (AIza...)",
                "Paste your Gemini API Key here (AIza...)"
        ));
        guideApiKeyInput.setSingleLine(true);
        setScaledSp(guideApiKeyInput, 13f);
        guideApiKeyInput.setPadding(dp(12), dp(11), dp(12), dp(11));
        guideApiKeyInput.setBackground(roundedBox(Color.WHITE, Color.parseColor("#6EE7B7"), 1, 10));
        s3.addView(guideApiKeyInput, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        LinearLayout guideBtnRow = new LinearLayout(this);
        guideBtnRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams gbrLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        gbrLp.topMargin = dp(10);

        Button pasteBtn = new Button(this);
        pasteBtn.setText(t("📋 붙여넣기", "📋 貼り付け", "📋 Paste"));
        pasteBtn.setAllCaps(false);
        setScaledSp(pasteBtn, 12.5f);
        pasteBtn.setTypeface(Typeface.DEFAULT_BOLD);
        pasteBtn.setTextColor(Color.parseColor("#065F46"));
        pasteBtn.setBackground(roundedBox(Color.WHITE, Color.parseColor("#10B981"), 1, 10));
        pasteBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                if (cm != null && cm.hasPrimaryClip() && cm.getPrimaryClip() != null && cm.getPrimaryClip().getItemCount() > 0) {
                    CharSequence clipText = cm.getPrimaryClip().getItemAt(0).coerceToText(MainActivity.this);
                    if (clipText != null) {
                        guideApiKeyInput.setText(clipText.toString().trim());
                        Toast.makeText(MainActivity.this,
                                t("📋 클립보드에서 붙여넣었습니다.", "📋 クリップボードから貼り付けました。", "📋 Pasted from clipboard."),
                                Toast.LENGTH_SHORT).show();
                        return;
                    }
                }
                Toast.makeText(MainActivity.this,
                        t("클립보드에 복사된 텍스트가 없습니다.", "クリップボードが空です。", "Clipboard is empty."),
                        Toast.LENGTH_SHORT).show();
            }
        });
        LinearLayout.LayoutParams pbLp = new LinearLayout.LayoutParams(0, dp(46), 0.9f);
        pbLp.rightMargin = dp(8);
        guideBtnRow.addView(pasteBtn, pbLp);

        Button saveGuideKeyBtn = new Button(this);
        saveGuideKeyBtn.setText(t("💾 저장하고 시작하기", "💾 保存して始める", "💾 Save & Start"));
        saveGuideKeyBtn.setAllCaps(false);
        setScaledSp(saveGuideKeyBtn, 13f);
        saveGuideKeyBtn.setTypeface(Typeface.DEFAULT_BOLD);
        saveGuideKeyBtn.setTextColor(Color.WHITE);
        saveGuideKeyBtn.setBackground(roundedBox(Color.parseColor("#059669"), 0, 0, 10));
        saveGuideKeyBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String k = guideApiKeyInput.getText().toString().trim();
                if (k.isEmpty()) {
                    Toast.makeText(MainActivity.this,
                            t("API 키를 먼저 입력하거나 붙여넣어 주세요.", "APIキーを入力または貼り付けてください。", "Please enter or paste your API key first."),
                            Toast.LENGTH_SHORT).show();
                    return;
                }
                if (apiKeyInput != null) {
                    apiKeyInput.setText(k);
                }
                saveCurrentSettings();
                updateApiMissingBanner();
                refreshLiveModelsSilentlyIfKeySaved();
                setApiKeyGuideVisible(false);
                if (isSettingsOpen) setSettingsVisible(false);
                Toast.makeText(MainActivity.this,
                        t("✅ Gemini API 키가 저장되었습니다! 이제 스티커를 만들어 보세요.",
                          "✅ Gemini APIキーを保存しました！スタンプ作りを始めましょう。",
                          "✅ Gemini API Key saved! Ready to create stickers."),
                        Toast.LENGTH_LONG).show();
            }
        });
        guideBtnRow.addView(saveGuideKeyBtn, new LinearLayout.LayoutParams(0, dp(46), 1.4f));
        s3.addView(guideBtnRow, gbrLp);

        list.addView(s3, cardMarginParams());
        sv.addView(list);
        return sv;
    }

    private void setApiKeyGuideVisible(boolean visible) {
        isApiKeyGuideOpen = visible;
        if (visible && guideApiKeyInput != null && apiKeyInput != null) {
            guideApiKeyInput.setText(apiKeyInput.getText().toString().trim());
        }
        apiKeyGuideView.setVisibility(visible ? View.VISIBLE : View.GONE);
        if (visible) {
            settingsScreenView.setVisibility(View.GONE);
            mainWizardContainer.setVisibility(View.GONE);
            settingsToggleBtn.setText(t("✕ 닫기", "✕ 閉じる", "✕ Close"));
        } else {
            settingsScreenView.setVisibility(isSettingsOpen ? View.VISIBLE : View.GONE);
            mainWizardContainer.setVisibility(isSettingsOpen ? View.GONE : View.VISIBLE);
            settingsToggleBtn.setText(isSettingsOpen
                    ? t("✕ 닫기", "✕ 閉じる", "✕ Close")
                    : t("⚙️ 설정", "⚙️ 設定", "⚙️ Settings"));
        }
        updateApiMissingBanner();
    }

    // ==================== SETTINGS SCREEN (⚙️ 설정 메뉴) ====================
    private ScrollView buildSettingsScreen() {
        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        sv.setBackgroundColor(COLOR_BG_GRAY);

        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(dp(14), dp(14), dp(14), dp(24));

        // Back button bar
        Button backBtn = new Button(this);
        backBtn.setText(t("← 작업 화면으로 돌아가기", "← 作業画面に戻る", "← Back to Workspace"));
        backBtn.setAllCaps(false);
        setScaledSp(backBtn, 13.5f);
        backBtn.setTypeface(Typeface.DEFAULT_BOLD);
        backBtn.setTextColor(Color.parseColor("#1E3A8A"));
        backBtn.setBackground(roundedBox(Color.WHITE, Color.parseColor("#2563EB"), 1, 12));
        backBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                saveCurrentSettings();
                setSettingsVisible(false);
            }
        });
        LinearLayout.LayoutParams bbLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(46));
        bbLp.bottomMargin = dp(12);
        list.addView(backBtn, bbLp);

        // Settings Card 1: Gemini API Key & Model
        LinearLayout apiCard = createSectionCard("#FEFCE8", "#FACC15");
        apiCard.addView(createSectionHeader("🔑",
                t("Gemini API 키 및 모델 설정", "Gemini APIキー・モデル設定", "Gemini API Key & Models"),
                t("기기 내 안전 저장", "端末内に安全保存", "Saved on Device")));

        TextView apiHint = new TextView(this);
        apiHint.setText(t(
                "Google AI Studio(aistudio.google.com/apikey)에서 발급받은 Gemini API 키(AIza...)를 입력하세요. 외부 서버 없이 스마트폰에서 직접 Google Gemini API를 호출합니다.",
                "Google AI Studio(aistudio.google.com/apikey)で取得したGemini APIキー(AIza...)を入力してください。外部サーバーを経由せず端末から直接Google Gemini APIに接続します。",
                "Enter your Gemini API Key (AIza...) from Google AI Studio (aistudio.google.com/apikey). Your phone calls Google Gemini API directly with no relay server."
        ));
        setScaledSp(apiHint, 11.5f);
        apiHint.setTextColor(Color.parseColor("#713F12"));
        LinearLayout.LayoutParams ahLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        ahLp.bottomMargin = dp(8);
        apiCard.addView(apiHint, ahLp);

        Button openGuideFromSettingsBtn = new Button(this);
        openGuideFromSettingsBtn.setText(t(
                "📖 API Key 발급 방법 단계별 안내 보기",
                "📖 APIキー取得ステップガイドを見る",
                "📖 View Step-by-Step API Key Setup Guide"
        ));
        openGuideFromSettingsBtn.setAllCaps(false);
        setScaledSp(openGuideFromSettingsBtn, 12.5f);
        openGuideFromSettingsBtn.setTypeface(Typeface.DEFAULT_BOLD);
        openGuideFromSettingsBtn.setTextColor(Color.WHITE);
        openGuideFromSettingsBtn.setBackground(roundedBox(Color.parseColor("#2563EB"), 0, 0, 10));
        openGuideFromSettingsBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                setApiKeyGuideVisible(true);
            }
        });
        LinearLayout.LayoutParams ogLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(42));
        ogLp.bottomMargin = dp(10);
        apiCard.addView(openGuideFromSettingsBtn, ogLp);

        LinearLayout keyInputRow = new LinearLayout(this);
        keyInputRow.setOrientation(LinearLayout.HORIZONTAL);
        keyInputRow.setGravity(Gravity.CENTER_VERTICAL);

        apiKeyInput = new EditText(this);
        apiKeyInput.setHint(t(
                "여기에 Gemini API 키 입력 (AIza...)",
                "ここにGemini APIキーを入力 (AIza...)",
                "Enter Gemini API Key here (AIza...)"
        ));
        apiKeyInput.setSingleLine(true);
        apiKeyInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        setScaledSp(apiKeyInput, 13f);
        apiKeyInput.setPadding(dp(12), dp(10), dp(12), dp(10));
        apiKeyInput.setBackground(roundedBox(Color.WHITE, COLOR_BORDER, 1, 10));
        LinearLayout.LayoutParams keyLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        keyLp.rightMargin = dp(6);
        keyInputRow.addView(apiKeyInput, keyLp);

        final Button toggleKeyBtn = new Button(this);
        toggleKeyBtn.setText(t("보기", "表示", "Show"));
        toggleKeyBtn.setAllCaps(false);
        setScaledSp(toggleKeyBtn, 12f);
        toggleKeyBtn.setBackground(roundedBox(Color.WHITE, COLOR_BORDER, 1, 10));
        toggleKeyBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                isPasswordVisible = !isPasswordVisible;
                if (isPasswordVisible) {
                    apiKeyInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD);
                    toggleKeyBtn.setText(t("숨김", "隠す", "Hide"));
                } else {
                    apiKeyInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
                    toggleKeyBtn.setText(t("보기", "表示", "Show"));
                }
                apiKeyInput.setSelection(apiKeyInput.getText().length());
            }
        });
        keyInputRow.addView(toggleKeyBtn, new LinearLayout.LayoutParams(dp(68), dp(44)));
        apiCard.addView(keyInputRow);

        TextView modelLbl = new TextView(this);
        modelLbl.setText(t("🎨 이미지 생성용 LLM 모델 선택", "🎨 画像生成用LLMモデル選択", "🎨 Image Generation LLM Model"));
        setScaledSp(modelLbl, 12f);
        modelLbl.setTypeface(Typeface.DEFAULT_BOLD);
        modelLbl.setTextColor(COLOR_TEXT_MAIN);
        LinearLayout.LayoutParams mlLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        mlLp.topMargin = dp(10);
        apiCard.addView(modelLbl, mlLp);

        modelSpinner = new Spinner(this);
        imageSpinnerAdapter = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_dropdown_item, activeImageModelLabels);
        modelSpinner.setAdapter(imageSpinnerAdapter);
        modelSpinner.setBackground(roundedBox(Color.WHITE, COLOR_BORDER, 1, 10));
        LinearLayout.LayoutParams spinLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        spinLp.topMargin = dp(4);
        apiCard.addView(modelSpinner, spinLp);

        TextView textModelLbl = new TextView(this);
        textModelLbl.setText(t(
                "📝 프롬프트 · 텍스트용 LLM 모델 선택 (API 키 연결 시 최신 목록 자동 갱신)",
                "📝 プロンプト・テキスト用LLMモデル (APIキー接続時に最新リスト自動更新)",
                "📝 Prompt & Text LLM Model (auto-updates with latest models)"
        ));
        setScaledSp(textModelLbl, 12f);
        textModelLbl.setTypeface(Typeface.DEFAULT_BOLD);
        textModelLbl.setTextColor(COLOR_TEXT_MAIN);
        LinearLayout.LayoutParams tmlLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tmlLp.topMargin = dp(10);
        apiCard.addView(textModelLbl, tmlLp);

        textModelSpinner = new Spinner(this);
        textSpinnerAdapter = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_dropdown_item, activeTextModelLabels);
        textModelSpinner.setAdapter(textSpinnerAdapter);
        textModelSpinner.setBackground(roundedBox(Color.WHITE, COLOR_BORDER, 1, 10));
        LinearLayout.LayoutParams tSpinLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tSpinLp.topMargin = dp(4);
        apiCard.addView(textModelSpinner, tSpinLp);

        LinearLayout keyBtnRow = new LinearLayout(this);
        keyBtnRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams keyBtnRowLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        keyBtnRowLp.topMargin = dp(10);

        Button saveKeyBtn = new Button(this);
        saveKeyBtn.setText(t("💾 설정 저장", "💾 設定を保存", "💾 Save Settings"));
        saveKeyBtn.setAllCaps(false);
        saveKeyBtn.setTextColor(Color.WHITE);
        saveKeyBtn.setTypeface(Typeface.DEFAULT_BOLD);
        setScaledSp(saveKeyBtn, 13f);
        saveKeyBtn.setBackground(roundedBox(Color.parseColor("#2563EB"), 0, 0, 10));
        saveKeyBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                saveCurrentSettings();
                updateApiMissingBanner();
                showApiKeyStatus(true, t(
                        "✅ Gemini API 키 및 설정이 안전하게 저장되었습니다.",
                        "✅ Gemini APIキーと設定を安全に保存しました。",
                        "✅ Gemini API Key & settings saved securely."
                ));
            }
        });
        LinearLayout.LayoutParams saveBtnLp = new LinearLayout.LayoutParams(0, dp(44), 1f);
        saveBtnLp.rightMargin = dp(6);
        keyBtnRow.addView(saveKeyBtn, saveBtnLp);

        Button verifyKeyBtn = new Button(this);
        verifyKeyBtn.setText(t("🔍 키 테스트 & 최신 모델", "🔍 キー確認＆最新モデル", "🔍 Test Key & Models"));
        verifyKeyBtn.setAllCaps(false);
        verifyKeyBtn.setTextColor(COLOR_TEXT_MAIN);
        verifyKeyBtn.setTypeface(Typeface.DEFAULT_BOLD);
        setScaledSp(verifyKeyBtn, 12.5f);
        verifyKeyBtn.setBackground(roundedBox(Color.WHITE, Color.parseColor("#2563EB"), 1, 10));
        verifyKeyBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                final String key = apiKeyInput.getText().toString().trim();
                if (key.isEmpty()) {
                    showApiKeyStatus(false, t(
                            "❌ 먼저 Gemini API 키(AIza...)를 입력해 주세요.",
                            "❌ 先にGemini APIキー(AIza...)を入力してください。",
                            "❌ Please enter your Gemini API Key (AIza...) first."
                    ));
                    return;
                }
                saveCurrentSettings();
                updateApiMissingBanner();
                showApiKeyStatus(true, t(
                        "⏳ API 키로 사용 가능한 최신 이미지·텍스트 LLM 목록을 불러오는 중...",
                        "⏳ 利用可能な最新の画像・テキストLLM一覧を取得中...",
                        "⏳ Loading latest available image & text LLM models..."
                ));
                new Thread(new Runnable() {
                    @Override
                    public void run() {
                        final JSONObject res = OnDeviceStickerEngine.verifyApiKey(key);
                        runOnUiThread(new Runnable() {
                            @Override
                            public void run() {
                                if (res.optBoolean("ok", false)) {
                                    updateModelSpinnersFromApi(
                                            res.optJSONArray("image_models"),
                                            res.optJSONArray("text_models"));
                                }
                                showApiKeyStatus(res.optBoolean("ok", false), res.optString("message", ""));
                            }
                        });
                    }
                }).start();
            }
        });
        keyBtnRow.addView(verifyKeyBtn, new LinearLayout.LayoutParams(0, dp(44), 1f));
        apiCard.addView(keyBtnRow, keyBtnRowLp);

        apiKeyStatusView = new TextView(this);
        setScaledSp(apiKeyStatusView, 12f);
        apiKeyStatusView.setPadding(dp(10), dp(8), dp(10), dp(8));
        apiKeyStatusView.setVisibility(View.GONE);
        LinearLayout.LayoutParams statusLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        statusLp.topMargin = dp(8);
        apiCard.addView(apiKeyStatusView, statusLp);

        list.addView(apiCard, cardMarginParams());

        // Settings Card 1-B: API Billing & Monthly Cumulative Cost Tracker
        LinearLayout billingCard = createSectionCard("#ECFDF5", "#10B981");
        billingCard.addView(createSectionHeader("💰",
                t("API 예상 요금 및 이번 달 누적", "API予想料金・今月の累計", "Estimated API Cost & Monthly Total"),
                t("실시간 토큰 집계", "リアルタイム集計", "Live Tracking")));

        billingSummaryTextView = new TextView(this);
        setScaledSp(billingSummaryTextView, 12.5f);
        billingSummaryTextView.setTextColor(Color.parseColor("#064E3B"));
        billingSummaryTextView.setPadding(dp(10), dp(10), dp(10), dp(10));
        billingSummaryTextView.setBackground(roundedBox(Color.WHITE, Color.parseColor("#A7F3D0"), 1, 10));
        billingCard.addView(billingSummaryTextView);

        Button resetMonthlyBtn = new Button(this);
        resetMonthlyBtn.setText(t("🗑️ 이번 달 누적 요금 초기화", "🗑️ 今月の累計料金をリセット", "🗑️ Reset Monthly Cost Total"));
        resetMonthlyBtn.setAllCaps(false);
        setScaledSp(resetMonthlyBtn, 12f);
        resetMonthlyBtn.setTypeface(Typeface.DEFAULT_BOLD);
        resetMonthlyBtn.setTextColor(Color.parseColor("#065F46"));
        resetMonthlyBtn.setBackground(roundedBox(Color.WHITE, Color.parseColor("#6EE7B7"), 1, 10));
        resetMonthlyBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                new AlertDialog.Builder(MainActivity.this)
                        .setTitle(t("이번 달 누적 요금 초기화", "今月の累計料金をリセット", "Reset Monthly Total"))
                        .setMessage(t(
                                "이번 달(" + getCurrentYearMonthKey() + ") 앱 내 누적 요금 기록을 0원으로 초기화하시겠습니까?",
                                "今月(" + getCurrentYearMonthKey() + ")の累計料金記録を0にリセットしますか？",
                                "Reset the cumulative API cost log for " + getCurrentYearMonthKey() + " to 0?"
                        ))
                        .setPositiveButton(t("초기화", "リセット", "Reset"), new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface dialog, int which) {
                                String ym = getCurrentYearMonthKey();
                                SharedPreferences prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
                                prefs.edit()
                                        .putFloat("usage_usd_" + ym, 0f)
                                        .putInt("usage_tokens_" + ym, 0)
                                        .putInt("usage_runs_" + ym, 0)
                                        .apply();
                                refreshBillingSummaryUi();
                                Toast.makeText(MainActivity.this,
                                        t("이번 달 누적 요금이 초기화되었습니다.", "今月の累計料金をリセットしました。", "Monthly cost log reset."),
                                        Toast.LENGTH_SHORT).show();
                            }
                        })
                        .setNegativeButton(t("취소", "キャンセル", "Cancel"), null)
                        .show();
            }
        });
        LinearLayout.LayoutParams rmbLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(40));
        rmbLp.topMargin = dp(8);
        billingCard.addView(resetMonthlyBtn, rmbLp);

        list.addView(billingCard, cardMarginParams());

        // Settings Card 2: App Font Size Control
        LinearLayout fontCard = createSectionCard("#FFFFFF", "#E5E8EB");
        fontCard.addView(createSectionHeader("🔠",
                t("앱 글자 크기 변경", "文字サイズ変更", "App Font Size"),
                t("즉시 반영", "即時反映", "Instant")));

        TextView fontDesc = new TextView(this);
        fontDesc.setText(t(
                "원하는 글자 크기를 선택하면 앱 전체 화면의 글자 크기가 즉시 조절되어 저장됩니다.",
                "お好みの文字サイズを選ぶと、アプリ全体の文字サイズがすぐに調整・保存されます。",
                "Choose a font size to adjust and save text scaling across the entire app."
        ));
        setScaledSp(fontDesc, 11.5f);
        fontDesc.setTextColor(COLOR_TEXT_SUB);
        LinearLayout.LayoutParams fdLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        fdLp.bottomMargin = dp(10);
        fontCard.addView(fontDesc, fdLp);

        GridLayout fontGrid = new GridLayout(this);
        fontGrid.setColumnCount(2);
        for (int i = 0; i < FONT_SCALES.length; i++) {
            final float scaleVal = FONT_SCALES[i];
            TextView fBtn = new TextView(this);
            fBtn.setText(getLocalizedFontScaleLabel(i));
            fBtn.setGravity(Gravity.CENTER);
            setScaledSp(fBtn, 12.5f);
            fBtn.setTypeface(Typeface.DEFAULT_BOLD);
            fBtn.setPadding(dp(10), dp(12), dp(10), dp(12));
            fBtn.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    currentFontScale = scaleVal;
                    saveCurrentSettings();
                    refreshFontScaleBtnUi();
                    applyFontScaleToViewTree(rootScreen);
                    Toast.makeText(MainActivity.this,
                            t("🔠 글자 크기가 적용되었습니다.", "🔠 文字サイズを適用しました。", "🔠 Font size applied."),
                            Toast.LENGTH_SHORT).show();
                }
            });
            GridLayout.LayoutParams fGlp = new GridLayout.LayoutParams();
            fGlp.width = 0;
            fGlp.columnSpec = GridLayout.spec(i % 2, 1, 1f);
            fGlp.setMargins(dp(4), dp(4), dp(4), dp(4));
            fontGrid.addView(fBtn, fGlp);
            fontScaleBtnViews.put(scaleVal, fBtn);
        }
        fontCard.addView(fontGrid, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        list.addView(fontCard, cardMarginParams());

        // Settings Card 2-B: Free Sticker Caption Font Selector (언어별 무료 폰트 선택)
        LinearLayout stickerFontCard = createSectionCard("#FFFFFF", "#E5E8EB");
        stickerFontCard.addView(createSectionHeader("🔤",
                t("스티커 문자 무료 폰트 설정", "スタンプ文字の無料フォント設定", "Sticker Caption Free Font"),
                t("언어별 무료 폰트", "言語別無料フォント", "Free Fonts")));

        stickerFontLangHintTv = new TextView(this);
        setScaledSp(stickerFontLangHintTv, 11.5f);
        stickerFontLangHintTv.setTextColor(COLOR_TEXT_SUB);
        LinearLayout.LayoutParams sfhLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        sfhLp.bottomMargin = dp(8);
        stickerFontCard.addView(stickerFontLangHintTv, sfhLp);

        stickerFontPickerBtn = new Button(this);
        stickerFontPickerBtn.setAllCaps(false);
        setScaledSp(stickerFontPickerBtn, 12.5f);
        stickerFontPickerBtn.setTypeface(Typeface.DEFAULT_BOLD);
        stickerFontPickerBtn.setTextColor(Color.parseColor("#1E3A8A"));
        stickerFontPickerBtn.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
        stickerFontPickerBtn.setPadding(dp(12), dp(10), dp(12), dp(10));
        stickerFontPickerBtn.setBackground(roundedBox(Color.parseColor("#EFF6FF"), Color.parseColor("#93C5FD"), 1, 10));
        stickerFontPickerBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openStickerFontPickerDialog();
            }
        });
        stickerFontCard.addView(stickerFontPickerBtn, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        list.addView(stickerFontCard, cardMarginParams());

        // Settings Card 3: Sender & Recipient Email Settings
        LinearLayout emailSettingsCard = createSectionCard("#FFFFFF", "#E5E8EB");
        emailSettingsCard.addView(createSectionHeader("📧",
                t("이메일 발신 · 수신 주소 설정", "メール送信元・送信先設定", "Sender & Recipient Email"),
                t("기기 계정 연동", "端末アカウント連携", "Device Account")));

        TextView senderLbl = new TextView(this);
        senderLbl.setText(t(
                "📤 보내는 메일 주소 (발신자 · 기기 등록 계정)",
                "📤 送信元メールアドレス（端末のアカウント）",
                "📤 Sender Email (Device Account)"
        ));
        setScaledSp(senderLbl, 12f);
        senderLbl.setTypeface(Typeface.DEFAULT_BOLD);
        senderLbl.setTextColor(COLOR_TEXT_MAIN);
        emailSettingsCard.addView(senderLbl);

        LinearLayout senderRow = new LinearLayout(this);
        senderRow.setOrientation(LinearLayout.HORIZONTAL);
        senderRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams sRowLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        sRowLp.topMargin = dp(4);

        settingsSenderEmailInput = new EditText(this);
        settingsSenderEmailInput.setHint(t(
                "보내는 메일 주소 (기기 계정 선택 또는 직접 입력)",
                "送信元メール（端末アカウント選択または入力）",
                "Sender email (pick device account or type)"
        ));
        settingsSenderEmailInput.setSingleLine(true);
        settingsSenderEmailInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        setScaledSp(settingsSenderEmailInput, 12.5f);
        settingsSenderEmailInput.setPadding(dp(10), dp(9), dp(10), dp(9));
        settingsSenderEmailInput.setBackground(roundedBox(Color.WHITE, COLOR_BORDER, 1, 10));
        LinearLayout.LayoutParams sseLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        sseLp.rightMargin = dp(6);
        senderRow.addView(settingsSenderEmailInput, sseLp);

        Button pickAccountBtn = new Button(this);
        pickAccountBtn.setText(t("📱 기기 계정", "📱 端末アカウント", "📱 Account"));
        pickAccountBtn.setAllCaps(false);
        setScaledSp(pickAccountBtn, 11.5f);
        pickAccountBtn.setTypeface(Typeface.DEFAULT_BOLD);
        pickAccountBtn.setTextColor(Color.WHITE);
        pickAccountBtn.setBackground(roundedBox(Color.parseColor("#2563EB"), 0, 0, 10));
        pickAccountBtn.setPadding(dp(10), 0, dp(10), 0);
        pickAccountBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                launchDeviceEmailAccountPicker();
            }
        });
        senderRow.addView(pickAccountBtn, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(42)));
        emailSettingsCard.addView(senderRow, sRowLp);

        TextView recvLbl = new TextView(this);
        recvLbl.setText(t(
                "📥 받는 메일 주소 (수신자 · 완성 시 자동 입력)",
                "📥 送信先メールアドレス（完成時に自動入力）",
                "📥 Recipient Email (Auto-filled on share)"
        ));
        setScaledSp(recvLbl, 12f);
        recvLbl.setTypeface(Typeface.DEFAULT_BOLD);
        recvLbl.setTextColor(COLOR_TEXT_MAIN);
        LinearLayout.LayoutParams rlLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rlLp.topMargin = dp(10);
        emailSettingsCard.addView(recvLbl, rlLp);

        settingsDefaultEmailInput = new EditText(this);
        settingsDefaultEmailInput.setText("");
        settingsDefaultEmailInput.setHint(t(
                "받는 메일 주소 (예: user@example.com)",
                "送信先メールアドレス (例: user@example.com)",
                "Recipient email (e.g. user@example.com)"
        ));
        settingsDefaultEmailInput.setSingleLine(true);
        settingsDefaultEmailInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        setScaledSp(settingsDefaultEmailInput, 12.5f);
        settingsDefaultEmailInput.setPadding(dp(10), dp(9), dp(10), dp(9));
        settingsDefaultEmailInput.setBackground(roundedBox(Color.WHITE, COLOR_BORDER, 1, 10));
        LinearLayout.LayoutParams rdiLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rdiLp.topMargin = dp(4);
        emailSettingsCard.addView(settingsDefaultEmailInput, rdiLp);

        Button saveEmailBtn = new Button(this);
        saveEmailBtn.setText(t("💾 발신 · 수신 이메일 저장 및 적용", "💾 メール設定を保存・適用", "💾 Save & Apply Email Settings"));
        saveEmailBtn.setAllCaps(false);
        setScaledSp(saveEmailBtn, 13f);
        saveEmailBtn.setTypeface(Typeface.DEFAULT_BOLD);
        saveEmailBtn.setTextColor(Color.WHITE);
        saveEmailBtn.setBackground(roundedBox(Color.parseColor("#2563EB"), 0, 0, 10));
        saveEmailBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String defEmail = settingsDefaultEmailInput.getText().toString().trim();
                if (emailInput != null) emailInput.setText(defEmail);
                if (resendEmailInput != null) resendEmailInput.setText(defEmail);
                saveCurrentSettings();
                Toast.makeText(MainActivity.this,
                        t("📧 발신/수신 이메일 설정이 저장되었습니다.", "📧 メール設定を保存しました。", "📧 Email settings saved."),
                        Toast.LENGTH_SHORT).show();
            }
        });
        LinearLayout.LayoutParams sebLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(44));
        sebLp.topMargin = dp(10);
        emailSettingsCard.addView(saveEmailBtn, sebLp);

        list.addView(emailSettingsCard, cardMarginParams());

        // Settings Card 4: App Version & Manual Update Check
        LinearLayout verCard = createSectionCard("#FFFFFF", "#E5E8EB");
        verCard.addView(createSectionHeader("🔄",
                t("앱 버전 및 새 버전 확인", "アプリバージョン・更新確認", "App Version & Updates"),
                "v" + getInstalledVersionName()));

        TextView verInfoTv = new TextView(this);
        verInfoTv.setText(t(
                "현재 설치된 버전: v" + getInstalledVersionName() + " (코드 " + getInstalledVersionCode() + ")\n앱 시작 시 새 버전을 자동으로 확인하며, 업데이트 여부(버전업 / 현재 버전 유지)를 선택할 수 있습니다.",
                "現在のバージョン: v" + getInstalledVersionName() + " (コード " + getInstalledVersionCode() + ")\n起動時に新しいバージョンを自動確認し、更新するか維持するか選択できます。",
                "Installed version: v" + getInstalledVersionName() + " (code " + getInstalledVersionCode() + ")\nAutomatically checks for updates on startup so you can choose to update or keep current."
        ));
        setScaledSp(verInfoTv, 11.5f);
        verInfoTv.setTextColor(COLOR_TEXT_SUB);
        verCard.addView(verInfoTv);

        Button checkUpdateBtn = new Button(this);
        checkUpdateBtn.setText(t("🔄 지금 새 버전 확인하기", "🔄 今すぐ更新を確認", "🔄 Check for Updates Now"));
        checkUpdateBtn.setAllCaps(false);
        setScaledSp(checkUpdateBtn, 13f);
        checkUpdateBtn.setTypeface(Typeface.DEFAULT_BOLD);
        checkUpdateBtn.setTextColor(Color.WHITE);
        checkUpdateBtn.setBackground(roundedBox(Color.parseColor("#2563EB"), 0, 0, 10));
        checkUpdateBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Toast.makeText(MainActivity.this,
                        t("⏳ 최신 버전을 확인 중입니다...", "⏳ 最新バージョンを確認中...", "⏳ Checking for updates..."),
                        Toast.LENGTH_SHORT).show();
                checkForAppUpdate(true);
            }
        });
        LinearLayout.LayoutParams cubLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(44));
        cubLp.topMargin = dp(8);
        verCard.addView(checkUpdateBtn, cubLp);

        Button diagBtn = new Button(this);
        diagBtn.setText(t("🐞 진단 / 오류 로그 보기", "🐞 診断・クラッシュログを表示", "🐞 View Crash / Exit Diagnostics"));
        diagBtn.setAllCaps(false);
        setScaledSp(diagBtn, 12f);
        diagBtn.setTypeface(Typeface.DEFAULT_BOLD);
        diagBtn.setTextColor(COLOR_TEXT_MAIN);
        diagBtn.setBackground(roundedBox(Color.parseColor("#F1F5F9"), COLOR_BORDER, 1, 10));
        diagBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openCrashDiagnosticsDialog();
            }
        });
        LinearLayout.LayoutParams diagLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(40));
        diagLp.topMargin = dp(8);
        verCard.addView(diagBtn, diagLp);

        list.addView(verCard, cardMarginParams());

        // Settings Card 5: Voluntary Coffee Support
        LinearLayout coffeeCard = createSectionCard("#FFFBEB", "#F59E0B");
        coffeeCard.addView(createSectionHeader("☕",
                t("개발자에게 커피 사주기", "開発者にコーヒーを贈る", "Buy the Developer a Coffee"),
                t("자발적 후원", "任意サポート", "Optional Support")));

        TextView coffeeDescTv = new TextView(this);
        coffeeDescTv.setText(t(
                "이 앱은 광고나 유료 구독 없이 무료로 제공됩니다.\n앱이 유용하셨다면 따뜻한 커피 한 잔으로 개발자를 응원해 주세요!",
                "このアプリは広告やサブスクなしで無料提供しています。\nお役に立ちましたらコーヒー1杯で開発者を応援していただけると嬉しいです！",
                "This app is 100% free with no ads or subscriptions.\nIf you find it helpful, consider supporting the developer with a cup of coffee!"
        ));
        setScaledSp(coffeeDescTv, 11.5f);
        coffeeDescTv.setTextColor(Color.parseColor("#78350F"));
        coffeeCard.addView(coffeeDescTv);

        settingsCoffeeStatusTv = new TextView(this);
        setScaledSp(settingsCoffeeStatusTv, 11.5f);
        settingsCoffeeStatusTv.setTypeface(Typeface.DEFAULT_BOLD);
        settingsCoffeeStatusTv.setTextColor(Color.parseColor("#B45309"));
        LinearLayout.LayoutParams cstLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cstLp.topMargin = dp(6);
        coffeeCard.addView(settingsCoffeeStatusTv, cstLp);

        settingsCoffeeBtn = new Button(this);
        settingsCoffeeBtn.setText("☕ 개발자에게 커피 사주기 (" + coffeeFormattedPrice + ")");
        settingsCoffeeBtn.setAllCaps(false);
        setScaledSp(settingsCoffeeBtn, 13f);
        settingsCoffeeBtn.setTypeface(Typeface.DEFAULT_BOLD);
        settingsCoffeeBtn.setTextColor(COLOR_KAKAO_BROWN);
        settingsCoffeeBtn.setBackground(roundedBox(COLOR_KAKAO_YELLOW, Color.parseColor("#F59E0B"), 1, 10));
        settingsCoffeeBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                launchCoffeeSupportPurchase();
            }
        });
        LinearLayout.LayoutParams scbLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(46));
        scbLp.topMargin = dp(10);
        coffeeCard.addView(settingsCoffeeBtn, scbLp);

        list.addView(coffeeCard, cardMarginParams());
        refreshCoffeeSupportUi();

        sv.addView(list);
        return sv;
    }

    // ==================== GOOGLE PLAY BILLING: VOLUNTARY COFFEE SUPPORT ====================
    private void initCoffeeBilling() {
        try {
            PurchasesUpdatedListener listener = new PurchasesUpdatedListener() {
                @Override
                public void onPurchasesUpdated(BillingResult billingResult, List<Purchase> purchases) {
                    int code = billingResult.getResponseCode();
                    if (code == BillingClient.BillingResponseCode.OK && purchases != null) {
                        for (Purchase purchase : purchases) {
                            handleCoffeePurchase(purchase);
                        }
                    } else if (code == BillingClient.BillingResponseCode.USER_CANCELED) {
                        runOnUiThread(new Runnable() {
                            @Override
                            public void run() {
                                Toast.makeText(MainActivity.this, "후원이 취소되었습니다. 마음만으로도 감사합니다!", Toast.LENGTH_SHORT).show();
                            }
                        });
                    } else {
                        final String msg = billingResult.getDebugMessage();
                        runOnUiThread(new Runnable() {
                            @Override
                            public void run() {
                                Toast.makeText(MainActivity.this,
                                        "결제를 완료하지 못했습니다" + (msg != null && !msg.isEmpty() ? " (" + msg + ")" : ""),
                                        Toast.LENGTH_SHORT).show();
                            }
                        });
                    }
                }
            };

            PendingPurchasesParams pendingParams = PendingPurchasesParams.newBuilder()
                    .enableOneTimeProducts()
                    .build();

            playBillingClient = BillingClient.newBuilder(this)
                    .setListener(listener)
                    .enablePendingPurchases(pendingParams)
                    .build();

            connectAndQueryCoffeeProduct(false);
        } catch (Throwable ignored) {
        }
    }

    private void connectAndQueryCoffeeProduct(final boolean launchAfterReady) {
        if (playBillingClient == null) return;
        if (playBillingClient.isReady()) {
            queryCoffeeProductDetails(launchAfterReady);
            return;
        }
        try {
            playBillingClient.startConnection(new BillingClientStateListener() {
                @Override
                public void onBillingSetupFinished(BillingResult billingResult) {
                    if (billingResult.getResponseCode() == BillingClient.BillingResponseCode.OK) {
                        queryPendingCoffeePurchases();
                        queryCoffeeProductDetails(launchAfterReady);
                    } else if (launchAfterReady) {
                        runOnUiThread(new Runnable() {
                            @Override
                            public void run() {
                                showCoffeeUnavailableDialog();
                            }
                        });
                    }
                }

                @Override
                public void onBillingServiceDisconnected() {
                    // Will reconnect automatically on next tap
                }
            });
        } catch (Throwable ignored) {
            if (launchAfterReady) {
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        showCoffeeUnavailableDialog();
                    }
                });
            }
        }
    }

    private void queryPendingCoffeePurchases() {
        if (playBillingClient == null || !playBillingClient.isReady()) return;
        QueryPurchasesParams params = QueryPurchasesParams.newBuilder()
                .setProductType(BillingClient.ProductType.INAPP)
                .build();
        playBillingClient.queryPurchasesAsync(params, new PurchasesResponseListener() {
            @Override
            public void onQueryPurchasesResponse(BillingResult billingResult, List<Purchase> purchases) {
                if (billingResult.getResponseCode() == BillingClient.BillingResponseCode.OK && purchases != null) {
                    for (Purchase p : purchases) {
                        if (p.getProducts().contains(COFFEE_PRODUCT_ID)) {
                            handleCoffeePurchase(p);
                        }
                    }
                }
            }
        });
    }

    private void queryCoffeeProductDetails(final boolean launchAfterQuery) {
        if (playBillingClient == null || !playBillingClient.isReady()) return;
        List<QueryProductDetailsParams.Product> productList = new ArrayList<>();
        productList.add(QueryProductDetailsParams.Product.newBuilder()
                .setProductId(COFFEE_PRODUCT_ID)
                .setProductType(BillingClient.ProductType.INAPP)
                .build());

        QueryProductDetailsParams params = QueryProductDetailsParams.newBuilder()
                .setProductList(productList)
                .build();

        playBillingClient.queryProductDetailsAsync(params, new ProductDetailsResponseListener() {
            @Override
            public void onProductDetailsResponse(BillingResult billingResult, QueryProductDetailsResult queryProductDetailsResult) {
                List<ProductDetails> productDetailsList =
                        queryProductDetailsResult != null ? queryProductDetailsResult.getProductDetailsList() : null;
                if (billingResult.getResponseCode() == BillingClient.BillingResponseCode.OK
                        && productDetailsList != null && !productDetailsList.isEmpty()) {
                    coffeeProductDetails = productDetailsList.get(0);
                    ProductDetails.OneTimePurchaseOfferDetails offer = coffeeProductDetails.getOneTimePurchaseOfferDetails();
                    if (offer != null && offer.getFormattedPrice() != null && !offer.getFormattedPrice().isEmpty()) {
                        coffeeFormattedPrice = offer.getFormattedPrice();
                    }
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            refreshCoffeeSupportUi();
                            if (launchAfterQuery) {
                                startCoffeeBillingFlow();
                            }
                        }
                    });
                } else if (launchAfterQuery) {
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            showCoffeeUnavailableDialog();
                        }
                    });
                }
            }
        });
    }

    private void launchCoffeeSupportPurchase() {
        if (coffeeProductDetails != null && playBillingClient != null && playBillingClient.isReady()) {
            startCoffeeBillingFlow();
        } else {
            Toast.makeText(this, "☕ Google Play 결제 정보를 불러오는 중...", Toast.LENGTH_SHORT).show();
            connectAndQueryCoffeeProduct(true);
        }
    }

    private void startCoffeeBillingFlow() {
        if (coffeeProductDetails == null || playBillingClient == null || !playBillingClient.isReady()) {
            showCoffeeUnavailableDialog();
            return;
        }
        List<BillingFlowParams.ProductDetailsParams> paramsList = new ArrayList<>();
        paramsList.add(BillingFlowParams.ProductDetailsParams.newBuilder()
                .setProductDetails(coffeeProductDetails)
                .build());
        BillingFlowParams flowParams = BillingFlowParams.newBuilder()
                .setProductDetailsParamsList(paramsList)
                .build();
        playBillingClient.launchBillingFlow(this, flowParams);
    }

    private void handleCoffeePurchase(final Purchase purchase) {
        if (purchase.getPurchaseState() == Purchase.PurchaseState.PURCHASED) {
            ConsumeParams consumeParams = ConsumeParams.newBuilder()
                    .setPurchaseToken(purchase.getPurchaseToken())
                    .build();
            playBillingClient.consumeAsync(consumeParams, new ConsumeResponseListener() {
                @Override
                public void onConsumeResponse(BillingResult billingResult, String purchaseToken) {
                    if (billingResult.getResponseCode() == BillingClient.BillingResponseCode.OK) {
                        int count = getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
                                .getInt(KEY_COFFEE_SUPPORT_COUNT, 0) + 1;
                        getSharedPreferences(PREFS_NAME, MODE_PRIVATE).edit()
                                .putInt(KEY_COFFEE_SUPPORT_COUNT, count)
                                .apply();
                        final int finalCount = count;
                        runOnUiThread(new Runnable() {
                            @Override
                            public void run() {
                                refreshCoffeeSupportUi();
                                new AlertDialog.Builder(MainActivity.this)
                                        .setTitle("☕ 따뜻한 커피 감사합니다!")
                                        .setMessage("소중한 후원에 진심으로 감사드립니다 (누적 " + finalCount + "잔).\n보내주신 응원으로 더 좋은 테마와 기능을 계속 만들어가겠습니다!")
                                        .setPositiveButton("확인", null)
                                        .show();
                            }
                        });
                    }
                }
            });
        } else if (purchase.getPurchaseState() == Purchase.PurchaseState.PENDING) {
            runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    Toast.makeText(MainActivity.this, "결제가 대기 중입니다. 승인 완료 후 자동으로 반영됩니다.", Toast.LENGTH_LONG).show();
                }
            });
        }
    }

    private void refreshCoffeeSupportUi() {
        int count = getSharedPreferences(PREFS_NAME, MODE_PRIVATE).getInt(KEY_COFFEE_SUPPORT_COUNT, 0);
        if (settingsCoffeeBtn != null) {
            settingsCoffeeBtn.setText(t(
                    "☕ 개발자에게 커피 사주기 (" + coffeeFormattedPrice + ")",
                    "☕ 開発者にコーヒーを贈る (" + coffeeFormattedPrice + ")",
                    "☕ Buy the Developer a Coffee (" + coffeeFormattedPrice + ")"
            ));
        }
        if (settingsCoffeeStatusTv != null) {
            if (count > 0) {
                settingsCoffeeStatusTv.setVisibility(View.VISIBLE);
                settingsCoffeeStatusTv.setText(t(
                        "💛 지금까지 커피 " + count + "잔을 선물해 주셨어요! 감사합니다.",
                        "💛 これまでコーヒー" + count + "杯をご支援いただきました！ありがとうございます。",
                        "💛 You've gifted " + count + " coffee(s) so far! Thank you!"
                ));
            } else {
                settingsCoffeeStatusTv.setVisibility(View.GONE);
            }
        }
        if (resultCoffeeBtn != null) {
            if (count > 0) {
                resultCoffeeBtn.setText(t(
                        "☕ 개발자에게 커피 한 잔 더 사주기 (" + coffeeFormattedPrice + " · 누적 " + count + "잔 💛)",
                        "☕ 開発者にもう1杯贈る (" + coffeeFormattedPrice + "・累計" + count + "杯 💛)",
                        "☕ Buy Another Coffee (" + coffeeFormattedPrice + " · " + count + " gifted 💛)"
                ));
            } else {
                resultCoffeeBtn.setText(t(
                        "☕ 결과물이 마음에 드셨나요? 개발자에게 커피 사주기 (" + coffeeFormattedPrice + ")",
                        "☕ 気に入っていただけましたか？開発者にコーヒーを贈る (" + coffeeFormattedPrice + ")",
                        "☕ Love your stickers? Buy the developer a coffee (" + coffeeFormattedPrice + ")"
                ));
            }
        }
    }

    private void showCoffeeUnavailableDialog() {
        new AlertDialog.Builder(this)
                .setTitle(t("☕ 개발자에게 커피 사주기", "☕ 開発者にコーヒーを贈る", "☕ Buy the Developer a Coffee"))
                .setMessage(t(
                        "Google Play 스토어에서 설치된 정식 버전 및 인앱 상품(" + COFFEE_PRODUCT_ID + ", ₩2,200) 활성화 후 결제가 가능합니다.\n\n앱을 아껴주시고 응원해 주셔서 감사합니다!",
                        "Google Playストアからインストールされた正式版およびアプリ内アイテム(" + COFFEE_PRODUCT_ID + ")の有効化後にご利用いただけます。\n\n応援ありがとうございます！",
                        "Available when installed from Google Play with in-app product (" + COFFEE_PRODUCT_ID + ") active.\n\nThank you for your support!"
                ))
                .setPositiveButton(t("확인", "OK", "OK"), null)
                .show();
    }

    private long getInstalledVersionCode() {
        try {
            PackageInfo pi = getPackageManager().getPackageInfo(getPackageName(), 0);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                return pi.getLongVersionCode();
            }
            return pi.versionCode;
        } catch (Exception e) {
            return 1;
        }
    }

    private String getInstalledVersionName() {
        try {
            PackageInfo pi = getPackageManager().getPackageInfo(getPackageName(), 0);
            return pi.versionName != null ? pi.versionName : "4.6";
        } catch (Exception e) {
            return "4.6";
        }
    }

    private void checkForAppUpdate(final boolean showUpToDateToast) {
        new Thread(new Runnable() {
            @Override
            public void run() {
                HttpURLConnection conn = null;
                try {
                    URL url = new URL(VERSION_CHECK_URL + "?t=" + System.currentTimeMillis());
                    conn = (HttpURLConnection) url.openConnection();
                    conn.setRequestMethod("GET");
                    conn.setConnectTimeout(5000);
                    conn.setReadTimeout(5000);

                    int code = conn.getResponseCode();
                    if (code >= 200 && code < 300) {
                        BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream(), "UTF-8"));
                        StringBuilder sb = new StringBuilder();
                        String line;
                        while ((line = br.readLine()) != null) {
                            sb.append(line).append('\n');
                        }
                        br.close();

                        JSONObject json = new JSONObject(sb.toString());
                        final long latestCode = json.optLong("latestVersionCode", 0);
                        final String latestName = json.optString("latestVersionName", "");
                        final String releaseNotes = json.optString("releaseNotes", "");
                        final String playStoreUrl = json.optString(
                                "playStoreUrl",
                                "https://play.google.com/store/apps/details?id=" + getPackageName());
                        final String downloadUrl = json.optString("downloadUrl", playStoreUrl);

                        final long currentCode = getInstalledVersionCode();
                        final String currentName = getInstalledVersionName();

                        runOnUiThread(new Runnable() {
                            @Override
                            public void run() {
                                if (isFinishing() || isDestroyed()) return;
                                if (latestCode > currentCode) {
                                    showUpdateAvailableDialog(currentName, currentCode, latestName, latestCode,
                                            releaseNotes, playStoreUrl, downloadUrl);
                                } else if (showUpToDateToast) {
                                    Toast.makeText(MainActivity.this,
                                            "✅ 현재 최신 버전(v" + currentName + ")을 사용 중입니다.",
                                            Toast.LENGTH_LONG).show();
                                }
                            }
                        });
                    } else if (showUpToDateToast) {
                        runOnUiThread(new Runnable() {
                            @Override
                            public void run() {
                                Toast.makeText(MainActivity.this, "버전 정보를 불러올 수 없습니다.", Toast.LENGTH_SHORT).show();
                            }
                        });
                    }
                } catch (Exception ignored) {
                    if (showUpToDateToast) {
                        runOnUiThread(new Runnable() {
                            @Override
                            public void run() {
                                Toast.makeText(MainActivity.this, "네트워크 연결을 확인해 주세요.", Toast.LENGTH_SHORT).show();
                            }
                        });
                    }
                } finally {
                    if (conn != null) conn.disconnect();
                }
            }
        }).start();
    }

    private void showUpdateAvailableDialog(
            final String currentName,
            long currentCode,
            String latestName,
            long latestCode,
            String releaseNotes,
            final String playStoreUrl,
            final String downloadUrl) {
        StringBuilder msg = new StringBuilder();
        msg.append(t(
                "새로운 버전이 출시되었습니다!\n\n",
                "新しいバージョンがリリースされました！\n\n",
                "A new version is available!\n\n"
        ));
        msg.append("• ").append(t("현재 버전", "現在のバージョン", "Current version"))
                .append(": v").append(currentName).append(" (").append(currentCode).append(")\n")
                .append("• ").append(t("최신 버전", "最新バージョン", "Latest version"))
                .append(": v").append(latestName).append(" (").append(latestCode).append(")\n");
        if (releaseNotes != null && !releaseNotes.trim().isEmpty()) {
            msg.append("\n[").append(t("주요 변경 사항", "主な変更点", "What's New")).append("]\n")
                    .append(releaseNotes.trim());
        }
        msg.append("\n\n").append(t(
                "지금 버전업을 진행하시겠습니까, 아니면 현재 버전을 유지하시겠습니까?",
                "今すぐアップデートしますか？それとも現在のバージョンを維持しますか？",
                "Would you like to update now or keep your current version?"
        ));

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(t(
                        "🆕 새 버전 업데이트 안내 (v" + latestName + ")",
                        "🆕 アップデートのお知らせ (v" + latestName + ")",
                        "🆕 Update Available (v" + latestName + ")"
                ))
                .setMessage(msg.toString())
                .setCancelable(true)
                .setPositiveButton(t("⬆️ 버전업 하기", "⬆️ アップデート", "⬆️ Update Now"), new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        openUpdateDestination(playStoreUrl, downloadUrl);
                    }
                })
                .setNeutralButton(t("📦 드라이브에서 받기", "📦 ドライブから取得", "📦 Download"), new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        try {
                            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(downloadUrl)));
                        } catch (Exception e) {
                            Toast.makeText(MainActivity.this,
                                    t("다운로드 페이지를 열 수 없습니다.", "ダウンロードページを開けません。", "Could not open download page."),
                                    Toast.LENGTH_SHORT).show();
                        }
                    }
                })
                .setNegativeButton(t("현재 버전 유지", "現在のバージョンを維持", "Keep Current"), new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        Toast.makeText(MainActivity.this,
                                t("현재 버전(v" + currentName + ")을 유지합니다.",
                                  "現在のバージョン(v" + currentName + ")を維持します。",
                                  "Keeping current version (v" + currentName + ")."),
                                Toast.LENGTH_SHORT).show();
                    }
                })
                .create();
        dialog.show();

        // Ensure high-contrast, clearly readable button colors (never yellow-on-white)
        Button posBtn = dialog.getButton(DialogInterface.BUTTON_POSITIVE);
        Button neuBtn = dialog.getButton(DialogInterface.BUTTON_NEUTRAL);
        Button negBtn = dialog.getButton(DialogInterface.BUTTON_NEGATIVE);
        if (posBtn != null) {
            posBtn.setTextColor(Color.parseColor("#1D4ED8"));
            posBtn.setTypeface(Typeface.DEFAULT_BOLD);
        }
        if (neuBtn != null) {
            neuBtn.setTextColor(Color.parseColor("#0F766E"));
            neuBtn.setTypeface(Typeface.DEFAULT_BOLD);
        }
        if (negBtn != null) {
            negBtn.setTextColor(Color.parseColor("#475569"));
        }
    }

    private void openUpdateDestination(String playStoreUrl, String downloadUrl) {
        try {
            // Try opening directly in Google Play Store app first
            Intent marketIntent = new Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=" + getPackageName()));
            marketIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(marketIntent);
        } catch (Exception e1) {
            try {
                // Fallback to Play Store web URL or direct Drive download folder
                String target = (playStoreUrl != null && !playStoreUrl.isEmpty()) ? playStoreUrl : downloadUrl;
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(target)));
            } catch (Exception e2) {
                Toast.makeText(this, "업데이트 링크를 열 수 없습니다: " + e2.getMessage(), Toast.LENGTH_SHORT).show();
            }
        }
    }

    // ==================== TAB 0: 1. 사진 찍기 / 업로드 ====================
    private ScrollView buildPhotoStepPage() {
        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(dp(14), dp(14), dp(14), dp(24));

        LinearLayout photoCard = createSectionCard("#FFFFFF", "#E5E8EB");
        photoCard.addView(createSectionHeader("1",
                t("인물 사진 업로드 / 카메라 촬영", "写真アップロード・カメラ撮影", "Upload Photo / Take Photo"),
                t("정면·상반신 권장", "正面・上半身推奨", "Front portrait recommended")));

        TextView guideTv = new TextView(this);
        guideTv.setText(t(
                "사진을 선택하거나 촬영한 뒤, [✂️ 사진 자르기] 또는 [🎯 인물 선택]으로 원하는 인물만 지정할 수 있습니다.",
                "写真を選択・撮影した後、[✂️ トリミング]や[🎯 人物を選択]でスタンプにしたい人物だけを選べます。",
                "Pick or take a photo, then optionally use [✂️ Crop Photo] or [🎯 Pick Person] to select who you want."
        ));
        setScaledSp(guideTv, 12f);
        guideTv.setTextColor(COLOR_TEXT_SUB);
        LinearLayout.LayoutParams gLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        gLp.bottomMargin = dp(10);
        photoCard.addView(guideTv, gLp);

        FrameLayout previewBox = new FrameLayout(this);
        previewBox.setBackground(roundedBox(Color.parseColor("#F8FAFC"), Color.parseColor("#CBD5E1"), 2, 14));
        previewBox.setPadding(dp(10), dp(10), dp(10), dp(10));
        LinearLayout.LayoutParams previewBoxLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(290));
        previewBoxLp.bottomMargin = dp(12);

        photoPlaceholderText = new TextView(this);
        photoPlaceholderText.setText(t(
                "🤳\n\n아래 버튼을 눌러 사진 앨범에서 선택하거나\n카메라로 직접 촬영해 주세요\n\n(기기 내부 ML Kit로 무료 배경 제거 수행)",
                "🤳\n\n下のボタンからギャラリーの写真を選ぶか\nカメラで撮影してください\n\n(端末内ML Kitで無料背景透過を実行)",
                "🤳\n\nTap below to pick a photo from gallery\nor take one with your camera\n\n(Free on-device ML Kit background removal)"
        ));
        photoPlaceholderText.setGravity(Gravity.CENTER);
        photoPlaceholderText.setTextColor(COLOR_TEXT_SUB);
        setScaledSp(photoPlaceholderText, 13f);
        previewBox.addView(photoPlaceholderText, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        photoPreviewImage = new ImageView(this);
        photoPreviewImage.setScaleType(ImageView.ScaleType.FIT_CENTER);
        photoPreviewImage.setVisibility(View.GONE);
        photoPreviewImage.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openPhotoCropDialog();
            }
        });
        previewBox.addView(photoPreviewImage, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        photoCard.addView(previewBox, previewBoxLp);

        photoReadyBadge = new TextView(this);
        photoReadyBadge.setText(t(
                "✅ 사진이 준비되었습니다! 하단 [다음: 2. 테마 고르기 →]를 누르거나 다른 사진으로 교체할 수 있습니다.",
                "✅ 写真の準備完了！下の[次へ: 2. テーマ選択 →]を押すか、別の写真に変更できます。",
                "✅ Photo ready! Tap [Next: 2. Choose Theme →] below or pick another photo."
        ));
        setScaledSp(photoReadyBadge, 11.5f);
        photoReadyBadge.setTextColor(Color.parseColor("#065F46"));
        photoReadyBadge.setBackground(roundedBox(Color.parseColor("#ECFDF5"), Color.parseColor("#A7F3D0"), 1, 10));
        photoReadyBadge.setPadding(dp(10), dp(8), dp(10), dp(8));
        photoReadyBadge.setVisibility(View.GONE);
        LinearLayout.LayoutParams prbLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        prbLp.bottomMargin = dp(10);
        photoCard.addView(photoReadyBadge, prbLp);

        LinearLayout photoBtns = new LinearLayout(this);
        photoBtns.setOrientation(LinearLayout.HORIZONTAL);

        Button galleryBtn = new Button(this);
        galleryBtn.setText(t("🖼️ 사진 앨범 선택", "🖼️ ギャラリー選択", "🖼️ Pick Photo"));
        galleryBtn.setAllCaps(false);
        setScaledSp(galleryBtn, 13.5f);
        galleryBtn.setTypeface(Typeface.DEFAULT_BOLD);
        galleryBtn.setTextColor(COLOR_TEXT_MAIN);
        galleryBtn.setBackground(roundedBox(Color.parseColor("#F1F5F9"), Color.parseColor("#CBD5E1"), 1, 12));
        galleryBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                launchNativeGalleryPicker();
            }
        });
        LinearLayout.LayoutParams galLp = new LinearLayout.LayoutParams(0, dp(50), 1f);
        galLp.rightMargin = dp(8);
        photoBtns.addView(galleryBtn, galLp);

        Button cameraBtn = new Button(this);
        cameraBtn.setText(t("📷 카메라로 촬영", "📷 カメラで撮影", "📷 Take Photo"));
        cameraBtn.setAllCaps(false);
        setScaledSp(cameraBtn, 13.5f);
        cameraBtn.setTypeface(Typeface.DEFAULT_BOLD);
        cameraBtn.setTextColor(Color.WHITE);
        cameraBtn.setBackground(roundedBox(Color.parseColor("#2563EB"), 0, 0, 12));
        cameraBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                launchNativeCameraCapture();
            }
        });
        photoBtns.addView(cameraBtn, new LinearLayout.LayoutParams(0, dp(50), 1f));
        photoCard.addView(photoBtns);

        // Photo Edit Tools Row (Crop / Multi-Person Picker / Reset) — shown once a photo is loaded
        photoEditToolsRow = new LinearLayout(this);
        photoEditToolsRow.setOrientation(LinearLayout.HORIZONTAL);
        photoEditToolsRow.setVisibility(View.GONE);
        LinearLayout.LayoutParams petLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        petLp.topMargin = dp(10);

        Button cropPhotoBtn = new Button(this);
        cropPhotoBtn.setText(t("✂️ 사진 자르기", "✂️ トリミング", "✂️ Crop"));
        cropPhotoBtn.setAllCaps(false);
        setScaledSp(cropPhotoBtn, 12.5f);
        cropPhotoBtn.setTypeface(Typeface.DEFAULT_BOLD);
        cropPhotoBtn.setTextColor(Color.parseColor("#1E3A8A"));
        cropPhotoBtn.setBackground(roundedBox(Color.parseColor("#EFF6FF"), Color.parseColor("#2563EB"), 1, 10));
        cropPhotoBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openPhotoCropDialog();
            }
        });
        LinearLayout.LayoutParams cpbLp = new LinearLayout.LayoutParams(0, dp(44), 1.1f);
        cpbLp.rightMargin = dp(6);
        photoEditToolsRow.addView(cropPhotoBtn, cpbLp);

        Button pickPersonBtn = new Button(this);
        pickPersonBtn.setText(t("🎯 인물 선택", "🎯 人物を選択", "🎯 Pick Person"));
        pickPersonBtn.setAllCaps(false);
        setScaledSp(pickPersonBtn, 12.5f);
        pickPersonBtn.setTypeface(Typeface.DEFAULT_BOLD);
        pickPersonBtn.setTextColor(Color.WHITE);
        pickPersonBtn.setBackground(roundedBox(Color.parseColor("#4F46E5"), 0, 0, 10));
        pickPersonBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openPersonPickerDialog();
            }
        });
        LinearLayout.LayoutParams ppbLp = new LinearLayout.LayoutParams(0, dp(44), 1.2f);
        ppbLp.rightMargin = dp(6);
        photoEditToolsRow.addView(pickPersonBtn, ppbLp);

        Button resetPhotoBtn = new Button(this);
        resetPhotoBtn.setText(t("🔄 원본", "🔄 元画像", "🔄 Reset"));
        resetPhotoBtn.setAllCaps(false);
        setScaledSp(resetPhotoBtn, 12f);
        resetPhotoBtn.setTypeface(Typeface.DEFAULT_BOLD);
        resetPhotoBtn.setTextColor(COLOR_TEXT_MAIN);
        resetPhotoBtn.setBackground(roundedBox(Color.WHITE, COLOR_BORDER, 1, 10));
        resetPhotoBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                resetPhotoToOriginal();
            }
        });
        photoEditToolsRow.addView(resetPhotoBtn, new LinearLayout.LayoutParams(0, dp(44), 0.75f));
        photoCard.addView(photoEditToolsRow, petLp);

        // Subject Mode Selector in Step 1
        TextView photoSubjLabel = new TextView(this);
        photoSubjLabel.setText(t(
                "👥 사진에 여러 명이 찍혀 있을 때 제작 대상",
                "👥 複数人が写っている場合の対象選択",
                "👥 Subject Mode (if multiple people appear)"
        ));
        setScaledSp(photoSubjLabel, 12f);
        photoSubjLabel.setTypeface(Typeface.DEFAULT_BOLD);
        photoSubjLabel.setTextColor(COLOR_TEXT_MAIN);
        LinearLayout.LayoutParams pslLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        pslLp.topMargin = dp(14);
        pslLp.bottomMargin = dp(6);
        photoCard.addView(photoSubjLabel, pslLp);

        LinearLayout photoSubjRow = new LinearLayout(this);
        photoSubjRow.setOrientation(LinearLayout.HORIZONTAL);
        photoSinglePersonBtn = createSubjectOptionCard(
                t("👤 한 명만 (기본)", "👤 1人だけ (標準)", "👤 Single Person"),
                t("주인공 1명 중심 제작", "メインの1人のみ作成", "Main person only"));
        photoSinglePersonBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                selectedSubjectMode = "single";
                refreshSubjectModeUi();
                refreshPromptIfAuto();
            }
        });
        LinearLayout.LayoutParams pspLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        pspLp.rightMargin = dp(8);
        photoSubjRow.addView(photoSinglePersonBtn, pspLp);

        photoAllPeopleBtn = createSubjectOptionCard(
                t("👥 전원 함께", "👥 全員いっしょ", "👥 Keep Everyone"),
                t("사진 속 모든 사람 함께 제작", "写真に写る全員を一緒に作成", "Include everyone in photo"));
        photoAllPeopleBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                selectedSubjectMode = "all";
                refreshSubjectModeUi();
                refreshPromptIfAuto();
            }
        });
        photoSubjRow.addView(photoAllPeopleBtn, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        photoCard.addView(photoSubjRow);

        list.addView(photoCard, cardMarginParams());
        sv.addView(list);
        return sv;
    }

    // ==================== TAB 1: 2. 테마 및 분위기 고르기 ====================
    private ScrollView buildThemeStepPage() {
        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(dp(14), dp(14), dp(14), dp(24));

        // 2-0. Sticker Count (1~15, default 3) & Subject Mode Card
        LinearLayout countCard = createSectionCard("#FFFBEB", "#F59E0B");
        countCard.addView(createSectionHeader("2-0",
                t("제작 개수 (1~15개) & 인물 대상", "作成個数 (1〜15個)＆人物対象", "Sticker Count (1–15) & Subject"),
                t("기본 3개 · 한 명", "標準3個・1人", "Default: 3 · 1 person")));

        // Stepper Row: [ - ]   3개 (3열 × 1행)   [ + ]
        LinearLayout stepperRow = new LinearLayout(this);
        stepperRow.setOrientation(LinearLayout.HORIZONTAL);
        stepperRow.setGravity(Gravity.CENTER_VERTICAL);

        Button minusBtn = new Button(this);
        minusBtn.setText("−");
        setScaledSp(minusBtn, 18f);
        minusBtn.setTypeface(Typeface.DEFAULT_BOLD);
        minusBtn.setTextColor(COLOR_KAKAO_BROWN);
        minusBtn.setBackground(roundedBox(Color.WHITE, COLOR_KAKAO_BROWN, 1, 10));
        minusBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (selectedStickerCount > 1) {
                    setStickerCount(selectedStickerCount - 1);
                }
            }
        });

        stickerCountValueTv = new TextView(this);
        stickerCountValueTv.setGravity(Gravity.CENTER);
        setScaledSp(stickerCountValueTv, 15f);
        stickerCountValueTv.setTypeface(Typeface.DEFAULT_BOLD);
        stickerCountValueTv.setTextColor(COLOR_KAKAO_BROWN);

        Button plusBtn = new Button(this);
        plusBtn.setText("+");
        setScaledSp(plusBtn, 18f);
        plusBtn.setTypeface(Typeface.DEFAULT_BOLD);
        plusBtn.setTextColor(COLOR_KAKAO_YELLOW);
        plusBtn.setBackground(roundedBox(COLOR_KAKAO_BROWN, 0, 0, 10));
        plusBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (selectedStickerCount < 15) {
                    setStickerCount(selectedStickerCount + 1);
                }
            }
        });

        stepperRow.addView(minusBtn, new LinearLayout.LayoutParams(dp(52), dp(42)));
        stepperRow.addView(stickerCountValueTv, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        stepperRow.addView(plusBtn, new LinearLayout.LayoutParams(dp(52), dp(42)));
        countCard.addView(stepperRow);

        // Quick Preset Chips (1, 3, 6, 9, 12, 15)
        HorizontalScrollView countScroll = new HorizontalScrollView(this);
        countScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout countChipRow = new LinearLayout(this);
        countChipRow.setOrientation(LinearLayout.HORIZONTAL);
        int[] quickCounts = new int[]{1, 3, 6, 9, 12, 15};
        for (final int qc : quickCounts) {
            TextView chip = new TextView(this);
            chip.setText(qc == 3
                    ? t("3개 (기본)", "3個 (標準)", "3 (Default)")
                    : t(qc + "개", qc + "個", String.valueOf(qc)));
            setScaledSp(chip, 11.5f);
            chip.setTypeface(Typeface.DEFAULT_BOLD);
            chip.setPadding(dp(12), dp(6), dp(12), dp(6));
            chip.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    setStickerCount(qc);
                }
            });
            LinearLayout.LayoutParams qcLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            qcLp.rightMargin = dp(6);
            countChipRow.addView(chip, qcLp);
            countQuickChipViews.put(qc, chip);
        }
        countScroll.addView(countChipRow);
        LinearLayout.LayoutParams csLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        csLp.topMargin = dp(8);
        csLp.bottomMargin = dp(10);
        countCard.addView(countScroll, csLp);

        // Subject Mode Row mirrored in Step 2
        LinearLayout themeSubjRow = new LinearLayout(this);
        themeSubjRow.setOrientation(LinearLayout.HORIZONTAL);
        themeSinglePersonBtn = createSubjectOptionCard(
                t("👤 한 명만 (기본)", "👤 1人だけ (標準)", "👤 Single Person"),
                t("주인공 1명만 제작", "メインの1人のみ作成", "Main person only"));
        themeSinglePersonBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                selectedSubjectMode = "single";
                refreshSubjectModeUi();
                refreshPromptIfAuto();
            }
        });
        LinearLayout.LayoutParams tspLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        tspLp.rightMargin = dp(8);
        themeSubjRow.addView(themeSinglePersonBtn, tspLp);

        themeAllPeopleBtn = createSubjectOptionCard(
                t("👥 전원 함께", "👥 全員いっしょ", "👥 Keep Everyone"),
                t("사진 속 모든 사람 함께", "写真に写る全員を一緒に", "Include everyone"));
        themeAllPeopleBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                selectedSubjectMode = "all";
                refreshSubjectModeUi();
                refreshPromptIfAuto();
            }
        });
        themeSubjRow.addView(themeAllPeopleBtn, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        countCard.addView(themeSubjRow);

        list.addView(countCard, cardMarginParams());

        // Theme Mode Card
        LinearLayout themeCard = createSectionCard("#FFFFFF", "#E5E8EB");
        themeCard.addView(createSectionHeader("2-1",
                t("이모티콘 상황 테마 선택", "スタンプのテーマ選択", "Choose Sticker Theme"),
                t("일상 · 낚시 · 여행 · GYM", "日常・釣り・旅行・GYM", "Daily · Fishing · Travel · GYM")));

        GridLayout themeGrid = new GridLayout(this);
        themeGrid.setColumnCount(2);
        String[][] themeDefs = new String[][]{
                {"default", t("💬 기본 일상", "💬 日常", "💬 Daily")},
                {"fishing", t("🎣 낚시 테마", "🎣 釣りテーマ", "🎣 Fishing")},
                {"travel", t("✈️ 여행 테마", "✈️ 旅行テーマ", "✈️ Travel")},
                {"gym", t("💪 GYM 테마", "💪 GYMテーマ", "💪 GYM Fitness")}
        };
        for (int i = 0; i < themeDefs.length; i++) {
            final String tId = themeDefs[i][0];
            String tLabel = themeDefs[i][1];
            TextView tBtn = new TextView(this);
            tBtn.setText(tLabel);
            tBtn.setGravity(Gravity.CENTER);
            setScaledSp(tBtn, 12.5f);
            tBtn.setTypeface(Typeface.DEFAULT_BOLD);
            tBtn.setPadding(dp(8), dp(11), dp(8), dp(11));
            tBtn.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    selectThemeMode(tId);
                    if ("fishing".equals(tId)) {
                        selectedMoodId = "fishing";
                        refreshMoodSelectionUi();
                    } else if ("travel".equals(tId)) {
                        selectedMoodId = "travel";
                        refreshMoodSelectionUi();
                    } else if ("gym".equals(tId)) {
                        selectedMoodId = "gym";
                        refreshMoodSelectionUi();
                    }
                }
            });
            GridLayout.LayoutParams tBtnLp = new GridLayout.LayoutParams();
            tBtnLp.width = 0;
            tBtnLp.columnSpec = GridLayout.spec(i % 2, 1, 1f);
            tBtnLp.setMargins(dp(3), dp(3), dp(3), dp(3));
            themeGrid.addView(tBtn, tBtnLp);
            themeTabViews.put(tId, tBtn);
        }
        themeCard.addView(themeGrid, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // Fishing Target Species Box
        fishingSpeciesContainer = new LinearLayout(this);
        fishingSpeciesContainer.setOrientation(LinearLayout.VERTICAL);
        fishingSpeciesContainer.setPadding(dp(10), dp(10), dp(10), dp(10));
        fishingSpeciesContainer.setBackground(roundedBox(Color.parseColor("#EFF6FF"), Color.parseColor("#93C5FD"), 1, 10));
        fishingSpeciesContainer.setVisibility(View.GONE);

        TextView fishHeaderTv = new TextView(this);
        fishHeaderTv.setText(t(
                "🐟 낚시 대상 어종 선택 (광어 · 참돔 · 돌돔 · 갈치 · 문어 · 부리)",
                "🐟 釣りの対象魚を選択（ヒラメ・マダイ・イシダイ・タチウオ・タコ・ブリ）",
                "🐟 Select Target Fish (Flounder · Seabream · Octopus · Amberjack)"
        ));
        setScaledSp(fishHeaderTv, 12f);
        fishHeaderTv.setTypeface(Typeface.DEFAULT_BOLD);
        fishHeaderTv.setTextColor(Color.parseColor("#1E3A8A"));
        fishingSpeciesContainer.addView(fishHeaderTv);

        TextView fishSubTv = new TextView(this);
        fishSubTv.setText(t(
                "기본값은 6대 어종이 모두 포함되며, 특정 어종을 선택하면 해당 어종 대물 인증샷 포즈로 구성합니다.",
                "標準では6魚種すべてが含まれ、特定の魚を選ぶと大物記念ショットポーズで構成します。",
                "Default includes all 6 species; pick one to focus on big-catch trophy poses for that fish."
        ));
        setScaledSp(fishSubTv, 10.5f);
        fishSubTv.setTextColor(Color.parseColor("#1E40AF"));
        LinearLayout.LayoutParams fSubLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        fSubLp.topMargin = dp(2);
        fSubLp.bottomMargin = dp(6);
        fishingSpeciesContainer.addView(fishSubTv, fSubLp);

        HorizontalScrollView fishScroll = new HorizontalScrollView(this);
        fishScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout fishRow = new LinearLayout(this);
        fishRow.setOrientation(LinearLayout.HORIZONTAL);
        for (final String sp : FISHING_SPECIES) {
            TextView chip = new TextView(this);
            chip.setText("🐟 " + getLocalizedFishLabel(sp));
            setScaledSp(chip, 11.5f);
            chip.setTypeface(Typeface.DEFAULT_BOLD);
            chip.setPadding(dp(12), dp(6), dp(12), dp(6));
            chip.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    selectedFishTarget = sp;
                    refreshFishingSpeciesChipsUi();
                    applySingleFishFocusIfSelected(sp);
                    refreshPromptIfAuto();
                }
            });
            LinearLayout.LayoutParams cLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            cLp.rightMargin = dp(6);
            fishRow.addView(chip, cLp);
            fishingSpeciesChipViews.put(sp, chip);
        }
        fishScroll.addView(fishRow);
        fishingSpeciesContainer.addView(fishScroll);

        LinearLayout.LayoutParams fscLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        fscLp.topMargin = dp(10);
        themeCard.addView(fishingSpeciesContainer, fscLp);

        // GYM Workout Type Box (전체 / 근육운동 집중 / 유산소운동 집중)
        gymWorkoutContainer = new LinearLayout(this);
        gymWorkoutContainer.setOrientation(LinearLayout.VERTICAL);
        gymWorkoutContainer.setPadding(dp(10), dp(10), dp(10), dp(10));
        gymWorkoutContainer.setBackground(roundedBox(Color.parseColor("#FEF2F2"), Color.parseColor("#FCA5A5"), 1, 10));
        gymWorkoutContainer.setVisibility(View.GONE);

        TextView gymHeaderTv = new TextView(this);
        gymHeaderTv.setText(t(
                "💪 GYM 운동 유형 선택 (근육운동 · 유산소운동)",
                "💪 GYMトレーニング種別（筋トレ・有酸素運動）",
                "💪 Choose GYM Workout Focus (Weights · Cardio)"
        ));
        setScaledSp(gymHeaderTv, 12f);
        gymHeaderTv.setTypeface(Typeface.DEFAULT_BOLD);
        gymHeaderTv.setTextColor(Color.parseColor("#991B1B"));
        gymWorkoutContainer.addView(gymHeaderTv);

        TextView gymSubTv = new TextView(this);
        gymSubTv.setText(t(
                "덤벨·스쿼트·벤치프레스·풀업 등 근육운동과 러닝머신·사이클·줄넘기·천국의 계단 등 유산소운동을 자유롭게 선택하세요.",
                "ダンベル・スクワット・ベンチプレスなどの筋トレや、ランニング・バイク・縄跳びなどの有酸素運動を選べます。",
                "Choose weight training (dumbbells, squats, bench press) or cardio (treadmill, cycling, jump rope), or both."
        ));
        setScaledSp(gymSubTv, 10.5f);
        gymSubTv.setTextColor(Color.parseColor("#B91C1C"));
        LinearLayout.LayoutParams gSubLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        gSubLp.topMargin = dp(2);
        gSubLp.bottomMargin = dp(6);
        gymWorkoutContainer.addView(gymSubTv, gSubLp);

        HorizontalScrollView gymScroll = new HorizontalScrollView(this);
        gymScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout gymRow = new LinearLayout(this);
        gymRow.setOrientation(LinearLayout.HORIZONTAL);
        for (final String wt : GYM_WORKOUT_TYPES) {
            TextView chip = new TextView(this);
            chip.setText(getLocalizedGymWorkoutLabel(wt));
            setScaledSp(chip, 11.5f);
            chip.setTypeface(Typeface.DEFAULT_BOLD);
            chip.setPadding(dp(12), dp(6), dp(12), dp(6));
            chip.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    selectedGymWorkoutType = wt;
                    refreshGymWorkoutChipsUi();
                    resetCurrentThemePhrasesAndPoses();
                }
            });
            LinearLayout.LayoutParams cLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            cLp.rightMargin = dp(6);
            gymRow.addView(chip, cLp);
            gymWorkoutChipViews.put(wt, chip);
        }
        gymScroll.addView(gymRow);
        gymWorkoutContainer.addView(gymScroll);

        LinearLayout.LayoutParams gwcLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        gwcLp.topMargin = dp(10);
        themeCard.addView(gymWorkoutContainer, gwcLp);

        list.addView(themeCard, cardMarginParams());

        // Mood Selector Card (12 Presets)
        LinearLayout moodCard = createSectionCard("#FFFFFF", "#E5E8EB");
        moodCard.addView(createSectionHeader("2-2",
                t("전체 스티커 화풍·분위기 선택", "スタンプの画風・テイスト選択", "Choose Art Style & Mood"),
                t("실사 처럼 · GYM 포함 12종", "リアル顔・GYM含む12種", "12 Styles incl. Real Face & GYM")));

        GridLayout moodGrid = new GridLayout(this);
        moodGrid.setColumnCount(2);
        for (int i = 0; i < MOOD_PRESETS.size(); i++) {
            final MoodPreset mp = MOOD_PRESETS.get(i);
            LinearLayout item = new LinearLayout(this);
            item.setOrientation(LinearLayout.VERTICAL);
            item.setPadding(dp(10), dp(10), dp(10), dp(10));
            item.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    selectedMoodId = mp.id;
                    refreshMoodSelectionUi();
                    if ("fishing".equals(mp.id)) {
                        selectThemeMode("fishing");
                    } else if ("travel".equals(mp.id)) {
                        selectThemeMode("travel");
                    } else if ("gym".equals(mp.id)) {
                        selectThemeMode("gym");
                    } else {
                        refreshPromptIfAuto();
                    }
                }
            });

            TextView topRow = new TextView(this);
            topRow.setText(mp.icon + " " + getLocalizedMoodLabel(mp) + " [" + getLocalizedMoodBadge(mp) + "]");
            topRow.setTextColor(COLOR_TEXT_MAIN);
            topRow.setTypeface(Typeface.DEFAULT_BOLD);
            setScaledSp(topRow, 12f);

            TextView subRow = new TextView(this);
            subRow.setText(getLocalizedMoodSubtitle(mp));
            subRow.setTextColor(COLOR_TEXT_SUB);
            setScaledSp(subRow, 10.5f);

            item.addView(topRow);
            item.addView(subRow);

            GridLayout.LayoutParams glp = new GridLayout.LayoutParams();
            glp.width = 0;
            glp.columnSpec = GridLayout.spec(i % 2, 1, 1f);
            glp.setMargins(dp(4), dp(4), dp(4), dp(4));
            moodGrid.addView(item, glp);
            moodCardViews.put(mp.id, item);
        }
        moodCard.addView(moodGrid, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        customMoodInput = new EditText(this);
        customMoodInput.setHint(t(
                "추가 분위기 직접 입력 (선택: 예 - 파란 모자 착용, 더 과장된 표정)",
                "追加テイスト入力（任意：例 - 青い帽子着用、もっと大げさな表情）",
                "Extra mood note (optional: e.g. wearing a blue cap, exaggerated expressions)"
        ));
        customMoodInput.setSingleLine(true);
        setScaledSp(customMoodInput, 12.5f);
        customMoodInput.setPadding(dp(12), dp(10), dp(12), dp(10));
        customMoodInput.setBackground(roundedBox(Color.WHITE, COLOR_BORDER, 1, 10));
        customMoodInput.addTextChangedListener(new SimpleWatcher() {
            @Override
            public void onChanged() {
                if (!isUpdatingPhrasesProgrammatically) {
                    refreshPromptIfAuto();
                    saveLastPhrasesAndScenes();
                }
            }
        });
        LinearLayout.LayoutParams cmLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cmLp.topMargin = dp(8);
        moodCard.addView(customMoodInput, cmLp);

        list.addView(moodCard, cardMarginParams());
        sv.addView(list);
        return sv;
    }

    // ==================== TAB 2: 3. 상세 수정 (언어 · 15종 문구/포즈 · 배경/크기/이메일) ====================
    private ScrollView buildDetailEditStepPage() {
        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(dp(14), dp(14), dp(14), dp(24));

        // 3-0. NEW: AI Free-Form Vibe -> Auto-Generate BOTH Phrases & Pose Prompts!
        LinearLayout vibeCard = createSectionCard("#EFF6FF", "#3B82F6");
        vibeCard.addView(createSectionHeader("🪄",
                t("AI 분위기 요청 → 문구 + 포즈 자동 생성",
                  "AIに雰囲気を伝えてセリフ＆ポーズ自動作成",
                  "Describe a Vibe → Auto-Write Captions & Poses"),
                t("한 번에 작성", "一括作成", "1-Tap AI")));

        TextView vibeDescTv = new TextView(this);
        vibeDescTv.setText(t(
                "원하는 분위기를 자유롭게 적어주시면 AI가 어울리는 스티커 문구와 이미지 포즈 프롬프트를 한 번에 작성해 드립니다.",
                "「こんな雰囲気で作って」と自由に入力すると、AIがぴったりのセリフとポーズプロンプトをまとめて自動作成します。",
                "Tell the AI what vibe you want, and it will automatically write matching sticker captions and visual pose prompts."
        ));
        setScaledSp(vibeDescTv, 11.5f);
        vibeDescTv.setTextColor(Color.parseColor("#1E3A8A"));
        LinearLayout.LayoutParams vdLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        vdLp.bottomMargin = dp(8);
        vibeCard.addView(vibeDescTv, vdLp);

        aiVibeInput = new EditText(this);
        aiVibeInput.setHint(t(
                "예: 주말 캠핑하는 힐링 분위기로 만들어줘 / 귀여운 월요병 직장인",
                "例: 週末キャンプの癒やし雰囲気で作って / 元気なカフェ店員風",
                "e.g. Cozy weekend camping vibe / Funny Monday office life"
        ));
        aiVibeInput.setMinLines(2);
        aiVibeInput.setMaxLines(3);
        aiVibeInput.setGravity(Gravity.TOP | Gravity.START);
        setScaledSp(aiVibeInput, 12.5f);
        aiVibeInput.setPadding(dp(10), dp(8), dp(10), dp(8));
        aiVibeInput.setBackground(roundedBox(Color.WHITE, Color.parseColor("#93C5FD"), 1, 10));
        aiVibeInput.addTextChangedListener(new SimpleWatcher() {
            @Override
            public void onChanged() {
                if (!isUpdatingPhrasesProgrammatically) {
                    saveLastPhrasesAndScenes();
                }
            }
        });
        vibeCard.addView(aiVibeInput, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        Button aiVibeGenBtn = new Button(this);
        aiVibeGenBtn.setText(t(
                "🪄 이 분위기로 문구 + 포즈 자동 작성",
                "🪄 この雰囲気でセリフ＆ポーズを自動作成",
                "🪄 Auto-Write Captions & Poses from Vibe"
        ));
        aiVibeGenBtn.setAllCaps(false);
        setScaledSp(aiVibeGenBtn, 12.5f);
        aiVibeGenBtn.setTypeface(Typeface.DEFAULT_BOLD);
        aiVibeGenBtn.setTextColor(Color.WHITE);
        aiVibeGenBtn.setBackground(roundedBox(Color.parseColor("#4F46E5"), 0, 0, 10));
        aiVibeGenBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                autoGeneratePhrasesAndPosesFromVibe();
            }
        });
        LinearLayout.LayoutParams avgLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(44));
        avgLp.topMargin = dp(8);
        vibeCard.addView(aiVibeGenBtn, avgLp);
        list.addView(vibeCard, cardMarginParams());

        // 3-1. Language & Phrases/Poses Card
        LinearLayout langCard = createSectionCard("#FFFFFF", "#E5E8EB");
        langCard.addView(createSectionHeader("3-1",
                t("이모티콘 언어 & 문구·포즈 편집", "スタンプ言語・セリフ＆ポーズ編集", "Sticker Language & Caption/Pose Editor"),
                t("직접 수정 가능", "編集可能", "Editable")));

        HorizontalScrollView langScroll = new HorizontalScrollView(this);
        langScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout langRow = new LinearLayout(this);
        langRow.setOrientation(LinearLayout.HORIZONTAL);
        for (final LanguagePreset lp : LANGUAGE_PRESETS) {
            TextView tab = new TextView(this);
            tab.setText(lp.flag + " " + lp.label);
            setScaledSp(tab, 12.5f);
            tab.setTypeface(Typeface.DEFAULT_BOLD);
            tab.setPadding(dp(14), dp(8), dp(14), dp(8));
            tab.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (!selectedLanguageId.equals(lp.id)) {
                        selectedLanguageId = lp.id;
                        refreshLanguageTabsUi();
                        refreshStickerFontSpinnerUi();
                        applyCurrentThemeAndLanguagePhrases();
                    }
                }
            });
            LinearLayout.LayoutParams tabLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            tabLp.rightMargin = dp(6);
            langRow.addView(tab, tabLp);
            langTabViews.put(lp.id, tab);
        }
        langScroll.addView(langRow);
        LinearLayout.LayoutParams lsLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lsLp.bottomMargin = dp(8);
        langCard.addView(langScroll, lsLp);

        // Pose & Phrase Editing Toolbar
        LinearLayout editModeBar = new LinearLayout(this);
        editModeBar.setOrientation(LinearLayout.HORIZONTAL);
        editModeBar.setGravity(Gravity.CENTER_VERTICAL);
        editModeBar.setPadding(dp(10), dp(8), dp(10), dp(8));
        editModeBar.setBackground(roundedBox(Color.parseColor("#FFFBEB"), Color.parseColor("#FDE68A"), 1, 10));

        TextView editGuideTv = new TextView(this);
        editGuideTv.setText(t(
                "✏️ 각 번호의 [출력 글자]와 [포즈 프롬프트]를 수정하세요.",
                "✏️ 各番号の[セリフ]と[ポーズプロンプト]を編集できます。",
                "✏️ Edit each sticker's [Caption] and [Pose Prompt]."
        ));
        setScaledSp(editGuideTv, 11f);
        editGuideTv.setTypeface(Typeface.DEFAULT_BOLD);
        editGuideTv.setTextColor(COLOR_KAKAO_BROWN);
        editModeBar.addView(editGuideTv, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        final TextView toggleColBtn = new TextView(this);
        toggleColBtn.setText(t("📋 1열 넓게", "📋 1列表示", "📋 1-Col"));
        setScaledSp(toggleColBtn, 11f);
        toggleColBtn.setTypeface(Typeface.DEFAULT_BOLD);
        toggleColBtn.setTextColor(Color.WHITE);
        toggleColBtn.setBackground(roundedBox(Color.parseColor("#2563EB"), 0, 0, 8));
        toggleColBtn.setPadding(dp(9), dp(6), dp(9), dp(6));
        toggleColBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                isSingleColumnPoseEditMode = !isSingleColumnPoseEditMode;
                toggleColBtn.setText(isSingleColumnPoseEditMode
                        ? t("🔢 3열 보기", "🔢 3列表示", "🔢 3-Col")
                        : t("📋 1열 넓게", "📋 1列表示", "📋 1-Col"));
                rebuildPhrasesGridColumns();
            }
        });
        LinearLayout.LayoutParams tcbLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tcbLp.leftMargin = dp(6);
        editModeBar.addView(toggleColBtn, tcbLp);

        TextView resetPosesBtn = new TextView(this);
        resetPosesBtn.setText(t("🔄 초기화", "🔄 初期化", "🔄 Reset"));
        setScaledSp(resetPosesBtn, 11f);
        resetPosesBtn.setTypeface(Typeface.DEFAULT_BOLD);
        resetPosesBtn.setTextColor(COLOR_TEXT_MAIN);
        resetPosesBtn.setBackground(roundedBox(Color.WHITE, COLOR_BORDER, 1, 8));
        resetPosesBtn.setPadding(dp(8), dp(6), dp(8), dp(6));
        resetPosesBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                resetCurrentThemePhrasesAndPoses();
                Toast.makeText(MainActivity.this,
                        t("현재 테마 기본 문구/포즈로 초기화되었습니다.", "現在のテーマの標準セリフ・ポーズに戻しました。", "Reset to default theme captions & poses."),
                        Toast.LENGTH_SHORT).show();
            }
        });
        LinearLayout.LayoutParams rpbLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rpbLp.leftMargin = dp(6);
        editModeBar.addView(resetPosesBtn, rpbLp);

        LinearLayout.LayoutParams embLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        embLp.bottomMargin = dp(8);
        langCard.addView(editModeBar, embLp);

        // AI Auto-Generate Pose Prompts from Entered Phrases Button
        Button autoPoseBtn = new Button(this);
        autoPoseBtn.setText(t(
                "✨ 출력 글자에 맞춰 모습(포즈) 프롬프트 자동 생성",
                "✨ 入力したセリフに合わせてポーズを自動生成",
                "✨ Auto-Generate Pose Prompts from Captions"
        ));
        autoPoseBtn.setAllCaps(false);
        setScaledSp(autoPoseBtn, 12.5f);
        autoPoseBtn.setTypeface(Typeface.DEFAULT_BOLD);
        autoPoseBtn.setTextColor(Color.WHITE);
        autoPoseBtn.setBackground(roundedBox(Color.parseColor("#2563EB"), 0, 0, 10));
        autoPoseBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                autoGenerateAllPosePromptsFromPhrases();
            }
        });
        LinearLayout.LayoutParams apbLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(44));
        apbLp.bottomMargin = dp(6);
        langCard.addView(autoPoseBtn, apbLp);

        // Preset Save & Load Row
        LinearLayout presetRow = new LinearLayout(this);
        presetRow.setOrientation(LinearLayout.HORIZONTAL);

        Button savePresetBtn = new Button(this);
        savePresetBtn.setText(t("💾 현재 글자·모습 저장", "💾 セットを保存", "💾 Save Preset"));
        savePresetBtn.setAllCaps(false);
        setScaledSp(savePresetBtn, 12f);
        savePresetBtn.setTypeface(Typeface.DEFAULT_BOLD);
        savePresetBtn.setTextColor(Color.WHITE);
        savePresetBtn.setBackground(roundedBox(Color.parseColor("#1E3A8A"), 0, 0, 10));
        savePresetBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openSavePresetDialog();
            }
        });
        LinearLayout.LayoutParams spbLp = new LinearLayout.LayoutParams(0, dp(40), 1f);
        spbLp.rightMargin = dp(6);
        presetRow.addView(savePresetBtn, spbLp);

        Button loadPresetBtn = new Button(this);
        loadPresetBtn.setText(t("📂 저장된 세트 불러오기", "📂 保存セットを読込", "📂 Load Preset"));
        loadPresetBtn.setAllCaps(false);
        setScaledSp(loadPresetBtn, 12f);
        loadPresetBtn.setTypeface(Typeface.DEFAULT_BOLD);
        loadPresetBtn.setTextColor(Color.parseColor("#1E3A8A"));
        loadPresetBtn.setBackground(roundedBox(Color.parseColor("#EFF6FF"), Color.parseColor("#2563EB"), 1, 10));
        loadPresetBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openLoadPresetDialog();
            }
        });
        presetRow.addView(loadPresetBtn, new LinearLayout.LayoutParams(0, dp(40), 1f));

        LinearLayout.LayoutParams prLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        prLp.bottomMargin = dp(8);
        langCard.addView(presetRow, prLp);

        // 3x5 Editable Phrases & Poses Grid
        phrasesGrid = new GridLayout(this);
        phrasesGrid.setColumnCount(3);
        String[] defaultKo = LANGUAGE_PRESETS.get(0).defaultPhrases;
        for (int i = 0; i < 15; i++) {
            final int slotIndex = i;
            LinearLayout pCell = new LinearLayout(this);
            pCell.setOrientation(LinearLayout.VERTICAL);
            pCell.setPadding(dp(6), dp(6), dp(6), dp(6));
            pCell.setBackground(roundedBox(Color.parseColor("#F8FAFC"), COLOR_BORDER, 1, 8));

            int r = (i / 3) + 1;
            int c = (i % 3) + 1;

            LinearLayout cellHeadRow = new LinearLayout(this);
            cellHeadRow.setOrientation(LinearLayout.HORIZONTAL);
            cellHeadRow.setGravity(Gravity.CENTER_VERTICAL);

            TextView badgeTv = new TextView(this);
            badgeTv.setText("#" + (i + 1) + " (" + r + "-" + c + ")");
            setScaledSp(badgeTv, 9.5f);
            badgeTv.setTextColor(COLOR_KAKAO_BROWN);
            badgeTv.setTypeface(Typeface.DEFAULT_BOLD);
            cellHeadRow.addView(badgeTv, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            TextView expandEditTv = new TextView(this);
            expandEditTv.setText(t("🔍크게", "🔍拡大", "🔍Edit"));
            setScaledSp(expandEditTv, 9f);
            expandEditTv.setTextColor(Color.parseColor("#2563EB"));
            expandEditTv.setTypeface(Typeface.DEFAULT_BOLD);
            expandEditTv.setPadding(dp(4), dp(2), dp(4), dp(2));
            expandEditTv.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    openSingleStickerDetailEditorDialog(slotIndex);
                }
            });
            cellHeadRow.addView(expandEditTv);

            EditText pEdit = new EditText(this);
            pEdit.setText(getSelectedLanguagePreset().defaultPhrases[i]);
            pEdit.setHint(t("출력 글자", "セリフ", "Caption"));
            pEdit.setSingleLine(true);
            pEdit.setGravity(Gravity.CENTER);
            setScaledSp(pEdit, 11.5f);
            pEdit.setTypeface(Typeface.DEFAULT_BOLD);
            pEdit.setPadding(dp(4), dp(4), dp(4), dp(4));
            pEdit.setBackground(roundedBox(Color.WHITE, Color.parseColor("#CBD5E1"), 1, 6));
            pEdit.addTextChangedListener(new SimpleWatcher() {
                @Override
                public void onChanged() {
                    if (!isUpdatingPhrasesProgrammatically) {
                        refreshPromptIfAuto();
                        saveLastPhrasesAndScenes();
                    }
                }
            });
            phraseInputs[i] = pEdit;

            EditText sceneEdit = new EditText(this);
            sceneEdit.setText(DEFAULT_SCENES[i]);
            sceneEdit.setHint(t("포즈·행동 프롬프트", "ポーズプロンプト", "Pose prompt"));
            sceneEdit.setMinLines(2);
            sceneEdit.setMaxLines(4);
            sceneEdit.setGravity(Gravity.TOP | Gravity.START);
            setScaledSp(sceneEdit, 10f);
            sceneEdit.setTextColor(COLOR_TEXT_MAIN);
            sceneEdit.setPadding(dp(5), dp(4), dp(5), dp(4));
            sceneEdit.setBackground(roundedBox(Color.parseColor("#EFF6FF"), Color.parseColor("#93C5FD"), 1, 6));
            sceneEdit.addTextChangedListener(new SimpleWatcher() {
                @Override
                public void onChanged() {
                    if (!isUpdatingPhrasesProgrammatically) {
                        refreshPromptIfAuto();
                        saveLastPhrasesAndScenes();
                    }
                }
            });
            sceneInputs[i] = sceneEdit;

            LinearLayout.LayoutParams sEditLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            sEditLp.topMargin = dp(4);

            pCell.addView(cellHeadRow);
            pCell.addView(pEdit);
            pCell.addView(sceneEdit, sEditLp);

            phraseCells[i] = pCell;
            GridLayout.LayoutParams pGlp = new GridLayout.LayoutParams();
            pGlp.width = 0;
            pGlp.columnSpec = GridLayout.spec(i % 3, 1, 1f);
            pGlp.setMargins(dp(3), dp(3), dp(3), dp(3));
            phrasesGrid.addView(pCell, pGlp);
        }
        langCard.addView(phrasesGrid, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // Auto-Generated Prompt Header + EditText
        LinearLayout promptToolbar = new LinearLayout(this);
        promptToolbar.setOrientation(LinearLayout.HORIZONTAL);
        promptToolbar.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams ptLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        ptLp.topMargin = dp(10);

        TextView promptLabel = new TextView(this);
        promptLabel.setText(t(
                "✨ 최종 생성 프롬프트 (자동 생성 · 직접 편집)",
                "✨ 最終生成プロンプト（自動生成・編集可）",
                "✨ Final Generation Prompt (Auto · Editable)"
        ));
        setScaledSp(promptLabel, 12f);
        promptLabel.setTypeface(Typeface.DEFAULT_BOLD);
        promptLabel.setTextColor(COLOR_TEXT_MAIN);
        promptToolbar.addView(promptLabel, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        autoPromptCheckBox = new CheckBox(this);
        autoPromptCheckBox.setText(t("자동 갱신", "自動更新", "Auto"));
        autoPromptCheckBox.setChecked(true);
        setScaledSp(autoPromptCheckBox, 11f);
        promptToolbar.addView(autoPromptCheckBox);

        langCard.addView(promptToolbar, ptLp);

        promptEditText = new EditText(this);
        promptEditText.setMinLines(4);
        promptEditText.setMaxLines(7);
        promptEditText.setGravity(Gravity.TOP | Gravity.START);
        setScaledSp(promptEditText, 11.5f);
        promptEditText.setPadding(dp(10), dp(8), dp(10), dp(8));
        promptEditText.setBackground(roundedBox(Color.parseColor("#F8FAFC"), COLOR_BORDER, 1, 10));
        promptEditText.addTextChangedListener(new SimpleWatcher() {
            @Override
            public void onChanged() {
                if (!isUpdatingPhrasesProgrammatically) {
                    saveLastPhrasesAndScenes();
                }
            }
        });
        LinearLayout.LayoutParams peLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        peLp.topMargin = dp(4);
        langCard.addView(promptEditText, peLp);

        list.addView(langCard, cardMarginParams());

        // 3-2. Output Background, Size & Recipient Email Card
        LinearLayout bgCard = createSectionCard("#FFFFFF", "#E5E8EB");
        bgCard.addView(createSectionHeader("3-2",
                t("배경 · 크기 · 수신 이메일 설정", "背景・サイズ・送信先メール", "Background, Size & Email"),
                t("정지형 PNG 전용", "静止画PNG", "Static PNG")));

        LinearLayout bgRow = new LinearLayout(this);
        bgRow.setOrientation(LinearLayout.HORIZONTAL);

        bgWhiteCard = createBgOptionCard(
                t("⬜ 순수 흰색 배경 (#FFFFFF)", "⬜ 純白背景 (#FFFFFF)", "⬜ Pure White (#FFFFFF)"),
                t("깔끔한 화이트 스티커", "すっきり白背景スタンプ", "Clean white sticker"), false);
        bgWhiteCard.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                selectedBgMode = "white";
                refreshBgOptionUi();
            }
        });
        LinearLayout.LayoutParams bwLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        bwLp.rightMargin = dp(8);
        bgRow.addView(bgWhiteCard, bwLp);

        bgTransparentCard = createBgOptionCard(
                t("🏁 투명 배경 (PNG)", "🏁 透過背景 (PNG)", "🏁 Transparent PNG"),
                t("외곽 흰 배경 제거", "外側の白背景を透過", "Removes outer white bg"), true);
        bgTransparentCard.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                selectedBgMode = "transparent";
                refreshBgOptionUi();
            }
        });
        bgRow.addView(bgTransparentCard, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        bgCard.addView(bgRow);

        LinearLayout sizeRow = new LinearLayout(this);
        sizeRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams srLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        srLp.topMargin = dp(10);
        int[] sizes = new int[]{108, 180, 360};
        String[] sizeLabels = new String[]{
                t("108×108 (30%)", "108×108 (小)", "108×108 (S)"),
                t("180×180 (중간)", "180×180 (中)", "180×180 (M)"),
                t("360×360 (원본)", "360×360 (大)", "360×360 (L)")
        };
        for (int i = 0; i < sizes.length; i++) {
            final int sz = sizes[i];
            TextView sBtn = new TextView(this);
            sBtn.setText(sizeLabels[i]);
            sBtn.setGravity(Gravity.CENTER);
            sBtn.setPadding(dp(8), dp(8), dp(8), dp(8));
            setScaledSp(sBtn, 11.5f);
            sBtn.setTypeface(Typeface.DEFAULT_BOLD);
            sBtn.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    selectedEmojiMode = false;
                    selectedStickerSize = sz;
                    refreshSizeBtnUi();
                    refreshPromptIfAuto();
                }
            });
            LinearLayout.LayoutParams sLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            if (i < sizes.length - 1) sLp.rightMargin = dp(6);
            sizeRow.addView(sBtn, sLp);
            sizeBtnViews.put(sz, sBtn);
        }
        bgCard.addView(sizeRow, srLp);

        // Custom Emoji-Ready Sticker Output Option (Google Chat / Slack spec: Square >=64x64px, <256KB PNG, Face + optional Hands only)
        emojiModeCard = createBgOptionCard(
                t("😀 Emoji용 스티커 (128×128px · 얼굴 중심 · ≤256KB)",
                  "😀 絵文字用スタンプ (128×128px · 顔アップ · ≤256KB)",
                  "😀 Emoji-Ready Sticker (128×128px · Face Only · <256KB)"),
                t("몸체 제외 · 얼굴 크게(필요 시 손만) · 정사각형 ≥64px · 256KB 미만 · 투명 PNG 자동 적용",
                  "体なし・顔アップ（必要時のみ手）・正方形 ≥64px・256KB未満・透過PNG自動設定",
                  "No body · Big face (+ hands only if needed) · Square ≥64px · <256KB transparent PNG"),
                false);
        emojiModeCard.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                selectedEmojiMode = true;
                selectedStickerSize = 128;
                selectedBgMode = "transparent";
                refreshBgOptionUi();
                refreshSizeBtnUi();
                refreshPromptIfAuto();
                Toast.makeText(MainActivity.this,
                        t("😀 Emoji용 출력 선택됨 (몸체 제외 · 얼굴/필요 시 손만 · 128px · ≤256KB)",
                          "😀 絵文字用出力を選択しました（体なし・顔と必要時のみ手・128px・256KB以下）",
                          "😀 Emoji-Ready selected (No body · Face + hands if needed · 128px · <256KB)"),
                        Toast.LENGTH_SHORT).show();
            }
        });
        LinearLayout.LayoutParams emLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        emLp.topMargin = dp(8);
        bgCard.addView(emojiModeCard, emLp);

        TextView emailLabel = new TextView(this);
        emailLabel.setText(t("📧 완성물 수신 이메일 주소", "📧 完成物の送信先メールアドレス", "📧 Recipient Email Address"));
        setScaledSp(emailLabel, 12f);
        emailLabel.setTypeface(Typeface.DEFAULT_BOLD);
        emailLabel.setTextColor(COLOR_TEXT_MAIN);
        LinearLayout.LayoutParams elLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        elLp.topMargin = dp(10);
        bgCard.addView(emailLabel, elLp);

        emailInput = new EditText(this);
        emailInput.setText("");
        emailInput.setHint(t("예: user@example.com", "例: user@example.com", "e.g. user@example.com"));
        emailInput.setSingleLine(true);
        emailInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        setScaledSp(emailInput, 13f);
        emailInput.setPadding(dp(12), dp(10), dp(12), dp(10));
        emailInput.setBackground(roundedBox(Color.WHITE, COLOR_BORDER, 1, 10));
        LinearLayout.LayoutParams eiLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        eiLp.topMargin = dp(4);
        bgCard.addView(emailInput, eiLp);

        list.addView(bgCard, cardMarginParams());
        sv.addView(list);
        return sv;
    }

    // ==================== TAB 3: 4. 생성 결과 · 배경 변환 · 공유 ====================
    private ScrollView buildResultStepPage() {
        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(dp(14), dp(14), dp(14), dp(24));

        // Empty state before first generation
        resultEmptyStateBox = createSectionCard("#FFFFFF", "#E5E8EB");
        resultEmptyStateBox.setGravity(Gravity.CENTER);
        TextView emptyTv = new TextView(this);
        emptyTv.setText(t(
                "🎨\n\n아직 생성된 이모티콘이 없습니다.\n1단계(사진) → 2단계(테마) → 3단계(상세 수정) 후\n[🚀 생성 시작]을 눌러주세요!",
                "🎨\n\nまだ作成されたスタンプがありません。\n1.写真 → 2.テーマ → 3.編集 のあと\n[🚀 作成開始]を押してください！",
                "🎨\n\nNo stickers generated yet.\nFollow 1. Photo → 2. Theme → 3. Edit\nand tap [🚀 Generate]!"
        ));
        emptyTv.setGravity(Gravity.CENTER);
        setScaledSp(emptyTv, 13.5f);
        emptyTv.setTextColor(COLOR_TEXT_SUB);
        emptyTv.setPadding(dp(12), dp(24), dp(12), dp(24));
        resultEmptyStateBox.addView(emptyTv);
        list.addView(resultEmptyStateBox, cardMarginParams());

        // Results Card
        resultContentCard = createSectionCard("#FFFFFF", "#10B981");
        resultContentCard.setVisibility(View.GONE);

        LinearLayout resHead = new LinearLayout(this);
        resHead.setOrientation(LinearLayout.HORIZONTAL);
        resHead.setGravity(Gravity.CENTER_VERTICAL);
        resultTitleTv = new TextView(this);
        resultTitleTv.setText("✅ 이모티콘 3종 자체 생성 완료");
        setScaledSp(resultTitleTv, 14.5f);
        resultTitleTv.setTypeface(Typeface.DEFAULT_BOLD);
        resultTitleTv.setTextColor(COLOR_KAKAO_BROWN);
        resHead.addView(resultTitleTv, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        resultMetaBadge = new TextView(this);
        setScaledSp(resultMetaBadge, 11f);
        resultMetaBadge.setTypeface(Typeface.DEFAULT_BOLD);
        resultMetaBadge.setTextColor(COLOR_KAKAO_YELLOW);
        resultMetaBadge.setBackground(roundedBox(COLOR_KAKAO_BROWN, 0, 0, 99));
        resultMetaBadge.setPadding(dp(10), dp(4), dp(10), dp(4));
        resHead.addView(resultMetaBadge);
        resultContentCard.addView(resHead);

        resultStatusBanner = new TextView(this);
        setScaledSp(resultStatusBanner, 12f);
        resultStatusBanner.setPadding(dp(10), dp(8), dp(10), dp(8));
        resultStatusBanner.setBackground(roundedBox(Color.parseColor("#ECFDF5"), Color.parseColor("#A7F3D0"), 1, 8));
        resultStatusBanner.setTextColor(Color.parseColor("#065F46"));
        LinearLayout.LayoutParams rsbLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rsbLp.topMargin = dp(8);
        resultContentCard.addView(resultStatusBanner, rsbLp);

        // Prominent Re-open Share / Email Screen Button
        Button reopenShareTopBtn = new Button(this);
        reopenShareTopBtn.setText(t(
                "📤 완성 후 나온 전체 공유 / 이메일 화면 다시 열기",
                "📤 共有・メール送信画面をもう一度開く",
                "📤 Re-open Share / Email Screen"
        ));
        reopenShareTopBtn.setAllCaps(false);
        reopenShareTopBtn.setTypeface(Typeface.DEFAULT_BOLD);
        setScaledSp(reopenShareTopBtn, 13.5f);
        reopenShareTopBtn.setTextColor(Color.WHITE);
        reopenShareTopBtn.setBackground(roundedBox(Color.parseColor("#2563EB"), 0, 0, 12));
        reopenShareTopBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                reopenCompletionShareScreen();
            }
        });
        LinearLayout.LayoutParams rstLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(48));
        rstLp.topMargin = dp(10);
        resultContentCard.addView(reopenShareTopBtn, rstLp);

        // Instant Offline BG Switch Buttons
        LinearLayout switchBgRow = new LinearLayout(this);
        switchBgRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams sbrLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        sbrLp.topMargin = dp(10);

        Button swWhiteBtn = new Button(this);
        swWhiteBtn.setText(t("⬜ 흰색 배경 변환", "⬜ 白背景に変換", "⬜ White Background"));
        swWhiteBtn.setAllCaps(false);
        setScaledSp(swWhiteBtn, 12f);
        swWhiteBtn.setBackground(roundedBox(Color.parseColor("#F1F5F9"), COLOR_BORDER, 1, 10));
        swWhiteBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                reprocessBgOffline("white");
            }
        });
        LinearLayout.LayoutParams swwLp = new LinearLayout.LayoutParams(0, dp(42), 1f);
        swwLp.rightMargin = dp(6);
        switchBgRow.addView(swWhiteBtn, swwLp);

        Button swTransBtn = new Button(this);
        swTransBtn.setText(t("🏁 투명 배경 변환", "🏁 透過PNGに変換", "🏁 Transparent PNG"));
        swTransBtn.setAllCaps(false);
        setScaledSp(swTransBtn, 12f);
        swTransBtn.setBackground(roundedBox(Color.parseColor("#F1F5F9"), COLOR_BORDER, 1, 10));
        swTransBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                reprocessBgOffline("transparent");
            }
        });
        switchBgRow.addView(swTransBtn, new LinearLayout.LayoutParams(0, dp(42), 1f));
        resultContentCard.addView(switchBgRow, sbrLp);

        // Instant Offline Real TTF Font Switcher on Result Screen (0 API cost!)
        Button switchFontOfflineBtn = new Button(this);
        switchFontOfflineBtn.setText(t(
                "🔤 스티커 폰트 즉시 변경 (무료 · API 재호출 없음)",
                "🔤 スタンプフォント即時変更（無料・再生成なし）",
                "🔤 Switch Sticker Font Instantly (Free · Offline)"
        ));
        switchFontOfflineBtn.setAllCaps(false);
        setScaledSp(switchFontOfflineBtn, 12f);
        switchFontOfflineBtn.setTypeface(Typeface.DEFAULT_BOLD);
        switchFontOfflineBtn.setTextColor(Color.parseColor("#1E3A8A"));
        switchFontOfflineBtn.setBackground(roundedBox(Color.parseColor("#EFF6FF"), Color.parseColor("#93C5FD"), 1, 10));
        switchFontOfflineBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openStickerFontPickerDialog(true);
            }
        });
        LinearLayout.LayoutParams sfoLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(42));
        sfoLp.topMargin = dp(8);
        resultContentCard.addView(switchFontOfflineBtn, sfoLp);

        // 3x5 Sheet Preview (tappable for full original sheet view)
        sheetPreviewContainer = new FrameLayout(this);
        sheetPreviewContainer.setPadding(dp(8), dp(8), dp(8), dp(8));
        LinearLayout.LayoutParams spcLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(320));
        spcLp.topMargin = dp(10);
        resultSheetImageView = new ImageView(this);
        resultSheetImageView.setScaleType(ImageView.ScaleType.FIT_CENTER);
        resultSheetImageView.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (lastSliceResult != null) {
                    openOriginalSheetViewerDialog(lastSliceResult);
                }
            }
        });
        sheetPreviewContainer.addView(resultSheetImageView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        resultContentCard.addView(sheetPreviewContainer, spcLp);

        // Prominent Button: View Each Sticker 1-by-1 in Original Size
        inspectOriginalBtn = new Button(this);
        inspectOriginalBtn.setText("🔍 개별 이모티콘 원본 사이즈로 하나씩 확인하기 (1 / 3)");
        inspectOriginalBtn.setAllCaps(false);
        setScaledSp(inspectOriginalBtn, 12.5f);
        inspectOriginalBtn.setTypeface(Typeface.DEFAULT_BOLD);
        inspectOriginalBtn.setTextColor(Color.WHITE);
        inspectOriginalBtn.setBackground(roundedBox(Color.parseColor("#2563EB"), 0, 0, 12));
        inspectOriginalBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (lastSliceResult != null && !lastSliceResult.stickers.isEmpty()) {
                    openStickerOriginalViewerDialog(lastSliceResult, 0);
                }
            }
        });
        LinearLayout.LayoutParams iobLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(44));
        iobLp.topMargin = dp(10);
        resultContentCard.addView(inspectOriginalBtn, iobLp);

        TextView tapHintTv = new TextView(this);
        tapHintTv.setText(t(
                "👆 아래 개별 이모티콘을 터치하면 원본 해상도로 하나씩 크게 볼 수 있습니다.",
                "👆 下の各スタンプをタップすると元サイズで1枚ずつ拡大確認できます。",
                "👆 Tap any sticker below to view it 1-by-1 in original resolution."
        ));
        setScaledSp(tapHintTv, 11f);
        tapHintTv.setTextColor(COLOR_TEXT_SUB);
        tapHintTv.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams thLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        thLp.topMargin = dp(6);
        resultContentCard.addView(tapHintTv, thLp);

        // Individual Stickers Grid
        resultStickersGrid = new GridLayout(this);
        resultStickersGrid.setColumnCount(3);
        LinearLayout.LayoutParams rsgLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rsgLp.topMargin = dp(10);
        resultContentCard.addView(resultStickersGrid, rsgLp);

        // Save ZIP Button
        Button saveZipBtn = new Button(this);
        saveZipBtn.setText(t(
                "📦 전체 시트 + 개별 PNG ZIP 저장",
                "📦 シート＋個別PNG ZIP一括保存",
                "📦 Save Full Sheet + Individual PNG ZIP"
        ));
        saveZipBtn.setAllCaps(false);
        setScaledSp(saveZipBtn, 13f);
        saveZipBtn.setTypeface(Typeface.DEFAULT_BOLD);
        saveZipBtn.setTextColor(Color.WHITE);
        saveZipBtn.setBackground(roundedBox(Color.parseColor("#10B981"), 0, 0, 12));
        saveZipBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (lastSliceResult != null) {
                    try {
                        String zName = "ai_stickers_" + lastStickerCount + "pack_" + lastSliceResult.bgMode + "_" + lastSliceResult.stickerSize + "px.zip";
                        writeBytesToDownloads(lastSliceResult.zipBytes, "application/zip", zName);
                        Toast.makeText(MainActivity.this, "📦 " + t("저장 완료", "保存完了", "Saved") + ": Downloads/AIStickers/" + zName, Toast.LENGTH_LONG).show();
                    } catch (Exception e) {
                        Toast.makeText(MainActivity.this, "저장 실패: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                }
            }
        });
        LinearLayout.LayoutParams szbLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(46));
        szbLp.topMargin = dp(12);
        resultContentCard.addView(saveZipBtn, szbLp);

        // Resend Email Row
        LinearLayout resendRow = new LinearLayout(this);
        resendRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams rrLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rrLp.topMargin = dp(8);

        resendEmailInput = new EditText(this);
        resendEmailInput.setHint(t("수신 이메일 주소", "送信先メールアドレス", "Recipient email"));
        resendEmailInput.setSingleLine(true);
        setScaledSp(resendEmailInput, 12.5f);
        resendEmailInput.setPadding(dp(10), dp(8), dp(10), dp(8));
        resendEmailInput.setBackground(roundedBox(Color.WHITE, COLOR_BORDER, 1, 10));
        LinearLayout.LayoutParams reiLp = new LinearLayout.LayoutParams(0, dp(44), 1f);
        reiLp.rightMargin = dp(6);
        resendRow.addView(resendEmailInput, reiLp);

        Button resendBtn = new Button(this);
        resendBtn.setText(t("📤 다시 공유", "📤 再共有", "📤 Share Again"));
        resendBtn.setAllCaps(false);
        setScaledSp(resendBtn, 12.5f);
        resendBtn.setTypeface(Typeface.DEFAULT_BOLD);
        resendBtn.setTextColor(COLOR_KAKAO_YELLOW);
        resendBtn.setBackground(roundedBox(COLOR_KAKAO_BROWN, 0, 0, 10));
        resendBtn.setPadding(dp(12), 0, dp(12), 0);
        resendBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                reopenCompletionShareScreen();
            }
        });
        resendRow.addView(resendBtn, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(44)));
        resultContentCard.addView(resendRow, rrLp);

        // Subtle, zero-stress voluntary coffee support button at the bottom of Result screen
        resultCoffeeBtn = new Button(this);
        resultCoffeeBtn.setText("☕ 결과물이 마음에 드셨나요? 개발자에게 커피 사주기 (" + coffeeFormattedPrice + ")");
        resultCoffeeBtn.setAllCaps(false);
        setScaledSp(resultCoffeeBtn, 11.5f);
        resultCoffeeBtn.setTypeface(Typeface.DEFAULT_BOLD);
        resultCoffeeBtn.setTextColor(Color.parseColor("#92400E"));
        resultCoffeeBtn.setBackground(roundedBox(Color.parseColor("#FFFBEB"), Color.parseColor("#FDE68A"), 1, 10));
        resultCoffeeBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                launchCoffeeSupportPurchase();
            }
        });
        LinearLayout.LayoutParams rcbLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(42));
        rcbLp.topMargin = dp(12);
        resultContentCard.addView(resultCoffeeBtn, rcbLp);
        refreshCoffeeSupportUi();

        list.addView(resultContentCard, cardMarginParams());
        sv.addView(list);
        return sv;
    }

    // ==================== TAB SWITCHING & SETTINGS VISIBILITY ====================
    private void setSettingsVisible(boolean visible) {
        isSettingsOpen = visible;
        isApiKeyGuideOpen = false;
        if (apiKeyGuideView != null) apiKeyGuideView.setVisibility(View.GONE);
        settingsScreenView.setVisibility(visible ? View.VISIBLE : View.GONE);
        mainWizardContainer.setVisibility(visible ? View.GONE : View.VISIBLE);
        settingsToggleBtn.setText(visible
                ? t("✕ 닫기", "✕ 閉じる", "✕ Close")
                : t("⚙️ 설정", "⚙️ 設定", "⚙️ Settings"));
        updateApiMissingBanner();
    }

    private void updateApiMissingBanner() {
        if (apiMissingBanner == null || apiKeyInput == null) return;
        boolean empty = apiKeyInput.getText().toString().trim().isEmpty();
        apiMissingBanner.setVisibility((empty && !isSettingsOpen && !isApiKeyGuideOpen) ? View.VISIBLE : View.GONE);
    }

    private void switchToTab(int tabIndex) {
        currentTab = tabIndex;
        for (int i = 0; i < 4; i++) {
            stepPageViews[i].setVisibility(i == tabIndex ? View.VISIBLE : View.GONE);
            if (i == tabIndex) {
                stepPageViews[i].scrollTo(0, 0);
            }
        }
        refreshStepTabsUi();
        refreshBottomBarForTab(tabIndex);
    }

    private void refreshStepTabsUi() {
        String[] baseLabels = new String[]{
                t("1. 사진", "1. 写真", "1. Photo"),
                t("2. 테마", "2. テーマ", "2. Theme"),
                t("3. 수정", "3. 編集", "3. Edit"),
                t("4. 결과", "4. 結果", "4. Result")
        };
        boolean[] done = new boolean[]{
                selectedPhotoBytes != null && selectedPhotoBytes.length > 0,
                currentTab > TAB_THEME || lastSliceResult != null,
                lastSliceResult != null,
                lastSliceResult != null
        };
        for (int i = 0; i < 4; i++) {
            TextView tv = stepTabButtons[i];
            boolean active = (i == currentTab);
            String prefix = (!active && done[i]) ? "✓ " : "";
            tv.setText(prefix + baseLabels[i]);
            if (active) {
                tv.setTextColor(Color.WHITE);
                tv.setBackground(roundedBox(Color.parseColor("#2563EB"), Color.parseColor("#1D4ED8"), 1, 10));
            } else if (done[i]) {
                tv.setTextColor(Color.parseColor("#065F46"));
                tv.setBackground(roundedBox(Color.parseColor("#ECFDF5"), Color.parseColor("#A7F3D0"), 1, 10));
            } else {
                tv.setTextColor(COLOR_TEXT_SUB);
                tv.setBackground(roundedBox(Color.parseColor("#F8FAFC"), COLOR_BORDER, 1, 10));
            }
        }
    }

    private void refreshBottomBarForTab(int tabIndex) {
        if (tabIndex == TAB_PHOTO) {
            bottomPrevBtn.setVisibility(View.GONE);
            bottomNextBtn.setText(t("다음: 2. 테마 고르기 →", "次へ: 2. テーマ選択 →", "Next: 2. Choose Theme →"));
            bottomNextBtn.setBackground(roundedBox(Color.parseColor("#2563EB"), Color.parseColor("#1D4ED8"), 1, 14));
            bottomNextBtn.setTextColor(Color.WHITE);
            bottomNextBtn.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (selectedPhotoBytes == null || selectedPhotoBytes.length == 0) {
                        Toast.makeText(MainActivity.this,
                                t("먼저 사진을 선택하거나 카메라로 촬영해 주세요!",
                                  "先に写真を選択または撮影してください！",
                                  "Please pick or take a photo first!"),
                                Toast.LENGTH_SHORT).show();
                        return;
                    }
                    switchToTab(TAB_THEME);
                }
            });
        } else if (tabIndex == TAB_THEME) {
            bottomPrevBtn.setVisibility(View.VISIBLE);
            bottomPrevBtn.setText(t("← 1. 사진", "← 1. 写真", "← 1. Photo"));
            bottomPrevBtn.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    switchToTab(TAB_PHOTO);
                }
            });
            bottomNextBtn.setText(t("다음: 3. 상세 수정 →", "次へ: 3. 詳細編集 →", "Next: 3. Customize →"));
            bottomNextBtn.setBackground(roundedBox(Color.parseColor("#2563EB"), Color.parseColor("#1D4ED8"), 1, 14));
            bottomNextBtn.setTextColor(Color.WHITE);
            bottomNextBtn.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    switchToTab(TAB_EDIT);
                }
            });
        } else if (tabIndex == TAB_EDIT) {
            bottomPrevBtn.setVisibility(View.VISIBLE);
            bottomPrevBtn.setText(t("← 2. 테마", "← 2. テーマ", "← 2. Theme"));
            bottomPrevBtn.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    switchToTab(TAB_THEME);
                }
            });
            bottomNextBtn.setText(t(
                    "🚀 이모티콘 " + selectedStickerCount + "종 생성 시작",
                    "🚀 スタンプ " + selectedStickerCount + "個を作成開始",
                    "🚀 Generate " + selectedStickerCount + " Stickers"
            ));
            bottomNextBtn.setBackground(roundedBox(Color.parseColor("#2563EB"), Color.parseColor("#1D4ED8"), 2, 14));
            bottomNextBtn.setTextColor(Color.WHITE);
            bottomNextBtn.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    startOnDeviceGeneration();
                }
            });
        } else {
            bottomPrevBtn.setVisibility(View.VISIBLE);
            bottomPrevBtn.setText("← 3. 다시 수정");
            bottomPrevBtn.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    switchToTab(TAB_EDIT);
                }
            });
            if (lastSliceResult != null) {
                bottomNextBtn.setText("📤 공유 화면 다시 열기");
                bottomNextBtn.setBackground(roundedBox(COLOR_KAKAO_BROWN, 0, 0, 14));
                bottomNextBtn.setTextColor(COLOR_KAKAO_YELLOW);
                bottomNextBtn.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        reopenCompletionShareScreen();
                    }
                });
            } else {
                bottomNextBtn.setText("1단계(사진 선택)로 이동");
                bottomNextBtn.setBackground(roundedBox(COLOR_KAKAO_YELLOW, COLOR_KAKAO_BROWN, 1, 14));
                bottomNextBtn.setTextColor(COLOR_KAKAO_BROWN);
                bottomNextBtn.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        switchToTab(TAB_PHOTO);
                    }
                });
            }
        }
    }

    private void reopenCompletionShareScreen() {
        if (lastSliceResult == null) {
            Toast.makeText(this, "먼저 이모티콘 15종을 생성해 주세요!", Toast.LENGTH_SHORT).show();
            return;
        }
        String targetEmail = "";
        if (resendEmailInput != null && !resendEmailInput.getText().toString().trim().isEmpty()) {
            targetEmail = resendEmailInput.getText().toString().trim();
        } else if (emailInput != null) {
            targetEmail = emailInput.getText().toString().trim();
        }
        stageFilesForEmailAndLaunchIntent(lastSliceResult, targetEmail);
    }

    private void selectThemeMode(String themeId) {
        selectedThemeId = themeId;
        refreshThemeTabsUi();
        if (fishingSpeciesContainer != null) {
            fishingSpeciesContainer.setVisibility("fishing".equals(themeId) ? View.VISIBLE : View.GONE);
        }
        if (gymWorkoutContainer != null) {
            gymWorkoutContainer.setVisibility("gym".equals(themeId) ? View.VISIBLE : View.GONE);
        }
        resetCurrentThemePhrasesAndPoses();
    }

    private String[] getCurrentSceneCompositions() {
        if ("fishing".equals(selectedThemeId)) return FISHING_SCENES;
        if ("travel".equals(selectedThemeId)) return TRAVEL_SCENES;
        if ("gym".equals(selectedThemeId)) {
            if (GYM_WORKOUT_TYPES[1].equals(selectedGymWorkoutType)) return GYM_STRENGTH_SCENES;
            if (GYM_WORKOUT_TYPES[2].equals(selectedGymWorkoutType)) return GYM_CARDIO_SCENES;
            return GYM_SCENES;
        }
        return DEFAULT_SCENES;
    }

    private void refreshGymWorkoutChipsUi() {
        for (Map.Entry<String, TextView> entry : gymWorkoutChipViews.entrySet()) {
            boolean active = entry.getKey().equals(selectedGymWorkoutType);
            TextView tv = entry.getValue();
            tv.setTextColor(active ? Color.WHITE : Color.parseColor("#991B1B"));
            tv.setBackground(roundedBox(
                    active ? Color.parseColor("#DC2626") : Color.WHITE,
                    active ? Color.parseColor("#991B1B") : Color.parseColor("#FCA5A5"),
                    1,
                    99));
        }
    }

    private void resetCurrentThemePhrasesAndPoses() {
        LanguagePreset lp = getSelectedLanguagePreset();
        String[] targetPhrases = lp.getPhrasesForTheme(selectedThemeId);
        String[] targetScenes = getCurrentSceneCompositions();

        isUpdatingPhrasesProgrammatically = true;
        for (int i = 0; i < 15; i++) {
            phraseInputs[i].setText(targetPhrases[i]);
            if (sceneInputs[i] != null) {
                sceneInputs[i].setText(targetScenes[i]);
            }
        }
        isUpdatingPhrasesProgrammatically = false;

        if ("fishing".equals(selectedThemeId) && !FISHING_SPECIES[0].equals(selectedFishTarget)) {
            applySingleFishFocusIfSelected(selectedFishTarget);
        }
        refreshPromptIfAuto();
    }

    private void applyCurrentThemeAndLanguagePhrases() {
        LanguagePreset lp = getSelectedLanguagePreset();
        String[] targetPhrases = lp.getPhrasesForTheme(selectedThemeId);
        String[] targetScenes = getCurrentSceneCompositions();

        isUpdatingPhrasesProgrammatically = true;
        for (int i = 0; i < 15; i++) {
            phraseInputs[i].setText(targetPhrases[i]);
            if (sceneInputs[i] != null && sceneInputs[i].getText().toString().trim().isEmpty()) {
                sceneInputs[i].setText(targetScenes[i]);
            }
        }
        isUpdatingPhrasesProgrammatically = false;

        if ("fishing".equals(selectedThemeId) && !FISHING_SPECIES[0].equals(selectedFishTarget)) {
            applySingleFishFocusIfSelected(selectedFishTarget);
        }
        refreshPromptIfAuto();
    }

    private void applySingleFishFocusIfSelected(String fishName) {
        if (!"fishing".equals(selectedThemeId)) return;
        if (fishName == null || fishName.equals(FISHING_SPECIES[0])) {
            LanguagePreset lp = getSelectedLanguagePreset();
            String[] basePhrases = lp.fishingPhrases;
            isUpdatingPhrasesProgrammatically = true;
            for (int i = 0; i < 15; i++) {
                phraseInputs[i].setText(basePhrases[i]);
                if (sceneInputs[i] != null) {
                    sceneInputs[i].setText(FISHING_SCENES[i]);
                }
            }
            isUpdatingPhrasesProgrammatically = false;
            return;
        }
        isUpdatingPhrasesProgrammatically = true;
        if ("ko".equals(selectedLanguageId)) {
            phraseInputs[3].setText("대물 " + fishName + " 잡았다!");
            phraseInputs[4].setText(fishName + " 손맛 최고!");
            phraseInputs[5].setText("인생 " + fishName + " 인증!");
            phraseInputs[6].setText(fishName + " 대박 히트!");
            phraseInputs[7].setText("특대 " + fishName + " 등판!");
            phraseInputs[8].setText("몬스터 " + fishName + " 제압!");
        }
        if (sceneInputs[3] != null) {
            sceneInputs[3].setText("잡아 올린 아주 큰 대물 " + fishName + "를 두 손으로 번쩍 들고 카메라를 보며 자랑스럽게 인증 사진 포즈 잡는 모습");
        }
        if (sceneInputs[4] != null) {
            sceneInputs[4].setText("큼직하고 싱싱한 대물 " + fishName + "를 품에 안고 환호하며 카메라를 향해 인증 사진 포즈 잡는 모습");
        }
        if (sceneInputs[5] != null) {
            sceneInputs[5].setText("역대급 크기의 대물 " + fishName + "를 한 손에 높이 들고 엄지척하며 당당하게 사진 포즈 잡는 모습");
        }
        if (sceneInputs[6] != null) {
            sceneInputs[6].setText("반짝이는 대물 " + fishName + "를 높이 들어 올리며 신나게 인증 사진 포즈 잡는 모습");
        }
        if (sceneInputs[7] != null) {
            sceneInputs[7].setText("특대 사이즈 " + fishName + "를 들어 올리며 깜짝 놀라고 기뻐하며 인증 사진 포즈 잡는 모습");
        }
        if (sceneInputs[8] != null) {
            sceneInputs[8].setText("몸집만 한 거대한 몬스터 " + fishName + "를 두 팔로 힘껏 안아 들고 위풍당당하게 사진 포즈 잡는 모습");
        }
        isUpdatingPhrasesProgrammatically = false;
    }

    private void setStickerCount(int count) {
        selectedStickerCount = Math.max(1, Math.min(15, count));
        refreshStickerCountUi();
        rebuildPhrasesGridColumns();
        refreshBottomBarForTab(currentTab);
        refreshPromptIfAuto();
    }

    private void refreshStickerCountUi() {
        int[] dims = OnDeviceStickerEngine.getGridDimensions(selectedStickerCount);
        if (stickerCountValueTv != null) {
            stickerCountValueTv.setText(t(
                    selectedStickerCount + "개 제작 (" + dims[0] + "열 × " + dims[1] + "행)",
                    selectedStickerCount + "個作成 (" + dims[0] + "列 × " + dims[1] + "行)",
                    selectedStickerCount + " Stickers (" + dims[0] + " × " + dims[1] + " Grid)"
            ));
        }
        for (Map.Entry<Integer, TextView> entry : countQuickChipViews.entrySet()) {
            boolean active = entry.getKey() == selectedStickerCount;
            TextView tv = entry.getValue();
            tv.setTextColor(active ? COLOR_KAKAO_YELLOW : COLOR_KAKAO_BROWN);
            tv.setBackground(roundedBox(
                    active ? COLOR_KAKAO_BROWN : Color.WHITE,
                    active ? COLOR_KAKAO_BROWN : Color.parseColor("#F59E0B"),
                    1,
                    99));
        }
    }

    private void refreshSubjectModeUi() {
        boolean isSingle = "single".equals(selectedSubjectMode);
        styleSubjectCard(photoSinglePersonBtn, isSingle);
        styleSubjectCard(photoAllPeopleBtn, !isSingle);
        styleSubjectCard(themeSinglePersonBtn, isSingle);
        styleSubjectCard(themeAllPeopleBtn, !isSingle);
    }

    private void styleSubjectCard(LinearLayout card, boolean active) {
        if (card == null) return;
        card.setBackground(roundedBox(
                active ? Color.parseColor("#FFFDF0") : Color.WHITE,
                active ? COLOR_KAKAO_BROWN : COLOR_BORDER,
                active ? 2 : 1,
                12));
    }

    private LinearLayout createSubjectOptionCard(String title, String sub) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        box.setPadding(dp(10), dp(9), dp(10), dp(9));

        TextView t = new TextView(this);
        t.setText(title);
        setScaledSp(t, 12.5f);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setTextColor(COLOR_TEXT_MAIN);

        TextView s = new TextView(this);
        s.setText(sub);
        setScaledSp(s, 10.5f);
        s.setTextColor(COLOR_TEXT_SUB);

        box.addView(t);
        box.addView(s);
        return box;
    }

    private void rebuildPhrasesGridColumns() {
        if (phrasesGrid == null) return;
        phrasesGrid.removeAllViews();
        int count = Math.max(1, Math.min(15, selectedStickerCount));
        int cols = isSingleColumnPoseEditMode ? 1 : Math.min(3, count);
        phrasesGrid.setColumnCount(cols);
        for (int i = 0; i < count; i++) {
            LinearLayout cell = phraseCells[i];
            if (cell == null) continue;
            GridLayout.LayoutParams pGlp = new GridLayout.LayoutParams();
            pGlp.width = 0;
            pGlp.columnSpec = GridLayout.spec(i % cols, 1, 1f);
            pGlp.setMargins(dp(3), dp(4), dp(3), dp(4));
            phrasesGrid.addView(cell, pGlp);
        }
    }

    private void openSingleStickerDetailEditorDialog(final int index) {
        int r = (index / 3) + 1;
        int c = (index % 3) + 1;
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(20), dp(16), dp(20), dp(12));

        TextView pTitle = new TextView(this);
        pTitle.setText("💬 이모티콘 출력 글자 (캐릭터 머리 위 텍스트)");
        setScaledSp(pTitle, 12.5f);
        pTitle.setTypeface(Typeface.DEFAULT_BOLD);
        pTitle.setTextColor(COLOR_TEXT_MAIN);
        box.addView(pTitle);

        final EditText dlgPhraseEdit = new EditText(this);
        dlgPhraseEdit.setText(phraseInputs[index].getText().toString());
        dlgPhraseEdit.setSingleLine(true);
        setScaledSp(dlgPhraseEdit, 14f);
        dlgPhraseEdit.setTypeface(Typeface.DEFAULT_BOLD);
        dlgPhraseEdit.setPadding(dp(12), dp(10), dp(12), dp(10));
        dlgPhraseEdit.setBackground(roundedBox(Color.WHITE, Color.parseColor("#CBD5E1"), 1, 10));
        LinearLayout.LayoutParams dpLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        dpLp.topMargin = dp(6);
        dpLp.bottomMargin = dp(10);
        box.addView(dlgPhraseEdit, dpLp);

        final Button singleAutoPoseBtn = new Button(this);
        singleAutoPoseBtn.setText("✨ 이 글자로 모습 프롬프트 자동 생성");
        singleAutoPoseBtn.setAllCaps(false);
        setScaledSp(singleAutoPoseBtn, 12f);
        singleAutoPoseBtn.setTypeface(Typeface.DEFAULT_BOLD);
        singleAutoPoseBtn.setTextColor(Color.WHITE);
        singleAutoPoseBtn.setBackground(roundedBox(Color.parseColor("#2563EB"), 0, 0, 10));
        LinearLayout.LayoutParams sapLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(40));
        sapLp.bottomMargin = dp(12);
        box.addView(singleAutoPoseBtn, sapLp);

        TextView sTitle = new TextView(this);
        sTitle.setText("🎭 이모티콘 포즈 / 표정 / 상황 프롬프트");
        setScaledSp(sTitle, 12.5f);
        sTitle.setTypeface(Typeface.DEFAULT_BOLD);
        sTitle.setTextColor(Color.parseColor("#1E40AF"));
        box.addView(sTitle);

        final EditText dlgSceneEdit = new EditText(this);
        dlgSceneEdit.setText(sceneInputs[index].getText().toString());
        dlgSceneEdit.setMinLines(3);
        dlgSceneEdit.setMaxLines(6);
        dlgSceneEdit.setGravity(Gravity.TOP | Gravity.START);
        setScaledSp(dlgSceneEdit, 13.5f);
        dlgSceneEdit.setPadding(dp(12), dp(10), dp(12), dp(10));
        dlgSceneEdit.setBackground(roundedBox(Color.parseColor("#EFF6FF"), Color.parseColor("#93C5FD"), 1, 10));
        LinearLayout.LayoutParams dsLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        dsLp.topMargin = dp(6);
        box.addView(dlgSceneEdit, dsLp);

        singleAutoPoseBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                final String phraseText = dlgPhraseEdit.getText().toString().trim();
                if (phraseText.isEmpty()) {
                    Toast.makeText(MainActivity.this, "먼저 출력할 글자를 입력해 주세요!", Toast.LENGTH_SHORT).show();
                    return;
                }
                final String apiKey = apiKeyInput != null ? apiKeyInput.getText().toString().trim() : "";
                if (apiKey.isEmpty()) {
                    Toast.makeText(MainActivity.this, "먼저 [⚙️ 설정]에서 Gemini API 키를 입력해 주세요!", Toast.LENGTH_LONG).show();
                    return;
                }
                singleAutoPoseBtn.setEnabled(false);
                singleAutoPoseBtn.setText("⏳ 모습 프롬프트 생성 중...");
                final String themeLbl = getSelectedThemeLabel();
                final String moodLbl = getSelectedMoodPreset().label;
                final boolean keepAll = "all".equals(selectedSubjectMode);
                new Thread(new Runnable() {
                    @Override
                    public void run() {
                        try {
                            List<String> one = new ArrayList<>();
                            one.add(phraseText);
                            final List<String> res = OnDeviceStickerEngine.generatePosePromptsFromPhrases(
                                    apiKey, themeLbl, moodLbl, selectedFishTarget, keepAll, one, getSelectedTextModelId());
                            runOnUiThread(new Runnable() {
                                @Override
                                public void run() {
                                    singleAutoPoseBtn.setEnabled(true);
                                    singleAutoPoseBtn.setText("✨ 이 글자로 모습 프롬프트 자동 생성");
                                    if (!res.isEmpty() && !res.get(0).isEmpty()) {
                                        dlgSceneEdit.setText(res.get(0));
                                        Toast.makeText(MainActivity.this, "✨ 모습 프롬프트가 자동 입력되었습니다!", Toast.LENGTH_SHORT).show();
                                    }
                                }
                            });
                        } catch (final Exception e) {
                            runOnUiThread(new Runnable() {
                                @Override
                                public void run() {
                                    singleAutoPoseBtn.setEnabled(true);
                                    singleAutoPoseBtn.setText("✨ 이 글자로 모습 프롬프트 자동 생성");
                                    Toast.makeText(MainActivity.this, "자동 생성 실패: " + e.getMessage(), Toast.LENGTH_LONG).show();
                                }
                            });
                        }
                    }
                }).start();
            }
        });

        new AlertDialog.Builder(this)
                .setTitle("#" + (index + 1) + " (" + r + "행 " + c + "열) 문구 & 포즈 편집")
                .setView(box)
                .setPositiveButton("적용", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        phraseInputs[index].setText(dlgPhraseEdit.getText().toString().trim());
                        sceneInputs[index].setText(dlgSceneEdit.getText().toString().trim());
                        refreshPromptIfAuto();
                        saveLastPhrasesAndScenes();
                    }
                })
                .setNeutralButton("기본값 복원", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        String[] defP = getSelectedLanguagePreset().getPhrasesForTheme(selectedThemeId);
                        String[] defS = getCurrentSceneCompositions();
                        phraseInputs[index].setText(defP[index]);
                        sceneInputs[index].setText(defS[index]);
                        refreshPromptIfAuto();
                    }
                })
                .setNegativeButton("취소", null)
                .show();
    }

    private LinearLayout.LayoutParams cardMarginParams() {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(12);
        return lp;
    }

    private LinearLayout createSectionCard(String bgHex, String strokeHex) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(14), dp(14), dp(14), dp(14));
        card.setBackground(roundedBox(Color.parseColor(bgHex), Color.parseColor(strokeHex), 1, 16));
        return card;
    }

    private View createSectionHeader(String stepText, String title, String hint) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(10);
        row.setLayoutParams(lp);

        TextView stepTv = new TextView(this);
        stepTv.setText(stepText);
        stepTv.setGravity(Gravity.CENTER);
        setScaledSp(stepTv, 10.5f);
        stepTv.setTypeface(Typeface.DEFAULT_BOLD);
        stepTv.setTextColor(COLOR_KAKAO_BROWN);
        stepTv.setBackground(roundedBox(COLOR_KAKAO_YELLOW, 0, 0, 99));
        stepTv.setPadding(dp(7), dp(3), dp(7), dp(3));
        LinearLayout.LayoutParams sLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        sLp.rightMargin = dp(6);
        row.addView(stepTv, sLp);

        TextView titleTv = new TextView(this);
        titleTv.setText(title);
        setScaledSp(titleTv, 14f);
        titleTv.setTypeface(Typeface.DEFAULT_BOLD);
        titleTv.setTextColor(COLOR_KAKAO_BROWN);
        row.addView(titleTv, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView hintTv = new TextView(this);
        hintTv.setText(hint);
        setScaledSp(hintTv, 10.5f);
        hintTv.setTextColor(COLOR_TEXT_SUB);
        row.addView(hintTv);
        return row;
    }

    private LinearLayout createBgOptionCard(String title, String sub, boolean checker) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        box.setPadding(dp(10), dp(10), dp(10), dp(10));

        TextView preview = new TextView(this);
        preview.setText(checker ? "Alpha 투명 배경" : "#FFFFFF 흰색 배경");
        preview.setGravity(Gravity.CENTER);
        setScaledSp(preview, 11f);
        preview.setTypeface(Typeface.DEFAULT_BOLD);
        preview.setTextColor(COLOR_TEXT_MAIN);
        if (checker) {
            preview.setBackground(createCheckerboardDrawable());
        } else {
            preview.setBackground(roundedBox(Color.WHITE, COLOR_BORDER, 1, 6));
        }
        LinearLayout.LayoutParams pLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(32));
        pLp.bottomMargin = dp(6);
        box.addView(preview, pLp);

        TextView t = new TextView(this);
        t.setText(title);
        setScaledSp(t, 12f);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setTextColor(COLOR_TEXT_MAIN);

        TextView s = new TextView(this);
        s.setText(sub);
        setScaledSp(s, 10.5f);
        s.setTextColor(COLOR_TEXT_SUB);

        box.addView(t);
        box.addView(s);
        return box;
    }

    private void showApiKeyStatus(boolean ok, String msg) {
        apiKeyStatusView.setVisibility(View.VISIBLE);
        apiKeyStatusView.setText(msg);
        if (ok) {
            apiKeyStatusView.setBackground(roundedBox(Color.parseColor("#ECFDF5"), Color.parseColor("#A7F3D0"), 1, 8));
            apiKeyStatusView.setTextColor(Color.parseColor("#065F46"));
        } else {
            apiKeyStatusView.setBackground(roundedBox(Color.parseColor("#FEF2F2"), Color.parseColor("#FECACA"), 1, 8));
            apiKeyStatusView.setTextColor(Color.parseColor("#991B1B"));
        }
    }

    private void refreshFontScaleBtnUi() {
        for (Map.Entry<Float, TextView> entry : fontScaleBtnViews.entrySet()) {
            boolean active = Math.abs(entry.getKey() - currentFontScale) < 0.02f;
            TextView tv = entry.getValue();
            tv.setTextColor(active ? COLOR_KAKAO_YELLOW : COLOR_TEXT_MAIN);
            tv.setBackground(roundedBox(
                    active ? COLOR_KAKAO_BROWN : Color.WHITE,
                    active ? COLOR_KAKAO_BROWN : COLOR_BORDER,
                    active ? 2 : 1,
                    10));
        }
    }

    private void refreshMoodSelectionUi() {
        for (Map.Entry<String, LinearLayout> entry : moodCardViews.entrySet()) {
            boolean active = entry.getKey().equals(selectedMoodId);
            entry.getValue().setBackground(roundedBox(
                    active ? Color.parseColor("#FFFDF0") : Color.WHITE,
                    active ? COLOR_KAKAO_BROWN : COLOR_BORDER,
                    active ? 2 : 1,
                    12));
        }
    }

    private void refreshThemeTabsUi() {
        for (Map.Entry<String, TextView> entry : themeTabViews.entrySet()) {
            boolean active = entry.getKey().equals(selectedThemeId);
            TextView tv = entry.getValue();
            tv.setTextColor(active ? COLOR_KAKAO_BROWN : COLOR_TEXT_SUB);
            tv.setBackground(roundedBox(
                    active ? COLOR_KAKAO_YELLOW : Color.parseColor("#F8FAFC"),
                    active ? COLOR_KAKAO_BROWN : COLOR_BORDER,
                    active ? 2 : 1,
                    10));
        }
    }

    private void refreshFishingSpeciesChipsUi() {
        for (Map.Entry<String, TextView> entry : fishingSpeciesChipViews.entrySet()) {
            boolean active = entry.getKey().equals(selectedFishTarget);
            TextView tv = entry.getValue();
            tv.setTextColor(active ? Color.WHITE : Color.parseColor("#1E3A8A"));
            tv.setBackground(roundedBox(
                    active ? Color.parseColor("#1D4ED8") : Color.WHITE,
                    active ? Color.parseColor("#1E3A8A") : Color.parseColor("#93C5FD"),
                    1,
                    99));
        }
    }

    private void refreshLanguageTabsUi() {
        for (Map.Entry<String, TextView> entry : langTabViews.entrySet()) {
            boolean active = entry.getKey().equals(selectedLanguageId);
            TextView tv = entry.getValue();
            tv.setTextColor(active ? COLOR_KAKAO_YELLOW : COLOR_TEXT_SUB);
            tv.setBackground(roundedBox(
                    active ? COLOR_KAKAO_BROWN : Color.WHITE,
                    active ? COLOR_KAKAO_BROWN : COLOR_BORDER,
                    1,
                    99));
        }
    }

    private void refreshBgOptionUi() {
        boolean whiteActive = "white".equals(selectedBgMode);
        bgWhiteCard.setBackground(roundedBox(
                whiteActive ? Color.parseColor("#FFFDF0") : Color.WHITE,
                whiteActive ? COLOR_KAKAO_BROWN : COLOR_BORDER,
                whiteActive ? 2 : 1,
                12));
        bgTransparentCard.setBackground(roundedBox(
                !whiteActive ? Color.parseColor("#FFFDF0") : Color.WHITE,
                !whiteActive ? COLOR_KAKAO_BROWN : COLOR_BORDER,
                !whiteActive ? 2 : 1,
                12));
    }

    private void refreshSizeBtnUi() {
        for (Map.Entry<Integer, TextView> entry : sizeBtnViews.entrySet()) {
            boolean active = !selectedEmojiMode && entry.getKey() == selectedStickerSize;
            TextView tv = entry.getValue();
            tv.setTextColor(active ? COLOR_KAKAO_YELLOW : COLOR_TEXT_MAIN);
            tv.setBackground(roundedBox(
                    active ? COLOR_KAKAO_BROWN : Color.WHITE,
                    active ? COLOR_KAKAO_BROWN : COLOR_BORDER,
                    1,
                    8));
        }
        if (emojiModeCard != null) {
            emojiModeCard.setBackground(roundedBox(
                    selectedEmojiMode ? Color.parseColor("#EFF6FF") : Color.WHITE,
                    selectedEmojiMode ? Color.parseColor("#2563EB") : COLOR_BORDER,
                    selectedEmojiMode ? 2 : 1,
                    12));
        }
    }

    private List<String> getCurrentPhrasesList() {
        List<String> list = new ArrayList<>(15);
        for (int i = 0; i < 15; i++) {
            list.add(phraseInputs[i].getText().toString().trim());
        }
        return list;
    }

    private List<String> getCurrentScenesList() {
        List<String> list = new ArrayList<>(15);
        String[] fallback = getCurrentSceneCompositions();
        for (int i = 0; i < 15; i++) {
            String val = sceneInputs[i] != null ? sceneInputs[i].getText().toString().trim() : "";
            list.add(val.isEmpty() ? fallback[i] : val);
        }
        return list;
    }

    private MoodPreset getSelectedMoodPreset() {
        for (MoodPreset m : MOOD_PRESETS) {
            if (m.id.equals(selectedMoodId)) return m;
        }
        return MOOD_PRESETS.get(0);
    }

    private LanguagePreset getSelectedLanguagePreset() {
        for (LanguagePreset l : LANGUAGE_PRESETS) {
            if (l.id.equals(selectedLanguageId)) return l;
        }
        return LANGUAGE_PRESETS.get(0);
    }

    private List<StickerFontPreset> getFreeFontsForLanguage(String langId) {
        if ("ko".equals(langId)) return KO_FREE_FONTS;
        if ("ja".equals(langId)) return JA_FREE_FONTS;
        return EN_FREE_FONTS;
    }

    private StickerFontPreset getSelectedStickerFontPreset() {
        List<StickerFontPreset> list = getFreeFontsForLanguage(selectedLanguageId);
        for (StickerFontPreset f : list) {
            if (f.id.equals(selectedStickerFontId)) return f;
        }
        return list.get(0);
    }

    private void refreshStickerFontSpinnerUi() {
        try {
            SharedPreferences prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
            selectedStickerFontId = prefs.getString(KEY_STICKER_FONT_PREFIX + selectedLanguageId, "default");
            StickerFontPreset cur = getSelectedStickerFontPreset();
            if (stickerFontPickerBtn != null) {
                stickerFontPickerBtn.setText("🔤 " + cur.label + "   ▾");
            }
            if (stickerFontLangHintTv != null) {
                LanguagePreset lp = getSelectedLanguagePreset();
                stickerFontLangHintTv.setText(t(
                        "현재 스티커 언어(" + lp.flag + " " + lp.label + ")에서 무료로 사용 가능한 폰트 스타일을 선택하세요.",
                        "現在のスタンプ言語(" + lp.flag + " " + lp.label + ")で無料利用できるフォントスタイルを選択してください。",
                        "Choose a free open-source font style for your current sticker language (" + lp.flag + " " + lp.label + ")."
                ));
            }
        } catch (Throwable ignored) {
        }
    }

    private void installCrashDiagnosticHandler() {
        try {
            final Thread.UncaughtExceptionHandler prev = Thread.getDefaultUncaughtExceptionHandler();
            Thread.setDefaultUncaughtExceptionHandler(new Thread.UncaughtExceptionHandler() {
                @Override
                public void uncaughtException(Thread thread, Throwable ex) {
                    try {
                        java.io.StringWriter sw = new java.io.StringWriter();
                        java.io.PrintWriter pw = new java.io.PrintWriter(sw);
                        pw.println("Time: " + new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(new java.util.Date()));
                        pw.println("App: v" + getInstalledVersionName() + " (" + getInstalledVersionCode() + ")");
                        pw.println("Device: " + Build.MANUFACTURER + " " + Build.MODEL + " (Android " + Build.VERSION.RELEASE + " / API " + Build.VERSION.SDK_INT + ")");
                        pw.println("Font: " + selectedStickerFontId + " | Lang: " + selectedLanguageId + " | Count: " + selectedStickerCount);
                        pw.println("Thread: " + (thread != null ? thread.getName() : "unknown"));
                        ex.printStackTrace(pw);
                        pw.flush();
                        String trace = sw.toString();
                        if (trace.length() > 6000) trace = trace.substring(0, 6000);
                        getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
                                .putString(KEY_LAST_CRASH_LOG, trace)
                                .commit();
                    } catch (Throwable ignored) {
                    }
                    if (prev != null) {
                        prev.uncaughtException(thread, ex);
                    }
                }
            });
        } catch (Throwable ignored) {
        }
    }

    private void openCrashDiagnosticsDialog() {
        if (isFinishing() || isDestroyed()) return;
        StringBuilder sb = new StringBuilder();
        sb.append("📱 Device: ").append(Build.MANUFACTURER).append(" ").append(Build.MODEL).append("\n");
        sb.append("🤖 OS: Android ").append(Build.VERSION.RELEASE).append(" (API ").append(Build.VERSION.SDK_INT).append(")\n");
        sb.append("📦 App: v").append(getInstalledVersionName()).append(" (code ").append(getInstalledVersionCode()).append(")\n");
        sb.append("🔤 Font: ").append(selectedStickerFontId).append(" (").append(selectedLanguageId).append(")\n\n");

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                ActivityManager am = (ActivityManager) getSystemService(Context.ACTIVITY_SERVICE);
                if (am != null) {
                    List<ApplicationExitInfo> exits = am.getHistoricalProcessExitReasons(getPackageName(), 0, 5);
                    if (exits != null && !exits.isEmpty()) {
                        sb.append("=== Android OS Exit History (최근 5회) ===\n");
                        java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("MM-dd HH:mm:ss", Locale.US);
                        for (ApplicationExitInfo info : exits) {
                            sb.append("• ").append(sdf.format(new java.util.Date(info.getTimestamp())))
                                    .append(" | reason=").append(info.getReason())
                                    .append(" | status=").append(info.getStatus())
                                    .append(" | desc=").append(info.getDescription())
                                    .append("\n");
                        }
                        sb.append("\n");
                    }
                }
            } catch (Throwable ignored) {
            }
        }

        String savedLog = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getString(KEY_LAST_CRASH_LOG, "");
        if (!savedLog.isEmpty()) {
            sb.append("=== Last Uncaught Exception ===\n").append(savedLog);
        } else {
            sb.append(t("기록된 Java 크래시 로그가 없습니다.", "記録されたクラッシュログはありません。", "No uncaught Java crash log recorded."));
        }

        final String fullDiag = sb.toString();
        new AlertDialog.Builder(this)
                .setTitle(t("🐞 진단 / 오류 로그", "🐞 診断・クラッシュログ", "🐞 Crash & Exit Diagnostics"))
                .setMessage(fullDiag)
                .setPositiveButton(t("📋 로그 복사", "📋 ログをコピー", "📋 Copy Log"), new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                        if (cm != null) {
                            cm.setPrimaryClip(ClipData.newPlainText("crash_diag", fullDiag));
                            Toast.makeText(MainActivity.this, t("📋 진단 로그를 복사했습니다.", "📋 ログをコピーしました。", "📋 Diagnostics copied."), Toast.LENGTH_SHORT).show();
                        }
                    }
                })
                .setNeutralButton(t("지우기", "クリア", "Clear"), new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().remove(KEY_LAST_CRASH_LOG).apply();
                    }
                })
                .setNegativeButton(t("닫기", "閉じる", "Close"), null)
                .show();
    }

    private Typeface loadSelectedStickerTypeface() {
        try {
            StickerFontPreset preset = getSelectedStickerFontPreset();
            if (preset.assetFileName == null || preset.assetFileName.isEmpty()) {
                return null; // AI auto-drawn text mode
            }
            Typeface cached = typefaceCache.get(preset.assetFileName);
            if (cached != null) {
                return cached;
            }
            Typeface loaded = Typeface.createFromAsset(getAssets(), preset.assetFileName);
            if (loaded != null) {
                typefaceCache.put(preset.assetFileName, loaded);
                return loaded;
            }
            return Typeface.DEFAULT_BOLD;
        } catch (Throwable ignored) {
            return Typeface.DEFAULT_BOLD;
        }
    }

    private void openStickerFontPickerDialog() {
        openStickerFontPickerDialog(false);
    }

    private void openStickerFontPickerDialog(final boolean reprocessResultImmediately) {
        if (isFinishing() || isDestroyed()) return;
        try {
            final List<StickerFontPreset> listFonts = getFreeFontsForLanguage(selectedLanguageId);
            final String[] items = new String[listFonts.size()];
            int checkedIdx = 0;
            for (int i = 0; i < listFonts.size(); i++) {
                items[i] = listFonts.get(i).label;
                if (listFonts.get(i).id.equals(selectedStickerFontId)) {
                    checkedIdx = i;
                }
            }
            new AlertDialog.Builder(this)
                    .setTitle(t("🔤 무료 스티커 문자 폰트 선택", "🔤 無料スタンプ文字フォント選択", "🔤 Select Free Sticker Font"))
                    .setSingleChoiceItems(items, checkedIdx, new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface dialog, int which) {
                            try {
                                if (which >= 0 && which < listFonts.size()) {
                                    StickerFontPreset picked = listFonts.get(which);
                                    selectedStickerFontId = picked.id;
                                    getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
                                            .putString(KEY_STICKER_FONT_PREFIX + selectedLanguageId, selectedStickerFontId)
                                            .apply();
                                    refreshStickerFontSpinnerUi();
                                    refreshPromptIfAuto();
                                    saveLastPhrasesAndScenes();
                                    Toast.makeText(MainActivity.this, "🔤 " + picked.label, Toast.LENGTH_SHORT).show();
                                    if (reprocessResultImmediately && lastRawSheetBitmap != null) {
                                        reprocessBgOffline(selectedBgMode);
                                    }
                                }
                            } catch (Throwable ignored) {
                            }
                            dialog.dismiss();
                        }
                    })
                    .setNegativeButton(t("닫기", "閉じる", "Close"), null)
                    .show();
        } catch (Throwable ignored) {
        }
    }

    private void refreshPromptIfAuto() {
        if (autoPromptCheckBox != null && autoPromptCheckBox.isChecked()) {
            isUpdatingPhrasesProgrammatically = true;
            promptEditText.setText(buildStickerPromptLocally());
            isUpdatingPhrasesProgrammatically = false;
        }
    }

    private String buildStickerPromptLocally() {
        MoodPreset mood = getSelectedMoodPreset();
        LanguagePreset lang = getSelectedLanguagePreset();
        List<String> phrases = getCurrentPhrasesList();
        List<String> scenes = getCurrentScenesList();
        String[] fallbackPhrases = lang.getPhrasesForTheme(selectedThemeId);

        int n = Math.max(1, Math.min(15, selectedStickerCount));
        int[] dims = OnDeviceStickerEngine.getGridDimensions(n);
        int cols = dims[0];
        int rows = dims[1];
        boolean keepAllPeople = "all".equals(selectedSubjectMode);

        String moodDesc = mood.stylePrompt;
        if ("fishing".equals(selectedThemeId)) {
            moodDesc += "\n[낚시 테마 특별 지시사항]: 낚시하는 역동적인 모습(캐스팅, 입질 대기, 챔질 히트, 뜰채질)과 큰 생선(광어, 참돔, 돌돔, 갈치, 문어, 부리 등)을 잡았을 때 두 손으로 자랑스럽게 들고 사진 포즈(인증샷 포즈)를 잡는 모습을 생생하고 귀엽게 표현해줘.";
            if (!FISHING_SPECIES[0].equals(selectedFishTarget)) {
                moodDesc += " 특히 대상 어종인 '" + selectedFishTarget + "'의 특징(체형, 무늬, 빛깔)이 한눈에 알아볼 수 있게 큼직하고 디테일하게 그려줘.";
            }
        } else if ("travel".equals(selectedThemeId)) {
            moodDesc += "\n[여행 테마 특별 지시사항]: 설레는 여행 출발, 비행기 탑승, 유명 명소 인증샷 사진 포즈, 현지 맛집 탐방, 휴양지 힐링 등 여행의 다채로운 순간과 소품(캐리어, 여권, 카메라, 선글라스)을 생생하게 표현해줘.";
        } else if ("gym".equals(selectedThemeId)) {
            moodDesc += "\n[GYM 헬스 테마 특별 지시사항 (" + selectedGymWorkoutType + ")]: 운동복·수건·무선 이어폰·프로틴 쉐이커 등 헬스장 소품과 함께 덤벨·바벨·벤치프레스·스쿼트·데드리프트·풀업 등 근육운동(웨이트)과 러닝머신·사이클·줄넘기·천국의 계단·버피 등 유산소운동, 그리고 땀방울·불꽃·득근/오운완 인증 포즈를 생생하고 역동적으로 표현해줘.";
        }

        String customMood = customMoodInput != null ? customMoodInput.getText().toString().trim() : "";
        if (!customMood.isEmpty()) {
            moodDesc += "\n추가 분위기 요청: " + customMood;
        }

        StringBuilder rowsSb = new StringBuilder();
        StringBuilder quotedSb = new StringBuilder();

        for (int r = 0; r < rows; r++) {
            rowsSb.append("- ").append(r + 1).append("행: ");
            for (int c = 0; c < cols; c++) {
                int idx = r * cols + c;
                if (c > 0) rowsSb.append(" | ");
                if (idx >= n) {
                    rowsSb.append("[").append(c + 1).append("열] (빈 칸 — 순수 흰색 #FFFFFF 유지)");
                    continue;
                }
                String pTxt = phrases.get(idx);
                if (pTxt.isEmpty()) pTxt = fallbackPhrases[idx];
                String sTxt = scenes.get(idx);
                if (idx > 0) quotedSb.append(", ");
                quotedSb.append("“").append(pTxt).append("”");
                rowsSb.append("[").append(c + 1).append("열] ").append(pTxt).append(" (").append(sTxt).append(")");
            }
            if (r < rows - 1) rowsSb.append("\n");
        }

        String subjectRule = keepAllPeople
                ? "사진 속에 찍힌 모든 인물(전원)을 빠짐없이 함께 등장시켜줘. 각 이모티콘 칸마다 사진 속 모든 사람이 함께 어울려 문구에 맞는 표정과 포즈를 취하도록 구성해줘."
                : "사진 속에 여러 명이 있더라도 중앙의 주인공 1명(단독 인물)만 캐릭터로 제작해줘.";

        String characterRule;
        if (selectedEmojiMode) {
            characterRule = "real_face_bighead".equals(selectedMoodId)
                    ? "5. [절대 엄수 — 이모지 전용 얼굴 클로즈업 (STRICTLY NO BODY, FACE + OPTIONAL HANDS ONLY)]: 몸통·어깨·상체·하체·팔다리·옷·전신은 절대 그리지 마세요! 첨부한 사진 속 실제 사람의 얼굴(실제 사진 질감, 피부, 눈·코·입·윤곽·헤어스타일·안경/선글라스)만 칸을 가득 채울 정도로 큼직한 단독 얼굴(Big Face Close-Up)로 그리되, " + n + "개 각 칸의 문구와 감정에 맞게 실제 사람의 풍부하고 선명한 표정으로 변화시켜줘. 손(엄지척, 브이, 손인사, 하트, 주먹 파이팅 등)은 표정·제스처에 꼭 필요한 칸에만 얼굴 옆에 깔끔하게 띄워서 추가하고, 몸체는 절대 그리지 마세요. " + subjectRule + "\n"
                    : "5. [절대 엄수 — 이모지 전용 얼굴 클로즈업 (STRICTLY NO BODY, FACE + OPTIONAL HANDS ONLY)]: 몸통·어깨·상체·하체·팔다리·옷·전신은 절대 그리지 마세요! 사진 속 인물의 헤어스타일, 안경/선글라스 유무, 얼굴 특징을 살린 동글동글한 2D SD 캐릭터의 '얼굴(머리)'만 칸을 가득 채우도록 큼직하게 클로즈업해서 그려줘. 손(엄지척, 브이, 손인사, 하트, 박수, 파이팅 등)은 감정을 표현하는 데 꼭 필요할 때만 얼굴 옆에 간결하게 추가하고, 몸체는 절대 그리지 마세요. 작은 이모지 크기(64~128px)에서도 표정이 한눈에 보이도록 눈·입 표정과 외곽선을 굵고 또렷하게 표현해줘. " + subjectRule + "\n";
        } else {
            characterRule = "real_face_bighead".equals(selectedMoodId)
                    ? "5. [핵심 - 실제 사진 얼굴(Photorealistic Face) 유지 + 프롬프트 맞춤 실제 표정 변화]: 얼굴 부분은 절대 애니메이션·만화·카툰 그림체로 그리지 말고, 첨부한 사진 속 실제 사람의 얼굴(실제 사진 질감, 피부, 눈·코·입·윤곽·헤어스타일·안경/선글라스)을 그대로 유지하면서 " + n + "개 각 이모티콘의 문구와 상황 프롬프트에 맞게 실제 사람의 자연스러운 표정(활짝 웃기, 눈물 흘리며 웃기, 울상, 놀람, 윙크, 파이팅, 하품, 뿌듯한 미소 등)으로 생생하게 변화시켜줘. 얼굴은 실제 사진처럼 유지하고 몸통은 머리가 큰 귀여운 비율(약 1.8~2등신)로 포즈와 소품을 표현해줘. " + subjectRule + "\n"
                    : "5. 캐릭터는 사진 속 인물의 헤어스타일, 안경/선글라스 유무, 얼굴 느낌, 의상 분위기를 살린 동글동글한 SD 캐릭터로 표현하고, " + n + "개 모두 같은 인물처럼 보이도록 얼굴형, 머리색, 헤어스타일, 피부톤, 그림체를 통일해줘. " + subjectRule + "\n";
        }

        String layoutRule2 = (n == 1)
                ? "2. 중앙에 정확히 1개의 독립된 이모티콘만 크게 배치해줘.\n"
                : "2. 반드시 가로 " + cols + "열 x 세로 " + rows + "행 격자 배치로 정확히 " + n + "개의 독립된 이모티콘만 균등한 간격과 동일한 여백으로 배치해줘."
                + ((n < cols * rows) ? " (마지막 줄 남는 " + (cols * rows - n) + "칸은 순수 흰색 #FFFFFF으로 비워둘 것!)" : "")
                + " (절대 문구를 중복해서 넣거나 정해진 개수를 초과하지 말 것!)\n";

        String introLine = "real_face_bighead".equals(selectedMoodId)
                ? "첨부한 사진 속 인물의 실제 사진 얼굴을 그대로 살려 '실사 처럼' 스타일의 메신저 이모티콘 " + n + "종 시트를 제작해줘.\n"
                : "첨부한 사진 속 인물을 참고해 " + mood.label + " 분위기의 2D 메신저 스타일 이모티콘 " + n + "종 시트를 제작해줘.\n";

        StickerFontPreset fontPreset = getSelectedStickerFontPreset();
        boolean useRealTtfOverlay = (fontPreset.assetFileName != null && !fontPreset.assetFileName.isEmpty());

        String textRules;
        if (useRealTtfOverlay) {
            textRules = "3. [절대 엄수 - 글자 없이 캐릭터만 그리기 (STRICTLY NO TEXT)]: 이미지 안에 어떤 한글·일본어·영어 글자, 숫자, 말풍선 텍스트도 절대 그리지 마세요! 텍스트는 앱이 실제 TTF 폰트로 별도 합성합니다.\n"
                    + "4. 각 칸의 상단 25%는 순수 흰색(#FFFFFF) 여백으로 비워두고, 캐릭터와 소품·이펙트는 각 칸의 중앙~하단 75%에 크고 선명하게 배치해줘.\n";
        } else {
            textRules = "3. 각 이모티콘의 문구는 반드시 캐릭터 머리 위쪽(상단 중앙)에 배치해줘.\n"
                    + "4. " + fontPreset.promptInstruction + "\n";
        }

        String textListSection = useRealTtfOverlay
                ? "[각 칸의 감정·상황·포즈 구성 (총 " + n + "개 — 문구는 그리지 말고 해당 감정의 표정과 포즈만 생생하게 표현)]\n"
                : "문구는 다음 " + n + "개를 각각 하나씩 넣어줘:\n" + quotedSb + "\n\n"
                + "[" + cols + "열 x " + rows + "행 문구 및 상황·소품 구성 (총 " + n + "개, 중복 없이 정확히 아래 순서대로 배치)]\n";

        String emojiFooter = selectedEmojiMode
                ? "\n\n[이모지 프레이밍 최종 강제 규칙 — STRICTLY NO BODY]: 모든 칸에서 몸통·어깨·팔·다리·전신을 완전히 생략하고, 프레임에 꽉 차는 '큰 얼굴(Head/Face Close-Up)'만 그려줘. 손은 제스처에 꼭 필요할 때만 얼굴 옆에 단독으로 작게 추가해줘."
                : "";

        return introLine
                + moodDesc + "\n\n"
                + "[필수 레이아웃 규칙 - 절대 엄수]\n"
                + "1. 배경은 순수 흰색(#FFFFFF)으로 하고, 격자 선 없이 충분한 흰색 여백을 두어 미니멀한 메신저 스티커 미리보기 레이아웃으로 구성해줘.\n"
                + layoutRule2
                + textRules
                + characterRule
                + "6. 표정과 손동작은 크고 과장되게 표현하고, 하트·별·눈물·땀방울·충격선·불꽃·폭죽 같은 귀여운 효과를 넣어 감정이 한눈에 보이게 해줘.\n\n"
                + textListSection
                + rowsSb + "\n\n"
                + "각 칸에 맞는 감정, 제스처, 상황을 다르게 표현하고, 전체적으로 밝고 통일감 있는 고품질 메신저 이모티콘 시트 느낌으로 완성해줘."
                + emojiFooter;
    }

    private void loadInitialFontScaleOnly() {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        currentFontScale = prefs.getFloat(KEY_FONT_SCALE, 1.0f);
    }

    private void loadSavedSettings() {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        String savedKey = prefs.getString(KEY_GEMINI_API_KEY, "");
        String savedModel = prefs.getString(KEY_PREFERRED_MODEL, MODEL_IDS[0]);
        String savedTextModel = prefs.getString(KEY_PREFERRED_TEXT_MODEL, TEXT_MODEL_IDS[0]);
        String savedSenderEmail = prefs.getString(KEY_SENDER_EMAIL, "");
        String savedEmail = prefs.getString(KEY_DEFAULT_EMAIL, "");
        if ("jamesa75@gmail.com".equalsIgnoreCase(savedEmail.trim())) {
            savedEmail = "";
        }
        selectedBgMode = prefs.getString(KEY_DEFAULT_BG, "white");
        selectedEmojiMode = prefs.getBoolean(KEY_DEFAULT_EMOJI_MODE, false);
        selectedStickerSize = prefs.getInt(KEY_DEFAULT_SIZE, selectedEmojiMode ? 128 : 108);

        if (!savedKey.isEmpty()) {
            apiKeyInput.setText(savedKey);
        }
        for (int i = 0; i < MODEL_IDS.length; i++) {
            if (MODEL_IDS[i].equals(savedModel)) {
                modelSpinner.setSelection(i);
                break;
            }
        }
        if (textModelSpinner != null) {
            for (int i = 0; i < TEXT_MODEL_IDS.length; i++) {
                if (TEXT_MODEL_IDS[i].equals(savedTextModel)) {
                    textModelSpinner.setSelection(i);
                    break;
                }
            }
        }
        if (settingsSenderEmailInput != null) settingsSenderEmailInput.setText(savedSenderEmail);
        if (settingsDefaultEmailInput != null) settingsDefaultEmailInput.setText(savedEmail);
        if (emailInput != null) emailInput.setText(savedEmail);
        if (resendEmailInput != null) resendEmailInput.setText(savedEmail);

        selectedStickerCount = Math.max(1, Math.min(15, prefs.getInt(KEY_LAST_STICKER_COUNT, 3)));
        restoreLastPhrasesAndScenesIfPresent();
    }

    private String getSelectedImageModelId() {
        int idx = modelSpinner != null ? modelSpinner.getSelectedItemPosition() : 0;
        return (idx >= 0 && idx < activeImageModelIds.size()) ? activeImageModelIds.get(idx) : MODEL_IDS[0];
    }

    private String getSelectedTextModelId() {
        int idx = textModelSpinner != null ? textModelSpinner.getSelectedItemPosition() : 0;
        return (idx >= 0 && idx < activeTextModelIds.size()) ? activeTextModelIds.get(idx) : TEXT_MODEL_IDS[0];
    }

    private void updateModelSpinnersFromApi(JSONArray liveImageModels, JSONArray liveTextModels) {
        String prevImg = getSelectedImageModelId();
        String prevTxt = getSelectedTextModelId();

        if (liveImageModels != null && liveImageModels.length() > 0) {
            activeImageModelIds.clear();
            activeImageModelLabels.clear();
            for (int i = 0; i < liveImageModels.length(); i++) {
                String id = liveImageModels.optString(i, "").trim();
                if (!id.isEmpty() && !activeImageModelIds.contains(id)) {
                    activeImageModelIds.add(id);
                    activeImageModelLabels.add((id.contains("nano-banana") ? "🍌 " : "🎨 ") + id + " (API 확인됨)");
                }
            }
            for (int i = 0; i < MODEL_IDS.length; i++) {
                if (!activeImageModelIds.contains(MODEL_IDS[i])) {
                    activeImageModelIds.add(MODEL_IDS[i]);
                    activeImageModelLabels.add(MODEL_LABELS[i]);
                }
            }
            if (imageSpinnerAdapter != null) imageSpinnerAdapter.notifyDataSetChanged();
            int selIdx = activeImageModelIds.indexOf(prevImg);
            if (modelSpinner != null) modelSpinner.setSelection(selIdx >= 0 ? selIdx : 0);
        }

        if (liveTextModels != null && liveTextModels.length() > 0) {
            activeTextModelIds.clear();
            activeTextModelLabels.clear();
            for (int i = 0; i < liveTextModels.length(); i++) {
                String id = liveTextModels.optString(i, "").trim();
                if (!id.isEmpty() && !activeTextModelIds.contains(id)) {
                    activeTextModelIds.add(id);
                    String icon = id.contains("pro") ? "🧠 " : (id.contains("lite") ? "💨 " : "⚡ ");
                    activeTextModelLabels.add(icon + id + " (API 최신)");
                }
            }
            if (textSpinnerAdapter != null) textSpinnerAdapter.notifyDataSetChanged();
            int selIdx = activeTextModelIds.indexOf(prevTxt);
            if (textModelSpinner != null) textModelSpinner.setSelection(selIdx >= 0 ? selIdx : 0);
        }
    }

    private void refreshLiveModelsSilentlyIfKeySaved() {
        final String key = apiKeyInput != null ? apiKeyInput.getText().toString().trim() : "";
        if (key.isEmpty()) return;
        new Thread(new Runnable() {
            @Override
            public void run() {
                final JSONObject res = OnDeviceStickerEngine.verifyApiKey(key);
                if (res.optBoolean("ok", false)) {
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            if (!isFinishing() && !isDestroyed()) {
                                updateModelSpinnersFromApi(
                                        res.optJSONArray("image_models"),
                                        res.optJSONArray("text_models"));
                            }
                        }
                    });
                }
            }
        }).start();
    }

    private String getCurrentYearMonthKey() {
        return new SimpleDateFormat("yyyy-MM", Locale.US).format(new Date());
    }

    private void setupUsageBillingListener() {
        OnDeviceStickerEngine.setUsageListener(new OnDeviceStickerEngine.UsageListener() {
            @Override
            public void onApiUsage(String model, int inputTokens, int outputTokens, int thinkingTokens, boolean isImageOutput, double costUsd) {
                int totalTok = inputTokens + outputTokens + thinkingTokens;
                synchronized (billingLock) {
                    activeRunCostUsd += costUsd;
                    activeRunTokens += totalTok;
                    if (isImageOutput || activeRunModel.isEmpty()) {
                        activeRunModel = model;
                    }
                }
                String ym = getCurrentYearMonthKey();
                SharedPreferences prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
                float prevMonthUsd = prefs.getFloat("usage_usd_" + ym, 0f);
                int prevMonthTok = prefs.getInt("usage_tokens_" + ym, 0);
                prefs.edit()
                        .putFloat("usage_usd_" + ym, prevMonthUsd + (float) costUsd)
                        .putInt("usage_tokens_" + ym, prevMonthTok + totalTok)
                        .apply();

                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        refreshBillingSummaryUi();
                    }
                });
            }
        });
    }

    private void resetActiveRunBilling() {
        synchronized (billingLock) {
            activeRunCostUsd = 0.0;
            activeRunTokens = 0;
            activeRunModel = "";
        }
    }

    private void finalizeRunBilling() {
        double runUsd;
        int runTok;
        String runModel;
        synchronized (billingLock) {
            runUsd = activeRunCostUsd;
            runTok = activeRunTokens;
            runModel = activeRunModel;
        }
        String ym = getCurrentYearMonthKey();
        String nowStr = new SimpleDateFormat("MM/dd HH:mm", Locale.KOREA).format(new Date());
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        int prevRuns = prefs.getInt("usage_runs_" + ym, 0);
        prefs.edit()
                .putFloat(KEY_LAST_RUN_USD, (float) runUsd)
                .putInt(KEY_LAST_RUN_TOKENS, runTok)
                .putString(KEY_LAST_RUN_MODEL, runModel)
                .putString(KEY_LAST_RUN_TIME, nowStr)
                .putInt("usage_runs_" + ym, prevRuns + 1)
                .apply();
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                refreshBillingSummaryUi();
            }
        });
    }

    private void refreshBillingSummaryUi() {
        if (billingSummaryTextView == null) return;
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        String ym = getCurrentYearMonthKey();
        float lastUsd = prefs.getFloat(KEY_LAST_RUN_USD, 0f);
        int lastTok = prefs.getInt(KEY_LAST_RUN_TOKENS, 0);
        String lastModel = prefs.getString(KEY_LAST_RUN_MODEL, "-");
        String lastTime = prefs.getString(KEY_LAST_RUN_TIME, t("아직 생성 기록 없음", "まだ履歴がありません", "No runs yet"));

        float monthUsd = prefs.getFloat("usage_usd_" + ym, 0f);
        int monthTok = prefs.getInt("usage_tokens_" + ym, 0);
        int monthRuns = prefs.getInt("usage_runs_" + ym, 0);

        long lastKrw = Math.round(lastUsd * KRW_PER_USD);
        long monthKrw = Math.round(monthUsd * KRW_PER_USD);
        long lastJpy = Math.round(lastUsd * 150.0);
        long monthJpy = Math.round(monthUsd * 150.0);

        String txt;
        if ("ko".equals(appUiLang)) {
            txt = String.format(Locale.US,
                    "• 직전 1회 생성 요금 (%s)\n"
                            + "  → 약 $%.4f (약 %,d원) · %,d 토큰 · %s\n\n"
                            + "• 이번 달(%s) 누적 요금\n"
                            + "  → 약 $%.4f (약 %,d원) · 총 %d회 생성 · %,d 토큰",
                    lastTime, lastUsd, lastKrw, lastTok, lastModel,
                    ym, monthUsd, monthKrw, monthRuns, monthTok);
        } else if ("ja".equals(appUiLang)) {
            txt = String.format(Locale.US,
                    "• 直近1回の予想料金 (%s)\n"
                            + "  → 約 $%.4f (約 %,d円) · %,d トークン · %s\n\n"
                            + "• 今月(%s)の累計料金\n"
                            + "  → 約 $%.4f (約 %,d円) · 合計 %d回 · %,d トークン",
                    lastTime, lastUsd, lastJpy, lastTok, lastModel,
                    ym, monthUsd, monthJpy, monthRuns, monthTok);
        } else {
            txt = String.format(Locale.US,
                    "• Last Generation Cost (%s)\n"
                            + "  → ~$%.4f · %,d tokens · %s\n\n"
                            + "• Monthly Total (%s)\n"
                            + "  → ~$%.4f · %d runs · %,d tokens",
                    lastTime, lastUsd, lastTok, lastModel,
                    ym, monthUsd, monthRuns, monthTok);
        }
        billingSummaryTextView.setText(txt);
    }

    private void launchDeviceEmailAccountPicker() {
        try {
            Intent intent = AccountManager.newChooseAccountIntent(
                    null, null, new String[]{"com.google"}, null, null, null, null);
            startActivityForResult(intent, REQ_PICK_ACCOUNT);
        } catch (Exception e) {
            Toast.makeText(this, "기기 계정 선택기를 열 수 없습니다. 직접 입력해 주세요.", Toast.LENGTH_LONG).show();
        }
    }

    private String getSelectedThemeLabel() {
        if ("fishing".equals(selectedThemeId)) return "낚시 테마";
        if ("travel".equals(selectedThemeId)) return "여행 테마";
        if ("gym".equals(selectedThemeId)) return "GYM 헬스 테마 (" + selectedGymWorkoutType + ")";
        return "기본 일상 테마";
    }

    private void saveLastPhrasesAndScenes() {
        try {
            JSONArray pArr = new JSONArray();
            JSONArray sArr = new JSONArray();
            for (int i = 0; i < 15; i++) {
                pArr.put(phraseInputs[i] != null ? phraseInputs[i].getText().toString().trim() : "");
                sArr.put(sceneInputs[i] != null ? sceneInputs[i].getText().toString().trim() : "");
            }
            SharedPreferences prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
            SharedPreferences.Editor ed = prefs.edit()
                    .putString(KEY_LAST_PHRASES_JSON, pArr.toString())
                    .putString(KEY_LAST_SCENES_JSON, sArr.toString())
                    .putInt(KEY_LAST_STICKER_COUNT, selectedStickerCount)
                    .putString(KEY_LAST_THEME_ID, selectedThemeId)
                    .putString(KEY_LAST_MOOD_ID, selectedMoodId)
                    .putString(KEY_LAST_SUBJECT_MODE, selectedSubjectMode)
                    .putString(KEY_LAST_LANG_ID, selectedLanguageId);
            if (promptEditText != null) {
                ed.putString(KEY_LAST_MASTER_PROMPT, promptEditText.getText().toString());
            }
            if (autoPromptCheckBox != null) {
                ed.putBoolean(KEY_LAST_AUTO_PROMPT, autoPromptCheckBox.isChecked());
            }
            if (aiVibeInput != null) {
                ed.putString(KEY_LAST_VIBE_TEXT, aiVibeInput.getText().toString());
            }
            if (customMoodInput != null) {
                ed.putString(KEY_LAST_CUSTOM_MOOD, customMoodInput.getText().toString());
            }
            ed.apply();
        } catch (Exception ignored) {
        }
    }

    private void restoreLastPhrasesAndScenesIfPresent() {
        try {
            SharedPreferences prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
            String savedTheme = prefs.getString(KEY_LAST_THEME_ID, "");
            if (!savedTheme.isEmpty()) selectedThemeId = savedTheme;
            String savedMood = prefs.getString(KEY_LAST_MOOD_ID, "");
            if (!savedMood.isEmpty()) selectedMoodId = savedMood;
            String savedSubj = prefs.getString(KEY_LAST_SUBJECT_MODE, "");
            if (!savedSubj.isEmpty()) selectedSubjectMode = savedSubj;
            String savedLang = prefs.getString(KEY_LAST_LANG_ID, "");
            if ("ko".equals(savedLang) || "ja".equals(savedLang) || "en".equals(savedLang)) {
                selectedLanguageId = savedLang;
            }
            selectedStickerFontId = prefs.getString(KEY_STICKER_FONT_PREFIX + selectedLanguageId, "default");

            isUpdatingPhrasesProgrammatically = true;
            String savedVibe = prefs.getString(KEY_LAST_VIBE_TEXT, "");
            if (aiVibeInput != null && !savedVibe.isEmpty()) {
                aiVibeInput.setText(savedVibe);
            }
            String savedCustomMood = prefs.getString(KEY_LAST_CUSTOM_MOOD, "");
            if (customMoodInput != null && !savedCustomMood.isEmpty()) {
                customMoodInput.setText(savedCustomMood);
            }
            boolean savedAutoPrompt = prefs.getBoolean(KEY_LAST_AUTO_PROMPT, true);
            if (autoPromptCheckBox != null) {
                autoPromptCheckBox.setChecked(savedAutoPrompt);
            }

            String pJson = prefs.getString(KEY_LAST_PHRASES_JSON, "");
            String sJson = prefs.getString(KEY_LAST_SCENES_JSON, "");
            if (!pJson.isEmpty()) {
                JSONArray pArr = new JSONArray(pJson);
                for (int i = 0; i < Math.min(15, pArr.length()); i++) {
                    String v = pArr.optString(i, "");
                    if (phraseInputs[i] != null && !v.isEmpty()) {
                        phraseInputs[i].setText(v);
                    }
                }
            }
            if (!sJson.isEmpty()) {
                JSONArray sArr = new JSONArray(sJson);
                for (int i = 0; i < Math.min(15, sArr.length()); i++) {
                    String v = sArr.optString(i, "");
                    if (sceneInputs[i] != null && !v.isEmpty()) {
                        sceneInputs[i].setText(v);
                    }
                }
            }

            String savedMasterPrompt = prefs.getString(KEY_LAST_MASTER_PROMPT, "");
            if (promptEditText != null && !savedMasterPrompt.isEmpty()) {
                promptEditText.setText(savedMasterPrompt);
            }
            isUpdatingPhrasesProgrammatically = false;
        } catch (Exception ignored) {
            isUpdatingPhrasesProgrammatically = false;
        }
    }

    private void autoGeneratePhrasesAndPosesFromVibe() {
        final String apiKey = apiKeyInput != null ? apiKeyInput.getText().toString().trim() : "";
        if (apiKey.isEmpty()) {
            Toast.makeText(this,
                    t("먼저 Gemini API 키를 설정해 주세요!", "先にGemini APIキーを設定してください！", "Please set your Gemini API Key first!"),
                    Toast.LENGTH_LONG).show();
            setApiKeyGuideVisible(true);
            return;
        }
        final String vibeText = aiVibeInput != null ? aiVibeInput.getText().toString().trim() : "";
        if (vibeText.isEmpty()) {
            Toast.makeText(this,
                    t("원하는 분위기를 먼저 입력해 주세요! (예: 주말 캠핑 힐링 분위기)",
                      "作りたい雰囲気を入力してください！（例：週末キャンプの癒やし風）",
                      "Please enter a vibe description first! (e.g. Cozy weekend camping)"),
                    Toast.LENGTH_LONG).show();
            return;
        }

        final int count = Math.max(1, Math.min(15, selectedStickerCount));
        final boolean keepAll = "all".equals(selectedSubjectMode);
        final String textModel = getSelectedTextModelId();

        showProgressModal(
                t("🪄 AI 문구 + 포즈 자동 작성 중...", "🪄 AIがセリフ＆ポーズを自動作成中...", "🪄 AI Writing Captions & Poses..."),
                t("\"" + vibeText + "\" 분위기에 맞춰 " + count + "개 문구와 이미지 포즈 프롬프트를 생성하고 있습니다.",
                  "「" + vibeText + "」の雰囲気に合わせて" + count + "個のセリフとポーズを作成しています。",
                  "Generating " + count + " captions and pose prompts for \"" + vibeText + "\"..."));

        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    final OnDeviceStickerEngine.VibePackResult res =
                            OnDeviceStickerEngine.generatePhrasesAndPosesFromVibe(
                                    apiKey, vibeText, count, selectedLanguageId, appUiLang, keepAll, textModel);
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            hideProgressModal();
                            isUpdatingPhrasesProgrammatically = true;
                            int n = Math.min(count, Math.min(res.phrases.size(), res.poses.size()));
                            for (int i = 0; i < n; i++) {
                                if (!res.phrases.get(i).isEmpty()) {
                                    phraseInputs[i].setText(res.phrases.get(i));
                                }
                                if (!res.poses.get(i).isEmpty()) {
                                    sceneInputs[i].setText(res.poses.get(i));
                                }
                            }
                            if (customMoodInput != null && res.styleNote != null && !res.styleNote.isEmpty()) {
                                customMoodInput.setText(res.styleNote);
                            }
                            isUpdatingPhrasesProgrammatically = false;
                            refreshPromptIfAuto();
                            saveLastPhrasesAndScenes();
                            Toast.makeText(MainActivity.this,
                                    t("🪄 " + n + "개 문구와 포즈 프롬프트가 자동 작성되었습니다!",
                                      "🪄 " + n + "個のセリフとポーズを自動作成しました！",
                                      "🪄 Auto-generated " + n + " captions & pose prompts!"),
                                    Toast.LENGTH_LONG).show();
                        }
                    });
                } catch (final Exception e) {
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            hideProgressModal();
                            new AlertDialog.Builder(MainActivity.this)
                                    .setTitle(t("AI 자동 작성 실패", "AI自動作成エラー", "AI Auto-Write Failed"))
                                    .setMessage(e.getMessage())
                                    .setPositiveButton(t("확인", "OK", "OK"), null)
                                    .show();
                        }
                    });
                }
            }
        }).start();
    }

    private void autoGenerateAllPosePromptsFromPhrases() {
        final String apiKey = apiKeyInput != null ? apiKeyInput.getText().toString().trim() : "";
        if (apiKey.isEmpty()) {
            Toast.makeText(this,
                    t("먼저 Gemini API 키를 설정해 주세요!", "先にGemini APIキーを設定してください！", "Please set your Gemini API Key first!"),
                    Toast.LENGTH_LONG).show();
            setApiKeyGuideVisible(true);
            return;
        }
        final int count = Math.max(1, Math.min(15, selectedStickerCount));
        final List<String> targetPhrases = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            String txt = phraseInputs[i].getText().toString().trim();
            if (txt.isEmpty()) txt = "스티커 " + (i + 1);
            targetPhrases.add(txt);
        }

        final String themeLbl = getSelectedThemeLabel();
        final String moodLbl = getSelectedMoodPreset().label;
        final boolean keepAll = "all".equals(selectedSubjectMode);

        showProgressModal("✨ 모습(포즈) 프롬프트 자동 생성 중...",
                "선택하신 테마(" + themeLbl + " · " + moodLbl + ")와 입력된 " + count + "개 글자에 맞춰 상황을 생성하고 있습니다.");

        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    final List<String> generatedScenes = OnDeviceStickerEngine.generatePosePromptsFromPhrases(
                            apiKey, themeLbl, moodLbl, selectedFishTarget, keepAll, targetPhrases, getSelectedTextModelId());
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            hideProgressModal();
                            isUpdatingPhrasesProgrammatically = true;
                            for (int i = 0; i < Math.min(count, generatedScenes.size()); i++) {
                                if (sceneInputs[i] != null && !generatedScenes.get(i).isEmpty()) {
                                    sceneInputs[i].setText(generatedScenes.get(i));
                                }
                            }
                            isUpdatingPhrasesProgrammatically = false;
                            refreshPromptIfAuto();
                            saveLastPhrasesAndScenes();
                            Toast.makeText(MainActivity.this,
                                    "✨ " + count + "개 글자에 맞는 모습(포즈) 프롬프트가 자동 입력되었습니다!",
                                    Toast.LENGTH_LONG).show();
                        }
                    });
                } catch (final Exception e) {
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            hideProgressModal();
                            new AlertDialog.Builder(MainActivity.this)
                                    .setTitle("모습 프롬프트 자동 생성 실패")
                                    .setMessage(e.getMessage())
                                    .setPositiveButton("확인", null)
                                    .show();
                        }
                    });
                }
            }
        }).start();
    }

    private void openSavePresetDialog() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(20), dp(14), dp(20), dp(8));

        TextView descTv = new TextView(this);
        descTv.setText(t(
                "현재 입력된 " + selectedStickerCount + "개의 출력 글자·포즈·분위기·최종 프롬프트·폰트를 이름으로 저장해 다음에 바로 불러와 재사용할 수 있습니다.",
                "現在入力中の" + selectedStickerCount + "個のセリフ・ポーズ・雰囲気・最終プロンプト・フォントに名前を付けて保存し、次回すぐ呼び出せます。",
                "Save your current " + selectedStickerCount + " captions, poses, vibe, prompt, and font under a custom name to reload anytime."
        ));
        setScaledSp(descTv, 12f);
        descTv.setTextColor(COLOR_TEXT_SUB);
        box.addView(descTv);

        final EditText nameEdit = new EditText(this);
        nameEdit.setText(getSelectedThemeLabel() + " " + selectedStickerCount);
        nameEdit.setHint(t("저장할 세트 이름 (예: 가족 낚시 3종)", "保存するセット名（例：週末キャンプ3種）", "Preset name (e.g. Weekend Camping 3)"));
        nameEdit.setSingleLine(true);
        setScaledSp(nameEdit, 14f);
        nameEdit.setPadding(dp(12), dp(10), dp(12), dp(10));
        nameEdit.setBackground(roundedBox(Color.WHITE, Color.parseColor("#CBD5E1"), 1, 10));
        LinearLayout.LayoutParams neLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        neLp.topMargin = dp(10);
        box.addView(nameEdit, neLp);

        new AlertDialog.Builder(this)
                .setTitle(t("💾 프롬프트 · 글자 세트 저장", "💾 プロンプト・セリフセット保存", "💾 Save Prompt & Caption Preset"))
                .setView(box)
                .setPositiveButton(t("저장", "保存", "Save"), new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        String name = nameEdit.getText().toString().trim();
                        if (name.isEmpty()) name = t("내 스티커 세트", "マイスタンプセット", "My Sticker Preset");
                        try {
                            SharedPreferences prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
                            String existing = prefs.getString(KEY_SAVED_PRESETS_JSON, "[]");
                            JSONArray arr = new JSONArray(existing);

                            JSONObject item = new JSONObject();
                            item.put("name", name);
                            item.put("count", selectedStickerCount);
                            item.put("themeId", selectedThemeId);
                            item.put("moodId", selectedMoodId);
                            item.put("subjectMode", selectedSubjectMode);
                            item.put("langId", selectedLanguageId);
                            item.put("fontId", selectedStickerFontId);
                            item.put("vibeText", aiVibeInput != null ? aiVibeInput.getText().toString().trim() : "");
                            item.put("customMood", customMoodInput != null ? customMoodInput.getText().toString().trim() : "");
                            item.put("masterPrompt", promptEditText != null ? promptEditText.getText().toString() : "");
                            item.put("autoPrompt", autoPromptCheckBox == null || autoPromptCheckBox.isChecked());

                            JSONArray pArr = new JSONArray();
                            JSONArray sArr = new JSONArray();
                            for (int i = 0; i < 15; i++) {
                                pArr.put(phraseInputs[i].getText().toString().trim());
                                sArr.put(sceneInputs[i].getText().toString().trim());
                            }
                            item.put("phrases", pArr);
                            item.put("scenes", sArr);

                            // Put newest preset at the top (overwrite if same name exists)
                            JSONArray updated = new JSONArray();
                            updated.put(item);
                            for (int i = 0; i < arr.length(); i++) {
                                JSONObject old = arr.optJSONObject(i);
                                if (old != null && !name.equals(old.optString("name", ""))) {
                                    updated.put(old);
                                }
                            }
                            prefs.edit().putString(KEY_SAVED_PRESETS_JSON, updated.toString()).apply();
                            saveLastPhrasesAndScenes();
                            Toast.makeText(MainActivity.this,
                                    t("💾 '" + name + "' 세트가 저장되었습니다!",
                                      "💾 「" + name + "」を保存しました！",
                                      "💾 Saved preset '" + name + "'!"),
                                    Toast.LENGTH_LONG).show();
                        } catch (Exception e) {
                            Toast.makeText(MainActivity.this, e.getMessage(), Toast.LENGTH_SHORT).show();
                        }
                    }
                })
                .setNegativeButton(t("취소", "キャンセル", "Cancel"), null)
                .show();
    }

    private void openLoadPresetDialog() {
        try {
            final SharedPreferences prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
            final JSONArray arr = new JSONArray(prefs.getString(KEY_SAVED_PRESETS_JSON, "[]"));
            if (arr.length() == 0) {
                Toast.makeText(this,
                        t("저장된 세트가 없습니다. 먼저 [💾 현재 글자·모습 저장]으로 저장해 주세요!",
                          "保存されたセットがありません。先に[💾 セットを保存]してください！",
                          "No saved presets yet. Tap [💾 Save Preset] first!"),
                        Toast.LENGTH_LONG).show();
                return;
            }

            final String[] labels = new String[arr.length()];
            for (int i = 0; i < arr.length(); i++) {
                JSONObject obj = arr.getJSONObject(i);
                String name = obj.optString("name", "Preset " + (i + 1));
                int cnt = obj.optInt("count", 3);
                JSONArray pArr = obj.optJSONArray("phrases");
                String preview = "";
                if (pArr != null && pArr.length() > 0) {
                    preview = " (" + pArr.optString(0, "")
                            + (pArr.length() > 1 ? ", " + pArr.optString(1, "") : "") + "...)";
                }
                labels[i] = "📌 " + name + " [" + cnt + "]" + preview;
            }

            new AlertDialog.Builder(this)
                    .setTitle(t("📂 저장된 프롬프트 세트 불러오기", "📂 保存済みセットを読み込む", "📂 Load Saved Preset"))
                    .setItems(labels, new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface dialog, final int which) {
                            try {
                                final JSONObject chosen = arr.getJSONObject(which);
                                new AlertDialog.Builder(MainActivity.this)
                                        .setTitle(chosen.optString("name", "Preset"))
                                        .setMessage(t(
                                                "이 세트의 출력 글자와 프롬프트를 불러오시겠습니까?",
                                                "このセットのセリフとプロンプトを読み込みますか？",
                                                "Load this preset's captions and prompts?"
                                        ))
                                        .setPositiveButton(t("불러오기", "読み込む", "Load"), new DialogInterface.OnClickListener() {
                                            @Override
                                            public void onClick(DialogInterface d, int w) {
                                                applySavedPresetObject(chosen);
                                            }
                                        })
                                        .setNeutralButton(t("삭제", "削除", "Delete"), new DialogInterface.OnClickListener() {
                                            @Override
                                            public void onClick(DialogInterface d, int w) {
                                                try {
                                                    JSONArray filtered = new JSONArray();
                                                    for (int k = 0; k < arr.length(); k++) {
                                                        if (k != which) filtered.put(arr.get(k));
                                                    }
                                                    prefs.edit().putString(KEY_SAVED_PRESETS_JSON, filtered.toString()).apply();
                                                    Toast.makeText(MainActivity.this,
                                                            t("삭제되었습니다.", "削除しました。", "Deleted."),
                                                            Toast.LENGTH_SHORT).show();
                                                } catch (Exception ignored) {
                                                }
                                            }
                                        })
                                        .setNegativeButton(t("취소", "キャンセル", "Cancel"), null)
                                        .show();
                            } catch (Exception ignored) {
                            }
                        }
                    })
                    .setNegativeButton(t("닫기", "閉じる", "Close"), null)
                    .show();
        } catch (Exception e) {
            Toast.makeText(this, e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void applySavedPresetObject(JSONObject obj) {
        try {
            selectedStickerCount = Math.max(1, Math.min(15, obj.optInt("count", 3)));
            selectedThemeId = obj.optString("themeId", selectedThemeId);
            selectedMoodId = obj.optString("moodId", selectedMoodId);
            selectedSubjectMode = obj.optString("subjectMode", selectedSubjectMode);
            String presetLang = obj.optString("langId", selectedLanguageId);
            if ("ko".equals(presetLang) || "ja".equals(presetLang) || "en".equals(presetLang)) {
                selectedLanguageId = presetLang;
            }
            String presetFont = obj.optString("fontId", "default");
            selectedStickerFontId = presetFont;
            getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
                    .putString(KEY_STICKER_FONT_PREFIX + selectedLanguageId, selectedStickerFontId)
                    .apply();

            JSONArray pArr = obj.optJSONArray("phrases");
            JSONArray sArr = obj.optJSONArray("scenes");

            isUpdatingPhrasesProgrammatically = true;
            if (pArr != null) {
                for (int i = 0; i < Math.min(15, pArr.length()); i++) {
                    phraseInputs[i].setText(pArr.optString(i, ""));
                }
            }
            if (sArr != null) {
                for (int i = 0; i < Math.min(15, sArr.length()); i++) {
                    sceneInputs[i].setText(sArr.optString(i, ""));
                }
            }
            if (aiVibeInput != null) {
                aiVibeInput.setText(obj.optString("vibeText", ""));
            }
            if (customMoodInput != null) {
                customMoodInput.setText(obj.optString("customMood", ""));
            }
            boolean autoP = obj.optBoolean("autoPrompt", true);
            if (autoPromptCheckBox != null) {
                autoPromptCheckBox.setChecked(autoP);
            }
            String savedPrompt = obj.optString("masterPrompt", "");
            if (promptEditText != null && !savedPrompt.isEmpty()) {
                promptEditText.setText(savedPrompt);
            }
            isUpdatingPhrasesProgrammatically = false;

            refreshMoodSelectionUi();
            refreshThemeTabsUi();
            if (fishingSpeciesContainer != null) {
                fishingSpeciesContainer.setVisibility("fishing".equals(selectedThemeId) ? View.VISIBLE : View.GONE);
            }
            if (gymWorkoutContainer != null) {
                gymWorkoutContainer.setVisibility("gym".equals(selectedThemeId) ? View.VISIBLE : View.GONE);
            }
            refreshLanguageTabsUi();
            refreshStickerFontSpinnerUi();
            refreshStickerCountUi();
            refreshSubjectModeUi();
            rebuildPhrasesGridColumns();
            refreshBottomBarForTab(currentTab);
            if (autoP) {
                refreshPromptIfAuto();
            }
            saveLastPhrasesAndScenes();

            Toast.makeText(this,
                    t("📂 '" + obj.optString("name", "세트") + "' 불러오기 완료!",
                      "📂 「" + obj.optString("name", "セット") + "」を読み込みました！",
                      "📂 Loaded preset '" + obj.optString("name", "Preset") + "'!"),
                    Toast.LENGTH_LONG).show();
        } catch (Exception e) {
            isUpdatingPhrasesProgrammatically = false;
            Toast.makeText(this, e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void saveCurrentSettings() {
        String key = apiKeyInput != null ? apiKeyInput.getText().toString().trim() : "";
        String modelId = getSelectedImageModelId();
        String textModelId = getSelectedTextModelId();
        String senderEmail = settingsSenderEmailInput != null
                ? settingsSenderEmailInput.getText().toString().trim()
                : "";
        String defEmail = settingsDefaultEmailInput != null
                ? settingsDefaultEmailInput.getText().toString().trim()
                : "";

        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        prefs.edit()
                .putString(KEY_GEMINI_API_KEY, key)
                .putString(KEY_PREFERRED_MODEL, modelId)
                .putString(KEY_PREFERRED_TEXT_MODEL, textModelId)
                .putFloat(KEY_FONT_SCALE, currentFontScale)
                .putString(KEY_SENDER_EMAIL, senderEmail)
                .putString(KEY_DEFAULT_EMAIL, defEmail)
                .putString(KEY_DEFAULT_BG, selectedBgMode)
                .putInt(KEY_DEFAULT_SIZE, selectedStickerSize)
                .putBoolean(KEY_DEFAULT_EMOJI_MODE, selectedEmojiMode)
                .apply();
    }

    private void showProgressModal(String title, String desc) {
        if (isFinishing() || isDestroyed()) return;
        try {
            if (progressDialog == null) {
                LinearLayout box = new LinearLayout(this);
                box.setOrientation(LinearLayout.VERTICAL);
                box.setGravity(Gravity.CENTER);
                box.setPadding(dp(24), dp(24), dp(24), dp(24));
                box.setBackground(roundedBox(Color.WHITE, 0, 0, 16));

                ProgressBar pb = new ProgressBar(this);
                box.addView(pb, new LinearLayout.LayoutParams(dp(48), dp(48)));

                progressTitleView = new TextView(this);
                setScaledSp(progressTitleView, 15.5f);
                progressTitleView.setTypeface(Typeface.DEFAULT_BOLD);
                progressTitleView.setTextColor(COLOR_TEXT_MAIN);
                progressTitleView.setGravity(Gravity.CENTER);
                LinearLayout.LayoutParams ptLp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                ptLp.topMargin = dp(12);
                box.addView(progressTitleView, ptLp);

                progressDescView = new TextView(this);
                setScaledSp(progressDescView, 12.5f);
                progressDescView.setTextColor(COLOR_TEXT_SUB);
                progressDescView.setGravity(Gravity.CENTER);
                LinearLayout.LayoutParams pdLp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                pdLp.topMargin = dp(6);
                box.addView(progressDescView, pdLp);

                progressDialog = new AlertDialog.Builder(this)
                        .setView(box)
                        .setCancelable(false)
                        .create();
            }
            progressTitleView.setText(title);
            progressDescView.setText(desc);
            if (!progressDialog.isShowing()) {
                progressDialog.show();
            }
        } catch (Throwable ignored) {
        }
    }

    private void updateProgressModal(final String title, final String desc) {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                showProgressModal(title, desc);
            }
        });
    }

    private void hideProgressModal() {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                try {
                    if (progressDialog != null && progressDialog.isShowing() && !isDestroyed()) {
                        progressDialog.dismiss();
                    }
                } catch (Throwable ignored) {
                }
            }
        });
    }

    private void startOnDeviceGeneration() {
        final String apiKey = apiKeyInput.getText().toString().trim();
        if (apiKey.isEmpty()) {
            Toast.makeText(this,
                    t("먼저 Gemini API 키를 입력해 주세요!", "先にGemini APIキーを設定してください！", "Please set your Gemini API Key first!"),
                    Toast.LENGTH_LONG).show();
            setApiKeyGuideVisible(true);
            return;
        }
        if (selectedPhotoBytes == null || selectedPhotoBytes.length == 0) {
            Toast.makeText(this,
                    t("먼저 1단계(📷 사진)에서 인물 사진을 선택하거나 촬영해 주세요!",
                      "先に1.写真から写真を選択または撮影してください！",
                      "Please pick or take a photo in Step 1 first!"),
                    Toast.LENGTH_LONG).show();
            switchToTab(TAB_PHOTO);
            return;
        }

        saveCurrentSettings();
        final String preferredModel = getSelectedImageModelId();
        final int stickerCount = Math.max(1, Math.min(15, selectedStickerCount));
        final int[] gridDims = OnDeviceStickerEngine.getGridDimensions(stickerCount);
        final String aspectRatio = OnDeviceStickerEngine.getAspectRatioForCount(stickerCount);
        final boolean keepAllPeople = "all".equals(selectedSubjectMode);
        final List<String> allPhrases = getCurrentPhrasesList();
        final List<String> phrases = new ArrayList<>(allPhrases.subList(0, stickerCount));
        final String rawPrompt = promptEditText.getText().toString().trim().isEmpty()
                ? buildStickerPromptLocally()
                : promptEditText.getText().toString().trim();
        final String bgMode = selectedBgMode;
        final boolean emojiMode = selectedEmojiMode;
        final String prompt = (emojiMode && !rawPrompt.contains("STRICTLY NO BODY"))
                ? (rawPrompt + "\n\n[이모지 프레이밍 강제 — STRICTLY NO BODY, FACE + OPTIONAL HANDS ONLY]: 몸통·어깨·상체·팔다리·전신은 절대 그리지 말고, 칸을 가득 채우는 '큰 얼굴'만 그리되 제스처에 꼭 필요할 때만 얼굴 옆에 손만 간결하게 추가해줘.")
                : rawPrompt;
        final int stickerSize = emojiMode ? 128 : selectedStickerSize;
        final String recipientEmail = emailInput.getText().toString().trim();
        final String moodLabel = getLocalizedMoodLabel(getSelectedMoodPreset());
        final String langLabel = getSelectedLanguagePreset().label;
        // Pre-load & cache Typeface on the main UI thread (safe on Android 17 / Galaxy Z Flip6)
        final Typeface preloadedCaptionTf = loadSelectedStickerTypeface();

        bottomNextBtn.setEnabled(false);
        resetActiveRunBilling();
        showProgressModal(
                keepAllPeople
                        ? t("1/4단계: 단체 사진 정규화 중...", "1/4: 集合写真を調整中...", "Step 1/4: Preparing group photo...")
                        : t("1/4단계: 주인공 인물 크롭 중...", "1/4: 人物をクロップ中...", "Step 1/4: Cropping main subject..."),
                keepAllPeople
                        ? t("사진 속 모든 인물이 잘리지 않도록 전체 프레임을 준비하고 있습니다.",
                            "全員が切れないように全体のフレームを調整しています。",
                            "Preparing full frame so everyone stays in the photo.")
                        : t("스마트폰 내부에서 인물 중심 비율로 사진을 크롭하고 있습니다.",
                            "端末内で人物中心の比率に写真をトリミングしています。",
                            "Cropping around the main person on your device."));

        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    Bitmap step1Bmp = OnDeviceStickerEngine.cropPersonCenter(
                            selectedPhotoBytes, 1024, keepAllPeople || hasUserManualCropOrSelection);

                    Bitmap step2Bmp = step1Bmp;

                    updateProgressModal(
                            t("2/3단계: " + stickerCount + "종 이모티콘 생성 중...",
                              "2/3: スタンプ" + stickerCount + "個を生成中...",
                              "Step 2/3: Generating " + stickerCount + " stickers..."),
                            t("선택하신 화풍(" + moodLabel + ")으로 이모티콘을 생성하고 있습니다 (약 20~40초 소요).",
                              "選択したテイスト(" + moodLabel + ")でスタンプを作成しています（約20〜40秒）。",
                              "Generating stickers in " + moodLabel + " style (~20–40s)."));
                    OnDeviceStickerEngine.PairResult sheetPair = OnDeviceStickerEngine.generateStickerSheet(
                            apiKey, step2Bmp, prompt, preferredModel, aspectRatio);

                    updateProgressModal(
                            t("3/3단계: " + stickerCount + "종 자동 슬라이싱 · 폰트 합성 · ZIP 저장 중...",
                              "3/3: " + stickerCount + "個を切り抜き・フォント合成・ZIP保存中...",
                              "Step 3/3: Slicing " + stickerCount + " stickers & rendering font..."),
                            t("스마트폰 내부에서 분할, 배경 처리 및 ZIP 압축을 수행 중입니다.",
                              "端末内で切り抜き・背景処理・ZIP圧縮を行っています。",
                              "Slicing, processing background, and zipping on your device."));
                    final OnDeviceStickerEngine.SliceResult sr = OnDeviceStickerEngine.sliceStickerSheet(
                            sheetPair.bitmap, phrases, bgMode, stickerSize, sheetPair.model,
                            gridDims[0], gridDims[1], stickerCount, preloadedCaptionTf, emojiMode);

                    if (step2Bmp != null && step2Bmp != step1Bmp && !step2Bmp.isRecycled()) {
                        step2Bmp.recycle();
                    }
                    if (step1Bmp != null && !step1Bmp.isRecycled()) {
                        step1Bmp.recycle();
                    }
                    if (lastRawSheetBitmap != null && lastRawSheetBitmap != sheetPair.bitmap && !lastRawSheetBitmap.isRecycled()) {
                        lastRawSheetBitmap.recycle();
                    }
                    lastRawSheetBitmap = sheetPair.bitmap;
                    lastPhrases = phrases;
                    lastStickerCount = stickerCount;
                    lastMoodLabel = moodLabel;
                    lastLanguageLabel = langLabel;
                    lastUsedModel = sheetPair.model;
                    lastSliceResult = sr;
                    finalizeRunBilling();

                    final String zipName = emojiMode
                            ? ("ai_emojis_" + stickerCount + "pack_" + sr.stickerSize + "px_under256kb.zip")
                            : ("ai_stickers_" + stickerCount + "pack_" + sr.bgMode + "_" + sr.stickerSize + "px.zip");
                    try {
                        writeBytesToDownloads(sr.zipBytes, "application/zip", zipName);
                    } catch (Throwable ignored) {
                    }

                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            try {
                                hideProgressModal();
                                bottomNextBtn.setEnabled(true);
                                if (isFinishing() || isDestroyed()) return;
                                renderResultSectionUi(sr, zipName);
                                switchToTab(TAB_RESULT);
                                stageFilesForEmailAndLaunchIntent(sr, recipientEmail);
                            } catch (Throwable uiErr) {
                                if (!isFinishing() && !isDestroyed()) {
                                    Toast.makeText(MainActivity.this, "화면 표시 오류: " + uiErr.getMessage(), Toast.LENGTH_LONG).show();
                                }
                            }
                        }
                    });
                } catch (final Throwable e) {
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            hideProgressModal();
                            bottomNextBtn.setEnabled(true);
                            if (isFinishing() || isDestroyed()) return;
                            try {
                                new AlertDialog.Builder(MainActivity.this)
                                        .setTitle(t("생성 실패", "生成失敗", "Generation Failed"))
                                        .setMessage(e.getClass().getSimpleName() + ": " + e.getMessage())
                                        .setPositiveButton(t("확인", "OK", "OK"), null)
                                        .show();
                            } catch (Throwable ignored) {
                            }
                        }
                    });
                }
            }
        }).start();
    }

    private void reprocessBgOffline(final String newBgMode) {
        if (lastRawSheetBitmap == null) {
            Toast.makeText(this, "먼저 이모티콘을 생성해 주세요.", Toast.LENGTH_SHORT).show();
            return;
        }
        selectedBgMode = newBgMode;
        refreshBgOptionUi();
        final Typeface preloadedCaptionTf = loadSelectedStickerTypeface();
        showProgressModal(
                t("배경/폰트 즉시 변환 중...", "背景・フォントを即座に変換中...", "Applying font/background offline..."),
                t("API 재호출 없이 기기 내부에서 변환하고 있습니다.", "API再呼び出しなしで端末内で変換しています。", "Processing on-device with zero API cost."));

        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    int[] dims = OnDeviceStickerEngine.getGridDimensions(lastStickerCount);
                    final boolean emojiMode = selectedEmojiMode;
                    final int effSize = emojiMode ? 128 : selectedStickerSize;
                    final OnDeviceStickerEngine.SliceResult sr = OnDeviceStickerEngine.sliceStickerSheet(
                            lastRawSheetBitmap, lastPhrases, newBgMode, effSize, lastUsedModel,
                            dims[0], dims[1], lastStickerCount, preloadedCaptionTf, emojiMode);
                    lastSliceResult = sr;
                    final String zipName = emojiMode
                            ? ("ai_emojis_" + lastStickerCount + "pack_" + sr.stickerSize + "px_under256kb.zip")
                            : ("ai_stickers_" + lastStickerCount + "pack_" + sr.bgMode + "_" + sr.stickerSize + "px.zip");
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            try {
                                hideProgressModal();
                                if (!isFinishing() && !isDestroyed()) {
                                    renderResultSectionUi(sr, zipName);
                                }
                            } catch (Throwable ignored) {
                            }
                        }
                    });
                } catch (final Throwable e) {
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            hideProgressModal();
                            if (!isFinishing() && !isDestroyed()) {
                                Toast.makeText(MainActivity.this, "변환 실패: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                            }
                        }
                    });
                }
            }
        }).start();
    }

    private void renderResultSectionUi(final OnDeviceStickerEngine.SliceResult sr, String savedZipName) {
        resultEmptyStateBox.setVisibility(View.GONE);
        resultContentCard.setVisibility(View.VISIBLE);

        int cnt = sr.stickers.size();
        if (resultTitleTv != null) {
            resultTitleTv.setText(t(
                    "✅ 이모티콘 " + cnt + "종 자체 생성 완료",
                    "✅ スタンプ " + cnt + "個の作成完了",
                    "✅ Generated " + cnt + " Stickers"
            ));
        }
        if (inspectOriginalBtn != null) {
            inspectOriginalBtn.setText(t(
                    "🔍 개별 이모티콘 원본 사이즈로 하나씩 확인하기 (1 / " + cnt + ")",
                    "🔍 スタンプを元サイズで1枚ずつ拡大確認 (1 / " + cnt + ")",
                    "🔍 Inspect Each Sticker in Original Size (1 / " + cnt + ")"
            ));
        }
        boolean isTrans = "transparent".equalsIgnoreCase(sr.bgMode);
        String modePrefix = sr.emojiMode ? t("😀 Emoji용 · ≤256KB · ", "😀 絵文字用 · ≤256KB · ", "😀 Emoji-Ready · <256KB · ") : "";
        resultMetaBadge.setText(modePrefix + (isTrans
                ? t("투명 PNG", "透過PNG", "Transparent PNG")
                : t("흰색 배경", "白背景", "White BG")) + " · " + sr.stickerSize + "px");
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        String ym = getCurrentYearMonthKey();
        float lastUsd = prefs.getFloat(KEY_LAST_RUN_USD, 0f);
        float monthUsd = prefs.getFloat("usage_usd_" + ym, 0f);
        String costInfo = String.format(Locale.US,
                "\n💰 이번 생성 요금: 약 $%.4f (약 %,d원) · 이번 달(%s) 누적: 약 $%.4f (약 %,d원)",
                lastUsd, Math.round(lastUsd * KRW_PER_USD), ym, monthUsd, Math.round(monthUsd * KRW_PER_USD));
        resultStatusBanner.setText("✅ Downloads/AIStickers/" + savedZipName + " " + t("저장 완료", "保存完了", "Saved") + " (" + sr.usedModel + ")" + costInfo);

        if (isTrans) {
            sheetPreviewContainer.setBackground(createCheckerboardDrawable());
        } else {
            sheetPreviewContainer.setBackground(roundedBox(Color.WHITE, COLOR_BORDER, 1, 10));
        }
        Bitmap dispBmp = BitmapFactory.decodeByteArray(sr.displaySheetPngBytes, 0, sr.displaySheetPngBytes.length);
        resultSheetImageView.setImageBitmap(dispBmp);

        resultStickersGrid.removeAllViews();
        for (int i = 0; i < sr.stickers.size(); i++) {
            final int stickerIdx = i;
            final OnDeviceStickerEngine.SlicedSticker st = sr.stickers.get(i);
            LinearLayout cell = new LinearLayout(this);
            cell.setOrientation(LinearLayout.VERTICAL);
            cell.setGravity(Gravity.CENTER_HORIZONTAL);
            cell.setPadding(dp(6), dp(6), dp(6), dp(6));
            cell.setBackground(roundedBox(Color.WHITE, COLOR_BORDER, 1, 10));

            FrameLayout imgWrap = new FrameLayout(this);
            if (isTrans) {
                imgWrap.setBackground(createCheckerboardDrawable());
            } else {
                imgWrap.setBackground(roundedBox(Color.WHITE, Color.parseColor("#F1F5F9"), 1, 8));
            }
            ImageView iv = new ImageView(this);
            iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
            // Decode compact thumbnail for 92dp grid cell to stay well below Android 17 MemoryLimiter
            BitmapFactory.Options thumbOpts = new BitmapFactory.Options();
            thumbOpts.inSampleSize = (st.originalWidth > 300 || st.originalHeight > 300) ? 2 : 1;
            Bitmap sBmp = BitmapFactory.decodeByteArray(st.originalPngBytes, 0, st.originalPngBytes.length, thumbOpts);
            if (sBmp != null) {
                iv.setImageBitmap(sBmp);
            }
            imgWrap.addView(iv, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            imgWrap.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    openStickerOriginalViewerDialog(sr, stickerIdx);
                }
            });
            cell.addView(imgWrap, new LinearLayout.LayoutParams(dp(92), dp(92)));

            TextView pTv = new TextView(this);
            pTv.setText(st.phrase);
            setScaledSp(pTv, 11f);
            pTv.setTypeface(Typeface.DEFAULT_BOLD);
            pTv.setTextColor(COLOR_TEXT_MAIN);
            pTv.setSingleLine(true);
            pTv.setGravity(Gravity.CENTER);
            cell.addView(pTv);

            LinearLayout actRow = new LinearLayout(this);
            actRow.setOrientation(LinearLayout.HORIZONTAL);
            actRow.setGravity(Gravity.CENTER);

            TextView saveTv = new TextView(this);
            saveTv.setText("💾저장");
            setScaledSp(saveTv, 10.5f);
            saveTv.setTextColor(Color.parseColor("#2563EB"));
            saveTv.setTypeface(Typeface.DEFAULT_BOLD);
            saveTv.setPadding(dp(4), dp(2), dp(6), dp(2));
            saveTv.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    try {
                        writeBytesToDownloads(st.pngBytes, "image/png", st.filename);
                        Toast.makeText(MainActivity.this, t("저장 완료", "保存完了", "Saved") + ": Downloads/AIStickers/" + st.filename, Toast.LENGTH_SHORT).show();
                    } catch (Exception e) {
                        Toast.makeText(MainActivity.this, "저장 오류: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                }
            });

            TextView shareTv = new TextView(this);
            shareTv.setText("📤공유");
            setScaledSp(shareTv, 10.5f);
            shareTv.setTextColor(COLOR_KAKAO_BROWN);
            shareTv.setTypeface(Typeface.DEFAULT_BOLD);
            shareTv.setPadding(dp(6), dp(2), dp(4), dp(2));
            shareTv.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    shareSingleStickerBytes(st.pngBytes, st.filename, st.phrase);
                }
            });

            actRow.addView(saveTv);
            actRow.addView(shareTv);
            cell.addView(actRow);

            GridLayout.LayoutParams glp = new GridLayout.LayoutParams();
            glp.width = 0;
            glp.columnSpec = GridLayout.spec(i % 3, 1, 1f);
            glp.setMargins(dp(4), dp(4), dp(4), dp(4));
            resultStickersGrid.addView(cell, glp);
        }

        resendEmailInput.setText(emailInput.getText().toString().trim());
        refreshStepTabsUi();
        refreshBottomBarForTab(currentTab);
    }

    private void openStickerOriginalViewerDialog(final OnDeviceStickerEngine.SliceResult sr, int initialIndex) {
        if (sr == null || sr.stickers == null || sr.stickers.isEmpty()) return;
        final int[] curIdx = new int[]{Math.max(0, Math.min(initialIndex, sr.stickers.size() - 1))};
        final boolean isTrans = "transparent".equalsIgnoreCase(sr.bgMode);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(16), dp(14), dp(16), dp(14));
        root.setBackgroundColor(Color.WHITE);

        // Top header row: index & phrase & resolution info
        final TextView titleTv = new TextView(this);
        setScaledSp(titleTv, 15.5f);
        titleTv.setTypeface(Typeface.DEFAULT_BOLD);
        titleTv.setTextColor(COLOR_KAKAO_BROWN);
        titleTv.setGravity(Gravity.CENTER);
        root.addView(titleTv);

        final TextView metaTv = new TextView(this);
        setScaledSp(metaTv, 11.5f);
        metaTv.setTextColor(COLOR_TEXT_SUB);
        metaTv.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams mLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        mLp.topMargin = dp(2);
        mLp.bottomMargin = dp(10);
        root.addView(metaTv, mLp);

        // Large original-size image container (ScrollView + HorizontalScrollView for true original pixel viewing)
        FrameLayout previewBox = new FrameLayout(this);
        previewBox.setPadding(dp(8), dp(8), dp(8), dp(8));
        if (isTrans) {
            previewBox.setBackground(createCheckerboardDrawable());
        } else {
            previewBox.setBackground(roundedBox(Color.WHITE, COLOR_BORDER, 1, 12));
        }
        final ImageView origImageView = new ImageView(this);
        origImageView.setScaleType(ImageView.ScaleType.FIT_CENTER);
        origImageView.setAdjustViewBounds(true);
        previewBox.addView(origImageView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        LinearLayout.LayoutParams pbLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(320));
        pbLp.bottomMargin = dp(12);
        root.addView(previewBox, pbLp);

        // Prev / Counter / Next Row
        LinearLayout navRow = new LinearLayout(this);
        navRow.setOrientation(LinearLayout.HORIZONTAL);
        navRow.setGravity(Gravity.CENTER_VERTICAL);

        final Button prevBtn = new Button(this);
        prevBtn.setText("◀ 이전");
        prevBtn.setAllCaps(false);
        setScaledSp(prevBtn, 13f);
        prevBtn.setTypeface(Typeface.DEFAULT_BOLD);
        prevBtn.setTextColor(COLOR_TEXT_MAIN);
        prevBtn.setBackground(roundedBox(Color.parseColor("#F1F5F9"), COLOR_BORDER, 1, 10));

        final TextView counterTv = new TextView(this);
        setScaledSp(counterTv, 13.5f);
        counterTv.setTypeface(Typeface.DEFAULT_BOLD);
        counterTv.setTextColor(COLOR_KAKAO_BROWN);
        counterTv.setGravity(Gravity.CENTER);

        final Button nextBtn = new Button(this);
        nextBtn.setText("다음 ▶");
        nextBtn.setAllCaps(false);
        setScaledSp(nextBtn, 13f);
        nextBtn.setTypeface(Typeface.DEFAULT_BOLD);
        nextBtn.setTextColor(COLOR_KAKAO_BROWN);
        nextBtn.setBackground(roundedBox(COLOR_KAKAO_YELLOW, COLOR_KAKAO_BROWN, 1, 10));

        navRow.addView(prevBtn, new LinearLayout.LayoutParams(0, dp(44), 1f));
        navRow.addView(counterTv, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.8f));
        navRow.addView(nextBtn, new LinearLayout.LayoutParams(0, dp(44), 1f));
        LinearLayout.LayoutParams nrLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        nrLp.bottomMargin = dp(8);
        root.addView(navRow, nrLp);

        // Save Original / Share Row
        LinearLayout actionRow = new LinearLayout(this);
        actionRow.setOrientation(LinearLayout.HORIZONTAL);

        Button saveOrigBtn = new Button(this);
        saveOrigBtn.setText("💾 원본 사이즈 저장");
        saveOrigBtn.setAllCaps(false);
        setScaledSp(saveOrigBtn, 12.5f);
        saveOrigBtn.setTypeface(Typeface.DEFAULT_BOLD);
        saveOrigBtn.setTextColor(Color.WHITE);
        saveOrigBtn.setBackground(roundedBox(Color.parseColor("#10B981"), 0, 0, 10));
        LinearLayout.LayoutParams soLp = new LinearLayout.LayoutParams(0, dp(42), 1f);
        soLp.rightMargin = dp(6);
        actionRow.addView(saveOrigBtn, soLp);

        Button shareOrigBtn = new Button(this);
        shareOrigBtn.setText("📤 이 스티커 공유");
        shareOrigBtn.setAllCaps(false);
        setScaledSp(shareOrigBtn, 12.5f);
        shareOrigBtn.setTypeface(Typeface.DEFAULT_BOLD);
        shareOrigBtn.setTextColor(COLOR_KAKAO_YELLOW);
        shareOrigBtn.setBackground(roundedBox(COLOR_KAKAO_BROWN, 0, 0, 10));
        actionRow.addView(shareOrigBtn, new LinearLayout.LayoutParams(0, dp(42), 1f));
        root.addView(actionRow);

        final Runnable refreshViewer = new Runnable() {
            @Override
            public void run() {
                OnDeviceStickerEngine.SlicedSticker st = sr.stickers.get(curIdx[0]);
                titleTv.setText("#" + st.index + "  " + st.phrase);
                metaTv.setText("원본 해상도: " + st.originalWidth + "×" + st.originalHeight + " px  ·  출력 설정: " + sr.stickerSize + "×" + sr.stickerSize + " px (" + st.sizeKb + " KB)" + (sr.emojiMode ? " · 😀 Emoji 규격(≤256KB)" : ""));
                counterTv.setText((curIdx[0] + 1) + " / " + sr.stickers.size());
                Bitmap origBmp = BitmapFactory.decodeByteArray(st.originalPngBytes, 0, st.originalPngBytes.length);
                origImageView.setImageBitmap(origBmp);
                prevBtn.setEnabled(curIdx[0] > 0);
                prevBtn.setAlpha(curIdx[0] > 0 ? 1.0f : 0.4f);
                nextBtn.setEnabled(curIdx[0] < sr.stickers.size() - 1);
                nextBtn.setAlpha(curIdx[0] < sr.stickers.size() - 1 ? 1.0f : 0.4f);
            }
        };

        prevBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (curIdx[0] > 0) {
                    curIdx[0]--;
                    refreshViewer.run();
                }
            }
        });
        nextBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (curIdx[0] < sr.stickers.size() - 1) {
                    curIdx[0]++;
                    refreshViewer.run();
                }
            }
        });
        saveOrigBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                OnDeviceStickerEngine.SlicedSticker st = sr.stickers.get(curIdx[0]);
                try {
                    String origName = "original_" + st.filename;
                    writeBytesToDownloads(st.originalPngBytes, "image/png", origName);
                    Toast.makeText(MainActivity.this, "💾 " + t("원본 저장 완료", "元サイズ保存完了", "Original saved") + ": Downloads/AIStickers/" + origName, Toast.LENGTH_LONG).show();
                } catch (Exception e) {
                    Toast.makeText(MainActivity.this, "저장 오류: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                }
            }
        });
        shareOrigBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                OnDeviceStickerEngine.SlicedSticker st = sr.stickers.get(curIdx[0]);
                shareSingleStickerBytes(st.originalPngBytes, "original_" + st.filename, st.phrase);
            }
        });

        refreshViewer.run();

        new AlertDialog.Builder(this)
                .setView(root)
                .setPositiveButton("닫기", null)
                .show();
    }

    private void openOriginalSheetViewerDialog(final OnDeviceStickerEngine.SliceResult sr) {
        if (sr == null || sr.rawSheetPngBytes == null) return;
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(12), dp(12), dp(12), dp(12));
        box.setBackgroundColor(Color.WHITE);

        Bitmap rawBmp = BitmapFactory.decodeByteArray(sr.rawSheetPngBytes, 0, sr.rawSheetPngBytes.length);
        TextView infoTv = new TextView(this);
        infoTv.setText("전체 3×5 원본 시트 (" + rawBmp.getWidth() + "×" + rawBmp.getHeight() + " px)");
        setScaledSp(infoTv, 13f);
        infoTv.setTypeface(Typeface.DEFAULT_BOLD);
        infoTv.setTextColor(COLOR_KAKAO_BROWN);
        infoTv.setGravity(Gravity.CENTER);
        box.addView(infoTv);

        ImageView iv = new ImageView(this);
        iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
        iv.setAdjustViewBounds(true);
        iv.setImageBitmap(rawBmp);
        LinearLayout.LayoutParams ivLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(420));
        ivLp.topMargin = dp(8);
        box.addView(iv, ivLp);

        new AlertDialog.Builder(this)
                .setView(box)
                .setPositiveButton("닫기", null)
                .show();
    }

    private void shareSingleStickerBytes(byte[] pngBytes, String filename, String phrase) {
        try {
            File sharedDir = new File(getCacheDir(), "shared_files");
            if (!sharedDir.exists()) sharedDir.mkdirs();
            File outFile = new File(sharedDir, filename.replaceAll("[/\\\\]", "_"));
            FileOutputStream fos = new FileOutputStream(outFile);
            fos.write(pngBytes);
            fos.close();

            Uri contentUri = StickerFileProvider.getUriForFile(outFile);
            Intent shareIntent = new Intent(Intent.ACTION_SEND);
            shareIntent.setType("image/png");
            shareIntent.putExtra(Intent.EXTRA_STREAM, contentUri);
            shareIntent.putExtra(Intent.EXTRA_TEXT, phrase);
            shareIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(shareIntent, "이모티콘 공유하기"));
        } catch (Exception e) {
            Toast.makeText(this, "공유 오류: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void requestInitialPermissionsIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            List<String> needed = new ArrayList<>();
            if (checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
                needed.add(Manifest.permission.CAMERA);
            }
            if (Build.VERSION.SDK_INT <= 28) {
                if (checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
                    needed.add(Manifest.permission.WRITE_EXTERNAL_STORAGE);
                }
            }
            if (!needed.isEmpty()) {
                requestPermissions(needed.toArray(new String[0]), REQ_PERMISSIONS);
            }
        }
    }

    private Intent createCameraCaptureIntent() {
        try {
            File sharedDir = new File(getCacheDir(), "shared_files");
            if (!sharedDir.exists()) sharedDir.mkdirs();
            cameraPhotoFile = new File(sharedDir, "capture_" + System.currentTimeMillis() + ".jpg");
            cameraPhotoUri = StickerFileProvider.getUriForFile(cameraPhotoFile);

            Intent captureIntent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
            captureIntent.putExtra(MediaStore.EXTRA_OUTPUT, cameraPhotoUri);
            captureIntent.addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION | Intent.FLAG_GRANT_READ_URI_PERMISSION);
            return captureIntent;
        } catch (Exception e) {
            cameraPhotoUri = null;
            cameraPhotoFile = null;
            return null;
        }
    }

    private void launchNativeCameraCapture() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            if (checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
                pendingNativeCameraLaunch = true;
                requestPermissions(new String[]{Manifest.permission.CAMERA}, REQ_PERMISSIONS);
                return;
            }
        }
        Intent captureIntent = createCameraCaptureIntent();
        if (captureIntent != null) {
            try {
                startActivityForResult(captureIntent, REQ_NATIVE_CAMERA);
            } catch (Exception e) {
                Toast.makeText(this, "카메라 실행 실패: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void launchNativeGalleryPicker() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                // Official Android Photo Picker (API 33+): requires zero READ_MEDIA_IMAGES permission
                Intent pickIntent = new Intent(MediaStore.ACTION_PICK_IMAGES);
                pickIntent.setType("image/*");
                startActivityForResult(pickIntent, REQ_NATIVE_GALLERY);
                return;
            }
        } catch (Exception ignored) {
            // Fall through to standard system document/content picker
        }
        try {
            Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("image/*");
            startActivityForResult(
                    Intent.createChooser(intent, t("사진 앨범에서 선택", "写真を選択", "Select a photo")),
                    REQ_NATIVE_GALLERY);
        } catch (Exception e) {
            Toast.makeText(this,
                    t("갤러리 열기 실패: ", "ギャラリーを開けません: ", "Failed to open gallery: ") + e.getMessage(),
                    Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_PERMISSIONS && pendingNativeCameraLaunch) {
            pendingNativeCameraLaunch = false;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M
                    && checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                launchNativeCameraCapture();
            }
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_NATIVE_CAMERA && resultCode == Activity.RESULT_OK) {
            Uri targetUri = null;
            if (cameraPhotoFile != null && cameraPhotoFile.exists() && cameraPhotoFile.length() > 0) {
                targetUri = Uri.fromFile(cameraPhotoFile);
            } else if (data != null && data.getData() != null) {
                targetUri = data.getData();
            }
            if (targetUri != null) {
                loadSelectedPhotoUri(targetUri);
            }
        } else if (requestCode == REQ_NATIVE_GALLERY && resultCode == Activity.RESULT_OK && data != null && data.getData() != null) {
            loadSelectedPhotoUri(data.getData());
        } else if (requestCode == REQ_PICK_ACCOUNT && resultCode == Activity.RESULT_OK && data != null) {
            String acctName = data.getStringExtra(AccountManager.KEY_ACCOUNT_NAME);
            if (acctName != null && !acctName.trim().isEmpty()) {
                if (settingsSenderEmailInput != null) {
                    settingsSenderEmailInput.setText(acctName.trim());
                }
                saveCurrentSettings();
                Toast.makeText(this, "📤 발신 메일 계정 설정됨: " + acctName.trim(), Toast.LENGTH_LONG).show();
            }
        }
    }

    private void loadSelectedPhotoUri(final Uri uri) {
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    // Low-memory two-pass decode (inJustDecodeBounds + inSampleSize) to prevent OOM on 50MP / Fold / low-RAM phones
                    BitmapFactory.Options bounds = new BitmapFactory.Options();
                    bounds.inJustDecodeBounds = true;
                    InputStream isBounds = getContentResolver().openInputStream(uri);
                    if (isBounds == null) return;
                    BitmapFactory.decodeStream(isBounds, null, bounds);
                    isBounds.close();

                    int maxDim = 1024;
                    int sampleSize = 1;
                    int rawMax = Math.max(bounds.outWidth, bounds.outHeight);
                    while (rawMax / (sampleSize * 2) >= maxDim) {
                        sampleSize *= 2;
                    }

                    BitmapFactory.Options decodeOpts = new BitmapFactory.Options();
                    decodeOpts.inSampleSize = sampleSize;
                    decodeOpts.inPreferredConfig = Bitmap.Config.ARGB_8888;
                    InputStream is = getContentResolver().openInputStream(uri);
                    if (is == null) return;
                    Bitmap bmp = BitmapFactory.decodeStream(is, null, decodeOpts);
                    is.close();
                    if (bmp == null) return;

                    int w = bmp.getWidth();
                    int h = bmp.getHeight();
                    if (Math.max(w, h) > maxDim) {
                        float scale = (float) maxDim / Math.max(w, h);
                        w = Math.round(w * scale);
                        h = Math.round(h * scale);
                        Bitmap scaled = Bitmap.createScaledBitmap(bmp, w, h, true);
                        if (scaled != bmp) {
                            bmp.recycle();
                            bmp = scaled;
                        }
                    }
                    ByteArrayOutputStream bos = new ByteArrayOutputStream();
                    bmp.compress(Bitmap.CompressFormat.JPEG, 92, bos);
                    byte[] bytes = bos.toByteArray();
                    originalSelectedPhotoBytes = bytes;
                    selectedPhotoBytes = bytes;
                    hasUserManualCropOrSelection = false;
                    isPhotoAlreadyWhiteIsolated = false;

                    final Bitmap finalBmp = bmp;
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            photoPlaceholderText.setVisibility(View.GONE);
                            photoPreviewImage.setVisibility(View.VISIBLE);
                            photoPreviewImage.setImageBitmap(finalBmp);
                            photoReadyBadge.setVisibility(View.VISIBLE);
                            if (photoEditToolsRow != null) {
                                photoEditToolsRow.setVisibility(View.VISIBLE);
                            }
                            refreshStepTabsUi();
                            Toast.makeText(MainActivity.this,
                                    t("✅ 사진 준비 완료! 필요 시 [✂️ 사진 자르기] 또는 [🎯 인물 선택] 후 다음 단계로 이동하세요.",
                                      "✅ 写真準備完了！必要に応じて[✂️ トリミング]や[🎯 人物を選択]してから次へ進んでください。",
                                      "✅ Photo ready! Use [✂️ Crop] or [🎯 Pick Person] if needed, then tap Next."),
                                    Toast.LENGTH_LONG).show();
                        }
                    });
                } catch (final Exception e) {
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            Toast.makeText(MainActivity.this,
                                    t("사진 로드 실패: ", "写真の読み込み失敗: ", "Failed to load photo: ") + e.getMessage(),
                                    Toast.LENGTH_SHORT).show();
                        }
                    });
                }
            }
        }).start();
    }

    private void applyEditedPhotoBitmap(Bitmap editedBmp, boolean alreadyWhiteIsolated, String toastMsg) {
        if (editedBmp == null) return;
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        editedBmp.compress(Bitmap.CompressFormat.JPEG, 94, bos);
        selectedPhotoBytes = bos.toByteArray();
        hasUserManualCropOrSelection = true;
        isPhotoAlreadyWhiteIsolated = alreadyWhiteIsolated;
        photoPreviewImage.setImageBitmap(editedBmp);
        photoPlaceholderText.setVisibility(View.GONE);
        photoPreviewImage.setVisibility(View.VISIBLE);
        photoReadyBadge.setVisibility(View.VISIBLE);
        if (photoEditToolsRow != null) photoEditToolsRow.setVisibility(View.VISIBLE);
        refreshStepTabsUi();
        if (toastMsg != null && !toastMsg.isEmpty()) {
            Toast.makeText(this, toastMsg, Toast.LENGTH_SHORT).show();
        }
    }

    private void resetPhotoToOriginal() {
        if (originalSelectedPhotoBytes == null || originalSelectedPhotoBytes.length == 0) return;
        Bitmap orig = BitmapFactory.decodeByteArray(originalSelectedPhotoBytes, 0, originalSelectedPhotoBytes.length);
        if (orig == null) return;
        selectedPhotoBytes = originalSelectedPhotoBytes;
        hasUserManualCropOrSelection = false;
        isPhotoAlreadyWhiteIsolated = false;
        photoPreviewImage.setImageBitmap(orig);
        Toast.makeText(this,
                t("🔄 원본 사진으로 복원되었습니다.", "🔄 元の写真に戻しました。", "🔄 Restored original photo."),
                Toast.LENGTH_SHORT).show();
    }

    private void openPhotoCropDialog() {
        byte[] srcBytes = (originalSelectedPhotoBytes != null && originalSelectedPhotoBytes.length > 0)
                ? originalSelectedPhotoBytes
                : selectedPhotoBytes;
        if (srcBytes == null || srcBytes.length == 0) {
            Toast.makeText(this,
                    t("먼저 사진을 선택해 주세요.", "先に写真を選択してください。", "Please select a photo first."),
                    Toast.LENGTH_SHORT).show();
            return;
        }
        final Bitmap srcBmp = BitmapFactory.decodeByteArray(srcBytes, 0, srcBytes.length);
        if (srcBmp == null) return;

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(12), dp(10), dp(12), dp(10));

        TextView hintTv = new TextView(this);
        hintTv.setText(t(
                "파란 모서리를 드래그해 크기를 조절하거나, 사각형 안을 드래그해 원하는 인물 위치로 옮기세요.",
                "青い角をドラッグしてサイズ調整、枠内をドラッグして対象の人物に合わせてください。",
                "Drag blue corners to resize, or drag inside the box to frame the person you want."
        ));
        setScaledSp(hintTv, 11.5f);
        hintTv.setTextColor(COLOR_TEXT_SUB);
        root.addView(hintTv);

        final PhotoCropView cropView = new PhotoCropView(this);
        cropView.setBitmap(srcBmp);
        LinearLayout.LayoutParams cvLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(340));
        cvLp.topMargin = dp(8);
        cvLp.bottomMargin = dp(8);
        root.addView(cropView, cvLp);

        LinearLayout ratioRow = new LinearLayout(this);
        ratioRow.setOrientation(LinearLayout.HORIZONTAL);
        String[] rLabels = new String[]{
                t("자유 비율", "フリー", "Free"),
                t("1:1 정사각", "1:1 正方形", "1:1 Square"),
                t("3:4 인물", "3:4 人物", "3:4 Portrait")
        };
        final float[] rVals = new float[]{0f, 1.0f, 0.75f};
        for (int i = 0; i < rLabels.length; i++) {
            final float rv = rVals[i];
            Button rb = new Button(this);
            rb.setText(rLabels[i]);
            rb.setAllCaps(false);
            setScaledSp(rb, 11.5f);
            rb.setTypeface(Typeface.DEFAULT_BOLD);
            rb.setTextColor(Color.parseColor("#1E3A8A"));
            rb.setBackground(roundedBox(Color.parseColor("#EFF6FF"), Color.parseColor("#93C5FD"), 1, 8));
            rb.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    cropView.setAspectRatio(rv);
                }
            });
            LinearLayout.LayoutParams rLp = new LinearLayout.LayoutParams(0, dp(38), 1f);
            if (i < rLabels.length - 1) rLp.rightMargin = dp(6);
            ratioRow.addView(rb, rLp);
        }
        root.addView(ratioRow);

        AlertDialog dlg = new AlertDialog.Builder(this)
                .setTitle(t("✂️ 사진 자르기 / 인물 영역 선택", "✂️ 写真トリミング・人物エリア選択", "✂️ Crop Photo / Frame Person"))
                .setView(root)
                .setPositiveButton(t("✅ 이 영역 적용", "✅ この範囲を適用", "✅ Apply Crop"), new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        Bitmap cropped = cropView.getCroppedBitmap();
                        applyEditedPhotoBitmap(cropped, false,
                                t("✂️ 선택한 영역으로 크롭되었습니다!", "✂️ 選択範囲でトリミングしました！", "✂️ Photo cropped!"));
                    }
                })
                .setNeutralButton(t("🔄 전체 초기화", "🔄 リセット", "🔄 Reset"), new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        resetPhotoToOriginal();
                    }
                })
                .setNegativeButton(t("취소", "キャンセル", "Cancel"), null)
                .create();
        dlg.show();
    }

    private void openPersonPickerDialog() {
        byte[] srcBytes = (originalSelectedPhotoBytes != null && originalSelectedPhotoBytes.length > 0)
                ? originalSelectedPhotoBytes
                : selectedPhotoBytes;
        if (srcBytes == null || srcBytes.length == 0) {
            Toast.makeText(this,
                    t("먼저 사진을 선택해 주세요.", "先に写真を選択してください。", "Please select a photo first."),
                    Toast.LENGTH_SHORT).show();
            return;
        }
        final Bitmap srcBmp = BitmapFactory.decodeByteArray(srcBytes, 0, srcBytes.length);
        if (srcBmp == null) return;

        showProgressModal(
                t("🎯 사진 속 인물 자동 감지 중...", "🎯 写真内の人物を自動検出中...", "🎯 Detecting People in Photo..."),
                t("온디바이스 ML Kit로 사진 속 인물을 찾고 있습니다 (무료).",
                  "オンデバイスML Kitで人物を検出しています（無料）。",
                  "Detecting subjects on-device with ML Kit (free)."));

        new Thread(new Runnable() {
            @Override
            public void run() {
                final List<OnDeviceStickerEngine.DetectedSubject> detected =
                        OnDeviceStickerEngine.detectSubjectsOnDevice(srcBmp);
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        hideProgressModal();
                        if (detected.isEmpty()) {
                            new AlertDialog.Builder(MainActivity.this)
                                    .setTitle(t("인물 자동 감지 안내", "人物自動検出のご案内", "Subject Detection"))
                                    .setMessage(t(
                                            "사진에서 개별 인물을 분리하지 못했습니다.\n[✂️ 사진 자르기]로 원하는 인물을 직접 선택해 주세요!",
                                            "個別の人物を自動分離できませんでした。\n[✂️ トリミング]で対象の人物を手動で囲んでください！",
                                            "Could not separate individual subjects automatically.\nPlease use [✂️ Crop Photo] to frame the person manually!"
                                    ))
                                    .setPositiveButton(t("✂️ 사진 자르기 열기", "✂️ トリミングを開く", "✂️ Open Crop"), new DialogInterface.OnClickListener() {
                                        @Override
                                        public void onClick(DialogInterface d, int w) {
                                            openPhotoCropDialog();
                                        }
                                    })
                                    .setNegativeButton(t("닫기", "閉じる", "Close"), null)
                                    .show();
                            return;
                        }
                        showPersonSelectionGridDialog(srcBmp, detected);
                    }
                });
            }
        }).start();
    }

    private void showPersonSelectionGridDialog(
            final Bitmap srcBmp,
            final List<OnDeviceStickerEngine.DetectedSubject> detected) {
        final boolean[] checked = new boolean[detected.size()];
        checked[0] = true; // Pre-select first subject

        ScrollView sv = new ScrollView(this);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(14), dp(10), dp(14), dp(10));

        TextView descTv = new TextView(this);
        descTv.setText(t(
                "총 " + detected.size() + "개의 인물/피사체가 감지되었습니다.\n스티커로 만들 인물을 탭해서 선택하세요 (1명 또는 여러 명 선택 가능).",
                "合計" + detected.size() + "件の人物・被写体を検出しました。\nスタンプにしたい人物をタップして選択してください（複数選択可）。",
                "Detected " + detected.size() + " subject(s).\nTap to select 1 or more people to turn into stickers."
        ));
        setScaledSp(descTv, 12f);
        descTv.setTextColor(COLOR_TEXT_SUB);
        box.addView(descTv);

        GridLayout grid = new GridLayout(this);
        grid.setColumnCount(2);
        final List<LinearLayout> cards = new ArrayList<>();
        final List<TextView> badges = new ArrayList<>();

        for (int i = 0; i < detected.size(); i++) {
            final int idx = i;
            final OnDeviceStickerEngine.DetectedSubject ds = detected.get(i);
            final LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setGravity(Gravity.CENTER_HORIZONTAL);
            card.setPadding(dp(8), dp(8), dp(8), dp(8));

            ImageView iv = new ImageView(this);
            iv.setImageBitmap(ds.whiteThumbBitmap);
            iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
            card.addView(iv, new LinearLayout.LayoutParams(dp(120), dp(120)));

            final TextView lbl = new TextView(this);
            setScaledSp(lbl, 12f);
            lbl.setTypeface(Typeface.DEFAULT_BOLD);
            lbl.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams lLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lLp.topMargin = dp(6);
            card.addView(lbl, lLp);

            cards.add(card);
            badges.add(lbl);

            card.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    checked[idx] = !checked[idx];
                    updatePersonPickerCardUi(cards, badges, checked);
                }
            });

            GridLayout.LayoutParams glp = new GridLayout.LayoutParams();
            glp.width = 0;
            glp.columnSpec = GridLayout.spec(i % 2, 1, 1f);
            glp.setMargins(dp(5), dp(6), dp(5), dp(6));
            grid.addView(card, glp);
        }
        updatePersonPickerCardUi(cards, badges, checked);
        box.addView(grid, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        sv.addView(box);

        new AlertDialog.Builder(this)
                .setTitle(t("🎯 스티커로 만들 인물 선택", "🎯 スタンプにする人物を選択", "🎯 Pick Person(s) for Stickers"))
                .setView(sv)
                .setPositiveButton(t("✅ 선택한 인물 적용", "✅ 選択した人物を適用", "✅ Use Selected"), new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        List<OnDeviceStickerEngine.DetectedSubject> chosen = new ArrayList<>();
                        for (int i = 0; i < detected.size(); i++) {
                            if (checked[i]) chosen.add(detected.get(i));
                        }
                        if (chosen.isEmpty()) {
                            Toast.makeText(MainActivity.this,
                                    t("최소 1명 이상 선택해 주세요!", "1人以上選択してください！", "Please select at least 1 person!"),
                                    Toast.LENGTH_SHORT).show();
                            return;
                        }
                        Bitmap composed = OnDeviceStickerEngine.composeSelectedSubjectsOnWhite(srcBmp, chosen);
                        selectedSubjectMode = chosen.size() > 1 ? "all" : "single";
                        refreshSubjectModeUi();
                        refreshPromptIfAuto();
                        applyEditedPhotoBitmap(composed, chosen.size() > 1,
                                t("🎯 선택한 " + chosen.size() + "명의 얼굴이 적용되었습니다!",
                                  "🎯 選択した" + chosen.size() + "人の顔を適用しました！",
                                  "🎯 Applied " + chosen.size() + " selected face(s)!"));
                    }
                })
                .setNeutralButton(t("✂️ 직접 자르기", "✂️ 手動トリミング", "✂️ Manual Crop"), new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        openPhotoCropDialog();
                    }
                })
                .setNegativeButton(t("취소", "キャンセル", "Cancel"), null)
                .show();
    }

    private void updatePersonPickerCardUi(List<LinearLayout> cards, List<TextView> badges, boolean[] checked) {
        for (int i = 0; i < cards.size(); i++) {
            boolean sel = checked[i];
            cards.get(i).setBackground(roundedBox(
                    sel ? Color.parseColor("#EFF6FF") : Color.WHITE,
                    sel ? Color.parseColor("#2563EB") : COLOR_BORDER,
                    sel ? 2 : 1, 12));
            badges.get(i).setTextColor(sel ? Color.parseColor("#1D4ED8") : COLOR_TEXT_SUB);
            badges.get(i).setText((sel ? "✅ " : "⬜ ") + t("얼굴 #" + (i + 1), "顔 #" + (i + 1), "Face #" + (i + 1)));
        }
    }

    private void writeBytesToDownloads(byte[] bytes, String mimeType, String fileName) throws Exception {
        String safeName = (fileName == null || fileName.isEmpty())
                ? ("sticker_" + System.currentTimeMillis() + ".png")
                : fileName.replaceAll("[/\\\\]", "_");

        if (Build.VERSION.SDK_INT >= 29) {
            ContentResolver resolver = getContentResolver();
            ContentValues values = new ContentValues();
            values.put(MediaStore.MediaColumns.DISPLAY_NAME, safeName);
            values.put(MediaStore.MediaColumns.MIME_TYPE, mimeType != null ? mimeType : "application/octet-stream");
            values.put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/AIStickers");
            Uri uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);
            if (uri != null) {
                OutputStream os = resolver.openOutputStream(uri);
                if (os != null) {
                    os.write(bytes);
                    os.flush();
                    os.close();
                }
            }
        } else {
            File dlDir = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "AIStickers");
            if (!dlDir.exists()) dlDir.mkdirs();
            File outFile = new File(dlDir, safeName);
            FileOutputStream fos = new FileOutputStream(outFile);
            fos.write(bytes);
            fos.flush();
            fos.close();
        }
    }

    private void stageFilesForEmailAndLaunchIntent(
            final OnDeviceStickerEngine.SliceResult sr,
            final String recipientEmail) {
        try {
            File sharedDir = new File(getCacheDir(), "shared_files");
            if (!sharedDir.exists()) sharedDir.mkdirs();

            ArrayList<Uri> uris = new ArrayList<>();

            File sheetFile = new File(sharedDir, "step3_sticker_sheet.png");
            FileOutputStream fosSheet = new FileOutputStream(sheetFile);
            fosSheet.write(sr.displaySheetPngBytes);
            fosSheet.close();
            uris.add(StickerFileProvider.getUriForFile(sheetFile));

            File zipFile = new File(sharedDir, "ai_stickers_pack.zip");
            FileOutputStream fosZip = new FileOutputStream(zipFile);
            fosZip.write(sr.zipBytes);
            fosZip.close();
            uris.add(StickerFileProvider.getUriForFile(zipFile));

            for (OnDeviceStickerEngine.SlicedSticker st : sr.stickers) {
                File stFile = new File(sharedDir, st.filename);
                FileOutputStream fosSt = new FileOutputStream(stFile);
                fosSt.write(st.pngBytes);
                fosSt.close();
                uris.add(StickerFileProvider.getUriForFile(stFile));
            }

            String bgLabel = "transparent".equalsIgnoreCase(sr.bgMode)
                    ? "투명 배경 (Transparent PNG)"
                    : "순수 흰색 배경 (#FFFFFF)";
            String senderEmail = settingsSenderEmailInput != null
                    ? settingsSenderEmailInput.getText().toString().trim()
                    : "";
            String senderLine = !senderEmail.isEmpty() ? ("• 발신 이메일: " + senderEmail + "\n") : "";
            int stCount = sr.stickers.size();
            String subject = "[" + t("AI 이모티콘 스튜디오", "AI スタンプスタジオ", "AI Sticker Studio") + "] "
                    + lastMoodLabel + " · " + lastLanguageLabel
                    + " (" + stCount + ", " + sr.stickerSize + "x" + sr.stickerSize + ")";
            String body = t(
                    "안녕하세요,\n\n안드로이드 AI 이모티콘 스튜디오 앱에서 생성한 메신저 이모티콘 " + stCount + "종 세트입니다.\n\n",
                    "こんにちは。\n\nAndroid「AI スタンプスタジオ」アプリで作成したスタンプ" + stCount + "個セットです。\n\n",
                    "Hello,\n\nHere is your " + stCount + "-sticker pack created with AI Sticker Studio.\n\n"
            )
                    + senderLine
                    + "• " + t("분위기", "テイスト", "Style") + ": " + lastMoodLabel + "\n"
                    + "• " + t("언어", "言語", "Language") + ": " + lastLanguageLabel + "\n"
                    + "• " + t("배경 모드", "背景", "Background") + ": " + bgLabel + "\n"
                    + "• " + t("크기", "サイズ", "Size") + ": " + sr.stickerSize + "x" + sr.stickerSize + " px\n"
                    + "• " + t("첨부 파일", "添付ファイル", "Attachments") + ": " + (stCount + 2) + " files\n";

            Intent sendIntent = new Intent(Intent.ACTION_SEND_MULTIPLE);
            sendIntent.setType("*/*");
            if (recipientEmail != null && !recipientEmail.trim().isEmpty()) {
                sendIntent.putExtra(Intent.EXTRA_EMAIL, new String[]{recipientEmail.trim()});
            }
            sendIntent.putExtra(Intent.EXTRA_SUBJECT, subject);
            sendIntent.putExtra(Intent.EXTRA_TEXT, body);
            sendIntent.putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris);

            if (!uris.isEmpty()) {
                ClipData clip = ClipData.newUri(getContentResolver(), "stickers", uris.get(0));
                for (int i = 1; i < uris.size(); i++) {
                    clip.addItem(new ClipData.Item(uris.get(i)));
                }
                sendIntent.setClipData(clip);
            }
            sendIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);

            Intent chooser = Intent.createChooser(sendIntent, "완성된 이모티콘 15종 공유 / 이메일 보내기");
            chooser.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(chooser);
        } catch (Exception e) {
            Toast.makeText(this, "공유 화면 열기 실패: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private abstract static class SimpleWatcher implements TextWatcher {
        public abstract void onChanged();

        @Override
        public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

        @Override
        public void onTextChanged(CharSequence s, int start, int before, int count) {}

        @Override
        public void afterTextChanged(Editable s) {
            onChanged();
        }
    }
}
