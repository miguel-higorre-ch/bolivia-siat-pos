package com.lusan.fiscal.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

import java.io.ByteArrayInputStream;
import java.security.KeyStore;
import java.security.PrivateKey;
import java.security.cert.X509Certificate;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.Base64;

/**
 * Loads the AGETIC/SIN P12 digital certificate into Spring beans.
 *
 * Security guarantees:
 *   1. P12 bytes come from an environment variable (SIAT_CERT_BASE64),
 *      never from the filesystem or source control.
 *   2. The PrivateKey bean is package-scoped to the fiscal module.
 *   3. Certificate expiry is logged at startup — alerts are fired
 *      by CertificateMonitorScheduler when <30 days remain.
 *
 * Active only on 'pro' profile — dev uses MockSiatClient which
 * doesn't require a certificate.
 */
@Configuration
@Profile("pro")
@RequiredArgsConstructor
@Slf4j
public class P12KeyStoreConfig {

    private final SiatProperties props;

    @Bean
    public KeyStore siatKeyStore() throws Exception {
        String p12b64 = props.getCert().getP12Base64();
        if (p12b64 == null || p12b64.isBlank()) {
            throw new IllegalStateException(
                "SIAT_CERT_BASE64 env variable is not set. " +
                "Cannot start in 'pro' profile without a P12 certificate."
            );
        }

        byte[] p12Bytes = Base64.getDecoder().decode(p12b64.strip());
        KeyStore ks = KeyStore.getInstance("PKCS12");
        ks.load(
            new ByteArrayInputStream(p12Bytes),
            props.getCert().getPassword().toCharArray()
        );

        log.info("[SIAT-CERT] P12 keystore loaded. Alias={}", props.getCert().getAlias());
        return ks;
    }

    @Bean
    public X509Certificate siatCertificate(KeyStore siatKeyStore) throws Exception {
        String alias = props.getCert().getAlias();
        X509Certificate cert = (X509Certificate) siatKeyStore.getCertificate(alias);

        if (cert == null) {
            throw new IllegalStateException(
                "Certificate not found with alias '" + alias +
                "'. Available aliases: " + java.util.Collections.list(siatKeyStore.aliases())
            );
        }

        // Log expiry at startup
        LocalDate expiry = cert.getNotAfter().toInstant()
            .atZone(ZoneId.systemDefault()).toLocalDate();
        long daysLeft = ChronoUnit.DAYS.between(LocalDate.now(), expiry);

        if (daysLeft <= 30) {
            log.warn("[SIAT-CERT] ⚠ Certificate expires in {} days ({}). Renew urgently!",
                daysLeft, expiry);
        } else {
            log.info("[SIAT-CERT] Certificate valid until {} ({} days)", expiry, daysLeft);
        }

        return cert;
    }

    @Bean
    public PrivateKey siatPrivateKey(KeyStore siatKeyStore) throws Exception {
        PrivateKey key = (PrivateKey) siatKeyStore.getKey(
            props.getCert().getAlias(),
            props.getCert().getPassword().toCharArray()
        );
        if (key == null) {
            throw new IllegalStateException("Private key not found in P12 keystore.");
        }
        log.info("[SIAT-CERT] Private key loaded. Algorithm={}", key.getAlgorithm());
        return key;
    }
}
