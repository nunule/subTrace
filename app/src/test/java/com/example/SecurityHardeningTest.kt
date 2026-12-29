package com.example

import com.example.data.local.PresetFeedStore
import com.example.util.MaxResponseSizeInterceptor
import com.example.util.PublicOnlyDns
import com.example.util.PublicUrlValidator
import com.example.util.RemoteIconCache
import com.example.util.ValidatedRedirectInterceptor
import com.sun.net.httpserver.HttpServer
import com.sun.net.httpserver.HttpsConfigurator
import com.sun.net.httpserver.HttpsServer
import kotlinx.coroutines.test.runTest
import okhttp3.Dns
import okhttp3.OkHttpClient
import okhttp3.Request
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import java.io.FileInputStream
import java.io.IOException
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.UnknownHostException
import java.security.KeyStore
import java.security.SecureRandom
import java.security.cert.X509Certificate
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import javax.net.ssl.KeyManagerFactory
import javax.net.ssl.SSLContext
import javax.net.ssl.TrustManager
import javax.net.ssl.X509TrustManager
import javax.xml.parsers.DocumentBuilderFactory

class SecurityHardeningTest {

    // -------------------------------------------------------------------------
    // 1. PublicUrlValidator & PresetFeedStore.sanitizeIconUrl SSRF checks
    // -------------------------------------------------------------------------

    @Test
    fun `sanitizeIconUrl rejects loopback private link-local CGNAT ULA multicast non-443 and userinfo`() {
        val blockedTargets = listOf(
            // Required acceptance criteria targets
            "https://127.0.0.1:8443/ssrf-marker.png",
            "https://localhost:8443/ssrf-marker.png",
            "https://[::1]:8443/ssrf-marker.png",
            "https://169.254.169.254/ssrf-marker.png",
            "https://10.0.0.1/ssrf-marker.png",
            "https://192.168.1.1/ssrf-marker.png",
            // Additional loopback / private / reserved IPv4
            "https://127.0.0.1/icon.png",
            "https://127.1/icon.png",
            "https://2130706433/icon.png",
            "https://0.0.0.0/icon.png",
            "https://100.64.0.1/icon.png",
            "https://100.127.255.254/icon.png",
            "https://172.16.0.1/icon.png",
            "https://172.31.255.254/icon.png",
            "https://224.0.0.1/icon.png",
            "https://255.255.255.255/icon.png",
            // IPv6 loopback, unspecified, link-local, ULA, multicast, IPv4-mapped
            "https://[::1]/icon.png",
            "https://[::]/icon.png",
            "https://[fe80::1]/icon.png",
            "https://[fc00::1]/icon.png",
            "https://[fd12:3456:789a::1]/icon.png",
            "https://[ff02::1]/icon.png",
            "https://[::ffff:127.0.0.1]/icon.png",
            "https://[::ffff:10.0.0.1]/icon.png",
            "https://[::ffff:169.254.169.254]/icon.png",
            "https://[::ffff:192.168.1.1]/icon.png",
            // Forbidden hostnames
            "https://localhost/icon.png",
            "https://localhost./icon.png",
            "https://sub.localhost/icon.png",
            "https://printer.local/icon.png",
            "https://printer.local./icon.png",
            "https://metadata.google.internal/icon.png",
            // Non-standard ports, userinfo, non-HTTPS schemes
            "https://cdn.example.com:8443/icon.png",
            "https://cdn.example.com:80/icon.png",
            "https://user:pass@cdn.example.com/icon.png",
            "https://user@cdn.example.com/icon.png",
            "http://cdn.example.com/icon.png",
            "ftp://cdn.example.com/icon.png",
            "javascript:alert(1)",
            ""
        )

        blockedTargets.forEach { target ->
            assertNull("Expected blocked URL to be rejected: $target", PresetFeedStore.sanitizeIconUrl(target))
        }
    }

