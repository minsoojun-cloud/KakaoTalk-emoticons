package com.minsoojun.kakaostickerstudio;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.util.Base64;

import com.google.android.gms.tasks.Tasks;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.face.Face;
import com.google.mlkit.vision.face.FaceDetection;
import com.google.mlkit.vision.face.FaceDetector;
import com.google.mlkit.vision.face.FaceDetectorOptions;
import com.google.mlkit.vision.segmentation.subject.Subject;
import com.google.mlkit.vision.segmentation.subject.SubjectSegmentation;
import com.google.mlkit.vision.segmentation.subject.SubjectSegmentationResult;
import com.google.mlkit.vision.segmentation.subject.SubjectSegmenter;
import com.google.mlkit.vision.segmentation.subject.SubjectSegmenterOptions;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * 100% On-Device 2D SD Emoticon Generation, Slicing, and Alpha Matting Engine.
 * Runs entirely inside the Android app without any Cloud Run dependency.
 * Communicates directly with Google Gemini API (generativelanguage.googleapis.com) using the user's API Key.
 */
public class OnDeviceStickerEngine {

    private static final String GEMINI_API_BASE = "https://generativelanguage.googleapis.com/v1beta/models";

    public static final String[] IMAGE_MODELS_PRIORITY = new String[]{
            "gemini-nano-banana-3",
            "gemini-3-pro-image-preview",
            "gemini-3.1-flash-image-preview",
            "gemini-2.5-flash-image",
            "gemini-2.0-flash-exp-image-generation"
    };

    public static final String[] WHITE_BG_MODELS = new String[]{
            "gemini-nano-banana-3",
            "gemini-2.5-flash-image",
            "gemini-3.1-flash-image-preview",
            "gemini-2.0-flash-exp-image-generation",
            "gemini-3-pro-image-preview"
    };

