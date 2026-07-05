package com.gazlaws.codeboard;

import android.os.Handler;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Minimal OpenAI-compatible chat-completions client behind the {p1}..{p6} AI reword keys. One
 * class covers OpenAI, Groq, OpenRouter and any other server exposing
 * POST {base}/chat/completions with a Bearer key: they differ only by base URL, key and model.
 * (Same approach as DictateKeyboard's OpenAiCompatibleClient, including its lesson that some
 * gateways report errors as HTTP 200 with an {"error": ...} envelope and an empty choices array.)
 *
 * Each request is a {system, user} pair: the editable system prompt (the "reply with only the
 * text" discipline) plus a user turn of "prompt + selection". Reasoning-capable models are asked
 * to think as little as possible via reasoning_effort, chosen per model and stepped down to "off"
 * (no field) if a value is rejected, so a fast reply is the default and plain models are untouched.
 * Runs on its own thread and fires exactly one Callback method afterwards, on the given Handler.
 */
public final class AiRewordClient {

    public interface Callback {
        void onResult(String text);
        void onError(String message);
    }

    /** Optional sink for human-readable progress/diagnostic lines (the settings "Request log"). */
    public interface Logger {
        void log(String line);
    }

    private static final int CONNECT_TIMEOUT_MS = 15000;
    private static final int READ_TIMEOUT_MS = 90000;
    private static final int ERROR_SNIPPET_CHARS = 200;

    private AiRewordClient() {
        // static-only
    }

    /** An HTTP-level API error carrying the status so the caller can drive the reasoning fallback. */
    private static final class ApiException extends Exception {
        final int status;
        ApiException(int status, String message) {
            super(message);
            this.status = status;
        }
    }

    /** Sends one rewording request (with automatic reasoning fallback) on a background thread. */
    public static void reword(final String baseUrl, final String apiKey, final String model,
                              final String systemPrompt, final String reasoningSetting,
                              final String prompt, final String selection,
                              final Handler main, final Logger logger, final Callback callback) {
        new Thread(new Runnable() {
            @Override
            public void run() {
                // Post every log line back to the main thread so the logger can touch prefs/UI safely.
                final Logger safeLogger = new Logger() {
                    @Override
                    public void log(final String line) {
                        if (logger != null) {
                            main.post(new Runnable() {
                                @Override
                                public void run() {
                                    logger.log(line);
                                }
                            });
                        }
                    }
                };
                try {
                    final String result = requestWithFallback(baseUrl, apiKey, model, systemPrompt,
                            reasoningSetting, prompt, selection, safeLogger);
                    main.post(new Runnable() {
                        @Override
                        public void run() {
                            callback.onResult(result);
                        }
                    });
                } catch (final Exception e) {
                    Log.e("AiRewordClient", "reword failed: " + e);
                    final String message =
                            e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
                    safeLogger.log("error: " + message);
                    main.post(new Runnable() {
                        @Override
                        public void run() {
                            callback.onError(message);
                        }
                    });
                }
            }
        }, "ai-reword").start();
    }

    /** Runs the request, stepping the reasoning_effort down the chain on a reasoning-related 400. */
    private static String requestWithFallback(String baseUrl, String apiKey, String model,
                                              String systemPrompt, String reasoningSetting,
                                              String prompt, String selection, Logger logger)
            throws Exception {
        List<String> chain = resolveChain(model, reasoningSetting);
        Exception last = null;
        for (int i = 0; i < chain.size(); i++) {
            String effort = chain.get(i);
            logger.log("model=" + model + " reasoning=" + labelOf(effort));
            try {
                return attempt(baseUrl, apiKey, model, systemPrompt, prompt, selection, effort, logger);
            } catch (ApiException e) {
                last = e;
                boolean reasoningRejected = (e.status == 400 || e.status == 422)
                        && e.getMessage() != null
                        && e.getMessage().toLowerCase(Locale.US).contains("reasoning");
                if (reasoningRejected && i < chain.size() - 1) {
                    logger.log("reasoning=" + labelOf(effort) + " not accepted, trying "
                            + labelOf(chain.get(i + 1)));
                    continue;
                }
                throw e;
            }
        }
        throw last == null ? new Exception("No request attempted") : last;
    }

    private static String labelOf(String effort) {
        return effort == null ? "off" : effort;
    }

    /**
     * The ordered list of reasoning_effort values to try (null = send no field, "off").
     * A user override is used verbatim (no fallback). On "auto", a KNOWN model starts at its best
     * value and then falls straight back to off, a plain model sends no field at all, and an
     * unknown model walks the whole none -> minimal -> low -> off ladder so nothing is stranded.
     */
    private static List<String> resolveChain(String model, String reasoningSetting) {
        List<String> chain = new ArrayList<>();
        String setting = reasoningSetting == null
                ? "auto" : reasoningSetting.trim().toLowerCase(Locale.US);
        if (!setting.equals("auto")) {
            chain.add(setting.equals("off") ? null : setting);
            return chain;
        }
        String known = knownReasoningDefault(model);
        if (known == null) {
            chain.add("none");
            chain.add("minimal");
            chain.add("low");
            chain.add(null);
        } else if (known.equals("off")) {
            chain.add(null);
        } else {
            chain.add(known);
            chain.add(null);
        }
        return chain;
    }

    /**
     * Best-effort map from a model name to its lowest-reasoning value: "none", "minimal", "low",
     * or "off" for plain (non-reasoning) models, or null when the model is unrecognised. Wrong
     * guesses self-correct via the fallback chain and cost at most one extra request, once.
     */
    private static String knownReasoningDefault(String model) {
        if (model == null) {
            return null;
        }
        String m = model.toLowerCase(Locale.US);
        int slash = m.lastIndexOf('/');
        if (slash >= 0) {
            m = m.substring(slash + 1); // drop vendor prefixes like "openai/"
        }
        // Plain (non-reasoning) families: never send reasoning_effort (they reject it).
        if (m.startsWith("gpt-4o") || m.startsWith("gpt-4-") || m.startsWith("gpt-4.")
                || m.startsWith("gpt-3") || m.startsWith("chatgpt")
                || m.contains("llama") || m.contains("mixtral") || m.contains("gemma")
                || m.contains("mistral")) {
            return "off";
        }
        // Supports "none": gpt-5.1 and newer, plus Groq's Qwen reasoning models.
        if (m.contains("gpt-5.1") || m.contains("gpt-5.2") || m.contains("gpt-5.3")
                || m.contains("gpt-5.4") || m.contains("gpt-5.5") || m.contains("gpt-5.6")
                || m.contains("gpt-5.7") || m.contains("gpt-5.8") || m.contains("gpt-5.9")
                || m.contains("gpt-6") || m.contains("gpt-7") || m.contains("qwen")) {
            return "none";
        }
        // Original GPT-5 family (gpt-5, -mini, -nano, -codex): supports "minimal", not "none".
        if (m.contains("gpt-5")) {
            return "minimal";
        }
        // Reasoning models whose floor is "low": OpenAI o-series, Groq gpt-oss, DeepSeek-R, QwQ.
        if (m.startsWith("o1") || m.startsWith("o3") || m.startsWith("o4") || m.startsWith("o5")
                || m.contains("gpt-oss") || m.contains("deepseek-r") || m.contains("qwq")) {
            return "low";
        }
        return null; // unknown: let the full chain settle it
    }

    private static String attempt(String baseUrl, String apiKey, String model, String systemPrompt,
                                  String prompt, String selection, String reasoningEffort,
                                  Logger logger) throws Exception {
        JSONArray messages = new JSONArray();
        if (systemPrompt != null && !systemPrompt.trim().isEmpty()) {
            JSONObject sys = new JSONObject();
            sys.put("role", "system");
            sys.put("content", systemPrompt.trim());
            messages.put(sys);
        }
        JSONObject user = new JSONObject();
        user.put("role", "user");
        user.put("content", prompt + "\n\n" + selection);
        messages.put(user);

        JSONObject body = new JSONObject();
        body.put("model", model);
        body.put("messages", messages);
        if (reasoningEffort != null) {
            body.put("reasoning_effort", reasoningEffort);
        }

        String endpoint = (baseUrl.endsWith("/") ? baseUrl : baseUrl + "/") + "chat/completions";
        HttpURLConnection conn = (HttpURLConnection) new URL(endpoint).openConnection();
        try {
            conn.setConnectTimeout(CONNECT_TIMEOUT_MS);
            conn.setReadTimeout(READ_TIMEOUT_MS);
            conn.setRequestMethod("POST");
            conn.setRequestProperty("Authorization", "Bearer " + apiKey);
            conn.setRequestProperty("Content-Type", "application/json");
            conn.setDoOutput(true);
            OutputStream os = conn.getOutputStream();
            os.write(body.toString().getBytes(StandardCharsets.UTF_8));
            os.flush();
            os.close();

            int status = conn.getResponseCode();
            InputStream is = (status >= 200 && status < 300)
                    ? conn.getInputStream() : conn.getErrorStream();
            String response = readAll(is);
            if (status < 200 || status >= 300) {
                throw new ApiException(status, "HTTP " + status + ": " + errorMessageFrom(response));
            }
            JSONObject root = new JSONObject(response);
            JSONArray choices = root.optJSONArray("choices");
            if (choices == null || choices.length() == 0) {
                // Some gateways (e.g. OpenRouter) report errors as HTTP 200 + {"error": ...}.
                throw new ApiException(200, errorMessageFrom(response));
            }
            String text = choices.getJSONObject(0).getJSONObject("message")
                    .optString("content", "").trim();
            if (text.isEmpty()) {
                throw new ApiException(200, "Empty reply from the AI provider");
            }
            logger.log("ok (" + text.length() + " chars)");
            return text;
        } finally {
            conn.disconnect();
        }
    }

    private static String readAll(InputStream is) throws Exception {
        if (is == null) {
            return "";
        }
        BufferedReader reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8));
        StringBuilder sb = new StringBuilder();
        String line;
        while ((line = reader.readLine()) != null) {
            sb.append(line).append('\n');
        }
        reader.close();
        return sb.toString().trim();
    }

    /** A short human-readable message out of an API error body (or the raw body, truncated). */
    private static String errorMessageFrom(String response) {
        try {
            JSONObject error = new JSONObject(response).optJSONObject("error");
            if (error != null) {
                String m = error.optString("message", "");
                if (!m.isEmpty()) {
                    return m.length() > ERROR_SNIPPET_CHARS
                            ? m.substring(0, ERROR_SNIPPET_CHARS) : m;
                }
            }
        } catch (Exception ignored) {
        }
        if (response.isEmpty()) {
            return "no response body";
        }
        return response.length() > ERROR_SNIPPET_CHARS
                ? response.substring(0, ERROR_SNIPPET_CHARS) : response;
    }
}