    @Test
    fun `sanitizeIconUrl accepts valid public HTTPS URLs`() {
        val validTargets = listOf(
            "https://cdn.example.com/icons/linear.png",
            "https://cdn.example.com:443/icons/linear.png",
            "https://1.1.1.1/icon.png",
            "https://8.8.8.8/icon.png",
            "https://[2606:4700:4700::1111]/icon.png"
        )

        validTargets.forEach { target ->
            assertEquals(target, PresetFeedStore.sanitizeIconUrl(target))
        }
    }

    // -------------------------------------------------------------------------
    // 2. PublicOnlyDns IP-level SSRF protection
    // -------------------------------------------------------------------------

    @Test
    fun `PublicOnlyDns blocks non-public resolved IP addresses and allows public ones`() {
        val blockedIps = listOf(
            InetAddress.getByAddress(byteArrayOf(127, 0, 0, 1)),
            InetAddress.getByAddress(byteArrayOf(10, 0, 0, 1)),
            InetAddress.getByAddress(byteArrayOf(172.toByte(), 16, 0, 1)),
            InetAddress.getByAddress(byteArrayOf(192.toByte(), 168.toByte(), 1, 1)),
            InetAddress.getByAddress(byteArrayOf(169.toByte(), 254.toByte(), 169.toByte(), 254.toByte())),
            InetAddress.getByAddress(byteArrayOf(100, 64, 0, 1)),
            InetAddress.getByAddress(byteArrayOf(0, 0, 0, 0)),
            InetAddress.getByAddress(byteArrayOf(224.toByte(), 0, 0, 1)),
            InetAddress.getByAddress(
                byteArrayOf(0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 1) // ::1
            ),
            InetAddress.getByAddress(
                byteArrayOf(0xFC.toByte(), 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 1) // fc00::1
            ),
            InetAddress.getByAddress(
                byteArrayOf(0xFD.toByte(), 0x12, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 1) // fd12::1
            ),
            InetAddress.getByAddress(
                byteArrayOf(0xFE.toByte(), 0x80.toByte(), 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 1) // fe80::1
            ),
            InetAddress.getByAddress(
                byteArrayOf(0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0xFF.toByte(), 0xFF.toByte(), 127, 0, 0, 1) // ::ffff:127.0.0.1
            )
        )

        val publicV4 = InetAddress.getByAddress(byteArrayOf(1, 1, 1, 1))
        val publicV6 = InetAddress.getByAddress(
            byteArrayOf(0x26, 0x06, 0x47, 0x00, 0x47, 0x00, 0, 0, 0, 0, 0, 0, 0, 0, 0x11, 0x11)
        )

        blockedIps.forEach { ip ->
            val dns = PublicOnlyDns(delegate = object : Dns {
                override fun lookup(hostname: String): List<InetAddress> = listOf(publicV4, ip)
            })
            try {
                dns.lookup("rebind.example.com")
                fail("Expected PublicOnlyDns to reject IP: ${ip.hostAddress}")
            } catch (_: UnknownHostException) {
                // Expected
            }
        }

        // Blocked hostname rejected before delegating
        val hostnameDns = PublicOnlyDns(delegate = object : Dns {
            override fun lookup(hostname: String): List<InetAddress> = listOf(publicV4)
        })
        listOf("localhost", "test.local", "metadata.google.internal").forEach { host ->
            try {
                hostnameDns.lookup(host)
                fail("Expected PublicOnlyDns to reject hostname: $host")
            } catch (_: UnknownHostException) {
                // Expected
            }
        }

        // Public IPv4 + IPv6 allowed
        val publicDns = PublicOnlyDns(delegate = object : Dns {
            override fun lookup(hostname: String): List<InetAddress> = listOf(publicV4, publicV6)
        })
        val resolved = publicDns.lookup("cdn.example.com")
        assertEquals(listOf(publicV4, publicV6), resolved)
    }

    // -------------------------------------------------------------------------
    // 3. PresetFeedStore.fetchFeedFromUrl blocks loopback BEFORE opening TCP socket
    // -------------------------------------------------------------------------

