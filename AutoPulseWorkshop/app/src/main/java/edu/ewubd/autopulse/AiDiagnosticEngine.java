package edu.ewubd.autopulse;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class AiDiagnosticEngine {

    // Loaded from gitignored local.properties via BuildConfig at compile time
    private static final String GEMINI_API_KEY = BuildConfig.GEMINI_API_KEY;

    public static class DiagnosisResult {
        public String primaryIssue;
        public int confidencePercent;
        public String urgencyLevel;
        public String recommendedService;
        public int recommendedPriority;
        public String estimatedCostRange;
        public String estimatedDuration;
        public String explanation;
        public String engineMode;
    }

    public interface DiagnosisCallback {
        void onResult(DiagnosisResult result);
        void onError(String errorMessage);
    }

    private static class FaultProfile {
        String title;
        String serviceCategory;
        int priority;
        String urgency;
        String costRange;
        String duration;
        String advice;
        String[] keywords;
        double[] weights;

        FaultProfile(String title, String serviceCategory, int priority, String urgency,
                     String costRange, String duration, String advice,
                     String[] keywords, double[] weights) {
            this.title = title;
            this.serviceCategory = serviceCategory;
            this.priority = priority;
            this.urgency = urgency;
            this.costRange = costRange;
            this.duration = duration;
            this.advice = advice;
            this.keywords = keywords;
            this.weights = weights;
        }
    }

    private static final List<FaultProfile> PROFILES = new ArrayList<>();

    static {
        PROFILES.add(new FaultProfile(
                "Emergency Breakdown / Roadside Immobilization",
                "Emergency Roadside SOS",
                ServiceBooking.PRIORITY_EMERGENCY_SOS,
                "CRITICAL - STOP DRIVING",
                "2,200 - 4,500 BDT",
                "30 - 45 mins dispatch",
                "Immediate safety hazard detected. Park safely, turn on hazard lights, and dispatch an AutoPulse mobile mechanic/tow unit.",
                new String[]{"tow", "stranded", "highway", "smoke", "fire", "won't move", "accident", "stalled", "dead on road", "emergency", "burst"},
                new double[]{3.5, 3.5, 2.5, 3.2, 4.0, 3.0, 3.5, 3.0, 3.5, 3.5, 3.0}
        ));

        PROFILES.add(new FaultProfile(
                "Brake Pad & Rotor Wear / Hydraulic Pressure Loss",
                "Brake Pad & Suspension Repair",
                ServiceBooking.PRIORITY_EXPRESS,
                "CRITICAL - INSPECT TODAY",
                "2,800 - 4,800 BDT",
                "90 mins",
                "Squeaking, grinding, or spongy brake pedal indicates worn friction pads or air/leak in brake lines. Avoid high-speed braking.",
                new String[]{"brake", "braking", "squeak", "squeal", "grind", "grinding", "pedal", "soft", "spongy", "abs", "stop", "disc", "rotor"},
                new double[]{3.5, 3.2, 2.8, 2.8, 3.0, 3.0, 2.5, 2.0, 2.8, 2.5, 1.5, 2.2, 2.5}
        ));

        PROFILES.add(new FaultProfile(
                "Battery Discharge / Alternator Charging Fault",
                "Battery & Alternator Replacement",
                ServiceBooking.PRIORITY_EXPRESS,
                "INSPECT SOON (24h)",
                "3,000 - 8,500 BDT",
                "60 mins",
                "Rapid clicking or slow cranking points to a weak 12V battery, corroded terminals, or failing alternator charging circuit.",
                new String[]{"battery", "start", "starting", "crank", "click", "clicking", "alternator", "dim", "headlight", "dead", "jump", "voltage"},
                new double[]{3.5, 2.2, 2.2, 3.0, 2.8, 2.8, 3.5, 2.2, 1.8, 2.4, 2.5, 2.5}
        ));

        PROFILES.add(new FaultProfile(
                "Engine Misfire, Knocking or Overheating Risk",
                "Engine & Transmission Diagnostics",
                ServiceBooking.PRIORITY_EXPRESS,
                "CRITICAL - INSPECT TODAY",
                "3,800 - 7,500 BDT",
                "120 mins",
                "Engine knocking, rough idle, check-engine light, or temperature spike requires OBD-II ECU scan, spark plug/coil & coolant inspection.",
                new String[]{"engine", "check engine", "knock", "knocking", "misfire", "rough", "idle", "overheat", "heat", "temperature", "coolant", "cel", "rpm", "jerking"},
                new double[]{3.0, 3.8, 3.2, 3.2, 3.5, 2.4, 2.4, 3.5, 2.2, 2.5, 2.8, 3.0, 2.0, 2.6}
        ));

        PROFILES.add(new FaultProfile(
                "AC Refrigerant Leak or Blower Compressor Issue",
                "AC Cooling & Electrical Systems",
                ServiceBooking.PRIORITY_STANDARD,
                "INSPECT SOON (2-3 Days)",
                "2,400 - 5,200 BDT",
                "90 mins",
                "Warm cabin air, weak airflow, or musty odor typically stems from low R134a refrigerant, clogged cabin filter, or compressor clutch wear.",
                new String[]{"ac", "a/c", "air", "warm", "hot", "cooling", "cool", "compressor", "blower", "smell", "cabin", "gas", "fan"},
                new double[]{3.6, 3.6, 1.8, 2.8, 2.0, 3.0, 2.5, 3.2, 2.8, 2.0, 2.0, 2.0, 2.2}
        ));

        PROFILES.add(new FaultProfile(
                "Wheel Alignment, Balancing & Tire Wear",
                "Tire, Wheel Alignment & Balancing",
                ServiceBooking.PRIORITY_STANDARD,
                "INSPECT SOON (2-3 Days)",
                "1,500 - 3,000 BDT",
                "60 mins",
                "Steering pull or steering-wheel vibration at 60-100 km/h signals out-of-balance tires, camber misalignment, or worn tie-rod ends.",
                new String[]{"tire", "tyre", "wheel", "vibrate", "vibration", "shake", "shaking", "pull", "pulling", "alignment", "steering", "flat", "puncture", "80"},
                new double[]{3.2, 3.2, 2.8, 3.0, 3.0, 2.8, 2.8, 2.6, 2.6, 3.5, 2.6, 3.2, 3.5, 2.0}
        ));

        PROFILES.add(new FaultProfile(
                "Suspension Bushings / Shock Absorber Fatigue",
                "Brake Pad & Suspension Repair",
                ServiceBooking.PRIORITY_STANDARD,
                "INSPECT SOON (3-5 Days)",
                "3,000 - 6,500 BDT",
                "120 mins",
                "Clunking over speed bumps or bouncy ride indicates worn shock absorbers, stabilizer links, or lower arm bushings.",
                new String[]{"suspension", "shock", "bump", "bumps", "clunk", "thud", "bounce", "bouncy", "noise", "underbody", "bush"},
                new double[]{3.6, 3.2, 2.6, 2.6, 3.0, 2.8, 2.6, 2.6, 1.5, 2.4, 2.8}
        ));

        PROFILES.add(new FaultProfile(
                "Scheduled Oil, Filter & Fluid Maintenance",
                "Periodic Maintenance (Oil & Filter)",
                ServiceBooking.PRIORITY_STANDARD,
                "ROUTINE MAINTENANCE",
                "2,200 - 3,500 BDT",
                "60 mins",
                "Routine engine oil, oil filter, air filter, and multi-point fluid top-up keeps fuel economy optimal and prevents premature wear.",
                new String[]{"oil", "service", "maintenance", "filter", "routine", "mileage", "kilometer", "km", "change", "tune", "periodic"},
                new double[]{3.2, 2.4, 3.0, 2.8, 2.8, 2.4, 2.0, 2.0, 2.2, 2.5, 3.2}
        ));

        PROFILES.add(new FaultProfile(
                "Exterior Paint Protection & Interior Deep Detailing",
                "Full Body Wash & Ceramic Detailing",
                ServiceBooking.PRIORITY_STANDARD,
                "ROUTINE MAINTENANCE",
                "1,400 - 2,800 BDT",
                "75 mins",
                "Foam wash, underbody degreasing, interior sanitization, and hydrophobic wax/ceramic coat restores showroom shine.",
                new String[]{"wash", "clean", "dirty", "interior", "polish", "wax", "ceramic", "detail", "detailing", "stain", "dust"},
                new double[]{3.5, 2.8, 2.8, 2.5, 3.0, 3.0, 3.2, 3.0, 3.0, 2.4, 2.2}
        ));
    }

    private static final ExecutorService aiExecutor = Executors.newSingleThreadExecutor();

    public static DiagnosisResult diagnoseLocal(String symptomText, int mileageKm, String fuelType) {
        String text = symptomText == null ? "" : symptomText.toLowerCase().trim();

        FaultProfile best = PROFILES.get(7);
        double bestScore = 0.0;
        double secondScore = 0.0;

        for (FaultProfile fp : PROFILES) {
            double score = 0.0;
            for (int i = 0; i < fp.keywords.length; i++) {
                if (text.contains(fp.keywords[i])) {
                    score += fp.weights[i];
                }
            }
            if (mileageKm >= 70000 && (fp.title.contains("Suspension") || fp.title.contains("Brake") || fp.title.contains("Engine"))) {
                score += 0.6;
            }
            if (fuelType != null && fuelType.toLowerCase().contains("hybrid") && fp.title.contains("Battery")) {
                score += 0.5;
            }
            if (score > bestScore) {
                secondScore = bestScore;
                bestScore = score;
                best = fp;
            } else if (score > secondScore) {
                secondScore = score;
            }
        }

        int confidence;
        if (bestScore <= 0.6) {
            confidence = 68;
        } else {
            double margin = bestScore - secondScore;
            confidence = (int) Math.min(97, Math.max(72, Math.round(70 + bestScore * 3.5 + margin * 2.5)));
        }

        DiagnosisResult res = new DiagnosisResult();
        res.primaryIssue = best.title;
        res.confidencePercent = confidence;
        res.urgencyLevel = best.urgency;
        res.recommendedService = best.serviceCategory;
        res.recommendedPriority = best.priority;
        res.estimatedCostRange = best.costRange;
        res.estimatedDuration = best.duration;
        res.engineMode = "AutoPulse AI Classifier";
        res.explanation = best.advice;
        return res;
    }

    public static void diagnoseAsync(Context context, String symptomText, int mileageKm, String fuelType, DiagnosisCallback callback) {
        Handler mainHandler = new Handler(Looper.getMainLooper());

        aiExecutor.execute(() -> {
            if (GEMINI_API_KEY == null || GEMINI_API_KEY.trim().isEmpty()) {
                mainHandler.post(() -> callback.onError("AI service is not configured. Please try again later."));
                return;
            }

            if (!NetworkChangeReceiver.isOnline(context)) {
                mainHandler.post(() -> callback.onError("No internet connection. Please check your network and try again later."));
                return;
            }

            String cloudSummary = callGeminiDiagnose(GEMINI_API_KEY, symptomText, mileageKm, fuelType);
            if (cloudSummary == null || cloudSummary.trim().isEmpty()) {
                mainHandler.post(() -> callback.onError("No response from AI service right now. Please try again later."));
                return;
            }

            DiagnosisResult local = diagnoseLocal(symptomText, mileageKm, fuelType);
            local.explanation = cloudSummary.trim();
            local.engineMode = "Gemini AI Diagnostic Assistant";
            local.confidencePercent = Math.min(98, local.confidencePercent + 4);

            mainHandler.post(() -> callback.onResult(local));
        });
    }

    private static String callGeminiDiagnose(String apiKey, String symptomText, int mileageKm, String fuelType) {
        String[] models = {"gemini-3.5-flash-lite", "gemini-3.5-flash"};
        for (String model : models) {
            String reply = callGeminiModel(apiKey, model, symptomText, mileageKm, fuelType);
            if (reply != null && !reply.isEmpty()) {
                return reply;
            }
        }
        return null;
    }

    private static String callGeminiModel(String apiKey, String model, String symptomText, int mileageKm, String fuelType) {
        HttpURLConnection conn = null;
        try {
            String endpoint = "https://generativelanguage.googleapis.com/v1beta/models/"
                    + model + ":generateContent?key=" + apiKey;

            URL url = new URL(endpoint);
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
            conn.setConnectTimeout(10000);
            conn.setReadTimeout(15000);
            conn.setDoOutput(true);

            String prompt = "You are an expert automotive master technician in Dhaka, Bangladesh. "
                    + "Vehicle: " + fuelType + ", mileage " + mileageKm + " km. "
                    + "Driver symptom: \"" + symptomText + "\". "
                    + "Give a concise 3-bullet diagnostic summary: (1) Likely root cause, (2) Safety risk, (3) Recommended workshop check.";

            JSONObject textPart = new JSONObject();
            textPart.put("text", prompt);
            JSONArray parts = new JSONArray();
            parts.put(textPart);
            JSONObject content = new JSONObject();
            content.put("role", "user");
            content.put("parts", parts);
            JSONArray contents = new JSONArray();
            contents.put(content);
            JSONObject body = new JSONObject();
            body.put("contents", contents);

            try (OutputStream os = conn.getOutputStream()) {
                os.write(body.toString().getBytes(StandardCharsets.UTF_8));
            }

            if (conn.getResponseCode() == 200) {
                BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8));
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    sb.append(line);
                }
                JSONObject json = new JSONObject(sb.toString());
                JSONArray candidates = json.optJSONArray("candidates");
                if (candidates != null && candidates.length() > 0) {
                    JSONObject c0 = candidates.getJSONObject(0);
                    JSONObject cContent = c0.optJSONObject("content");
                    if (cContent != null) {
                        JSONArray cParts = cContent.optJSONArray("parts");
                        if (cParts != null && cParts.length() > 0) {
                            return cParts.getJSONObject(0).optString("text", "").trim();
                        }
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            if (conn != null) conn.disconnect();
        }
        return null;
    }
}