    public static final String[] TEXT_MODELS_PRIORITY = new String[]{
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

    public interface UsageListener {
        void onApiUsage(String model, int inputTokens, int outputTokens, int thinkingTokens, boolean isImageOutput, double costUsd);
    }

    private static volatile UsageListener usageListener = null;

    public static void setUsageListener(UsageListener listener) {
        usageListener = listener;
    }

    public static double calculateCostUsd(String model, int inputTokens, int outputTokens, int thinkingTokens, boolean isImageOutput) {
        String m = model != null ? model.toLowerCase() : "";
        double inRate;
        double outRate;
        double thinkRate;
        double imgOutRate;

        if (m.contains("nano-banana-3") || m.contains("3-pro-image")) {
            inRate = 2.00;
            thinkRate = 12.00;
            outRate = 12.00;
            imgOutRate = 120.00;
        } else if (m.contains("3.1-flash-image")) {
            inRate = 0.50;
            thinkRate = 3.00;
            outRate = 3.00;
            imgOutRate = 60.00;
        } else if (m.contains("image")) {
            inRate = 0.30;
            thinkRate = 2.50;
            outRate = 2.50;
            imgOutRate = 30.00;
        } else if (m.contains("2.5-pro")) {
            inRate = 1.25;
            thinkRate = 10.00;
            outRate = 10.00;
            imgOutRate = 10.00;
        } else if (m.contains("2.5-flash-lite") || m.contains("2.0-flash")) {
            inRate = 0.10;
            thinkRate = 0.40;
            outRate = 0.40;
            imgOutRate = 0.40;
        } else {
            // gemini-2.5-flash default
            inRate = 0.30;
            thinkRate = 2.50;
            outRate = 2.50;
            imgOutRate = 30.00;
        }

        double inCost = (inputTokens / 1_000_000.0) * inRate;
        double thinkCost = (thinkingTokens / 1_000_000.0) * thinkRate;
        double outCost;
        if (isImageOutput) {
            int effImgTok = outputTokens > 0 ? outputTokens : (m.contains("2.5-flash-image") ? 1290 : 1120);
            outCost = (effImgTok / 1_000_000.0) * imgOutRate;
        } else {
            outCost = (outputTokens / 1_000_000.0) * outRate;
        }
        return inCost + thinkCost + outCost;
    }

    private static void reportUsageFromResponse(String model, JSONObject respJson, boolean isImageOutput) {
        UsageListener listener = usageListener;
        if (listener == null || respJson == null) return;
        JSONObject meta = respJson.optJSONObject("usageMetadata");
        int promptTok = meta != null ? meta.optInt("promptTokenCount", isImageOutput ? 1200 : 300) : (isImageOutput ? 1200 : 300);
        int candTok = meta != null ? meta.optInt("candidatesTokenCount", isImageOutput ? 1120 : 200) : (isImageOutput ? 1120 : 200);
        int thoughtTok = meta != null ? meta.optInt("thoughtsTokenCount", 0) : 0;
        double costUsd = calculateCostUsd(model, promptTok, candTok, thoughtTok, isImageOutput);
        listener.onApiUsage(model, promptTok, candTok, thoughtTok, isImageOutput, costUsd);
    }

    public static class SlicedSticker {
        public final int index;
        public final String filename;
        public final String phrase;
        public final byte[] pngBytes;
        public final byte[] originalPngBytes;
        public final int originalWidth;
        public final int originalHeight;
        public final String dataUrl;
        public final double sizeKb;

        public SlicedSticker(int index, String filename, String phrase, byte[] pngBytes, byte[] originalPngBytes, int originalWidth, int originalHeight) {
            this.index = index;
            this.filename = filename;
            this.phrase = phrase;
            this.pngBytes = pngBytes;
            this.originalPngBytes = (originalPngBytes != null && originalPngBytes.length > 0) ? originalPngBytes : pngBytes;
            this.originalWidth = originalWidth;
            this.originalHeight = originalHeight;
            this.dataUrl = "";
            this.sizeKb = Math.round((pngBytes.length / 1024.0) * 10.0) / 10.0;
        }
    }

    public static class SliceResult {
        public final byte[] rawSheetPngBytes;
        public final byte[] displaySheetPngBytes;
        public final String sheetDataUrl;
        public final List<SlicedSticker> stickers;
        public final byte[] zipBytes;
        public final String bgMode;
        public final int stickerSize;
        public final String usedModel;

        public SliceResult(
                byte[] rawSheetPngBytes,
                byte[] displaySheetPngBytes,
                List<SlicedSticker> stickers,
                byte[] zipBytes,
                String bgMode,
                int stickerSize,
                String usedModel) {
            this.rawSheetPngBytes = rawSheetPngBytes;
            this.displaySheetPngBytes = displaySheetPngBytes;
            this.sheetDataUrl = "";
            this.stickers = stickers;
            this.zipBytes = zipBytes;
            this.bgMode = bgMode;
            this.stickerSize = stickerSize;
            this.usedModel = usedModel;
        }
    }

    public static JSONObject verifyApiKey(String apiKey) {
        JSONObject result = new JSONObject();
        try {
            if (apiKey == null || apiKey.trim().isEmpty()) {
                result.put("ok", false);
                result.put("message", "API 키가 비어 있습니다.");
                return result;
            }
            String cleanKey = apiKey.trim();
            URL url = new URL(GEMINI_API_BASE + "?key=" + cleanKey + "&pageSize=100");
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(15000);
            conn.setReadTimeout(15000);

            int code = conn.getResponseCode();
            String body = readStream(code >= 200 && code < 300 ? conn.getInputStream() : conn.getErrorStream());
            if (code >= 200 && code < 300) {
                JSONObject json = new JSONObject(body);
                JSONArray models = json.optJSONArray("models");
                List<String> foundImageModels = new ArrayList<>();
                List<String> foundTextModels = new ArrayList<>();
                if (models != null) {
                    for (int i = 0; i < models.length(); i++) {
                        JSONObject m = models.optJSONObject(i);
                        if (m == null) continue;
                        String name = m.optString("name", "").replace("models/", "");
                        JSONArray methods = m.optJSONArray("supportedGenerationMethods");
                        boolean supportsGen = false;
                        if (methods != null) {
                            for (int k = 0; k < methods.length(); k++) {
                                if ("generateContent".equals(methods.optString(k, ""))) {
                                    supportsGen = true;
                                    break;
                                }
                            }
                        }
                        if (!supportsGen) continue;
                        String low = name.toLowerCase();
                        if (low.contains("nano-banana") || low.contains("image") || low.contains("gemini-2.0-flash-exp")) {
                            foundImageModels.add(name);
                        } else if (low.startsWith("gemini-")
                                && !low.contains("embedding")
                                && !low.contains("tts")
                                && !low.contains("audio")
                                && !low.contains("robotics")
                                && !low.contains("computer-use")
                                && !low.contains("1.0")
                                && !low.contains("1.5")) {
                            foundTextModels.add(name);
                        }
                    }
                }
                // Sort newest version strings first (e.g., gemini-4*, gemini-3.8*, gemini-3.7*, gemini-3.5*, gemini-3.1*, gemini-2.5*)
                java.util.Collections.sort(foundImageModels, java.util.Collections.reverseOrder());
                java.util.Collections.sort(foundTextModels, java.util.Collections.reverseOrder());

                result.put("ok", true);
                result.put("message", "✅ API 키 인증 완료! (이미지 모델 " + foundImageModels.size() + "개 · 최신 텍스트 모델 " + foundTextModels.size() + "개 불러옴)");
                result.put("image_models", new JSONArray(foundImageModels));
                result.put("text_models", new JSONArray(foundTextModels));
            } else {
                String errDetail = extractErrorMessage(body);
                result.put("ok", false);
                result.put("message", "❌ API 키 확인 실패 (HTTP " + code + "): " + errDetail);
            }
        } catch (Exception e) {
            try {
                result.put("ok", false);
                result.put("message", "❌ 네트워크/연결 오류: " + e.getMessage());
            } catch (Exception ignored) {
            }
        }
        return result;
    }

    public static List<String> translatePhrases(String apiKey, String targetLangLabel, List<String> sourcePhrases) throws Exception {
        if (apiKey == null || apiKey.trim().isEmpty()) {
            throw new IllegalArgumentException("API Key required for AI translation");
        }
        String prompt = "You are an expert messenger sticker copywriter.\n"
                + "Translate the following 15 short messenger sticker phrases into natural, punchy, short "
                + targetLangLabel
                + " (each phrase MUST be very short, 1 to 4 words max, suitable for bold sticker text above a character).\n"
                + "Return ONLY a JSON array of 15 strings in the exact same order.\n\n"
                + "Input phrases: " + new JSONArray(sourcePhrases).toString();

        String[] textModels = new String[]{"gemini-2.5-flash", "gemini-2.0-flash", "gemini-1.5-flash"};
        Exception lastErr = null;
        for (String model : textModels) {
            try {
                JSONObject payload = new JSONObject();
                JSONArray contents = new JSONArray();
                JSONObject userContent = new JSONObject();
                JSONArray parts = new JSONArray();
                parts.put(new JSONObject().put("text", prompt));
                userContent.put("role", "user");
                userContent.put("parts", parts);
                contents.put(userContent);
                payload.put("contents", contents);

                String respStr = postJson(GEMINI_API_BASE + "/" + model + ":generateContent?key=" + apiKey.trim(), payload.toString(), 30000);
                JSONObject respJson = new JSONObject(respStr);
                JSONArray candidates = respJson.optJSONArray("candidates");
                if (candidates != null && candidates.length() > 0) {
                    JSONObject content = candidates.getJSONObject(0).optJSONObject("content");
                    if (content != null) {
                        JSONArray respParts = content.optJSONArray("parts");
                        if (respParts != null) {
                            for (int i = 0; i < respParts.length(); i++) {
                                String txt = respParts.getJSONObject(i).optString("text", "").trim();
                                int start = txt.indexOf('[');
                                int end = txt.lastIndexOf(']');
                                if (start >= 0 && end > start) {
                                    JSONArray arr = new JSONArray(txt.substring(start, end + 1));
                                    if (arr.length() == 15) {
                                        List<String> out = new ArrayList<>(15);
                                        for (int k = 0; k < 15; k++) {
                                            out.add(arr.optString(k, "").trim());
                                        }
                                        return out;
                                    }
                                }
                            }
                        }
                    }
                }
            } catch (Exception e) {
                lastErr = e;
            }
        }
        if (lastErr != null) throw lastErr;
        throw new RuntimeException("번역 결과를 파싱할 수 없습니다.");
    }

    /**
     * Auto-generates vivid, theme-matched Korean pose/expression/prop prompts for each user-entered sticker phrase.
     */
    public static List<String> generatePosePromptsFromPhrases(
            String apiKey,
            String themeLabel,
            String moodLabel,
            String fishTarget,
            boolean keepAllPeople,
            List<String> phrases) throws Exception {
        return generatePosePromptsFromPhrases(apiKey, themeLabel, moodLabel, fishTarget, keepAllPeople, phrases, TEXT_MODELS_PRIORITY[0]);
    }

    public static List<String> generatePosePromptsFromPhrases(
            String apiKey,
            String themeLabel,
            String moodLabel,
            String fishTarget,
            boolean keepAllPeople,
            List<String> phrases,
            String preferredTextModel) throws Exception {
        int count = phrases != null ? phrases.size() : 0;
        if (count == 0) {
            return new ArrayList<>();
        }
        if (apiKey == null || apiKey.trim().isEmpty()) {
            throw new IllegalArgumentException("API 키가 설정되지 않았습니다. 우측 상단 [⚙️ 설정]에서 Gemini API 키를 먼저 입력해 주세요.");
        }

        String subjectHint = keepAllPeople
                ? "사진 속 여러 명(전원)이 함께 어울려 포즈를 취하는 단체 장면"
                : "주인공 1명이 돋보이는 단독 캐릭터 장면";
        String fishHint = (themeLabel != null && themeLabel.contains("낚시") && fishTarget != null && !fishTarget.isEmpty())
                ? "\n- 낚시 대상 어종 참고: " + fishTarget + " (낚시하는 모습 및 대물 인증샷 사진 포즈 적극 활용)"
                : "";

        String prompt = "당신은 메신저 이모티콘 아트 디렉터입니다.\n"
                + "사용자가 입력한 아래 " + count + "개의 이모티콘 출력 글자 각각에 대해, "
                + "선택된 테마와 화풍에 딱 맞는 생생한 캐릭터 표정·포즈·손동작·소품·이펙트 묘사 프롬프트를 한국어로 작성해 주세요.\n\n"
                + "[조건]\n"
                + "- 테마: " + themeLabel + "\n"
                + "- 화풍/분위기: " + moodLabel + "\n"
                + "- 등장 인물: " + subjectHint + fishHint + "\n"
                + "- 각 항목은 20~55자 이내의 구체적이고 생생한 한국어 장면 묘사(예: '...하는 모습')로 작성할 것\n"
                + "- 반드시 입력된 글자 순서와 정확히 일치하는 길이 " + count + "개의 JSON 문자열 배열([\"...\", \"...\"])만 반환할 것 (다른 설명 금지)\n\n"
                + "입력 글자 목록: " + new JSONArray(phrases).toString();

        List<String> modelsToTry = new ArrayList<>();
        if (preferredTextModel != null && !preferredTextModel.trim().isEmpty()) {
            modelsToTry.add(preferredTextModel.trim());
        }
        for (String m : TEXT_MODELS_PRIORITY) {
            if (!modelsToTry.contains(m)) modelsToTry.add(m);
        }

        Exception lastErr = null;
        for (String model : modelsToTry) {
            try {
                JSONObject payload = new JSONObject();
                JSONArray contents = new JSONArray();
                JSONObject userContent = new JSONObject();
                JSONArray parts = new JSONArray();
                parts.put(new JSONObject().put("text", prompt));
                userContent.put("role", "user");
                userContent.put("parts", parts);
                contents.put(userContent);
                payload.put("contents", contents);

                String respStr = postJson(GEMINI_API_BASE + "/" + model + ":generateContent?key=" + apiKey.trim(), payload.toString(), 30000);
                JSONObject respJson = new JSONObject(respStr);
                reportUsageFromResponse(model, respJson, false);
                JSONArray candidates = respJson.optJSONArray("candidates");
                if (candidates != null && candidates.length() > 0) {
                    JSONObject content = candidates.getJSONObject(0).optJSONObject("content");
                    if (content != null) {
                        JSONArray respParts = content.optJSONArray("parts");
                        if (respParts != null) {
                            for (int i = 0; i < respParts.length(); i++) {
                                String txt = respParts.getJSONObject(i).optString("text", "").trim();
                                int start = txt.indexOf('[');
                                int end = txt.lastIndexOf(']');
                                if (start >= 0 && end > start) {
                                    JSONArray arr = new JSONArray(txt.substring(start, end + 1));
                                    if (arr.length() == count) {
                                        List<String> out = new ArrayList<>(count);
                                        for (int k = 0; k < count; k++) {
                                            out.add(arr.optString(k, "").trim());
                                        }
                                        return out;
                                    }
                                }
                            }
                        }
                    }
                }
            } catch (Exception e) {
                lastErr = e;
            }
        }
        if (lastErr != null) throw lastErr;
        throw new RuntimeException("포즈 프롬프트 자동 생성 응답을 파싱할 수 없습니다.");
    }

    public static class VibePackResult {
        public final String styleNote;
        public final List<String> phrases;
        public final List<String> poses;

        public VibePackResult(String styleNote, List<String> phrases, List<String> poses) {
            this.styleNote = styleNote;
            this.phrases = phrases;
            this.poses = poses;
        }
    }

    /**
     * Generates BOTH matching sticker captions (phrases) AND visual pose/image prompts
     * from a free-form user mood/vibe request (e.g., "이런 분위기로 만들어줘").
     */
    public static VibePackResult generatePhrasesAndPosesFromVibe(
            String apiKey,
            String vibeRequest,
            int count,
            String stickerLangCode,
            String uiLangCode,
            boolean keepAllPeople,
            String preferredTextModel) throws Exception {
        if (apiKey == null || apiKey.trim().isEmpty()) {
            throw new IllegalArgumentException("API Key is not set.");
        }
        if (vibeRequest == null || vibeRequest.trim().isEmpty()) {
            throw new IllegalArgumentException("Vibe request is empty.");
        }
        int safeCount = Math.max(1, Math.min(15, count));
        String captionLangName = "ko".equals(stickerLangCode) ? "Korean"
                : ("ja".equals(stickerLangCode) ? "Japanese" : "English");
        String poseLangName = "ko".equals(uiLangCode) ? "Korean"
                : ("ja".equals(uiLangCode) ? "Japanese" : "English");
        String subjectHint = keepAllPeople
                ? "multiple people together in each sticker"
                : "one main character in each sticker";

        String prompt = "You are a creative messenger sticker art director and copywriter.\n"
                + "The user wants a set of " + safeCount + " custom messenger stickers with this vibe/concept:\n"
                + "\"" + vibeRequest.trim() + "\"\n\n"
                + "Generate BOTH:\n"
                + "1) \"style\": a short overall art/atmosphere instruction (1 sentence in " + poseLangName + ") capturing this vibe (outfit, props, lighting, mood).\n"
                + "2) \"items\": an array of EXACTLY " + safeCount + " distinct stickers, each with:\n"
                + "   - \"phrase\": a short, punchy, expressive messenger caption in " + captionLangName + " (2 to 12 chars/words).\n"
                + "   - \"pose\": a vivid visual scene/pose/expression/prop/effect description in " + poseLangName + " for " + subjectHint + " (15 to 50 chars).\n\n"
                + "Return ONLY valid JSON with no markdown or commentary:\n"
                + "{\"style\":\"...\",\"items\":[{\"phrase\":\"...\",\"pose\":\"...\"}]}";

        List<String> modelsToTry = new ArrayList<>();
        if (preferredTextModel != null && !preferredTextModel.trim().isEmpty()) {
            modelsToTry.add(preferredTextModel.trim());
        }
        for (String m : TEXT_MODELS_PRIORITY) {
            if (!modelsToTry.contains(m)) modelsToTry.add(m);
        }

        Exception lastErr = null;
        for (String model : modelsToTry) {
            try {
                JSONObject payload = new JSONObject();
                JSONArray contents = new JSONArray();
                JSONObject userContent = new JSONObject();
                JSONArray parts = new JSONArray();
                parts.put(new JSONObject().put("text", prompt));
                userContent.put("role", "user");
                userContent.put("parts", parts);
                contents.put(userContent);
                payload.put("contents", contents);

                String respStr = postJson(GEMINI_API_BASE + "/" + model + ":generateContent?key=" + apiKey.trim(), payload.toString(), 30000);
                JSONObject respJson = new JSONObject(respStr);
                reportUsageFromResponse(model, respJson, false);
                JSONArray candidates = respJson.optJSONArray("candidates");
                if (candidates != null && candidates.length() > 0) {
                    JSONObject content = candidates.getJSONObject(0).optJSONObject("content");
                    if (content != null) {
                        JSONArray respParts = content.optJSONArray("parts");
                        if (respParts != null) {
                            for (int i = 0; i < respParts.length(); i++) {
                                String txt = respParts.getJSONObject(i).optString("text", "").trim();
                                int start = txt.indexOf('{');
                                int end = txt.lastIndexOf('}');
                                if (start >= 0 && end > start) {
                                    JSONObject obj = new JSONObject(txt.substring(start, end + 1));
                                    String style = obj.optString("style", "").trim();
                                    JSONArray items = obj.optJSONArray("items");
                                    if (items != null && items.length() >= safeCount) {
                                        List<String> phrases = new ArrayList<>(safeCount);
                                        List<String> poses = new ArrayList<>(safeCount);
                                        for (int k = 0; k < safeCount; k++) {
                                            JSONObject it = items.getJSONObject(k);
                                            phrases.add(it.optString("phrase", "").trim());
                                            poses.add(it.optString("pose", "").trim());
                                        }
                                        return new VibePackResult(style, phrases, poses);
                                    }
                                }
                            }
                        }
                    }
                }
            } catch (Exception e) {
                lastErr = e;
            }
        }
        if (lastErr != null) throw lastErr;
        throw new RuntimeException("Could not parse AI vibe generation response.");
    }

    public static int[] getGridDimensions(int stickerCount) {
        int n = Math.max(1, Math.min(15, stickerCount));
        int cols = (n == 1) ? 1 : (n == 2 || n == 4) ? 2 : 3;
        int rows = (int) Math.ceil((double) n / (double) cols);
        return new int[]{cols, rows};
    }

    public static String getAspectRatioForCount(int stickerCount) {
        int n = Math.max(1, Math.min(15, stickerCount));
        if (n == 1 || n == 4 || (n >= 7 && n <= 9)) return "1:1";
        if (n == 2 || n == 5 || n == 6) return "4:3";
        if (n == 3) return "16:9";
        return "3:4";
    }

    /**
     * Step 1: Center-crop (for single person) or preserve full frame (for all people) and normalize uploaded photo on-device.
     */
    public static Bitmap cropPersonCenter(byte[] imageBytes, int maxDim) {
        return cropPersonCenter(imageBytes, maxDim, false);
    }

    public static Bitmap cropPersonCenter(byte[] imageBytes, int maxDim, boolean keepAllPeople) {
        Bitmap src = BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.length);
        if (src == null) {
            throw new IllegalArgumentException("이미지 파일을 디코딩할 수 없습니다.");
        }
        int w = src.getWidth();
        int h = src.getHeight();
        Bitmap cropped = src;

        if (!keepAllPeople) {
            float targetRatio = 0.88f;
            float curRatio = (float) w / (float) h;
            if (curRatio > 1.15f) {
                int newW = Math.min(w, Math.round(h * 0.95f));
                int x0 = Math.max(0, (w - newW) / 2);
                cropped = Bitmap.createBitmap(src, x0, 0, newW, h);
            } else if (curRatio < 0.65f) {
                int newH = Math.min(h, Math.round(w / targetRatio));
                int y0 = Math.max(0, Math.round((h - newH) * 0.35f));
                if (y0 + newH > h) newH = h - y0;
                cropped = Bitmap.createBitmap(src, 0, y0, w, newH);
            }
        }

        int cw = cropped.getWidth();
        int ch = cropped.getHeight();
        if (Math.max(cw, ch) > maxDim) {
            float scale = (float) maxDim / (float) Math.max(cw, ch);
            int nw = Math.max(1, Math.round(cw * scale));
            int nh = Math.max(1, Math.round(ch * scale));
            cropped = Bitmap.createScaledBitmap(cropped, nw, nh, true);
        }
        return cropped;
    }