    @Test
    fun `fetchFeedFromUrl rejects loopback URL before opening TCP connection`() = runTest {
        val loopbackConnected = AtomicBoolean(false)
        val serverSocket = ServerSocket(0, 1, InetAddress.getByName("127.0.0.1"))
        val acceptThread = Thread {
            try {
                serverSocket.accept().use {
                    loopbackConnected.set(true)
                }
            } catch (_: IOException) {
                // Socket closed cleanly when test finishes
            }
        }.apply {
            isDaemon = true
            start()
        }

        try {
            val port = serverSocket.localPort
            val result = PresetFeedStore.fetchFeedFromUrlInternal(
                rawUrl = "https://127.0.0.1:$port/ssrf-marker-feed.json"
            )
            assertTrue("Expected loopback feed URL to fail", result.isFailure)
            assertFalse("Expected no TCP connection to loopback ServerSocket", loopbackConnected.get())
        } finally {
            serverSocket.close()
            acceptThread.join(1000)
        }
    }

    // -------------------------------------------------------------------------
    // 4. OkHttp client configuration & HTTPS-to-HTTP redirect downgrade protection
    // -------------------------------------------------------------------------

    @Test
    fun `PresetFeedStore and RemoteIconCache configure followSslRedirects false and PublicOnlyDns`() {
        val feedClient = PresetFeedStore.httpClient
        assertTrue(feedClient.followRedirects)
        assertFalse(feedClient.followSslRedirects)
        assertTrue(feedClient.dns is PublicOnlyDns)
        assertTrue(feedClient.networkInterceptors.any { it is ValidatedRedirectInterceptor })

        val iconClient = RemoteIconCache.createOkHttpClient()
        assertTrue(iconClient.followRedirects)
        assertFalse(iconClient.followSslRedirects)
        assertTrue(iconClient.dns is PublicOnlyDns)
        assertTrue(iconClient.networkInterceptors.any { it is ValidatedRedirectInterceptor })
        assertTrue(iconClient.interceptors.any { it is MaxResponseSizeInterceptor })
    }

    @Test
    fun `HTTPS 302 redirect to plaintext HTTP is refused without contacting HTTP server`() = runTest {
        val httpsHit = AtomicBoolean(false)
        val cleartextHit = AtomicBoolean(false)

        val httpServer = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        httpServer.createContext("/cleartext-marker.json") { exchange ->
            cleartextHit.set(true)
            val body = """{"name":"Downgraded","items":[{"name":"X","amount":1.0}]}""".toByteArray()
            exchange.sendResponseHeaders(200, body.size.toLong())
            exchange.responseBody.use { it.write(body) }
        }
        httpServer.executor = Executors.newCachedThreadPool()
        httpServer.start()

        val (serverSslContext, trustManager) = createSelfSignedSslContext()
        val httpsServer = HttpsServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        httpsServer.httpsConfigurator = HttpsConfigurator(serverSslContext)
        httpsServer.createContext("/feed.json") { exchange ->
            httpsHit.set(true)
            exchange.responseHeaders.add(
                "Location",
                "http://127.0.0.1:${httpServer.address.port}/cleartext-marker.json"
            )
            exchange.sendResponseHeaders(302, -1)
            exchange.close()
        }
        httpsServer.executor = Executors.newCachedThreadPool()
        httpsServer.start()

        try {
            // Inherit PresetFeedStore.httpClient's exact redirect settings (followRedirects=true,
            // followSslRedirects=false, ValidatedRedirectInterceptor) and only supply test TLS/DNS
            // so the loopback HTTPS test server can be reached.
            val testClient = PresetFeedStore.httpClient.newBuilder()
                .dns(Dns.SYSTEM)
                .sslSocketFactory(serverSslContext.socketFactory, trustManager)
                .hostnameVerifier { _, _ -> true }
                .build()

            val result = PresetFeedStore.fetchFeedFromUrlInternal(
                rawUrl = "https://127.0.0.1:${httpsServer.address.port}/feed.json",
                client = testClient,
                validatePublicUrl = false
            )

            assertTrue("Expected HTTPS server to be hit", httpsHit.get())
            assertFalse("Expected cleartext HTTP server NOT to be hit", cleartextHit.get())
            assertTrue("Expected Result to fail", result.isFailure)
            assertTrue(
                "Expected failure message to mention HTTP 302, got: ${result.exceptionOrNull()?.message}",
                result.exceptionOrNull()?.message?.contains("HTTP 302") == true
            )
        } finally {
            httpsServer.stop(0)
            httpServer.stop(0)
        }
    }

