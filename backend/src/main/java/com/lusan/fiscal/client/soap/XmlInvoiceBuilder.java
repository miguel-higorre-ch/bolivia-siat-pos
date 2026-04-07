package com.lusan.fiscal.client.soap;

import com.lusan.fiscal.client.dto.InvoiceRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.*;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import java.io.StringWriter;
import java.time.format.DateTimeFormatter;

/**
 * Builds the Bolivia SIN-compliant invoice XML document.
 *
 * The XML structure follows SIN XSD schema for modalidad ELECTRONICA EN LINEA:
 *   facturaElectronica
 *     └── cabecera      (header: NIT, CUF, CUFD, client, totals)
 *     └── detalle[]     (line items: SKU, qty, price, subtotal)
 *
 * This builder produces unsigned XML. Signing is handled separately
 * by XmlDigitalSigner using Apache Santuario XMLDSig.
 *
 * Reference: https://siatinfo.impuestos.gob.bo/index.php/facturacion-en-linea
 */
@Component
@Slf4j
public class XmlInvoiceBuilder {

    private static final String SIN_NS = "http://www.impuestos.gob.bo";
    private static final DateTimeFormatter DT_FORMAT =
        DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSS");

    /**
     * Build unsigned invoice XML as a String.
     *
     * @param req  fully-populated InvoiceRequest (CUF already generated)
     * @return     well-formed XML String
     */
    public String build(InvoiceRequest req) throws Exception {
        DocumentBuilderFactory dbf = DocumentBuilderFactory.newInstance();
        dbf.setNamespaceAware(true);
        // Disable XXE
        dbf.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        DocumentBuilder db = dbf.newDocumentBuilder();
        Document doc = db.newDocument();

        // Root
        Element root = doc.createElementNS(SIN_NS, "facturaElectronica");
        root.setAttribute("xmlns:xsi", "http://www.w3.org/2001/XMLSchema-instance");
        doc.appendChild(root);

        // ── Cabecera ──────────────────────────────────────────────────────
        Element cab = doc.createElementNS(SIN_NS, "cabecera");

        addEl(doc, cab, "nitEmisor",             String.valueOf(req.getNitEmisor()));
        addEl(doc, cab, "razonSocialEmisor",     req.getRazonSocialEmisor());
        addEl(doc, cab, "municipio",             "La Paz");
        addEl(doc, cab, "telefono",              "22000000");
        addEl(doc, cab, "numeroFactura",         String.valueOf(req.getNumeroFactura() != null
                                                        ? req.getNumeroFactura() : 1));
        addEl(doc, cab, "cuf",                   nvl(req.getCuf()));
        addEl(doc, cab, "cufd",                  nvl(req.getCufd()));
        addEl(doc, cab, "codigoSucursal",        String.valueOf(req.getCodigoSucursal()));
        addEl(doc, cab, "direccion",             "Av. Principal S/N");
        addEl(doc, cab, "codigoPuntoVenta",      String.valueOf(req.getCodigoPuntoVenta()));
        addEl(doc, cab, "fechaEmision",          req.getFechaEmision().format(DT_FORMAT));
        addEl(doc, cab, "nombreRazonSocial",     req.getNombreCliente());
        addEl(doc, cab, "codigoTipoDocIdent",    "5");  // 5=NIT
        addEl(doc, cab, "numeroDocumento",       req.getNitCliente());
        addEl(doc, cab, "complemento",           "");
        addEl(doc, cab, "codigoCliente",         req.getNitCliente());
        addEl(doc, cab, "codigoMetodoPago",      String.valueOf(req.getCodigoMetodoPago()));
        addEl(doc, cab, "montoTotal",            req.getMontoTotal().toPlainString());
        addEl(doc, cab, "montoTotalSujetoIva",   req.getMontoTotal().toPlainString());
        addEl(doc, cab, "codigoMoneda",          "1");  // 1=BOB
        addEl(doc, cab, "tipoCambio",            "1");
        addEl(doc, cab, "montoTotalMoneda",      req.getMontoTotal().toPlainString());
        addEl(doc, cab, "montoGiftCard",         "0");
        addEl(doc, cab, "descuentoAdicional",    req.getDescuentoAdicional().toPlainString());
        addEl(doc, cab, "codigoExcepcion",       "0");
        addEl(doc, cab, "cafc",                  nvl(req.getCafc()));
        addEl(doc, cab, "leyenda",               "Ley N° 453: El proveedor no puede exigir el pago de tributos.");
        addEl(doc, cab, "usuario",               nvl(req.getCashierUserId()));
        addEl(doc, cab, "codigoDocumentoSector", "1");
        root.appendChild(cab);

        // ── Detalle (line items) ──────────────────────────────────────────
        for (InvoiceRequest.InvoiceLineItem line : req.getLineas()) {
            Element det = doc.createElementNS(SIN_NS, "detalle");

            addEl(doc, det, "actividadEconomica",  nvl(line.getCodigoActividad()));
            addEl(doc, det, "codigoProductoSin",   nvl(line.getCodigoProductoSin()));
            addEl(doc, det, "codigoProducto",      nvl(line.getCodigoProducto()));
            addEl(doc, det, "descripcion",         line.getDescripcion());
            addEl(doc, det, "cantidad",            line.getCantidad().toPlainString());
            addEl(doc, det, "unidadMedida",        String.valueOf(line.getUnidadMedida()));
            addEl(doc, det, "precioUnitario",      line.getPrecioUnitario().toPlainString());
            addEl(doc, det, "montoDescuento",      line.getDescuento().toPlainString());
            addEl(doc, det, "subTotal",            line.getSubTotal().toPlainString());
            addEl(doc, det, "numeroImei",          "0");

            root.appendChild(det);
        }

        String xml = serialize(doc);
        log.debug("[XML-BUILDER] Invoice XML built ({} chars, {} lines)",
            xml.length(), req.getLineas().size());
        return xml;
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private void addEl(Document doc, Element parent, String tag, String value) {
        Element el = doc.createElementNS(SIN_NS, tag);
        el.setTextContent(value != null ? value : "");
        parent.appendChild(el);
    }

    private String nvl(String s) { return s != null ? s : ""; }

    private String serialize(Document doc) throws TransformerException {
        Transformer tf = TransformerFactory.newInstance().newTransformer();
        tf.setOutputProperty(OutputKeys.INDENT,   "yes");
        tf.setOutputProperty(OutputKeys.ENCODING, "UTF-8");
        tf.setOutputProperty("{http://xml.apache.org/xslt}indent-amount", "2");
        StringWriter sw = new StringWriter();
        tf.transform(new DOMSource(doc), new StreamResult(sw));
        return sw.toString();
    }
}
