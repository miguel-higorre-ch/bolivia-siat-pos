package com.lusan.fiscal.client.soap;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.xml.security.Init;
import org.apache.xml.security.algorithms.MessageDigestAlgorithm;
import org.apache.xml.security.signature.XMLSignature;
import org.apache.xml.security.transforms.Transforms;
import org.apache.xml.security.utils.Constants;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.w3c.dom.Document;
import org.xml.sax.InputSource;

import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import java.io.StringReader;
import java.io.StringWriter;
import java.security.PrivateKey;
import java.security.cert.X509Certificate;

/**
 * XMLDSig digital signer using Apache Santuario.
 *
 * Signs Bolivia SIN invoice XML per the XMLDSig specification:
 *   - Algorithm:    RSA-SHA256
 *   - Canonicalization: Inclusive C14N
 *   - Transform:    Enveloped signature
 *   - Digest:       SHA-256
 *
 * The signature is embedded inside the XML document (enveloped).
 * SIN validates the signature against the AGETIC certificate chain.
 *
 * Active only on 'pro' profile — dev skips signing entirely.
 */
@Component
@Profile("pro")
@RequiredArgsConstructor
@Slf4j
public class XmlDigitalSigner {

    private final X509Certificate siatCertificate;
    private final PrivateKey      siatPrivateKey;

    static {
        // Initialize Apache Santuario — must be called once before any XMLSig operation
        Init.init();
    }

    /**
     * Sign the invoice XML string.
     *
     * @param unsignedXml  raw invoice XML produced by XmlInvoiceBuilder
     * @return             signed XML string with embedded XMLDSig signature
     */
    public String sign(String unsignedXml) throws Exception {
        log.debug("[XML-SIGNER] Signing invoice XML ({} chars)", unsignedXml.length());

        Document doc = parseXml(unsignedXml);

        // Create XMLDSig signature element
        XMLSignature signature = new XMLSignature(
            doc,
            "",                                      // base URI
            XMLSignature.ALGO_ID_SIGNATURE_RSA_SHA256
        );

        // Build transforms: enveloped + C14N
        Transforms transforms = new Transforms(doc);
        transforms.addTransform(Transforms.TRANSFORM_ENVELOPED_SIGNATURE);
        transforms.addTransform(Transforms.TRANSFORM_C14N_OMIT_COMMENTS);

        // Add document reference
        signature.addDocument(
            "",          // sign the whole document
            transforms,
            MessageDigestAlgorithm.ALGO_ID_DIGEST_SHA256
        );

        // Attach certificate info to KeyInfo
        signature.addKeyInfo(siatCertificate);
        signature.addKeyInfo(siatCertificate.getPublicKey());

        // Append signature element to the document root
        doc.getDocumentElement().appendChild(signature.getElement());

        // Sign with private key
        signature.sign(siatPrivateKey);

        String signedXml = serializeDocument(doc);
        log.debug("[XML-SIGNER] XML signed successfully ({} chars)", signedXml.length());
        return signedXml;
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private Document parseXml(String xml) throws Exception {
        DocumentBuilderFactory dbf = DocumentBuilderFactory.newInstance();
        dbf.setNamespaceAware(true);
        dbf.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        return dbf.newDocumentBuilder().parse(new InputSource(new StringReader(xml)));
    }

    private String serializeDocument(Document doc) throws Exception {
        Transformer tf = TransformerFactory.newInstance().newTransformer();
        StringWriter sw = new StringWriter();
        tf.transform(new DOMSource(doc), new StreamResult(sw));
        return sw.toString();
    }
}