    @Test
    fun `HTTPS to HTTPS redirect succeeds while redirect to private IP or over 3 hops is blocked`() {
        val (serverSslContext, trustManager) = createSelfSignedSslContext()
        val httpsServer = HttpsServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        httpsServer.httpsConfigurator = HttpsConfigurator(serverSslContext)

        val validBody = """{"ok":true}""".toByteArray()
        httpsServer.createContext("/final") { exchange ->
            exchange.sendResponseHeaders(200, validBody.size.toLong())
            exchange.responseBody.use { it.write(validBody) }
        }
        httpsServer.createContext("/redirect-ok") { exchange ->
            exchange.responseHeaders.add("Location", "/final")
            exchange.sendResponseHeaders(302, -1)
            exchange.close()
        }
        httpsServer.createContext("/redirect-private") { exchange ->
            exchange.responseHeaders.add("Location", "https://127.0.0.1/secret")
            exchange.sendResponseHeaders(302, -1)
            exchange.close()
        }
        httpsServer.createContext("/hop1") { exchange ->
            exchange.responseHeaders.add("Location", "/hop2")
            exchange.sendResponseHeaders(302, -1)
            exchange.close()
        }
        httpsServer.createContext("/hop2") { exchange ->
            exchange.responseHeaders.add("Location", "/hop3")
            exchange.sendResponseHeaders(302, -1)
            exchange.close()
        }
        httpsServer.createContext("/hop3") { exchange ->
            exchange.responseHeaders.add("Location", "/hop4")
            exchange.sendResponseHeaders(302, -1)
            exchange.close()
        }
        httpsServer.createContext("/hop4") { exchange ->
            exchange.responseHeaders.add("Location", "/final")
            exchange.sendResponseHeaders(302, -1)
            exchange.close()
        }
        httpsServer.executor = Executors.newCachedThreadPool()
        httpsServer.start()

        try {
            val port = httpsServer.address.port

            // 1. HTTPS -> HTTPS redirect to a valid target succeeds (with custom validator allowing test port)
            val allowTestHostClient = OkHttpClient.Builder()
                .followRedirects(true)
                .followSslRedirects(false)
                .sslSocketFactory(serverSslContext.socketFactory, trustManager)
                .hostnameVerifier { _, _ -> true }
                .addNetworkInterceptor(ValidatedRedirectInterceptor(maxRedirects = 3) { it.isHttps })
                .build()

            allowTestHostClient.newCall(
                Request.Builder().url("https://127.0.0.1:$port/redirect-ok").build()
            ).execute().use { response ->
                assertEquals(200, response.code)
                assertEquals("""{"ok":true}""", response.body?.string())
            }

            // 2. Redirect chain exceeding 3 hops is blocked
            try {
                allowTestHostClient.newCall(
                    Request.Builder().url("https://127.0.0.1:$port/hop1").build()
                ).execute().use {
                    fail("Expected >3 redirects to throw IOException")
                }
            } catch (e: IOException) {
                assertTrue(e.message?.contains("Too many redirects") == true)
            }

            // 3. HTTPS -> HTTPS redirect to loopback IP is blocked by default ValidatedRedirectInterceptor
            val strictRedirectClient = PresetFeedStore.httpClient.newBuilder()
                .dns(Dns.SYSTEM)
                .sslSocketFactory(serverSslContext.socketFactory, trustManager)
                .hostnameVerifier { _, _ -> true }
                .build()

            try {
                strictRedirectClient.newCall(
                    Request.Builder().url("https://127.0.0.1:$port/redirect-private").build()
                ).execute().use {
                    fail("Expected redirect to 127.0.0.1 to be blocked")
                }
            } catch (e: IOException) {
                assertTrue(e.message?.contains("Blocked redirect") == true)
            }
        } finally {
            httpsServer.stop(0)
        }
    }

