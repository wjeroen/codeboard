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

/**
 * Minimal OpenAI-compatible chat-completions client behind the {p1}..{p6} AI reword keys. One
 * class covers OpenAI, Groq, OpenRouter and any other server exposing
 * POST {base}/chat/completions with a Bearer key: they differ only by base URL, key and model.
 * (Same approach as DictateKeyboard's OpenAiCompatibleClient, including its lesson that some
 * gateways report errors as HTTP 200 with an {"error": ...} envelope and an empty choices array.)
 *
 * The whole request is ONE user message: the prompt, an output-discipline suffix, then the text,
 * which mirrors how DictateKeyboard builds its rewording requests and works across providers.
 * Runs on its own thread; exactly one Callback method fires afterwards, on the given Handler.
 */
public final class AiRewordClient {

    public interface Callback {
        void onResult(String text);
        void onError(String message);
    }

    /** Appended after the user's prompt so models return ONLY the rewritten text, no chatter. */
    private static final String OUTPUT_DISCIPLINE =
            "Reply with ONLY the resulting text: no explanation, no lead-in, no quotes around it. "
                    + "Keep the language of the text unless the instruction says otherwise.";

    private static final int CONNECT_TIMEOUT_MS = 15000;
    private static final int READ_TIMEOUT_MS = 90000;
    private static final int ERROR_SNIPPET_CHARS = 200;

    private AiRewordClient() {
        // static-only
    }

    /** Sends one rewording request on a background thread. */
    public static void reword(final String baseUrl, final String apiKey, final String model,
                              final String prompt, final String selection,
                              final Handler main, final Callback callback) {
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    final String result = requestBlocking(baseUrl, apiKey, model, prompt, selection);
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

    private static String requestBlocking(String baseUrl, String apiKey, String model,
                                          String prompt, String selection) throws Exception {
        JSONObject message = new JSONObject();
        message.put("role", "user");
        message.put("content", prompt + "\n\n" + OUTPUT_DISCIPLINE + "\n\n" + selection);
        JSONObject body = new JSONObject();
        body.put("model", model);
        body.put("messages", new JSONArray().put(message));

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
                throw new Exception("HTTP " + status + ": " + errorMessageFrom(response));
            }
            JSONObject root = new JSONObject(response);
            JSONArray choices = root.optJSONArray("choices");
            if (choices == null || choices.length() == 0) {
                // Some gateways (e.g. OpenRouter) report errors as HTTP 200 + {"error": ...}.
                throw new Exception(errorMessageFrom(response));
            }
            String text = choices.getJSONObject(0).getJSONObject("message")
                    .optString("content", "").trim();
            if (text.isEmpty()) {
                throw new Exception("Empty reply from the AI provider");
            }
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
