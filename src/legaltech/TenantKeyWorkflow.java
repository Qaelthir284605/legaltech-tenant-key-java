package legaltech;

import java.io.IOException;

public final class TenantKeyWorkflow {
    private final InfraiClient client;

    public TenantKeyWorkflow(InfraiClient client) { this.client = client; }

    public TenantRecord provision(String tenantName, String email) throws IOException, InterruptedException {
        String tenantKey = client.request("POST", "/account/keys/create", "{\"name\":\"" + tenantName + " scoped key\",\"scopes\":[\"account.keys.create\",\"auth.user.create\"],\"idempotency_key\":\"tenant-" + tenantName + "-key\"}");
        String plaintextKey = extract(tenantKey, "key");
        String keyId = extract(tenantKey, "id");
        try {
            String user = client.requestWithKey(plaintextKey, "POST", "/auth/user/create", "{\"email\":\"" + email + "\",\"name\":\"" + tenantName + " owner\",\"metadata\":{\"tenant\":\"" + tenantName + "\"},\"idempotency_key\":\"tenant-" + tenantName + "-user\"}");
            return new TenantRecord(tenantName, keyId, plaintextKey, extract(user, "id"));
        } catch (IOException | InterruptedException failure) {
            client.request("DELETE", "/account/keys/revoke/" + keyId, null);
            throw failure;
        }
    }

    public void cleanupTenant(TenantRecord tenant) throws IOException, InterruptedException {
        client.request("DELETE", "/auth/user/delete/" + tenant.userId(), null);
        client.request("DELETE", "/account/keys/revoke/" + tenant.keyId(), null);
        String keys = client.request("GET", "/account/keys/list", null);
        if (keys.contains("\"id\":\"" + tenant.keyId() + "\"")) {
            throw new IOException("tenant key still present after revocation: " + tenant.keyId());
        }
    }

    public String practiceKeyTransition(String tenantName) throws IOException, InterruptedException {
        String created = client.request("POST", "/account/keys/create", "{\"name\":\"" + tenantName + " practice key\",\"idempotency_key\":\"practice-" + tenantName + "\"}");
        String id = extract(created, "id");
        client.request("POST", "/account/keys/rotate/" + id, "{\"grace_hours\":1,\"idempotency_key\":\"rotate-" + tenantName + "\"}");
        client.request("DELETE", "/account/keys/revoke/" + id, null);
        String keys = client.request("GET", "/account/keys/list", null);
        if (keys.contains("\"id\":\"" + id + "\"")) {
            throw new IOException("practice key still present after revocation: " + id);
        }
        return id;
    }

    public String planFollowUp(int daysUntilDeadline, boolean signedDocumentDelivered) {
        return signedDocumentDelivered && daysUntilDeadline <= 7 ? "FOLLOW_UP_REQUIRED" : "WAIT_FOR_DOCUMENT";
    }

    private static String extract(String json, String field) {
        String marker = "\"" + field + "\"";
        int start = json.indexOf(marker);
        if (start < 0) return "unavailable";
        int colon = json.indexOf(':', start);
        int first = json.indexOf('"', colon + 1);
        int last = json.indexOf('"', first + 1);
        return first >= 0 && last > first ? json.substring(first + 1, last) : "unavailable";
    }

    public record TenantRecord(String tenantName, String keyId, String plaintextKey, String userId) {}
}
