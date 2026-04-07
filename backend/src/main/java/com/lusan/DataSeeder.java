package com.lusan;

import com.lusan.fiscal.entity.CufdLog;
import com.lusan.fiscal.repository.CufdLogRepository;
import com.lusan.inventory.entity.StockItem;
import com.lusan.inventory.repository.StockRepository;
import com.lusan.pos.entity.Usuario;
import com.lusan.pos.enums.UserRole;
import com.lusan.pos.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Configuration @RequiredArgsConstructor @Slf4j
public class DataSeeder {

    @Bean @Profile("dev")
    CommandLineRunner seedDev(StockRepository stockRepo, CufdLogRepository cufdRepo,
                              UsuarioRepository userRepo, PasswordEncoder enc) {
        return args -> {
            if (!userRepo.existsByUsername("admin")) {
                userRepo.saveAll(List.of(
                    Usuario.builder().username("admin").passwordHash(enc.encode("admin123"))
                        .nombreCompleto("Administrador").rol(UserRole.ADMIN).build(),
                    Usuario.builder().username("cajero1").passwordHash(enc.encode("cajero123"))
                        .nombreCompleto("Maria Lopez").rol(UserRole.CAJERO).build(),
                    Usuario.builder().username("cajero2").passwordHash(enc.encode("cajero123"))
                        .nombreCompleto("Carlos Mamani").rol(UserRole.CAJERO).build()
                ));
                log.info("Seeded 3 users");
            }
            if (stockRepo.count() == 0) {
                stockRepo.saveAll(List.of(
                    item("SKU-001","Coca Cola 2L","Bebidas","7791813021791",100,new BigDecimal("7.50"),new BigDecimal("5.00")),
                    item("SKU-002","Pepsi 2L","Bebidas","7501005211608",80,new BigDecimal("7.00"),new BigDecimal("4.80")),
                    item("SKU-003","Agua Mineral 1.5L","Bebidas","7501035903003",150,new BigDecimal("3.50"),new BigDecimal("2.00")),
                    item("SKU-004","Jugo del Valle Mango 1L","Bebidas","7501055302030",60,new BigDecimal("9.00"),new BigDecimal("6.50")),
                    item("SKU-005","Cerveza Paceña 620ml","Bebidas","7793470000043",200,new BigDecimal("12.00"),new BigDecimal("8.00")),
                    item("SKU-006","Leche PIL Entera 1L","Lacteos","7798126700017",90,new BigDecimal("8.50"),new BigDecimal("6.00")),
                    item("SKU-007","Yogurt PIL Natural 1kg","Lacteos","7798126700031",40,new BigDecimal("14.00"),new BigDecimal("10.00")),
                    item("SKU-008","Queso Taquina 250g","Lacteos","7791813099999",35,new BigDecimal("22.00"),new BigDecimal("16.00")),
                    item("SKU-009","Arroz Grano de Oro 1kg","Almacen","7791813012399",120,new BigDecimal("12.00"),new BigDecimal("8.50")),
                    item("SKU-010","Azucar Guabira 1kg","Almacen","7798010020011",100,new BigDecimal("10.00"),new BigDecimal("7.00")),
                    item("SKU-011","Aceite Fino 1L","Almacen","7791813055012",50,new BigDecimal("18.00"),new BigDecimal("13.00")),
                    item("SKU-012","Fideos Coronilla 500g","Almacen","7791813000511",80,new BigDecimal("5.50"),new BigDecimal("3.50")),
                    item("SKU-013","Harina de Trigo 1kg","Almacen","7798010011118",70,new BigDecimal("9.00"),new BigDecimal("6.50")),
                    item("SKU-014","Sal Yodada 1kg","Almacen","7797978000012",110,new BigDecimal("3.00"),new BigDecimal("1.50")),
                    item("SKU-015","Pan de Batalla","Panaderia","000000000001",500,new BigDecimal("0.50"),new BigDecimal("0.20")),
                    item("SKU-016","Pan Marraqueta","Panaderia","000000000002",300,new BigDecimal("1.00"),new BigDecimal("0.50")),
                    item("SKU-017","Detergente Ariel 500g","Limpieza","7501006520017",45,new BigDecimal("25.00"),new BigDecimal("18.00")),
                    item("SKU-018","Jabon Palmolive 90g","Limpieza","7501003124017",80,new BigDecimal("7.00"),new BigDecimal("4.50")),
                    item("SKU-019","Papel Higienico Familia x4","Limpieza","7798031140019",60,new BigDecimal("18.00"),new BigDecimal("12.00")),
                    item("SKU-020","Papas Fritas Pringles 165g","Snacks","0038000194979",40,new BigDecimal("28.00"),new BigDecimal("20.00")),
                    item("SKU-021","Galletas Oreo 120g","Snacks","7622300489113",70,new BigDecimal("12.00"),new BigDecimal("8.00")),
                    item("SKU-022","Chocolate Toblerone 100g","Snacks","7622210951144",30,new BigDecimal("35.00"),new BigDecimal("25.00")),
                    item("SKU-023","Manzana Roja (kg)","Frutas","000000000003",30,new BigDecimal("15.00"),new BigDecimal("10.00")),
                    item("SKU-024","Tomate (kg)","Verduras","000000000004",25,new BigDecimal("8.00"),new BigDecimal("5.00")),
                    item("SKU-025","Papa Holandesa (kg)","Verduras","000000000005",50,new BigDecimal("6.00"),new BigDecimal("3.50"))
                ));
                log.info("Seeded 25 products");
            }
            if (cufdRepo.count() == 0) {
                cufdRepo.save(CufdLog.builder()
                    .cufd("CUFD-MOCK-" + LocalDateTime.now().toLocalDate() + "-DEV001")
                    .codigoControl("CTRL-MOCK-1234567890ABCDEF")
                    .cuis("CUIS-MOCK-DEV-12345")
                    .fechaVigencia(LocalDateTime.now().plusDays(1))
                    .activo(true).build());
            }
            log.info("Lusan POS [dev] ready — http://localhost:8383/swagger-ui.html");
            log.info("h2-console - http://localhost:8383/h2-console");
        };
    }

    private StockItem item(String sku, String nombre, String cat, String barcode,
                           int qty, BigDecimal precio, BigDecimal costo) {
        return StockItem.builder()
            .skuId(sku).nombre(nombre).categoria(cat).codigoBarra(barcode)
            .locationId(0L).cantidad(qty).precioVenta(precio).precioCosto(costo).build();
    }
}
