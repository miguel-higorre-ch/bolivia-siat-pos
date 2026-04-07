package com.lusan.fiscal.client;

import com.lusan.fiscal.client.dto.InvoiceRequest;
import com.lusan.fiscal.client.dto.InvoiceResponse;
import com.lusan.fiscal.client.dto.SiatException;
import com.lusan.fiscal.client.soap.*;
import com.lusan.fiscal.config.SiatProperties;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import jakarta.xml.ws.BindingProvider;
import jakarta.xml.ws.Service;
import javax.xml.namespace.QName;
import java.net.URL;
import java.time.LocalDateTime;
import java.util.Map;

/**
 * PRODUCTION SIAT implementation — active on @Profile("pro").
 *
 * Full pipeline per SIN specification:
 *   1. Generate CUF (Codigo Unico de Factura) via modular-11 algorithm
 *   2. Build invoice XML matching SIN XSD schema
 *   3. Sign XML with P12 via Apache Santuario XMLDSig RSA-SHA256
 *   4. GZip compress + compute SHA-256 hash
 *   5. Call SIN SOAP recepcionFactura with circuit breaker (Resilience4j)
 *   6. On failure -> fallback to contingency queue (48h upload window)
 */
@Component
@Profile("pro")
@RequiredArgsConstructor
@Slf4j
public class RealSiatClient implements SiatClient {

    private final SiatProperties         props;
    private final XmlInvoiceBuilder      xmlBuilder;
    private final XmlDigitalSigner       xmlSigner;
    private final SiatSoapPayloadBuilder payloadBuilder;
    private final CufGenerator           cufGenerator;

    private static final String WSDL_NS = "https://siatservicios.impuestos.gob.bo/wsdl/";
    private static final QName  SERVICE_QNAME = new QName(WSDL_NS, "ServicioFacturacionCompraVentaService");
    private static final QName  PORT_QNAME    = new QName(WSDL_NS, "ServicioFacturacionCompraVentaPort");
    private static final int    SOAP_TIMEOUT  = 8_000;

    @Override
    @CircuitBreaker(name = "siat-soap", fallbackMethod = "fallbackToContingency")
    @Retry(name = "siat-soap")
    public InvoiceResponse emitirFactura(InvoiceRequest req) {
        log.info("[REAL-SIAT] Emitting NIT={} total={} lines={}",
            req.getNitCliente(), req.getMontoTotal(), req.getLineas().size());
        try {
            // 1. CUF
            String codigoControl = extractCodigoControl(req.getCufd());
            String cuf = cufGenerator.generate(req, codigoControl);
            req = req.toBuilder().cuf(cuf).build();
            log.debug("[REAL-SIAT] CUF={}", cuf);

            // 2. XML
            String unsignedXml = xmlBuilder.build(req);

            // 3. Sign
            String signedXml = xmlSigner.sign(unsignedXml);

            // 4. GZip + SHA256
            SiatSoapPayloadBuilder.SiatPayload payload = payloadBuilder.buildPayload(signedXml);

            // 5. SOAP
            String recepcion = callSoap(payload.base64GzipXml(), payload.sha256Hash(),
                                        req.getCufd(), req.getCuis());

            log.info("[REAL-SIAT] Accepted CUF={} Reception={}", cuf, recepcion);
            return InvoiceResponse.sent(cuf, recepcion);

        } catch (SiatException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new SiatException("SIAT error: " + ex.getMessage(), "SIAT_INTERNAL");
        }
    }

    @SuppressWarnings("unused")
    public InvoiceResponse fallbackToContingency(InvoiceRequest req, Throwable cause) {
        log.warn("[REAL-SIAT] Circuit open — contingency. Cause={}", cause.getMessage());
        String contCuf = "CONT-" + System.currentTimeMillis() + "-" + req.getNitCliente();
        return InvoiceResponse.queued(contCuf, req.getCafc());
    }

    @Override
    public boolean isReachable() {
        try {
            new URL(props.getActiveUrl() + "/ServicioFacturacionCompraVenta?wsdl")
                .openConnection().connect();
            return true;
        } catch (Exception e) {
            log.warn("[REAL-SIAT] Ping failed: {}", e.getMessage());
            return false;
        }
    }

