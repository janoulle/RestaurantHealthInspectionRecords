package com.janeullah.apps.healthinspectionviewer.configuration;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.net.InetAddress;
import java.util.Map;
import javax.net.ssl.SSLHandshakeException;
import javax.net.ssl.SSLPeerUnverifiedException;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.tls.HandshakeCertificates;
import okhttp3.tls.HeldCertificate;
import org.apache.commons.text.StringEscapeUtils;
import org.junit.Test;
import static org.junit.Assert.*;
import retrofit2.Call;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;
import retrofit2.http.GET;

public class TransportSecurityTest {
    private OkHttpClient actualClient() throws Exception {
        Field field = RetrofitConfiguration.class.getDeclaredField("httpClient");
        field.setAccessible(true);
        return ((OkHttpClient.Builder) field.get(null)).build().newBuilder()
            .dns(host -> java.util.Collections.singletonList(InetAddress.getByAddress(new byte[] {127, 0, 0, 1}))).build();
    }
    private HeldCertificate certificate() {
        return new HeldCertificate.Builder().addSubjectAlternativeName("localhost").build();
    }
    private MockWebServer server(HeldCertificate cert) throws Exception {
        MockWebServer server = new MockWebServer();
        HandshakeCertificates keys = new HandshakeCertificates.Builder().heldCertificate(cert).build();
        server.useHttps(keys.sslSocketFactory(), false);
        server.start(InetAddress.getByAddress(new byte[] {127, 0, 0, 1}), 0);
        return server;
    }
    private OkHttpClient trustingFixtureOnly(HeldCertificate cert) throws Exception {
        HandshakeCertificates trust = new HandshakeCertificates.Builder().addTrustedCertificate(cert.certificate()).build();
        return actualClient().newBuilder().sslSocketFactory(trust.sslSocketFactory(), trust.trustManager()).build();
    }
    @Test public void testRuntimeContainsTheExistingDefaultTrustRoots() throws Exception {
        javax.net.ssl.TrustManagerFactory factory = javax.net.ssl.TrustManagerFactory.getInstance(
            javax.net.ssl.TrustManagerFactory.getDefaultAlgorithm());
        factory.init((java.security.KeyStore) null);
        int roots = 0;
        for (javax.net.ssl.TrustManager manager : factory.getTrustManagers()) {
            if (manager instanceof javax.net.ssl.X509TrustManager) {
                roots += ((javax.net.ssl.X509TrustManager) manager).getAcceptedIssuers().length;
            }
        }
        assertTrue("The existing JDK trust roots must be available in the test container", roots > 0);
    }
    @Test public void actualClientHasNoContentLoggingOrInspectionInterceptors() throws Exception {
        assertTrue(actualClient().interceptors().isEmpty());
        assertTrue(actualClient().networkInterceptors().isEmpty());
    }
    @Test public void productionDefaultsRejectAnUntrustedCertificate() throws Exception {
        try (MockWebServer server = server(certificate())) {
            try { actualClient().newCall(new Request.Builder().url(server.url("/")).build()).execute().close(); fail("Untrusted TLS must fail"); }
            catch (SSLHandshakeException expected) { /* no credentials or private records */ }
        }
    }
    @Test public void trustingTheFixtureDoesNotDisableHostnameChecks() throws Exception {
        HeldCertificate cert = certificate();
        try (MockWebServer server = server(cert)) {
            try { trustingFixtureOnly(cert).newCall(new Request.Builder().url(server.url("/").newBuilder().host("127.0.0.1").build()).build()).execute().close(); fail("Wrong hostname must fail"); }
            catch (SSLPeerUnverifiedException expected) { }
        }
    }
    public interface FixtureApi { @GET("fixture") Call<Map<String, String>> read(); }
    @Test public void currentRetrofitAndGsonReadTheActualHttpsResponse() throws Exception {
        HeldCertificate cert = certificate();
        try (MockWebServer server = server(cert)) {
            server.enqueue(new MockResponse().setHeader("Content-Type", "application/json").setBody("{\"status\":\"synthetic\"}"));
            FixtureApi api = new Retrofit.Builder().baseUrl(server.url("/").newBuilder().host("localhost").build())
                .client(trustingFixtureOnly(cert)).addConverterFactory(GsonConverterFactory.create()).build().create(FixtureApi.class);
            assertEquals("synthetic", api.read().execute().body().get("status"));
        }
    }
    @Test public void providerConfigurationRejectsPlainHttpBeforeAnyRequest() throws Exception {
        Method method = RetrofitConfiguration.class.getDeclaredMethod("getRetrofitBuilder", String.class);
        method.setAccessible(true);
        try { method.invoke(null, "http://example.invalid/"); fail("Provider URLs must use HTTPS"); }
        catch (InvocationTargetException expected) { assertTrue(expected.getCause() instanceof IllegalArgumentException); }
    }
    @Test public void currentTextEscapingKeepsUntrustedMarkupAsText() {
        assertEquals("&lt;script&gt;synthetic&lt;/script&gt;", StringEscapeUtils.escapeHtml4("<script>synthetic</script>"));
    }
}