    /**
     * Step 2: Replace background around the person(s) with pure white (#FFFFFF)
     * 100% ON-DEVICE & FREE using Google ML Kit (Subject Segmentation -> Selfie Segmentation fallback).
     * Zero Gemini API calls or cost.
     */
    public static Bitmap replaceBackgroundWithWhite(String apiKey, Bitmap step1Img) {
        return replaceBackgroundWithWhiteOnDevice(step1Img, false);
    }

    public static Bitmap replaceBackgroundWithWhite(String apiKey, Bitmap step1Img, boolean keepAllPeople) {
        return replaceBackgroundWithWhiteOnDevice(step1Img, keepAllPeople);
    }

    public static Bitmap replaceBackgroundWithWhiteOnDevice(Bitmap step1Img, boolean keepAllPeople) {
        if (step1Img == null) return null;

        // Google ML Kit Subject Segmentation (Play Services thin model: zero APK bloat, 100% free & on-device)
        Bitmap subjectResult = tryMlKitSubjectSegmentation(step1Img, keepAllPeople);
        if (subjectResult != null && hasMeaningfulForeground(subjectResult)) {
            return subjectResult;
        }

        // Fallback: Return cropped original with zero API cost
        return step1Img;
    }

    private static Bitmap tryMlKitSubjectSegmentation(Bitmap src, boolean keepAllPeople) {
        SubjectSegmenter segmenter = null;
        try {
            SubjectSegmenterOptions.Builder optBuilder = new SubjectSegmenterOptions.Builder()
                    .enableForegroundBitmap();
            if (!keepAllPeople) {
                SubjectSegmenterOptions.SubjectResultOptions multiOpt =
                        new SubjectSegmenterOptions.SubjectResultOptions.Builder()
                                .enableSubjectBitmap()
                                .build();
                optBuilder.enableMultipleSubjects(multiOpt);
            }

            segmenter = SubjectSegmentation.getClient(optBuilder.build());
            InputImage inputImage = InputImage.fromBitmap(src, 0);
            SubjectSegmentationResult result = Tasks.await(segmenter.process(inputImage), 15, TimeUnit.SECONDS);
            if (result == null) return null;

            int w = src.getWidth();
            int h = src.getHeight();
            Bitmap whiteOut = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(whiteOut);
            canvas.drawColor(Color.WHITE);
            Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);

            if (!keepAllPeople) {
                List<Subject> subjects = result.getSubjects();
                if (subjects != null && !subjects.isEmpty()) {
                    Subject best = pickMainCenterSubject(subjects, w, h);
                    if (best != null && best.getBitmap() != null) {
                        canvas.drawBitmap(best.getBitmap(), best.getStartX(), best.getStartY(), paint);
                        return whiteOut;
                    }
                }
            }

            Bitmap fg = result.getForegroundBitmap();
            if (fg != null) {
                canvas.drawBitmap(fg, 0f, 0f, paint);
                return whiteOut;
            }
            return null;
        } catch (Throwable ignored) {
            return null;
        } finally {
            if (segmenter != null) {
                try {
                    segmenter.close();
                } catch (Throwable ignored) {
                }
            }
        }
    }

    private static Subject pickMainCenterSubject(List<Subject> subjects, int imgW, int imgH) {
        Subject best = null;
        double bestScore = -1.0;
        double cx = imgW * 0.5;
        double cy = imgH * 0.5;
        double maxDist = Math.hypot(cx, cy);
        if (maxDist <= 0.0) maxDist = 1.0;

        for (Subject s : subjects) {
            if (s == null || s.getBitmap() == null) continue;
            double area = (double) Math.max(1, s.getWidth()) * (double) Math.max(1, s.getHeight());
            double scx = s.getStartX() + s.getWidth() * 0.5;
            double scy = s.getStartY() + s.getHeight() * 0.5;
            double normDist = Math.hypot(scx - cx, scy - cy) / maxDist;
            // Prefer large subject close to the center of the photo
            double score = area * (1.25 - 0.75 * Math.min(1.0, normDist));
            if (score > bestScore) {
                bestScore = score;
                best = s;
            }
        }
        return best;
    }

    private static boolean hasMeaningfulForeground(Bitmap bmp) {
        if (bmp == null) return false;
        int w = bmp.getWidth();
        int h = bmp.getHeight();
        if (w <= 0 || h <= 0) return false;
        int stepX = Math.max(1, w / 48);
        int stepY = Math.max(1, h / 48);
        int total = 0;
        int nonWhite = 0;
        for (int y = 0; y < h; y += stepY) {
            for (int x = 0; x < w; x += stepX) {
                int c = bmp.getPixel(x, y);
                total++;
                if (Color.red(c) < 245 || Color.green(c) < 245 || Color.blue(c) < 245) {
                    nonWhite++;
                }
            }
        }
        return total > 0 && ((double) nonWhite / (double) total) >= 0.015;
    }

    public static class DetectedSubject {
        public final int displayIndex;
        public final int startX;
        public final int startY;
        public final int width;
        public final int height;
        public final Bitmap cutoutBitmap;
        public final Bitmap whiteThumbBitmap;

        public DetectedSubject(int displayIndex, int startX, int startY, int width, int height,
                               Bitmap cutoutBitmap, Bitmap whiteThumbBitmap) {
            this.displayIndex = displayIndex;
            this.startX = startX;
            this.startY = startY;
            this.width = width;
            this.height = height;
            this.cutoutBitmap = cutoutBitmap;
            this.whiteThumbBitmap = whiteThumbBitmap;
        }
    }

    /**
     * Detects individual people by FACE FIRST using ML Kit Face Detection (separates people standing
     * shoulder-to-shoulder cleanly!), with Subject Segmentation fallback for non-human subjects (pets).
     */
    public static List<DetectedSubject> detectSubjectsOnDevice(Bitmap src) {
        List<DetectedSubject> faceResults = detectFacesAsSubjectsOnDevice(src);
        if (!faceResults.isEmpty()) {
            return faceResults;
        }
        return detectConnectedSubjectsFallback(src);
    }

    private static List<DetectedSubject> detectFacesAsSubjectsOnDevice(Bitmap src) {
        List<DetectedSubject> out = new ArrayList<>();
        if (src == null) return out;
        FaceDetector detector = null;
        try {
            FaceDetectorOptions options = new FaceDetectorOptions.Builder()
                    .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_ACCURATE)
                    .setLandmarkMode(FaceDetectorOptions.LANDMARK_MODE_NONE)
                    .setClassificationMode(FaceDetectorOptions.CLASSIFICATION_MODE_NONE)
                    .setMinFaceSize(0.05f)
                    .build();
            detector = FaceDetection.getClient(options);
            InputImage inputImage = InputImage.fromBitmap(src, 0);
            List<Face> faces = Tasks.await(detector.process(inputImage), 12, TimeUnit.SECONDS);
            if (faces == null || faces.isEmpty()) return out;

            // Sort faces left-to-right for natural #1, #2, #3 ordering
            List<Rect> boxes = new ArrayList<>();
            int imgW = src.getWidth();
            int imgH = src.getHeight();
            for (Face f : faces) {
                Rect r = new Rect(f.getBoundingBox());
                r.intersect(0, 0, imgW, imgH);
                if (r.width() >= 16 && r.height() >= 16) {
                    boxes.add(r);
                }
            }
            if (boxes.isEmpty()) return out;
            boxes.sort((a, b) -> Integer.compare(a.centerX(), b.centerX()));

            Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
            for (int i = 0; i < boxes.size(); i++) {
                Rect fb = boxes.get(i);
                int fw = fb.width();
                int fh = fb.height();

                // Expand around face to include hair & upper shoulders
                int left = Math.max(0, fb.left - Math.round(fw * 0.45f));
                int right = Math.min(imgW, fb.right + Math.round(fw * 0.45f));
                int top = Math.max(0, fb.top - Math.round(fh * 0.55f));
                int bottom = Math.min(imgH, fb.bottom + Math.round(fh * 0.95f));

                // Prevent neighboring faces from bleeding into this person's portrait crop
                if (i > 0) {
                    Rect prev = boxes.get(i - 1);
                    if (Math.abs(prev.centerY() - fb.centerY()) < Math.max(fh, prev.height()) * 1.6f) {
                        int midX = (prev.right + fb.left) / 2;
                        if (midX > left && midX < fb.left) {
                            left = midX;
                        }
                    }
                }
                if (i < boxes.size() - 1) {
                    Rect next = boxes.get(i + 1);
                    if (Math.abs(next.centerY() - fb.centerY()) < Math.max(fh, next.height()) * 1.6f) {
                        int midX = (fb.right + next.left) / 2;
                        if (midX < right && midX > fb.right) {
                            right = midX;
                        }
                    }
                }

                int cw = Math.max(1, right - left);
                int ch = Math.max(1, bottom - top);
                Bitmap portraitCrop = Bitmap.createBitmap(src, left, top, cw, ch);

                // Compact 220x220 face-focused thumbnail (low RAM for Fold / low-spec devices)
                int thumbSize = 220;
                Bitmap thumb = Bitmap.createBitmap(thumbSize, thumbSize, Bitmap.Config.RGB_565);
                Canvas c = new Canvas(thumb);
                c.drawColor(Color.WHITE);
                int side = Math.max(cw, ch);
                float scale = (float) (thumbSize - 12) / (float) Math.max(1, side);
                int dw = Math.max(1, Math.round(cw * scale));
                int dh = Math.max(1, Math.round(ch * scale));
                c.drawBitmap(portraitCrop, null, new Rect((thumbSize - dw) / 2, (thumbSize - dh) / 2,
                        (thumbSize - dw) / 2 + dw, (thumbSize - dh) / 2 + dh), paint);

                out.add(new DetectedSubject(i + 1, left, top, cw, ch, portraitCrop, thumb));
            }
        } catch (Throwable ignored) {
        } finally {
            if (detector != null) {
                try {
                    detector.close();
                } catch (Throwable ignored) {
                }
            }
        }
        return out;
    }

    private static List<DetectedSubject> detectConnectedSubjectsFallback(Bitmap src) {
        List<DetectedSubject> out = new ArrayList<>();
        if (src == null) return out;
        SubjectSegmenter segmenter = null;
        try {
            SubjectSegmenterOptions.SubjectResultOptions multiOpt =
                    new SubjectSegmenterOptions.SubjectResultOptions.Builder()
                            .enableSubjectBitmap()
                            .build();
            SubjectSegmenterOptions options = new SubjectSegmenterOptions.Builder()
                    .enableMultipleSubjects(multiOpt)
                    .build();
            segmenter = SubjectSegmentation.getClient(options);
            InputImage inputImage = InputImage.fromBitmap(src, 0);
            SubjectSegmentationResult result = Tasks.await(segmenter.process(inputImage), 15, TimeUnit.SECONDS);
            if (result == null || result.getSubjects() == null) return out;

            double totalArea = (double) src.getWidth() * (double) src.getHeight();
            List<Subject> valid = new ArrayList<>();
            for (Subject s : result.getSubjects()) {
                if (s == null || s.getBitmap() == null) continue;
                double area = (double) s.getWidth() * (double) s.getHeight();
                if (area >= totalArea * 0.015) {
                    valid.add(s);
                }
            }
            valid.sort((a, b) -> Integer.compare(a.getStartX(), b.getStartX()));

            Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
            for (int i = 0; i < valid.size(); i++) {
                Subject s = valid.get(i);
                Bitmap cut = s.getBitmap();
                int thumbSize = 220;
                Bitmap thumb = Bitmap.createBitmap(thumbSize, thumbSize, Bitmap.Config.RGB_565);
                Canvas c = new Canvas(thumb);
                c.drawColor(Color.WHITE);
                int side = Math.max(cut.getWidth(), cut.getHeight());
                float scale = (float) (thumbSize - 16) / (float) Math.max(1, side);
                int dw = Math.max(1, Math.round(cut.getWidth() * scale));
                int dh = Math.max(1, Math.round(cut.getHeight() * scale));
                c.drawBitmap(cut, null, new Rect((thumbSize - dw) / 2, (thumbSize - dh) / 2,
                        (thumbSize - dw) / 2 + dw, (thumbSize - dh) / 2 + dh), paint);
                out.add(new DetectedSubject(i + 1, s.getStartX(), s.getStartY(), s.getWidth(), s.getHeight(), cut, thumb));
            }
        } catch (Throwable ignored) {
        } finally {
            if (segmenter != null) {
                try {
                    segmenter.close();
                } catch (Throwable ignored) {
                }
            }
        }
        return out;
    }

    /**
     * Composites only the user-selected person(s) onto a clean padded canvas.
     * Single person: returns crisp portrait crop directly (ready for ML Kit white bg removal).
     * Multiple people: lays out selected portraits cleanly side-by-side on pure white (#FFFFFF).
     */
    public static Bitmap composeSelectedSubjectsOnWhite(Bitmap src, List<DetectedSubject> selected) {
        if (src == null || selected == null || selected.isEmpty()) return src;
        if (selected.size() == 1) {
            return selected.get(0).cutoutBitmap;
        }
        int pad = 20;
        int targetH = 512;
        int totalW = pad;
        List<Bitmap> scaled = new ArrayList<>();
        for (DetectedSubject ds : selected) {
            Bitmap b = ds.cutoutBitmap;
            float sc = (float) targetH / (float) Math.max(1, b.getHeight());
            int sw = Math.max(1, Math.round(b.getWidth() * sc));
            scaled.add(Bitmap.createScaledBitmap(b, sw, targetH, true));
            totalW += sw + pad;
        }
        int outH = targetH + pad * 2;
        Bitmap out = Bitmap.createBitmap(totalW, outH, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(out);
        canvas.drawColor(Color.WHITE);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        int curX = pad;
        for (Bitmap sb : scaled) {
            canvas.drawBitmap(sb, curX, pad, paint);
            curX += sb.getWidth() + pad;
        }
        int maxDim = 1024;
        if (Math.max(totalW, outH) > maxDim) {
            float scale = (float) maxDim / (float) Math.max(totalW, outH);
            out = Bitmap.createScaledBitmap(out, Math.max(1, Math.round(totalW * scale)), Math.max(1, Math.round(outH * scale)), true);
        }
        return out;
    }

    /**
     * Step 3: Generate the Emoticon Sheet via Gemini Image API with dynamic aspect ratio.
     */
    public static PairResult generateStickerSheet(String apiKey, Bitmap step2Img, String prompt, String preferredModel) throws Exception {
        return generateStickerSheet(apiKey, step2Img, prompt, preferredModel, "3:4");
    }

    public static PairResult generateStickerSheet(String apiKey, Bitmap step2Img, String prompt, String preferredModel, String aspectRatio) throws Exception {
        byte[] pngBytes = bitmapToPngBytes(step2Img);
        String b64Input = Base64.encodeToString(pngBytes, Base64.NO_WRAP);

        List<String> modelsToTry = new ArrayList<>();
        if (preferredModel != null && !preferredModel.trim().isEmpty()) {
            modelsToTry.add(preferredModel.trim());
        }
        for (String m : IMAGE_MODELS_PRIORITY) {
            if (!modelsToTry.contains(m)) {
                modelsToTry.add(m);
            }
        }

        Exception lastErr = null;
        for (String model : modelsToTry) {
            try {
                Bitmap sheet = callGeminiImageModel(apiKey, model, b64Input, "image/png", prompt, aspectRatio);
                if (sheet != null) {
                    return new PairResult(sheet, model);
                }
            } catch (Exception e1) {
                lastErr = e1;
                try {
                    Bitmap sheet2 = callGeminiImageModel(apiKey, model, b64Input, "image/png", prompt, null);
                    if (sheet2 != null) {
                        return new PairResult(sheet2, model);
                    }
                } catch (Exception e2) {
                    lastErr = e2;
                }
            }
        }
        String errMsg = lastErr != null ? lastErr.getMessage() : "이미지 생성 응답이 비어 있습니다.";
        throw new RuntimeException("Gemini 이모티콘 시트 생성 실패: " + errMsg);
    }

    public static class PairResult {
        public final Bitmap bitmap;
        public final String model;

        public PairResult(Bitmap bitmap, String model) {
            this.bitmap = bitmap;
            this.model = model;
        }
    }

    private static Bitmap callGeminiImageModel(
            String apiKey,
            String model,
            String base64Image,
            String mimeType,
            String prompt,
            String aspectRatio) throws Exception {

        JSONObject payload = new JSONObject();
        JSONArray contents = new JSONArray();
        JSONObject userContent = new JSONObject();
        userContent.put("role", "user");

        JSONArray parts = new JSONArray();
        JSONObject inlineData = new JSONObject();
        inlineData.put("mimeType", mimeType);
        inlineData.put("data", base64Image);
        parts.put(new JSONObject().put("inlineData", inlineData));
        parts.put(new JSONObject().put("text", prompt));
        userContent.put("parts", parts);
        contents.put(userContent);
        payload.put("contents", contents);

        JSONObject genConfig = new JSONObject();
        JSONArray modalities = new JSONArray();
        modalities.put("TEXT");
        modalities.put("IMAGE");
        genConfig.put("responseModalities", modalities);
        if (aspectRatio != null && !aspectRatio.isEmpty()) {
            JSONObject imgCfg = new JSONObject();
            imgCfg.put("aspectRatio", aspectRatio);
            genConfig.put("imageConfig", imgCfg);
        }
        payload.put("generationConfig", genConfig);

        String endpoint = GEMINI_API_BASE + "/" + model + ":generateContent?key=" + apiKey.trim();
        String respStr = postJson(endpoint, payload.toString(), 180000);

        JSONObject respJson = new JSONObject(respStr);
        reportUsageFromResponse(model, respJson, true);
        JSONArray candidates = respJson.optJSONArray("candidates");
        if (candidates == null || candidates.length() == 0) {
            return null;
        }
        Bitmap lastFoundBmp = null;
        for (int c = 0; c < candidates.length(); c++) {
            JSONObject cand = candidates.optJSONObject(c);
            if (cand == null) continue;
            JSONObject content = cand.optJSONObject("content");
            if (content == null) continue;
            JSONArray rParts = content.optJSONArray("parts");
            if (rParts == null) continue;
            for (int p = 0; p < rParts.length(); p++) {
                JSONObject part = rParts.optJSONObject(p);
                if (part == null || part.optBoolean("thought", false)) continue;
                JSONObject inl = part.optJSONObject("inlineData");
                if (inl == null) {
                    inl = part.optJSONObject("inline_data");
                }
                if (inl != null) {
                    String b64 = inl.optString("data", "");
                    if (!b64.isEmpty()) {
                        byte[] raw = Base64.decode(b64, Base64.DEFAULT);
                        Bitmap bmp = decodeCappedBitmap(raw, 2048);
                        if (bmp != null) {
                            if (lastFoundBmp != null && !lastFoundBmp.isRecycled()) {
                                lastFoundBmp.recycle();
                            }
                            lastFoundBmp = bmp;
                        }
                    }
                }
            }
        }
        return lastFoundBmp;
    }

    private static Bitmap decodeCappedBitmap(byte[] raw, int maxDim) {
        if (raw == null || raw.length == 0) return null;
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        BitmapFactory.decodeByteArray(raw, 0, raw.length, bounds);
        int rawMax = Math.max(bounds.outWidth, bounds.outHeight);
        int sample = 1;
        while (rawMax / (sample * 2) >= maxDim) {
            sample *= 2;
        }
        BitmapFactory.Options opts = new BitmapFactory.Options();
        opts.inSampleSize = sample;
        opts.inPreferredConfig = Bitmap.Config.ARGB_8888;
        Bitmap bmp = BitmapFactory.decodeByteArray(raw, 0, raw.length, opts);
        if (bmp != null && Math.max(bmp.getWidth(), bmp.getHeight()) > maxDim) {
            float sc = (float) maxDim / (float) Math.max(bmp.getWidth(), bmp.getHeight());
            int nw = Math.max(1, Math.round(bmp.getWidth() * sc));
            int nh = Math.max(1, Math.round(bmp.getHeight() * sc));
            Bitmap scaled = Bitmap.createScaledBitmap(bmp, nw, nh, true);
            if (scaled != bmp) {
                bmp.recycle();
                bmp = scaled;
            }
        }
        return bmp;
    }

    /**
     * Step 4: Dynamic Corridor-based (cols x rows) Slicing + White (#FFFFFF) vs Transparent (Alpha=0) Matting + ZIP Packaging.
     */
    public static SliceResult sliceStickerSheet(
            Bitmap sheetRgb,
            List<String> phrases,
            String bgMode,
            int stickerSize,
            String usedModel) throws Exception {
        int count = (phrases != null && !phrases.isEmpty()) ? Math.max(1, Math.min(15, phrases.size())) : 15;
        int[] dims = getGridDimensions(count);
        return sliceStickerSheet(sheetRgb, phrases, bgMode, stickerSize, usedModel, dims[0], dims[1], count);
    }

    public static SliceResult sliceStickerSheet(
            Bitmap sheetRgb,
            List<String> phrases,
            String bgMode,
            int stickerSize,
            String usedModel,
            int cols,
            int rows,
            int stickerCount) throws Exception {
        return sliceStickerSheet(sheetRgb, phrases, bgMode, stickerSize, usedModel, cols, rows, stickerCount, null);
    }

    public static SliceResult sliceStickerSheet(
            Bitmap sheetRgb,
            List<String> phrases,
            String bgMode,
            int stickerSize,
            String usedModel,
            int cols,
            int rows,
            int stickerCount,
            Typeface captionTypeface) throws Exception {

        int safeCols = Math.max(1, cols);
        int safeRows = Math.max(1, rows);
        int safeCount = Math.max(1, Math.min(safeCols * safeRows, stickerCount));

        Bitmap cleaned = cleanOuterBorders(sheetRgb);
        int w = cleaned.getWidth();
        int h = cleaned.getHeight();
        int[] pixels = new int[w * h];
        cleaned.getPixels(pixels, 0, w, 0, 0, w, h);

        // Compute horizontal & vertical non-white density profiles
        double[] colNonWhite = new double[w];
        double[] rowNonWhite = new double[h];
        for (int y = 0; y < h; y++) {
            int rowOffset = y * w;
            int rowCount = 0;
            for (int x = 0; x < w; x++) {
                int c = pixels[rowOffset + x];
                int r = (c >> 16) & 0xFF;
                int g = (c >> 8) & 0xFF;
                int b = c & 0xFF;
                if (r < 240 || g < 240 || b < 240) {
                    rowCount++;
                    colNonWhite[x] += 1.0;
                }
            }
            rowNonWhite[y] = (double) rowCount / (double) w;
        }
        for (int x = 0; x < w; x++) {
            colNonWhite[x] /= (double) h;
        }

        int[] xSplits = (safeCols == 1) ? new int[]{0, w} : findSplitCorridors(colNonWhite, safeCols, w);
        int[] ySplits = (safeRows == 1) ? new int[]{0, h} : findSplitCorridors(rowNonWhite, safeRows, h);
        // Free large pixel & density arrays immediately to stay well under Android 17 MemoryLimiter
        pixels = null;
        colNonWhite = null;
        rowNonWhite = null;

        boolean transparent = "transparent".equalsIgnoreCase(bgMode);
        List<SlicedSticker> stickers = new ArrayList<>(safeCount);
        List<Bitmap> renderedCellsForSheet = new ArrayList<>(safeCount);

        for (int r = 0; r < safeRows; r++) {
            for (int c = 0; c < safeCols; c++) {
                int idx = r * safeCols + c;
                if (idx >= safeCount) break;
                int x0 = Math.max(0, Math.min(w - 1, xSplits[c]));
                int x1 = Math.max(x0 + 1, Math.min(w, xSplits[c + 1]));
                int y0 = Math.max(0, Math.min(h - 1, ySplits[r]));
                int y1 = Math.max(y0 + 1, Math.min(h, ySplits[r + 1]));

                String phrase = (phrases != null && idx < phrases.size()) ? phrases.get(idx) : ("sticker_" + (idx + 1));
                Bitmap cell = Bitmap.createBitmap(cleaned, x0, y0, x1 - x0, y1 - y0);
                Bitmap originalSticker;
                Bitmap squareSticker;

                if (captionTypeface != null) {
                    // Real on-device TTF font rendering: place crisp character in bottom 72% + actual TTF caption in top 28%
                    Bitmap charOnly = extractOriginalCell(cell, transparent);
                    int origDim = Math.max(360, Math.min(512, Math.max(charOnly.getWidth(), charOnly.getHeight())));
                    originalSticker = composeStickerWithCaption(charOnly, phrase, captionTypeface, origDim, transparent, idx);
                    if (charOnly != cell && !charOnly.isRecycled()) {
                        charOnly.recycle();
                    }
                    squareSticker = (stickerSize == origDim)
                            ? originalSticker
                            : Bitmap.createScaledBitmap(originalSticker, stickerSize, stickerSize, true);
                    renderedCellsForSheet.add(originalSticker);
                } else {
                    originalSticker = extractOriginalCell(cell, transparent);
                    squareSticker = fitCellToSquare(cell, stickerSize, transparent);
                }

                String safePhrase = sanitizeFilename(phrase);
                String fname = String.format("%02d_%s.png", idx + 1, safePhrase);
                byte[] sBytes = bitmapToPngBytes(squareSticker);
                byte[] origBytes = bitmapToPngBytes(originalSticker);
                int origW = originalSticker.getWidth();
                int origH = originalSticker.getHeight();
                stickers.add(new SlicedSticker(
                        idx + 1, fname, phrase, sBytes, origBytes, origW, origH));

                if (squareSticker != originalSticker && !squareSticker.isRecycled()) {
                    squareSticker.recycle();
                }
                if (captionTypeface == null && originalSticker != cell && !originalSticker.isRecycled()) {
                    originalSticker.recycle();
                }
                if (cell != cleaned && !cell.isRecycled()) {
                    cell.recycle();
                }
            }
        }

        Bitmap processedSheet;
        if (captionTypeface != null && !renderedCellsForSheet.isEmpty()) {
            processedSheet = composeGridPreviewSheet(renderedCellsForSheet, safeCols, safeRows, transparent);
            for (Bitmap b : renderedCellsForSheet) {
                if (b != null && !b.isRecycled()) b.recycle();
            }
            renderedCellsForSheet.clear();
        } else {
            processedSheet = transparent ? removeOuterWhiteToTransparent(cleaned, 240) : cleaned;
        }
        if (processedSheet != cleaned && cleaned != sheetRgb && !cleaned.isRecycled()) {
            cleaned.recycle();
        }
        Bitmap dispSheet = processedSheet;
        if (stickerSize <= 120 && safeCount >= 6) {
            int dw = Math.max(1, Math.round(processedSheet.getWidth() * 0.45f));
            int dh = Math.max(1, Math.round(processedSheet.getHeight() * 0.45f));
            dispSheet = Bitmap.createScaledBitmap(processedSheet, dw, dh, true);
        }

        byte[] rawSheetBytes = bitmapToPngBytes(sheetRgb);
        byte[] dispSheetBytes = bitmapToPngBytes(dispSheet);
        if (dispSheet != processedSheet && !dispSheet.isRecycled()) {
            dispSheet.recycle();
        }
        if (processedSheet != sheetRgb && !processedSheet.isRecycled()) {
            processedSheet.recycle();
        }
        byte[] zipBytes = buildZipBundle(dispSheetBytes, stickers);

        return new SliceResult(
                rawSheetBytes,
                dispSheetBytes,
                stickers,
                zipBytes,
                transparent ? "transparent" : "white",
                stickerSize,
                usedModel != null ? usedModel : "gemini-nano-banana-3"
        );
    }

    private static final int[] CAPTION_PALETTE = new int[]{
            Color.parseColor("#1E293B"), // Deep Charcoal
            Color.parseColor("#DC2626"), // Cheerful Red
            Color.parseColor("#2563EB"), // Royal Blue
            Color.parseColor("#D97706"), // Warm Amber
            Color.parseColor("#7C3AED"), // Vivid Purple
            Color.parseColor("#059669")  // Fresh Emerald
    };

    private static Bitmap composeStickerWithCaption(
            Bitmap charBitmap,
            String phrase,
            Typeface tf,
            int size,
            boolean transparent,
            int colorIdx) {
        Bitmap out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(out);
        if (!transparent) {
            canvas.drawColor(Color.WHITE);
        }

        float topBandH = size * 0.27f;
        float margin = size * 0.04f;
        float charTop = topBandH + size * 0.01f;
        float charAvailW = size - margin * 2f;
        float charAvailH = size - charTop - margin;

        if (charBitmap != null && charBitmap.getWidth() > 0 && charBitmap.getHeight() > 0) {
            float scale = Math.min(charAvailW / charBitmap.getWidth(), charAvailH / charBitmap.getHeight());
            int dw = Math.max(1, Math.round(charBitmap.getWidth() * scale));
            int dh = Math.max(1, Math.round(charBitmap.getHeight() * scale));
            int dx = Math.round((size - dw) / 2f);
            int dy = Math.round(charTop + (charAvailH - dh) / 2f);
            Paint imgPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
            canvas.drawBitmap(charBitmap, null, new Rect(dx, dy, dx + dw, dy + dh), imgPaint);
        }

        if (phrase != null && !phrase.trim().isEmpty()) {
            int fillColor = CAPTION_PALETTE[Math.abs(colorIdx) % CAPTION_PALETTE.length];
            drawStyledStickerCaption(canvas, phrase.trim(), tf, size, margin * 0.5f, topBandH, fillColor);
        }
        return out;
    }

    private static void drawStyledStickerCaption(
            Canvas canvas,
            String text,
            Typeface tf,
            float canvasW,
            float topY,
            float bandH,
            int fillColor) {
        float maxW = canvasW * 0.90f;
        Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        fillPaint.setTypeface(tf);
        fillPaint.setTextAlign(Paint.Align.CENTER);
        fillPaint.setColor(fillColor);

        // Split into 2 lines if long
        List<String> lines = splitCaptionLines(text);
        float textSize = (lines.size() > 1) ? (bandH * 0.44f) : (bandH * 0.62f);
        fillPaint.setTextSize(textSize);

        // Shrink text size until widest line fits within maxW
        for (int attempt = 0; attempt < 25; attempt++) {
            float widest = 0f;
            for (String ln : lines) {
                widest = Math.max(widest, fillPaint.measureText(ln));
            }
            if (widest <= maxW || textSize <= canvasW * 0.055f) break;
            textSize *= 0.92f;
            fillPaint.setTextSize(textSize);
        }

        // Outer white die-cut sticker halo
        Paint outerWhite = new Paint(fillPaint);
        outerWhite.setStyle(Paint.Style.STROKE);
        outerWhite.setStrokeJoin(Paint.Join.ROUND);
        outerWhite.setStrokeCap(Paint.Cap.ROUND);
        outerWhite.setStrokeWidth(Math.max(6f, textSize * 0.24f));
        outerWhite.setColor(Color.WHITE);

        // Crisp dark contrast outline
        Paint innerOutline = new Paint(fillPaint);
        innerOutline.setStyle(Paint.Style.STROKE);
        innerOutline.setStrokeJoin(Paint.Join.ROUND);
        innerOutline.setStrokeCap(Paint.Cap.ROUND);
        innerOutline.setStrokeWidth(Math.max(2.5f, textSize * 0.09f));
        innerOutline.setColor(Color.parseColor("#0F172A"));

        Paint.FontMetrics fm = fillPaint.getFontMetrics();
        float lineH = (fm.descent - fm.ascent) * 1.04f;
        float totalH = lineH * lines.size();
        float startY = topY + (bandH - totalH) / 2f - fm.ascent;
        float cx = canvasW / 2f;

        for (int i = 0; i < lines.size(); i++) {
            float y = startY + i * lineH;
            String ln = lines.get(i);
            canvas.drawText(ln, cx, y, outerWhite);
            canvas.drawText(ln, cx, y, innerOutline);
            canvas.drawText(ln, cx, y, fillPaint);
        }
    }

    private static List<String> splitCaptionLines(String text) {
        List<String> lines = new ArrayList<>();
        if (text.length() <= 8) {
            lines.add(text);
            return lines;
        }
        int mid = text.length() / 2;
        int bestSpace = -1;
        int bestDist = Integer.MAX_VALUE;
        for (int i = 1; i < text.length() - 1; i++) {
            if (text.charAt(i) == ' ') {
                int d = Math.abs(i - mid);
                if (d < bestDist) {
                    bestDist = d;
                    bestSpace = i;
                }
            }
        }
        if (bestSpace > 0) {
            lines.add(text.substring(0, bestSpace).trim());
            lines.add(text.substring(bestSpace + 1).trim());
        } else if (text.length() > 10) {
            lines.add(text.substring(0, mid));
            lines.add(text.substring(mid));
        } else {
            lines.add(text);
        }
        return lines;
    }

    private static Bitmap composeGridPreviewSheet(List<Bitmap> cells, int cols, int rows, boolean transparent) {
        int cellDim = 320;
        int gap = 16;
        int outW = cols * cellDim + (cols + 1) * gap;
        int outH = rows * cellDim + (rows + 1) * gap;
        Bitmap sheet = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(sheet);
        if (!transparent) {
            canvas.drawColor(Color.WHITE);
        }
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        for (int i = 0; i < cells.size(); i++) {
            int r = i / cols;
            int c = i % cols;
            int x = gap + c * (cellDim + gap);
            int y = gap + r * (cellDim + gap);
            canvas.drawBitmap(cells.get(i), null, new Rect(x, y, x + cellDim, y + cellDim), paint);
        }
        return sheet;
    }

    private static Bitmap cleanOuterBorders(Bitmap src) {
        Bitmap out = src.copy(Bitmap.Config.ARGB_8888, true);
        int w = out.getWidth();
        int h = out.getHeight();
        Canvas canvas = new Canvas(out);
        Paint whitePaint = new Paint();
        whitePaint.setColor(Color.WHITE);
        whitePaint.setStyle(Paint.Style.FILL);
        int padX = Math.max(4, w / 100);
        int padY = Math.max(4, h / 100);
        canvas.drawRect(0, 0, w, padY, whitePaint);
        canvas.drawRect(0, h - padY, w, h, whitePaint);
        canvas.drawRect(0, 0, padX, h, whitePaint);
        canvas.drawRect(w - padX, 0, w, h, whitePaint);
        return out;
    }

    private static int[] findSplitCorridors(double[] profile, int numCells, int totalLen) {
        int[] splits = new int[numCells + 1];
        splits[0] = 0;
        splits[numCells] = totalLen;
        double step = (double) totalLen / (double) numCells;
        int win = Math.max(8, (int) (step * 0.18));

        for (int i = 1; i < numCells; i++) {
            int expected = (int) Math.round(i * step);
            int lo = Math.max(1, expected - win);
            int hi = Math.min(totalLen - 2, expected + win);
            int bestPos = expected;
            double bestScore = Double.MAX_VALUE;
            for (int pos = lo; pos <= hi; pos++) {
                // Smooth window average of 5 pixels
                double sum = 0;
                int cnt = 0;
                for (int d = -2; d <= 2; d++) {
                    int p = pos + d;
                    if (p >= 0 && p < totalLen) {
                        sum += profile[p];
                        cnt++;
                    }
                }
                double avg = sum / Math.max(1, cnt);
                if (avg < bestScore) {
                    bestScore = avg;
                    bestPos = pos;
                }
            }
            splits[i] = bestPos;
        }
        return splits;
    }

    private static Bitmap extractOriginalCell(Bitmap cellRgb, boolean transparent) {
        int w = cellRgb.getWidth();
        int h = cellRgb.getHeight();
        int[] pixels = new int[w * h];
        cellRgb.getPixels(pixels, 0, w, 0, 0, w, h);

        int minX = w, minY = h, maxX = -1, maxY = -1;
        for (int y = 0; y < h; y++) {
            int rowOff = y * w;
            for (int x = 0; x < w; x++) {
                int c = pixels[rowOff + x];
                int r = (c >> 16) & 0xFF;
                int g = (c >> 8) & 0xFF;
                int b = c & 0xFF;
                if (r < 242 || g < 242 || b < 242) {
                    if (x < minX) minX = x;
                    if (x > maxX) maxX = x;
                    if (y < minY) minY = y;
                    if (y > maxY) maxY = y;
                }
            }
        }

        Bitmap content;
        if (maxX >= minX && maxY >= minY) {
            int pad = 8;
            int x0 = Math.max(0, minX - pad);
            int y0 = Math.max(0, minY - pad);
            int x1 = Math.min(w, maxX + 1 + pad);
            int y1 = Math.min(h, maxY + 1 + pad);
            content = Bitmap.createBitmap(cellRgb, x0, y0, Math.max(1, x1 - x0), Math.max(1, y1 - y0));
        } else {
            content = cellRgb;
        }
        return transparent ? removeOuterWhiteToTransparent(content, 240) : content;
    }

    private static Bitmap fitCellToSquare(Bitmap cellRgb, int targetSize, boolean transparent) {
        int w = cellRgb.getWidth();
        int h = cellRgb.getHeight();
        int[] pixels = new int[w * h];
        cellRgb.getPixels(pixels, 0, w, 0, 0, w, h);

        int minX = w, minY = h, maxX = -1, maxY = -1;
        for (int y = 0; y < h; y++) {
            int rowOff = y * w;
            for (int x = 0; x < w; x++) {
                int c = pixels[rowOff + x];
                int r = (c >> 16) & 0xFF;
                int g = (c >> 8) & 0xFF;
                int b = c & 0xFF;
                if (r < 242 || g < 242 || b < 242) {
                    if (x < minX) minX = x;
                    if (x > maxX) maxX = x;
                    if (y < minY) minY = y;
                    if (y > maxY) maxY = y;
                }
            }
        }

        Bitmap content;
        if (maxX >= minX && maxY >= minY) {
            int pad = 4;
            int x0 = Math.max(0, minX - pad);
            int y0 = Math.max(0, minY - pad);
            int x1 = Math.min(w, maxX + 1 + pad);
            int y1 = Math.min(h, maxY + 1 + pad);
            content = Bitmap.createBitmap(cellRgb, x0, y0, Math.max(1, x1 - x0), Math.max(1, y1 - y0));
        } else {
            content = cellRgb;
        }

        if (transparent) {
            content = removeOuterWhiteToTransparent(content, 240);
        }

        int cw = content.getWidth();
        int ch = content.getHeight();
        int usable = Math.max(16, Math.round(targetSize * 0.88f));
        float scale = Math.min((float) usable / (float) cw, (float) usable / (float) ch);
        int nw = Math.max(1, Math.round(cw * scale));
        int nh = Math.max(1, Math.round(ch * scale));

        Bitmap resized = Bitmap.createScaledBitmap(content, nw, nh, true);
        Bitmap canvasBmp = Bitmap.createBitmap(targetSize, targetSize, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(canvasBmp);
        if (!transparent) {
            canvas.drawColor(Color.WHITE);
        } else {
            canvasBmp.eraseColor(Color.TRANSPARENT);
        }
        int left = (targetSize - nw) / 2;
        int top = (targetSize - nh) / 2;
        Paint p = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG);
        canvas.drawBitmap(resized, left, top, p);
        return canvasBmp;
    }

    /**
     * Border-connected BFS Flood-Fill that removes only outer white background pixels to transparent (alpha=0),
     * preserving white inside the character (eyes, teeth, white hoodies, pillows, etc.).
     */
    public static Bitmap removeOuterWhiteToTransparent(Bitmap src, int threshold) {
        int w = src.getWidth();
        int h = src.getHeight();
        int[] pixels = new int[w * h];
        src.getPixels(pixels, 0, w, 0, 0, w, h);

        boolean[] isWhite = new boolean[w * h];
        for (int i = 0; i < pixels.length; i++) {
            int c = pixels[i];
            int r = (c >> 16) & 0xFF;
            int g = (c >> 8) & 0xFF;
            int b = c & 0xFF;
            isWhite[i] = (r >= threshold && g >= threshold && b >= threshold);
        }

        boolean[] visited = new boolean[w * h];
        ArrayDeque<Integer> queue = new ArrayDeque<>(w * 2 + h * 2);

        for (int x = 0; x < w; x++) {
            int topIdx = x;
            if (isWhite[topIdx] && !visited[topIdx]) {
                visited[topIdx] = true;
                queue.add(topIdx);
            }
            int botIdx = (h - 1) * w + x;
            if (isWhite[botIdx] && !visited[botIdx]) {
                visited[botIdx] = true;
                queue.add(botIdx);
            }
        }
        for (int y = 0; y < h; y++) {
            int leftIdx = y * w;
            if (isWhite[leftIdx] && !visited[leftIdx]) {
                visited[leftIdx] = true;
                queue.add(leftIdx);
            }
            int rightIdx = y * w + (w - 1);
            if (isWhite[rightIdx] && !visited[rightIdx]) {
                visited[rightIdx] = true;
                queue.add(rightIdx);
            }
        }

        while (!queue.isEmpty()) {
            int idx = queue.poll();
            int cy = idx / w;
            int cx = idx % w;

            if (cy > 0) {
                int nIdx = idx - w;
                if (!visited[nIdx] && isWhite[nIdx]) {
                    visited[nIdx] = true;
                    queue.add(nIdx);
                }
            }
            if (cy < h - 1) {
                int nIdx = idx + w;
                if (!visited[nIdx] && isWhite[nIdx]) {
                    visited[nIdx] = true;
                    queue.add(nIdx);
                }
            }
            if (cx > 0) {
                int nIdx = idx - 1;
                if (!visited[nIdx] && isWhite[nIdx]) {
                    visited[nIdx] = true;
                    queue.add(nIdx);
                }
            }
            if (cx < w - 1) {
                int nIdx = idx + 1;
                if (!visited[nIdx] && isWhite[nIdx]) {
                    visited[nIdx] = true;
                    queue.add(nIdx);
                }
            }
        }

        for (int i = 0; i < pixels.length; i++) {
            if (visited[i]) {
                pixels[i] = 0x00000000;
            }
        }

        Bitmap out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        out.setPixels(pixels, 0, w, 0, 0, w, h);
        return out;
    }

    public static byte[] buildZipBundle(byte[] sheetPngBytes, List<SlicedSticker> stickers) throws Exception {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        ZipOutputStream zos = new ZipOutputStream(bos);

        ZipEntry sheetEntry = new ZipEntry("step3_sticker_sheet.png");
        zos.putNextEntry(sheetEntry);
        zos.write(sheetPngBytes);
        zos.closeEntry();

        for (SlicedSticker st : stickers) {
            ZipEntry entry = new ZipEntry("stickers/" + st.filename);
            zos.putNextEntry(entry);
            zos.write(st.pngBytes);
            zos.closeEntry();
        }
        zos.finish();
        zos.close();
        return bos.toByteArray();
    }

    public static byte[] bitmapToPngBytes(Bitmap bmp) {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        bmp.compress(Bitmap.CompressFormat.PNG, 100, bos);
        return bos.toByteArray();
    }

    public static byte[] bitmapToJpegBytes(Bitmap bmp, int quality) {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        bmp.compress(Bitmap.CompressFormat.JPEG, quality, bos);
        return bos.toByteArray();
    }

    private static String sanitizeFilename(String s) {
        if (s == null || s.trim().isEmpty()) return "sticker";
        String cleaned = s.trim().replaceAll("[\\\\/:*?\"<>|\\s]+", "_");
        if (cleaned.length() > 24) {
            cleaned = cleaned.substring(0, 24);
        }
        return cleaned.isEmpty() ? "sticker" : cleaned;
    }

    private static String postJson(String urlStr, String jsonBody, int timeoutMs) throws Exception {
        URL url = new URL(urlStr);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod("POST");
        conn.setConnectTimeout(20000);
        conn.setReadTimeout(timeoutMs);
        conn.setDoOutput(true);
        conn.setRequestProperty("Content-Type", "application/json; charset=utf-8");

        byte[] outBytes = jsonBody.getBytes(StandardCharsets.UTF_8);
        OutputStream os = conn.getOutputStream();
        os.write(outBytes);
        os.flush();
        os.close();

        int code = conn.getResponseCode();
        String respBody = readStream(code >= 200 && code < 300 ? conn.getInputStream() : conn.getErrorStream());
        if (code < 200 || code >= 300) {
            throw new RuntimeException("HTTP " + code + ": " + extractErrorMessage(respBody));
        }
        return respBody;
    }

    private static String readStream(InputStream is) throws Exception {
        if (is == null) return "";
        BufferedReader br = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8));
        StringBuilder sb = new StringBuilder();
        String line;
        while ((line = br.readLine()) != null) {
            sb.append(line).append('\n');
        }
        br.close();
        return sb.toString();
    }

    private static String extractErrorMessage(String body) {
        if (body == null || body.isEmpty()) return "Unknown error";
        try {
            JSONObject obj = new JSONObject(body);
            JSONObject err = obj.optJSONObject("error");
            if (err != null) {
                return err.optString("message", body);
            }
        } catch (Exception ignored) {
        }
        return body.length() > 240 ? body.substring(0, 240) : body;
    }
}
