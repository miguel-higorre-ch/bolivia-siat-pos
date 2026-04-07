package com.lusan.fiscal.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * Typed binding of all siat.* properties from application.properties.
 * Injected wherever SIAT configuration is needed — avoids scattered @Value annotations.
 */
@Component
@ConfigurationProperties(prefix = "siat")
@Data
public class SiatProperties {

    private Long   nit;
    private String razonSocial;
    private int    ambiente   = 2;   // 1=Produccion, 2=Piloto
    private int    modalidad  = 2;   // 2=Electronica en Linea
    private int    codigoSucursal   = 0;
    private int    codigoPuntoVenta = 0;
    private String urlPiloto;
    private String urlProduccion;
    private String url;    // resolved by profile
    private String token;  // sistema token from SIN registration

    private Cert cert = new Cert();

    @Data
    public static class Cert {
        /** Base64-encoded P12 bytes — loaded from env/Vault, never from Git */
        private String p12Base64;
        private String password  = "changeit";
        private String alias     = "siat";
    }

    public String getActiveUrl() {
        return url != null ? url : urlPiloto;
    }
}