    // ---------- SOAP call ----------

    private String callSoap(String b64, String hash, String cufd, String cuis) throws Exception {
        /*
         * REPLACE WITH TYPED STUBS after running wsimport:
         *   mvn jaxws:wsimport -Dwsdl.url=<SIN_WSDL_URL>
         *
         * Typed stub example (uncomment when stubs are generated):
         *
         *   ServicioFacturacionCompraVentaService svc = new ServicioFacturacionCompraVentaService();
         *   ServicioFacturacionCompraVentaPort port = svc.getServicioFacturacionCompraVentaPort();
         *   ((BindingProvider)port).getRequestContext()
         *       .put(BindingProvider.ENDPOINT_ADDRESS_PROPERTY, props.getActiveUrl() + "/sfc");
         *   SolicitudServicioRecepcionFactura req = new SolicitudServicioRecepcionFactura();
         *   // ... populate fields ...
         *   RespuestaServicioFacturacion resp = port.recepcionFactura(req);
         */

        URL wsdlUrl = new URL(props.getActiveUrl() + "/ServicioFacturacionCompraVenta?wsdl");
        Service svc = Service.create(wsdlUrl, SERVICE_QNAME);
        jakarta.xml.ws.Dispatch<String> dispatch =
            svc.createDispatch(PORT_QNAME, String.class, Service.Mode.PAYLOAD);

        Map<String, Object> ctx = dispatch.getRequestContext();
        ctx.put(BindingProvider.ENDPOINT_ADDRESS_PROPERTY,
            props.getActiveUrl() + "/ServicioFacturacionCompraVenta");
        ctx.put("com.sun.xml.ws.request.timeout", SOAP_TIMEOUT);
        ctx.put("com.sun.xml.ws.connect.timeout", SOAP_TIMEOUT);

        String response = dispatch.invoke(buildSoapBody(b64, hash, cufd, cuis));
        return parseSoapResponse(response);
    }

    private String buildSoapBody(String b64, String hash, String cufd, String cuis) {
        return "<ns2:recepcionFactura xmlns:ns2=\"%s\"><SolicitudServicioRecepcionFactura>"
             .formatted(WSDL_NS)
             + "<codigoAmbiente>%d</codigoAmbiente>".formatted(props.getAmbiente())
             + "<codigoModalidad>%d</codigoModalidad>".formatted(props.getModalidad())
             + "<codigoSistema>%s</codigoSistema>".formatted(props.getToken())
             + "<nit>%d</nit>".formatted(props.getNit())
             + "<cuis>%s</cuis>".formatted(cuis)
             + "<cufd>%s</cufd>".formatted(cufd)
             + "<codigoSucursal>%d</codigoSucursal>".formatted(props.getCodigoSucursal())
             + "<fechaEnvio>%s</fechaEnvio>".formatted(LocalDateTime.now())
             + "<archivo>%s</archivo>".formatted(b64)
             + "<hashArchivo>%s</hashArchivo>".formatted(hash)
             + "<codigoPuntoVenta>%d</codigoPuntoVenta>".formatted(props.getCodigoPuntoVenta())
             + "<tipoFacturaDocumento>1</tipoFacturaDocumento>"
             + "</SolicitudServicioRecepcionFactura></ns2:recepcionFactura>";
    }

    private String parseSoapResponse(String resp) {
        if (!resp.contains("<transaccion>true</transaccion>")) {
            String msg = extractBetween(resp, "<mensajes>", "</mensajes>");
            throw new SiatException("SIN rejected: " + msg, "SIN_REJECTED");
        }
        String code = extractBetween(resp, "<codigoRecepcion>", "</codigoRecepcion>");
        if (code.isBlank()) throw new SiatException("No reception code from SIN", "SIN_NO_CODE");
        return code;
    }

    private String extractBetween(String xml, String open, String close) {
        int s = xml.indexOf(open), e = xml.indexOf(close);
        if (s < 0 || e <= s) return "";
        return xml.substring(s + open.length(), e).strip();
    }

    private String extractCodigoControl(String cufd) {
        if (cufd == null) return "";
        int idx = cufd.lastIndexOf("-CTRL-");
        return idx >= 0 ? cufd.substring(idx + 6) : cufd;
    }
}
