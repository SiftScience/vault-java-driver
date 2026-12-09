package io.github.jopenlibs.vault;

import io.github.jopenlibs.vault.api.WriteOptions;
import io.github.jopenlibs.vault.response.LogicalResponse;
import io.github.jopenlibs.vault.vault.VaultTestUtils;
import io.github.jopenlibs.vault.vault.mock.MockVault;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import org.eclipse.jetty.server.Server;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * Unit tests for check-and-set writes, with no dependency on a Vault server.
 */
public class WriteOptionsTests {

    private static final String CAS_MISMATCH_BODY =
            "{\"errors\":[\"check-and-set parameter did not match the current version\"]}";

    @Test
    public void writeWithCheckAndSetSendsOptionsAndData() throws Exception {
        final MockVault mockVault = new MockVault(200, null);
        final Server server = VaultTestUtils.initHttpMockVault(mockVault);
        server.start();
        try {
            final Vault vault = Vault.create(new VaultConfig().address("http://127.0.0.1:8999")
                    .token("mock_token").engineVersion(2).build());
            final LogicalResponse response = vault.logical()
                    .write("secret/hello", new HashMap<String, Object>() {{
                        put("value", "world");
                    }}, null, new WriteOptions().checkAndSet(0L).build());

            assertEquals(200, response.getRestResponse().getStatus());
            assertTrue(mockVault.getRequestUrl().endsWith("/v1/secret/data/hello"));
            assertEquals("{\"data\":{\"value\":\"world\"},\"options\":{\"cas\":0}}",
                    mockVault.getRequestBody().get().toString());
        } finally {
            VaultTestUtils.shutdownMockVault(server);
        }
    }

    @Test
    public void writeWithCheckAndSetReturnsConflictResponse() throws Exception {
        final MockVault mockVault = new MockVault(400, CAS_MISMATCH_BODY);
        final Server server = VaultTestUtils.initHttpMockVault(mockVault);
        server.start();
        try {
            final Vault vault = Vault.create(new VaultConfig().address("http://127.0.0.1:8999")
                    .token("mock_token").engineVersion(2).build());
            final LogicalResponse response = vault.logical()
                    .write("secret/hello", new HashMap<String, Object>() {{
                        put("value", "world");
                    }}, null, new WriteOptions().checkAndSet(0L).build());

            assertEquals(400, response.getRestResponse().getStatus());
            assertEquals(CAS_MISMATCH_BODY,
                    new String(response.getRestResponse().getBody(), StandardCharsets.UTF_8)
                            .trim());
        } finally {
            VaultTestUtils.shutdownMockVault(server);
        }
    }

    @Test
    public void writeWithOptionsOnKvV1MountIgnoresOptions() throws Exception {
        final MockVault mockVault = new MockVault(204, null);
        final Server server = VaultTestUtils.initHttpMockVault(mockVault);
        server.start();
        try {
            final Vault vault = Vault.create(new VaultConfig().address("http://127.0.0.1:8999")
                    .token("mock_token").engineVersion(1).build());
            vault.logical().write("secret/hello", new HashMap<String, Object>() {{
                put("value", "world");
            }}, null, new WriteOptions().checkAndSet(0L).build());

            assertTrue(mockVault.getRequestUrl().endsWith("/v1/secret/hello"));
            assertEquals("{\"value\":\"world\"}", mockVault.getRequestBody().get().toString());
        } finally {
            VaultTestUtils.shutdownMockVault(server);
        }
    }

    @Test
    public void writeWithNullOrEmptyOptionsKeepsExistingBody() throws Exception {
        final MockVault mockVault = new MockVault(204, null);
        final Server server = VaultTestUtils.initHttpMockVault(mockVault);
        server.start();
        try {
            final Vault vault = Vault.create(new VaultConfig().address("http://127.0.0.1:8999")
                    .token("mock_token").engineVersion(2).build());
            vault.logical().write("secret/hello", new HashMap<String, Object>() {{
                put("value", "world");
            }}, null, null);
            assertEquals("{\"data\":{\"value\":\"world\"}}",
                    mockVault.getRequestBody().get().toString());

            vault.logical().write("secret/hello", new HashMap<String, Object>() {{
                put("value", "world");
            }}, null, new WriteOptions().build());
            assertEquals("{\"data\":{\"value\":\"world\"}}",
                    mockVault.getRequestBody().get().toString());
        } finally {
            VaultTestUtils.shutdownMockVault(server);
        }
    }

    @Test
    public void writeWithoutOptionsKeepsExistingBody() throws Exception {
        final MockVault mockVault = new MockVault(204, null);
        final Server server = VaultTestUtils.initHttpMockVault(mockVault);
        server.start();
        try {
            final Vault vault = Vault.create(new VaultConfig().address("http://127.0.0.1:8999")
                    .token("mock_token").engineVersion(2).build());
            vault.logical().write("secret/hello", new HashMap<String, Object>() {{
                put("value", "world");
            }});

            assertEquals("{\"data\":{\"value\":\"world\"}}",
                    mockVault.getRequestBody().get().toString());
        } finally {
            VaultTestUtils.shutdownMockVault(server);
        }
    }
}