    // -------------------------------------------------------------------------
    // 5. RemoteIconCache max response size guard (2 MB)
    // -------------------------------------------------------------------------

    @Test
    fun `MaxResponseSizeInterceptor rejects oversized known-length and chunked responses`() {
        val maxBytes = 1024L
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/ok") { exchange ->
            val payload = ByteArray(512) { 0x41 }
            exchange.sendResponseHeaders(200, payload.size.toLong())
            exchange.responseBody.use { it.write(payload) }
        }
        server.createContext("/too-big-known") { exchange ->
            val payload = ByteArray(2048) { 0x42 }
            exchange.sendResponseHeaders(200, payload.size.toLong())
            exchange.responseBody.use { it.write(payload) }
        }
        server.createContext("/too-big-chunked") { exchange ->
            val payload = ByteArray(2048) { 0x43 }
            exchange.sendResponseHeaders(200, 0) // chunked transfer encoding
            exchange.responseBody.use { it.write(payload) }
        }
        server.executor = Executors.newCachedThreadPool()
        server.start()

        try {
            val client = OkHttpClient.Builder()
                .addInterceptor(MaxResponseSizeInterceptor(maxBytes))
                .build()
            val baseUrl = "http://127.0.0.1:${server.address.port}"

            // Within limit succeeds
            client.newCall(Request.Builder().url("$baseUrl/ok").build()).execute().use { resp ->
                assertEquals(200, resp.code)
                assertEquals(512, resp.body?.bytes()?.size)
            }

            // Known Content-Length over limit fails
            try {
                client.newCall(Request.Builder().url("$baseUrl/too-big-known").build()).execute().use {
                    fail("Expected oversized known-length response to fail")
                }
            } catch (e: IOException) {
                assertTrue(e.message?.contains("exceeds maximum allowed size") == true)
            }

            // Chunked response over limit fails while reading
            try {
                client.newCall(Request.Builder().url("$baseUrl/too-big-chunked").build()).execute().use { resp ->
                    resp.body?.bytes()
                    fail("Expected oversized chunked response to fail")
                }
            } catch (e: IOException) {
                assertTrue(e.message?.contains("exceeds maximum allowed size") == true)
            }
        } finally {
            server.stop(0)
        }

