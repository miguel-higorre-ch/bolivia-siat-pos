package com.lusan.fiscal.client.soap;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.HexFormat;
import java.util.zip.GZIPOutputStream;

/**
 * Prepares the payload for the SIN SOAP recepcionFactura call.
 *
 * SIN requires:
 *   1. Signed XML → GZip compressed
 *   2. Base64-encoded GZip bytes  → sent as 'archivo' parameter
 *   3. SHA-256 hash of GZip bytes → sent as 'hashArchivo' parameter
 *
 * Both 'archivo' and 'hashArchivo' are validated by SIN before
 * the invoice is registered.
 */
@Component
@Slf4j
public class SiatSoapPayloadBuilder {

    public record SiatPayload(String base64GzipXml, String sha256Hash) {}

    /**
     * Compress signed XML and compute hash.
     *
     * @param signedXml  XMLDSig-signed invoice XML
     * @return           SiatPayload with base64-encoded GZip and SHA-256 hash
     */
    public SiatPayload buildPayload(String signedXml) throws Exception {
        byte[] xmlBytes = signedXml.getBytes(StandardCharsets.UTF_8);

        // ── GZip compress ─────────────────────────────────────────────────
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try (GZIPOutputStream gzip = new GZIPOutputStream(baos)) {
            gzip.write(xmlBytes);
        }
        byte[] compressedBytes = baos.toByteArray();

        // ── SHA-256 hash of compressed bytes ──────────────────────────────
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        byte[] hashBytes = digest.digest(compressedBytes);
        String sha256 = HexFormat.of().formatHex(hashBytes);

        // ── Base64 encode for SOAP transport ──────────────────────────────
        String base64 = Base64.getEncoder().encodeToString(compressedBytes);

        log.debug("[SOAP-PAYLOAD] GZip size={}b SHA-256={}", compressedBytes.length, sha256);
        return new SiatPayload(base64, sha256);
    }
}
