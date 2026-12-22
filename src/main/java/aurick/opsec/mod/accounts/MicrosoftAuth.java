package aurick.opsec.mod.accounts;

import aurick.opsec.mod.Opsec;
import aurick.opsec.mod.config.OpsecConstants;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

/** Microsoft device-code sign-in, then the same Xbox and Minecraft exchange the session accounts already use. */
public final class MicrosoftAuth {
    public record Code(String userCode, String deviceCode, String verificationUri, int intervalSeconds) {}

    public record Tokens(String accessToken, String refreshToken) {}

    private static final HttpClient HTTP = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(OpsecConstants.Retry.HTTP_TIMEOUT_SECONDS))
            .build();

    private MicrosoftAuth() {}

    public static Code start() throws Exception {
        String body = "client_id=" + OpsecConstants.AzureClientIds.MINECRAFT_PUBLIC
                + "&scope=service::user.auth.xboxlive.com::MBI_SSL"
                + "&response_type=device_code";
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("https://login.live.com/oauth20_connect.srf"))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .timeout(Duration.ofSeconds(OpsecConstants.Retry.AUTH_TIMEOUT_SECONDS))
                .build();
        HttpResponse<String> response = HTTP.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() != 200) {
            throw new IllegalStateException("Microsoft did not start sign-in (" + response.statusCode() + ")");
        }
        JsonObject json = JsonParser.parseString(response.body()).getAsJsonObject();
        String verification = json.has("verification_uri") ? json.get("verification_uri").getAsString()
                : "https://www.microsoft.com/link";
        int interval = json.has("interval") ? json.get("interval").getAsInt() : 5;
        return new Code(json.get("user_code").getAsString(), json.get("device_code").getAsString(), verification, interval);
    }

    /** Null while the browser sign-in is still waiting. */
    public static Tokens poll(String deviceCode) throws Exception {
        String body = "client_id=" + OpsecConstants.AzureClientIds.MINECRAFT_PUBLIC
                + "&grant_type=urn:ietf:params:oauth:grant-type:device_code"
                + "&device_code=" + deviceCode;
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(OpsecConstants.AuthUrls.MS_TOKEN_URL))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .timeout(Duration.ofSeconds(OpsecConstants.Retry.AUTH_TIMEOUT_SECONDS))
                .build();
        HttpResponse<String> response = HTTP.send(request, HttpResponse.BodyHandlers.ofString());
        JsonObject json = JsonParser.parseString(response.body()).getAsJsonObject();
        if (json.has("error")) {
            String error = json.get("error").getAsString();
            if ("authorization_pending".equals(error) || "slow_down".equals(error)) return null;
            throw new IllegalStateException(error.replace('_', ' '));
        }
        if (response.statusCode() != 200 || !json.has("access_token")) {
            Opsec.LOGGER.warn("[OpSec] Microsoft poll failed: HTTP {}", response.statusCode());
            throw new IllegalStateException("Microsoft sign-in failed");
        }
        String refresh = json.has("refresh_token") ? json.get("refresh_token").getAsString() : "";
        return new Tokens(json.get("access_token").getAsString(), refresh);
    }
}