        // Verify RemoteIconCache uses a 2 MB limit
        assertEquals(2L * 1024L * 1024L, RemoteIconCache.MAX_ICON_RESPONSE_BYTES)
    }

    // -------------------------------------------------------------------------
    // 6. AndroidManifest.xml, network_security_config.xml, backup & extraction rules
    // -------------------------------------------------------------------------

    @Test
    fun `manifest and XML rules disable cleartext traffic and restrict backups`() {
        val manifestFile = resolveAppMainFile("AndroidManifest.xml")
        val manifestDoc = parseXml(manifestFile)
        val application = manifestDoc.getElementsByTagName("application").item(0) as Element

        assertEquals("false", application.getAttribute("android:allowBackup"))
        assertEquals("false", application.getAttribute("android:usesCleartextTraffic"))
        assertEquals("@xml/network_security_config", application.getAttribute("android:networkSecurityConfig"))
        assertEquals("@xml/backup_rules", application.getAttribute("android:fullBackupContent"))
        assertEquals("@xml/data_extraction_rules", application.getAttribute("android:dataExtractionRules"))

        // network_security_config.xml
        val nscDoc = parseXml(resolveAppMainFile("res/xml/network_security_config.xml"))
        val baseConfig = nscDoc.getElementsByTagName("base-config").item(0) as Element
        assertEquals("false", baseConfig.getAttribute("cleartextTrafficPermitted"))
        assertEquals(0, nscDoc.getElementsByTagName("domain-config").length)

        // backup_rules.xml
        val backupDoc = parseXml(resolveAppMainFile("res/xml/backup_rules.xml"))
        val fullBackup = backupDoc.getElementsByTagName("full-backup-content").item(0) as Element
        assertExcludesDatabaseAndSharedPref(fullBackup)

        // data_extraction_rules.xml
        val extractionDoc = parseXml(resolveAppMainFile("res/xml/data_extraction_rules.xml"))
        val cloudBackup = extractionDoc.getElementsByTagName("cloud-backup").item(0) as Element
        assertEquals("true", cloudBackup.getAttribute("disableIfNoEncryptionCapabilities"))
        assertExcludesDatabaseAndSharedPref(cloudBackup)

        val deviceTransfer = extractionDoc.getElementsByTagName("device-transfer").item(0) as Element
        assertExcludesDatabaseAndSharedPref(deviceTransfer)
    }

    private fun assertExcludesDatabaseAndSharedPref(parent: Element) {
        val excludes = parent.getElementsByTagName("exclude")
        val pairs = mutableSetOf<Pair<String, String>>()
        for (i in 0 until excludes.length) {
            val el = excludes.item(i) as Element
            pairs.add(el.getAttribute("domain") to el.getAttribute("path"))
        }
        assertTrue("Expected database exclusion in <${parent.tagName}>", pairs.contains("database" to "."))
        assertTrue("Expected sharedpref exclusion in <${parent.tagName}>", pairs.contains("sharedpref" to "."))
    }

    private fun resolveAppMainFile(relativePath: String): File {
        val candidates = listOf(
            File("src/main/$relativePath"),
            File("app/src/main/$relativePath")
        )
        return candidates.firstOrNull { it.exists() }
            ?: error("Could not locate $relativePath from working directory ${File(".").absolutePath}")
    }

    private fun parseXml(file: File) = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file)

    private fun createSelfSignedSslContext(): Pair<SSLContext, X509TrustManager> {
        val ksFile = File.createTempFile("subtrack-test-ks", ".p12")
        ksFile.delete()
        val password = "changeit"
        val keytool = File(System.getProperty("java.home"), "bin/keytool").absolutePath
        val process = ProcessBuilder(
            keytool,
            "-genkeypair",
            "-alias", "test",
            "-keyalg", "RSA",
            "-keysize", "2048",
            "-storetype", "PKCS12",
            "-keystore", ksFile.absolutePath,
            "-storepass", password,
            "-validity", "1",
            "-dname", "CN=127.0.0.1",
            "-ext", "SAN=IP:127.0.0.1,DNS:localhost"
        ).redirectErrorStream(true).start()
        val output = process.inputStream.bufferedReader().readText()
        val exitCode = process.waitFor()
        assertEquals("keytool failed: $output", 0, exitCode)

        val keyStore = KeyStore.getInstance("PKCS12")
        FileInputStream(ksFile).use { fis ->
            keyStore.load(fis, password.toCharArray())
        }
        ksFile.delete()

        val kmf = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm())
        kmf.init(keyStore, password.toCharArray())

        val trustAll = object : X509TrustManager {
            override fun checkClientTrusted(chain: Array<X509Certificate>, authType: String) {}
            override fun checkServerTrusted(chain: Array<X509Certificate>, authType: String) {}
            override fun getAcceptedIssuers(): Array<X509Certificate> = emptyArray()
        }

        val sslContext = SSLContext.getInstance("TLS")
        sslContext.init(kmf.keyManagers, arrayOf<TrustManager>(trustAll), SecureRandom())
        assertNotNull(sslContext.socketFactory)
        return sslContext to trustAll
    }
}
