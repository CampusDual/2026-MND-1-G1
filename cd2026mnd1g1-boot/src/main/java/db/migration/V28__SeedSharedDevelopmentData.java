package db.migration;

import org.flywaydb.core.api.migration.BaseJavaMigration;
import org.flywaydb.core.api.migration.Context;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Plan aplicado: sincroniza los datos comunes aprobados y conserva los historiales operativos.
 */
public class V28__SeedSharedDevelopmentData extends BaseJavaMigration {

    private static final String DEVELOPMENT_PASSWORD = "admin1234";
    private static final Map<String, Long> ROLE_IDS = Map.of(
            "GERENTE", 1L,
            "CUIDADOR", 2L,
            "PELUQUERO", 3L,
            "ADMIN", 4L,
            "RECEPCIONISTA", 5L,
            "TUTOR", 6L
    );
    private static final Map<String, String> ROLE_DESCRIPTIONS = Map.of(
            "GERENTE", "Gerencia del centro",
            "CUIDADOR", "Personal cuidador responsable de grupos",
            "PELUQUERO", "Personal de peluqueria y gestion de agenda",
            "ADMIN", "Administracion del centro",
            "RECEPCIONISTA", "Personal de recepcion",
            "TUTOR", "Tutor de perros"
    );

    @Override
    public void migrate(Context context) throws SQLException {
        Connection connection = context.getConnection();
        synchronizeCenters(connection);
        synchronizeRoles(connection);
        synchronizeTutors(connection);
        synchronizeUsers(connection);
        deleteUnreferencedExtraRoles(connection);
        synchronizeDogs(connection);
        synchronizeAuthorizedPeople(connection);
        synchronizeGroups(connection);
        synchronizeGroomingServices(connection);
        synchronizeDogDetails(connection);
        deleteUnreferencedExcept(connection, "centro", Set.of(1L, 2L, 3L, 4L));
        restartIdentity(connection, "centro");
        restartIdentity(connection, "rol");
        restartIdentity(connection, "tutor");
        restartIdentity(connection, "USUARIOS");
        restartIdentity(connection, "perro");
        restartIdentity(connection, "persona_autorizada");
    }

    private void synchronizeCenters(Connection connection) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "UPDATE centro SET cif = ? WHERE id = ?"
        )) {
            for (long id = 1; id <= 4; id++) {
                if (rowExists(connection, "centro", id)) {
                    statement.setString(1, "SEED-TMP-" + id);
                    statement.setLong(2, id);
                    statement.executeUpdate();
                }
            }
        }

        String[] data = rows("""
                1|PawCare|PROPIA|B12345678|Rúa da Praia, 18|15160|Sada|981620101|hola@pawcare.es|true|2026-09-15 09:00:00
                2|Can de Oleiros|CLIENTE|B23456781|Rúa dos Regos, 12|15173|Oleiros|981620102|contacto@candoleiros.com|true|2026-09-22 10:30:00
                3|Residencia Canina Coruña|CLIENTE|B34567892|Rúa Gambrinus, 45|15008|A Coruña|981620103|info@residenciacoruna.com|true|2026-10-05 11:15:00
                4|Patas Felices Bergondo|CLIENTE|B45678903|Avenida de A Coruña, 21|15165|Bergondo|981620104|hola@patasfelices.com|true|2026-10-18 12:00:00
                """);
        String updateSql = """
                UPDATE centro SET nombre = ?, tipo = ?, cif = ?, direccion = ?, codigo_postal = ?,
                    localidad = ?, telefono = ?, email = ?, activo = ?, creado_en = ? WHERE id = ?
                """;
        String insertSql = """
                INSERT INTO centro
                    (id, nombre, tipo, cif, direccion, codigo_postal, localidad, telefono, email, activo, creado_en)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;
        for (String row : data) {
            String[] value = fields(row, 11);
            long id = Long.parseLong(value[0]);
            int updated;
            try (PreparedStatement statement = connection.prepareStatement(updateSql)) {
                bindCenter(statement, value, 1);
                statement.setLong(11, id);
                updated = statement.executeUpdate();
            }
            if (updated == 0) {
                try (PreparedStatement statement = connection.prepareStatement(insertSql)) {
                    statement.setLong(1, id);
                    bindCenter(statement, value, 2);
                    statement.executeUpdate();
                }
            }
        }
        deleteUnreferencedExcept(connection, "centro", Set.of(1L, 2L, 3L, 4L));
    }

    private void synchronizeRoles(Connection connection) throws SQLException {
        Map<Long, String> roleNamesById = new HashMap<>();
        List<RolePermission> rolePermissions = new ArrayList<>();
        try (PreparedStatement query = connection.prepareStatement("SELECT id, nombre FROM rol");
             ResultSet result = query.executeQuery()) {
            while (result.next()) {
                roleNamesById.put(result.getLong("id"), result.getString("nombre").toUpperCase());
            }
        }

        Set<String> seededRoleNames = new HashSet<>();
        for (long id = 1; id <= 6; id++) {
            String roleName = roleNamesById.get(id);
            if (roleName == null || !ROLE_IDS.containsKey(roleName)) {
                throw new SQLException("La tabla ROL debe tener los seis roles canónicos con IDs del 1 al 6");
            }
            seededRoleNames.add(roleName);
        }
        if (!seededRoleNames.containsAll(ROLE_IDS.keySet())) {
            throw new SQLException("Falta al menos uno de los seis roles canónicos en ROL");
        }

        try (PreparedStatement query = connection.prepareStatement("""
                     SELECT r.nombre, rp.permiso_id
                     FROM rol_permiso rp
                     JOIN rol r ON r.id = rp.rol_id
                     """);
             ResultSet result = query.executeQuery()) {
            while (result.next()) {
                rolePermissions.add(new RolePermission(
                        result.getString("nombre").toUpperCase(),
                        result.getLong("permiso_id")
                ));
            }
        }

        for (Map.Entry<Long, String> role : roleNamesById.entrySet()) {
            Long targetId = ROLE_IDS.get(role.getValue());
            if (targetId != null && !targetId.equals(role.getKey())) {
                try (PreparedStatement statement = connection.prepareStatement(
                        "UPDATE USUARIOS SET rol_id = ? WHERE rol_id = ?"
                )) {
                    statement.setLong(1, targetId);
                    statement.setLong(2, role.getKey());
                    statement.executeUpdate();
                }
            }
        }

        execute(connection, "DELETE FROM rol_permiso");
        try (PreparedStatement statement = connection.prepareStatement(
                "INSERT INTO rol_permiso (rol_id, permiso_id) VALUES (?, ?)"
        )) {
            for (RolePermission permission : rolePermissions) {
                Long roleId = ROLE_IDS.get(permission.roleName());
                if (roleId == null) {
                    roleId = roleIdByName(connection, permission.roleName());
                    if (roleId == null) {
                        continue;
                    }
                }
                statement.setLong(1, roleId);
                statement.setLong(2, permission.permissionId());
                statement.addBatch();
            }
            statement.executeBatch();
        }

        try (PreparedStatement statement = connection.prepareStatement(
                "UPDATE rol SET nombre = ? WHERE id = ?"
        )) {
            for (long id = 1; id <= 6; id++) {
                statement.setString(1, "SEED-TMP-ROLE-" + id);
                statement.setLong(2, id);
                statement.executeUpdate();
            }
        }
        try (PreparedStatement statement = connection.prepareStatement(
                "UPDATE rol SET nombre = ?, descripcion = ? WHERE id = ?"
        )) {
            for (Map.Entry<String, Long> role : ROLE_IDS.entrySet()) {
                statement.setString(1, role.getKey());
                statement.setString(2, ROLE_DESCRIPTIONS.get(role.getKey()));
                statement.setLong(3, role.getValue());
                statement.executeUpdate();
            }
        }
    }

    private void deleteUnreferencedExtraRoles(Connection connection) throws SQLException {
        for (Long id : readIds(connection, "rol")) {
            if (id > 6 && !hasUserRoleReference(connection, id)) {
                deleteById(connection, "rol_permiso", "rol_id", id);
                deleteById(connection, "rol", "id", id);
            }
        }
    }

    private void synchronizeTutors(Connection connection) throws SQLException {
        for (long id = 1; id <= 24; id++) {
            if (rowExists(connection, "tutor", id)) {
                try (PreparedStatement statement = connection.prepareStatement(
                        "UPDATE tutor SET dni = ? WHERE id = ?"
                )) {
                    statement.setString(1, "SEED-TMP-" + id);
                    statement.setLong(2, id);
                    statement.executeUpdate();
                }
            }
        }

        String[] data = rows("""
                1|Marta|López Gómez|32784120L|marta.lopez@example.com|654789123|2026-10-12 09:15:00
                2|Javier|García Iglesias|44690311S|javier.garcia@example.com|682341600|2026-10-15 11:30:00
                3|Laura|Fernández Pérez|53218744T|laura.fernandez@example.com|666932122|2026-10-18 10:20:00
                4|Diego|Rodríguez Domínguez|32904561H|diego.rodriguez@example.com|655099878|2026-10-20 16:45:00
                5|Ana|Pérez Alonso|77245608J|ana.perez@example.com|612314151|2026-10-22 12:10:00
                6|Pablo|Sánchez Freire|87299103E|pablo.sanchez@example.com|678901234|2026-10-25 09:40:00
                7|Isabel|Martín Suárez|41329867C|isabel.martin@example.com|654321098|2026-10-27 13:25:00
                8|Carlos|Gómez Pena|76324598T|carlos.gomez@example.com|660090876|2026-10-29 17:00:00
                9|Elena|Díaz Vázquez|32096754R|elena.diaz@example.com|600185327|2026-11-01 10:15:00
                10|Miguel|Ruiz Garzas|34546576Y|miguel.ruiz@example.com|612324253|2026-11-03 11:45:00
                11|Sara|Torres Patiño|78987654F|sara.torres@example.com|676866900|2026-11-05 15:30:00
                12|Daniel|Romero Lucas|32343536G|daniel.romero@example.com|612365432|2026-11-07 09:20:00
                13|Paula|Castro Vila|45398567D|paula.castro@example.com|609899765|2026-11-09 12:00:00
                14|Alberto|Navarro Arribas|34211223H|alberto.navarro@example.com|612324256|2026-11-11 16:10:00
                15|Cristina|Vega Bello|32343536J|cristina.vega@example.com|634542314|2026-11-13 10:30:00
                16|Sergio|Molina Cuevas|54656565L|sergio.molina@example.com|676685645|2026-11-15 14:20:00
                17|Lucía|Ortega Corzo|76898909N|lucia.ortega@example.com|690989790|2026-11-17 09:50:00
                18|Andrés|Iglesias Valeiras|32324354C|andres.iglesias@example.com|661122343|2026-11-19 11:15:00
                19|Beatriz|Ramos Pose|34545465K|beatriz.ramos@example.com|600899007|2026-11-21 13:40:00
                20|David|Suárez Seijas|76893674Y|david.suarez@example.com|610233453|2026-11-23 16:30:00
                21|María|Alonso Naveira|32455478D|maria.alonso@example.com|668979896|2026-11-25 10:00:00
                22|Marcos|Gil Olveira|76821340P|marcos.gil@example.com|665798907|2026-11-27 12:30:00
                23|Natalia|Vázquez Arufe|32344556U|natalia.vazquez@example.com|600898769|2026-11-29 15:45:00
                24|Roberto|Méndez Lago|34590786J|roberto.mendez@example.com|656767689|2026-12-01 09:10:00
                """);
        String updateSql = """
                UPDATE tutor SET centro_id = 1, nombre = ?, apellidos = ?, dni = ?, email = ?,
                    telefono = ?, creado_en = ? WHERE id = ?
                """;
        String insertSql = """
                INSERT INTO tutor (id, centro_id, nombre, apellidos, dni, email, telefono, creado_en)
                VALUES (?, 1, ?, ?, ?, ?, ?, ?)
                """;
        for (String row : data) {
            String[] value = fields(row, 7);
            long id = Long.parseLong(value[0]);
            int updated;
            try (PreparedStatement statement = connection.prepareStatement(updateSql)) {
                bindTutor(statement, value, 1);
                statement.setLong(7, id);
                updated = statement.executeUpdate();
            }
            if (updated == 0) {
                try (PreparedStatement statement = connection.prepareStatement(insertSql)) {
                    statement.setLong(1, id);
                    bindTutor(statement, value, 2);
                    statement.executeUpdate();
                }
            }
        }
    }

    private void synchronizeUsers(Connection connection) throws SQLException {
        String[] data = rows("""
                1|2|Antía|López Tenreiro|32891452K|antia.lopez@pawcare.es|https://example.com/fotos/elena.jpg|true|2026-11-16 15:21:09.511|elena.martinez@pawcare.es|
                1|2|Marcos|Vázquez Rey|44512890M|marcos.vazquez@pawcare.es|https://example.com/fotos/marcos.jpg|true|2026-11-16 15:21:09.511|marcos.vazquez@pawcare.es|
                1|2|Sofía|Núñez Castro|53109482P|sofia.nunez@pawcare.es||true|2026-11-16 15:21:09.511|sofia.nunez@pawcare.es|
                1|3|Lucía|Fernández Bello|76420195R|lucia.fernandez@pawcare.es|https://example.com/fotos/lucia.jpg|true|2026-11-16 15:21:09.511|lucia.fernandez@pawcare.es|
                1|4|Admin|Guardería Demo|00000000T|admin@guarderiademo.test||true|2026-11-17 12:15:03.630|admin|
                1|5|Vanessa|Pallas Muiño|76890543D|vanessa.pallas@pawcare.es||true|2026-11-17 13:10:40.255|recepcionista|
                3|6|Nuria|Suárez Castro|34251678G|hola@patasfelices.com||true|2026-11-17 13:10:40.313|tutor|
                2|6|Javier|Gómez Iglesias|32584120L|contacto@candoleiros.com||true|2026-11-19 13:39:59.996|javier.gomez@example.com|
                1|6|Marta|López Gómez|32784120L|marta.lopez@example.com||true|2026-11-19 13:39:59.996|marta.lopez@example.com|1
                1|6|Javier|García Iglesias|44690311S|javier.garcia@example.com||true|2026-11-19 13:39:59.996|javier.garcia@example.com|2
                1|6|Laura|Fernández Pérez|53218744T|laura.fernandez@example.com||true|2026-11-19 13:39:59.996|laura.fernandez@example.com|3
                1|6|Diego|Rodríguez Domínguez|32904561H|diego.rodriguez@example.com||true|2026-11-19 13:39:59.996|diego.rodriguez@example.com|4
                1|1|Alejando|Alonso Pérez|32896543E|alex.alonso@pawcare.es||true|2026-11-29 21:43:01.419|alex.alonso|
                3|6|Elena|Martínez Soto|56789432W|info@residenciacoruna.com||true|2026-11-29 21:43:09.704|info@residenciacoruna.com|
                1|6|Ana|Pérez Alonso|77245608J|ana.perez@example.com||true|2026-12-06 23:03:48.051|ana.perez@example.com|5
                1|6|Pablo|Sánchez Freire|87299103E|pablo.sanchez@example.com||true|2026-12-06 23:05:01.549|pablo.sanchez@example.com|6
                1|6|Isabel|Martín Suárez|41329867C|isabel.martin@example.com||true|2026-12-06 23:05:58.940|isabel.martin@example.com|7
                1|6|Carlos|Gómez Pena|76324598T|carlos.gomez@example.com||true|2026-12-06 23:08:01.701|carlos.gomez@example.com|8
                1|6|Elena|Díaz Vázquez|32096754R|elena.diaz@example.com||true|2026-12-06 23:08:01.702|elena.diaz@example.com|9
                1|6|Miguel|Ruiz Garzas|34546576Y|miguel.ruiz@example.com||true|2026-12-06 23:08:01.703|miguel.ruiz@example.com|10
                1|6|Sara|Torres Patiño|78987654F|sara.torres@example.com||true|2026-12-06 23:11:05.809|sara.torres@example.com|11
                1|6|Daniel|Romero Lucas|32343536G|daniel.romero@example.com||true|2026-12-06 23:11:05.810|daniel.romero@example.com|12
                1|6|Paula|Castro Vila|45398567D|paula.castro@example.com||true|2026-12-06 23:11:05.811|paula.castro@example.com|13
                1|6|Alberto|Navarro Arribas|34211223H|alberto.navarro@example.com||true|2026-12-06 23:11:05.812|alberto.navarro@example.com|14
                1|6|Cristina|Vega Bello|32343536J|cristina.vega@example.com||true|2026-12-06 23:11:05.813|cristina.vega@example.com|15
                1|6|Sergio|Molina Cuevas|54656565L|sergio.molina@example.com||true|2026-12-06 23:14:28.251|sergio.molina@example.com|16
                1|6|Lucía|Ortega Corzo|76898909N|lucia.ortega@example.com||true|2026-12-06 23:14:28.253|lucia.ortega@example.com|17
                1|6|Andrés|Iglesias Valeiras|32324354C|andres.iglesias@example.com||true|2026-12-06 23:14:28.255|andres.iglesias@example.com|18
                1|6|Beatriz|Ramos Pose|34545465K|beatriz.ramos@example.com||true|2026-12-06 23:14:28.257|beatriz.ramos@example.com|19
                1|6|David|Suárez Seijas|76893674Y|david.suarez@example.com||true|2026-12-06 23:14:28.258|david.suarez@example.com|20
                1|6|María|Alonso Naveira|32455478D|maria.alonso@example.com||true|2026-12-06 23:16:47.376|maria.alonso@example.com|21
                1|6|Marcos|Gil Olveira|76821340P|marcos.gil@example.com||true|2026-12-06 23:16:47.378|marcos.gil@example.com|22
                1|6|Natalia|Vázquez Arufe|32344556U|natalia.vazquez@example.com||true|2026-12-06 23:16:47.378|natalia.vazquez@example.com|23
                1|6|Roberto|Méndez Lago|34590786J|roberto.mendez@example.com||true|2026-12-06 23:16:47.379|roberto.mendez@example.com|24
                """);

        String passwordHash = new BCryptPasswordEncoder().encode(DEVELOPMENT_PASSWORD);
        for (long id = 1; id <= data.length; id++) {
            if (rowExists(connection, "USUARIOS", id)) {
                try (PreparedStatement statement = connection.prepareStatement(
                        "UPDATE USUARIOS SET dni = ?, email = ?, username = ? WHERE id = ?"
                )) {
                    statement.setString(1, "SEED-TMP-DNI-" + id);
                    statement.setString(2, "seed-tmp-" + id + "@invalid.local");
                    statement.setString(3, "seed-tmp-" + id);
                    statement.setLong(4, id);
                    statement.executeUpdate();
                }
            }
        }

        String updateSql = """
                UPDATE USUARIOS SET centro_id = ?, rol_id = ?, nombre = ?, apellidos = ?, dni = ?,
                    email = ?, password_hash = ?, foto_url = ?, activo = ?, creado_en = ?,
                    username = ?, tutor_id = ? WHERE id = ?
                """;
        String insertSql = """
                INSERT INTO USUARIOS
                    (id, centro_id, rol_id, nombre, apellidos, dni, email, password_hash,
                     foto_url, activo, creado_en, username, tutor_id)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;
        for (int index = 0; index < data.length; index++) {
            String[] value = fields(data[index], 11);
            long id = index + 1L;
            try (PreparedStatement statement = connection.prepareStatement(updateSql)) {
                bindUser(statement, value, passwordHash, 1);
                statement.setLong(13, id);
                if (statement.executeUpdate() == 0) {
                    try (PreparedStatement insert = connection.prepareStatement(insertSql)) {
                        insert.setLong(1, id);
                        bindUser(insert, value, passwordHash, 2);
                        insert.executeUpdate();
                    }
                }
            }
        }
        deleteUnreferencedExcept(connection, "USUARIOS", ids(1, data.length));
    }

    private void synchronizeDogs(Connection connection) throws SQLException {
        execute(connection, "DELETE FROM alergia");
        execute(connection, "DELETE FROM medicacion");
        execute(connection, "DELETE FROM ficha_peluqueria");

        String[] data = rows("""
                1|1|1|Luna|Labrador Retriever|2021-04-15|GRANDE|Sociable, cariñosa y juguetona. Le encanta estar acompañada.|Alimentación seca para perros adultos de raza grande. Dos tomas diarias.|perros/LabradorRetriever2.jpg|2026-10-12 10:00:00
                2|1|2|Toby|Yorkshire Terrier|2022-08-20|PEQUENO|Activo, curioso y algo desconfiado al principio con desconocidos.|Pienso para perros adultos de raza pequeña. Dos tomas diarias.|perros/YorkshireTerrier1.jpg|2026-10-15 12:00:00
                3|1|3|Max|Pastor Alemán|2020-11-10|GRANDE|Inteligente, obediente y protector. Necesita actividad física diaria.|Pienso para perros adultos de raza grande. Dos tomas diarias.|perros/PastorAleman1.jpg|2026-10-18 10:30:00
                4|1|4|Nala|Mestizo|2023-02-05|MEDIANO|Tranquila, afectuosa y sociable con otros perros.|Alimentación seca para perros adultos de tamaño mediano. Dos tomas diarias.|perros/Mestizo1.jpg|2026-10-20 11:15:00
                5|1|5|Coco|Chihuahua|2022-06-12|PEQUENO|Cariñoso, vivaz y bastante territorial con otros perros.|Pienso específico para perros adultos de raza mini. Dos tomas pequeñas.|perros/Chihuahua.jpg|2026-10-22 12:30:00
                6|1|6|Thor|Golden Retriever|2021-09-25|GRANDE|Muy sociable, juguetón y cariñoso. Le encanta el contacto humano.|Pienso para perros adultos de raza grande. Dos tomas diarias.|perros/GoldenRetriever1.jpg|2026-10-25 09:45:00
                7|1|7|Kira|Mestizo|2024-01-18|PEQUENO|Tímida al principio, pero muy cariñosa cuando gana confianza.|Alimentación seca para perros adultos de tamaño pequeño. Dos tomas diarias.|perros/Mestizo4.jpg|2026-10-26 10:00:00
                8|1|8|Leo|Bulldog Francés|2022-03-30|MEDIANO|Tranquilo, sociable y juguetón. No tolera bien el ejercicio intenso.|Pienso para perros adultos de raza pequeña o mediana. Dos tomas diarias.|perros/BulldogFrances.jpg|2026-10-29 11:30:00
                9|1|9|Lola|Beagle|2023-05-14|MEDIANO|Alegre, curiosa y activa. Tiene mucho interés por los olores.|Pienso para perros adultos de tamaño mediano. Dos tomas diarias.|perros/Beagle.jpg|2026-10-30 12:15:00
                10|1|1|Rocky|Labrador Retriever|2019-12-08|GRANDE|Extrovertido, juguetón y muy sociable con personas y animales.|Pienso para perros adultos de raza grande. Controlar las raciones para evitar sobrepeso.|perros/LabradorRetriever3.jpg|2026-11-01 09:30:00
                11|1|10|Bella|Caniche Toy|2023-07-22|PEQUENO|Cariñosa, inteligente y muy apegada a las personas.|Pienso para perros adultos de raza mini. Dos tomas diarias.|perros/CanicheToy.jpg|2026-11-02 10:15:00
                12|1|11|Bruno|Boxer|2021-01-17|GRANDE|Enérgico, sociable y juguetón. Necesita actividad y entretenimiento.|Pienso para perros adultos de raza grande. Dos tomas diarias.|perros/Boxer.jpg|2026-11-04 11:00:00
                13|1|12|Maya|Border Collie|2022-10-03|MEDIANO|Muy inteligente, activa y obediente. Necesita estimulación mental.|Pienso para perros adultos activos de tamaño mediano. Dos tomas diarias.|perros/BorderCollie.jpg|2026-11-06 12:30:00
                14|1|13|Pipo|Bichón Maltés|2024-02-11|PEQUENO|Simpático, cariñoso y sociable. Le gusta jugar con otros perros.|Pienso para perros adultos de raza pequeña. Dos tomas diarias.|perros/BichonMaltes.jpg|2026-11-08 10:00:00
                15|1|14|Zeus|Mastín Español|2019-06-19|GRANDE|Noble, tranquilo y protector. Puede mostrarse reservado con desconocidos.|Pienso para perros adultos de raza gigante. Dos tomas diarias.|perros/MastinEspanol.jpg|2026-11-10 09:45:00
                16|1|15|Noa|Mestizo|2020-09-14|GRANDE|Tranquila, sociable y obediente. Se adapta bien a entornos nuevos.|Alimentación seca para perros adultos de tamaño grande. Dos tomas diarias.|perros/Mestizo2.jpg|2026-11-12 11:30:00
                17|1|24|Otto|Cocker Spaniel|2022-12-01|MEDIANO|Alegre, cariñoso y sociable. Algo inquieto cuando está emocionado.|Pienso para perros adultos de tamaño mediano. Dos tomas diarias.|perros/CockerSpaniel.jpg|2026-11-14 12:00:00
                18|1|16|Duna|Podenco|2021-07-09|MEDIANO|Independiente, activa y sensible. Le gusta correr y explorar.|Pienso para perros adultos activos de tamaño mediano. Dos tomas diarias.|perros/Podenco.jpg|2026-11-16 10:30:00
                19|1|5|Simba|Pomerania|2023-11-16|PEQUENO|Vivaz, curioso y sociable. Le gusta llamar la atención.|Pienso para perros adultos de raza mini. Dos tomas diarias.|perros/Pomerania.jpg|2026-11-17 11:15:00
                20|1|3|Arya|Pastor Alemán|2022-04-28|GRANDE|Activa, inteligente y protectora. Responde bien al adiestramiento.|Pienso para perros adultos de raza grande. Dos tomas diarias.|perros/PastorAleman2.jpg|2026-11-19 09:30:00
                21|1|17|Bimba|Mestizo|2024-06-05|PEQUENO|Juguetona, algo tímida con desconocidos y cariñosa con su familia.|Alimentación seca para perros adultos de tamaño pequeño. Dos tomas diarias.|perros/Mestizo6.jpg|2026-11-20 10:45:00
                22|1|2|Milo|Teckel|2021-02-23|PEQUENO|Curioso, valiente y bastante independiente. Le gusta explorar.|Pienso para perros adultos de raza pequeña. Dos tomas diarias.|perros/Teckel.jpg|2026-11-22 12:00:00
                23|1|18|Golfo|Labrador Retriever|2026-09-10|PEQUENO|Muy juguetón, curioso y sociable. Todavía está aprendiendo normas básicas.|Pienso específico para cachorros de raza grande. Tres tomas diarias.|perros/LabradorRetriever1.jpg|2026-11-23 09:15:00
                24|1|19|Kiara|Schnauzer Miniatura|2023-03-12|PEQUENO|Despierta, inteligente y activa. Puede ladrar ante ruidos desconocidos.|Pienso para perros adultos de raza pequeña. Dos tomas diarias.|perros/SchnauzerMiniatura.jpg|2026-11-24 10:30:00
                25|1|20|Rocco|American Staffordshire Terrier|2021-08-07|GRANDE|Cariñoso, enérgico y juguetón. Necesita actividad física regular.|Pienso para perros adultos de tamaño grande. Dos tomas diarias.|perros/AmericanStaffordshireTerrier.jpg|2026-11-25 11:45:00
                26|1|21|Nina|Mestizo|2022-05-21|MEDIANO|Dócil, tranquila y sociable. Se relaciona bien con otros perros.|Alimentación seca para perros adultos de tamaño mediano. Dos tomas diarias.|perros/Mestizo5.jpg|2026-11-26 12:15:00
                27|1|22|Lucky|Jack Russell Terrier|2023-09-02|PEQUENO|Muy activo, curioso y juguetón. Necesita estimulación y ejercicio.|Pienso para perros adultos activos de raza pequeña. Dos tomas diarias.|perros/JackRussellTerrier.jpg|2026-11-27 09:30:00
                28|1|6|Dana|Golden Retriever|2020-12-14|GRANDE|Dulce, tranquila y muy sociable con personas y otros animales.|Pienso para perros adultos de raza grande. Dos tomas diarias.|perros/GoldenRetriever1.jpg|2026-11-28 10:45:00
                29|1|23|Pancho|Bodeguero Andaluz|2024-04-19|MEDIANO|Alegre, despierto y muy activo. Le encanta jugar y correr.|Pienso para perros adultos de tamaño mediano. Dos tomas diarias.|perros/BodegueroAndaluz.jpg|2026-11-29 12:00:00
                30|1|4|Chispa|Mestizo|2022-01-30|MEDIANO|Sociable, juguetona y cariñosa. Se adapta fácilmente a nuevas personas.|Alimentación seca para perros adultos de tamaño mediano. Dos tomas diarias.|perros/Mestizo3.jpg|2026-12-01 10:15:00
                """);
        String updateSql = """
                UPDATE perro SET centro_id = ?, tutor_id = ?, nombre = ?, raza = ?, fecha_nacimiento = ?,
                    tamano = ?, temperamento = ?, pautas_alimentacion = ?, foto_url = ?, activo = TRUE,
                    creado_en = ?, informacion_declarada_por_tutor = TRUE,
                    alimentacion_declarada_por_tutor = TRUE, temperamento_declarado_por_tutor = TRUE,
                    preferencia_incidencia_leve = 'NOTIFICACION',
                    preferencia_incidencia_moderada = 'NOTIFICACION',
                    preferencia_incidencia_grave = 'NOTIFICACION' WHERE id = ?
                """;
        String insertSql = """
                INSERT INTO perro
                    (id, centro_id, tutor_id, nombre, raza, fecha_nacimiento, tamano, temperamento,
                     pautas_alimentacion, foto_url, activo, creado_en, informacion_declarada_por_tutor,
                     alimentacion_declarada_por_tutor, temperamento_declarado_por_tutor,
                     preferencia_incidencia_leve, preferencia_incidencia_moderada, preferencia_incidencia_grave)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, TRUE, ?, TRUE, TRUE, TRUE,
                        'NOTIFICACION', 'NOTIFICACION', 'NOTIFICACION')
                """;
        for (String row : data) {
            String[] value = fields(row, 11);
            long id = Long.parseLong(value[0]);
            try (PreparedStatement statement = connection.prepareStatement(updateSql)) {
                bindDog(statement, value, 1);
                statement.setLong(11, id);
                if (statement.executeUpdate() == 0) {
                    try (PreparedStatement insert = connection.prepareStatement(insertSql)) {
                        insert.setLong(1, id);
                        bindDog(insert, value, 2);
                        insert.executeUpdate();
                    }
                }
            }
        }
        deleteUnreferencedGreaterThan(connection, "perro", 30);
    }

    private void synchronizeAuthorizedPeople(Connection connection) throws SQLException {
        String[] data = rows("""
                1|1|Pedro López Martínez|612345101|1|2026-10-15 10:30:00
                2|2|Lucía García Pérez|612345102|2|2026-10-17 12:15:00
                3|3|Carlos Fernández Soto|612345103|3|2026-10-20 09:45:00
                4|3|Marta Fernández Soto|612345104|3|2026-10-22 16:20:00
                5|5|Jorge Pérez Martín|612345105|5|2026-10-24 11:10:00
                6|6|Elena Sánchez García|612345106|6|2026-10-27 13:30:00
                7|8|Ana Gómez Rodríguez|612345107|8|2026-10-30 10:00:00
                8|10|Raúl Ruiz Fernández|612345108|10|2026-11-04 15:45:00
                9|10|Carmen Ruiz Fernández|612345109|10|2026-11-06 09:20:00
                10|15|Javier Vega López|612345110|15|2026-11-14 12:30:00
                11|20|Laura Suárez Castro|612345111|20|2026-11-25 17:00:00
                12|24|Manuel Méndez Torres|612345112|24|2026-12-02 10:15:00
                """);
        String updateSql = """
                UPDATE persona_autorizada SET tutor_id = ?, nombre = ?, telefono = ?,
                    registrado_por_usuario_id = ?, creado_en = ? WHERE id = ?
                """;
        String insertSql = """
                INSERT INTO persona_autorizada
                    (id, tutor_id, nombre, telefono, registrado_por_usuario_id, creado_en)
                VALUES (?, ?, ?, ?, ?, ?)
                """;
        for (String row : data) {
            String[] value = fields(row, 6);
            long id = Long.parseLong(value[0]);
            try (PreparedStatement statement = connection.prepareStatement(updateSql)) {
                bindAuthorizedPerson(statement, value, 1);
                statement.setLong(6, id);
                if (statement.executeUpdate() == 0) {
                    try (PreparedStatement insert = connection.prepareStatement(insertSql)) {
                        insert.setLong(1, id);
                        bindAuthorizedPerson(insert, value, 2);
                        insert.executeUpdate();
                    }
                }
            }
        }
        deleteUnreferencedExcept(connection, "persona_autorizada", ids(1, data.length));
    }

    private void synchronizeGroups(Connection connection) throws SQLException {
        execute(connection, "UPDATE grupo SET cuidador_id = NULL");
        deleteUnreferencedExcept(connection, "grupo", Set.of());

        String[] data = rows("""
                Pequeños|Sala 1|15|2
                Medianos|Sala 2|15|3
                Grandes|Sala 3|12|4
                """);
        for (String row : data) {
            String[] value = fields(row, 4);
            try (PreparedStatement query = connection.prepareStatement(
                    "SELECT id FROM grupo WHERE centro_id = 1 AND nombre = ?"
            )) {
                query.setString(1, value[0]);
                try (ResultSet result = query.executeQuery()) {
                    if (result.next()) {
                        try (PreparedStatement update = connection.prepareStatement(
                                "UPDATE grupo SET sala = ?, capacidad_max = ?, cuidador_id = ? WHERE id = ?"
                        )) {
                            update.setString(1, value[1]);
                            update.setInt(2, Integer.parseInt(value[2]));
                            update.setLong(3, Long.parseLong(value[3]));
                            update.setLong(4, result.getLong(1));
                            update.executeUpdate();
                        }
                        continue;
                    }
                }
            }
            try (PreparedStatement insert = connection.prepareStatement(
                    "INSERT INTO grupo (centro_id, nombre, sala, capacidad_max, cuidador_id) VALUES (1, ?, ?, ?, ?)"
            )) {
                insert.setString(1, value[0]);
                insert.setString(2, value[1]);
                insert.setInt(3, Integer.parseInt(value[2]));
                insert.setLong(4, Long.parseLong(value[3]));
                insert.executeUpdate();
            }
        }
    }

    private void synchronizeGroomingServices(Connection connection) throws SQLException {
        String[] data = rows("""
                Baño e higiene básica|45|18.00
                Baño y secado|60|25.00
                Baño, secado y cepillado|75|30.00
                Corte de pelo completo|90|40.00
                Corte de pelo según raza|120|50.00
                Corte de uñas|15|8.00
                Limpieza de oídos|15|8.00
                Limpieza dental|20|12.00
                Limpieza de glándulas anales|15|10.00
                Deslanado (stripping)|90|45.00
                Tratamiento antipulgas y garrapatas|30|20.00
                Baño medicado (dermatológico)|60|35.00
                Hidratación de pelo y almohadillas|30|15.00
                Corte de higiene (zona íntima, patas y cara)|30|15.00
                """);
        Set<String> serviceNames = new HashSet<>();
        for (String row : data) {
            String[] value = fields(row, 3);
            serviceNames.add(value[0]);
            int updated;
            try (PreparedStatement statement = connection.prepareStatement(
                    "UPDATE servicio_peluqueria SET duracion_min = ?, precio = ?, activo = TRUE "
                            + "WHERE centro_id = 1 AND nombre = ?"
            )) {
                statement.setInt(1, Integer.parseInt(value[1]));
                statement.setBigDecimal(2, new java.math.BigDecimal(value[2]));
                statement.setString(3, value[0]);
                updated = statement.executeUpdate();
            }
            if (updated == 0) {
                try (PreparedStatement statement = connection.prepareStatement(
                        "INSERT INTO servicio_peluqueria (centro_id, nombre, duracion_min, precio, activo) "
                                + "VALUES (1, ?, ?, ?, TRUE)"
                )) {
                    statement.setString(1, value[0]);
                    statement.setInt(2, Integer.parseInt(value[1]));
                    statement.setBigDecimal(3, new java.math.BigDecimal(value[2]));
                    statement.executeUpdate();
                }
            }
        }
        deleteServicesNotIn(connection, serviceNames);
    }

    private void synchronizeDogDetails(Connection connection) throws SQLException {
        String[] groomingCards = rows("""
                1|Corto, doble capa|Muda abundante en primavera y otoño: recomendable cepillado y deslanado. Piel sensible por su alergia alimentaria. Revisar y limpiar oídos en cada visita por otitis recurrente.
                2|Largo, sedoso, sin subpelo|Tiende a enredarse, sobre todo en orejas y patas. Alergia a ácaros: usar champú hipoalergénico y secar bien.
                3|Medio, doble capa|Deslanado en épocas de muda. No rapar nunca. Cepillar a diario en muda. Colabora bien durante el baño.
                4|Corto a medio, mixto|Pelo fácil de mantener. Sin incidencias, tranquila en la mesa de peluquería.
                5|Corto, liso|Muy sensible al frío: secar por completo y mantener la sala templada. Territorial y nerviosa con otros perros, atender de forma individual. Manipular con cuidado por su tamaño.
                6|Largo, ondulado, doble capa|Flecos en orejas, pecho, patas y cola: cepillar a fondo para evitar nudos. Alergia al polen: baño medicado tras la temporada de primavera. Revisar piel y almohadillas.
                7|Medio, ligeramente rizado|Tímida con desconocidos: sesiones cortas, trato suave y con premios. Acostumbrarla poco a poco al secador.
                8|Corto, fino|Limpiar los pliegues de la cara para evitar irritaciones. Piel sensible por su alergia a cereales: champú suave. Raza braquicéfala: no usar secador con aire muy caliente y vigilar la respiración.
                9|Corto, denso|Muda moderada todo el año: cepillado con guante de goma. Está en tratamiento antiepiléptico: evitar situaciones de estrés y ruidos fuertes del secador, y avisar al cuidador si hay algo extraño.
                10|Corto, doble capa|Tiene artrosis: evitar tiempos largos de pie sobre la mesa y no forzar posturas. Mejor secar en el suelo con una alfombrilla antideslizante. Deslanado en muda.
                11|Rizado, lanoso, no muda|Limpiar lagrimales y orejas en cada visita. Cepillar a conciencia para evitar nudos pegados a la piel.
                12|Corto, liso|Revisar la piel por si hay pulgas, ya que sufre dermatitis alérgica por picadura. Aplicar antiparasitario externo si procede. Fácil de manejar.
                13|Medio a largo, doble capa|Nudos frecuentes detrás de las orejas y en los pantalones. Deslanado en muda. Muy activa: sesiones cortas con descansos.
                14|Rizado, algodonoso, blanco|Limpiar los lagrimales para evitar manchas rojizas. Usar champú específico para pelo blanco.
                15|Corto a medio, denso, doble capa|Raza gigante: necesita más tiempo de baño y secado. Problemas articulares: evitar que se sostenga sobre las patas traseras. Reservado con desconocidos, presentarse con calma.
                16|Corto a medio, seco|Por su hipotiroidismo, el pelo es algo seco y escaso: hidratación y mascarilla nutritiva. Revisar la piel por posibles zonas de caída. Muy obediente.
                17|Largo, ondulado, orejas con flecos|Orejas muy propensas a nudos y otitis: limpiar y secar bien tras el baño. Corte de higiene cada 8 semanas. Alergia al vacuno: no dar premios sin consultar.
                18|Corto, liso y fino|Sensible al frío por su poca capa de pelo. Piel fina: usar cepillos suaves. Puede asustarse con ruidos: introducir el secador poco a poco.
                19|Largo, doble capa abundante|No rapar nunca, porque daña el pelo. Cepillado frecuente, sobre todo en cuello y cola. Deslanado en muda. Le gusta la atención, buena actitud en la sesión.
                20|Medio, doble capa|Deslanado en épocas de muda. Responde muy bien a las órdenes durante el baño y el secado. Cepillar a diario en muda.
                21|Medio|Tímida con desconocidos: sesiones cortas, trato suave y con premios. Acostumbrarla poco a poco al secador.
                22|Corto, liso|Espalda delicada por su morfología alargada: sostener siempre pecho y patas traseras al levantarlo y evitar que se apoye solo sobre las patas traseras. Muda moderada, cepillado con guante de goma. Independiente, pero colabora bien en el baño.
                23|Corto, pelo de cachorro (doble capa en desarrollo)|Cachorro: primeras visitas de acostumbramiento, sesiones muy cortas y con juego. Baño suave con champú de cachorro y secador a baja potencia y a distancia. Comprobar que tiene las vacunas al día antes de la sesión. Aún está aprendiendo normas básicas, paciencia en la mesa.
                24|Duro, de alambre, doble capa|Barba y cejas que requieren limpieza tras comer y beber. Deslanado (stripping) o corte a máquina cada 8-10 semanas. Ladra ante ruidos desconocidos: introducir secador y maquinilla de forma gradual.
                25|Corto, liso y brillante|Pelo fácil de mantener: cepillado con guante de goma y baño cada 4-6 semanas. Revisar la piel, que puede ser sensible. Enérgico: manejo firme y tranquilo, y descansos durante la sesión. Sensible al frío tras el baño, secar por completo.
                26|Corto a medio|Dócil y tranquila, sin incidencias en la mesa de peluquería. Cepillado semanal y baño cada 4-6 semanas.
                27|Corto, duro (pelo mixto)|Deslanado ocasional para retirar el pelo muerto. Muy activo: sesiones con descansos y juego para que se mantenga tranquilo. Cuidar las uñas, que le crecen deprisa por su actividad.
                28|Largo, ondulado, doble capa|Flecos en orejas, pecho, patas y cola: cepillar a fondo para evitar nudos. Muda abundante, recomendable deslanado. Secar bien para evitar humedad en el subpelo. Muy tranquila, colabora durante todo el proceso.
                29|Corto, liso y fino|Pelo muy fácil de mantener, secado rápido. Muy activo: sesiones cortas y con descansos. Revisar la piel tras sus paseos por si hay parásitos externos.
                30|Corto a medio|Se adapta bien a personas nuevas, sin incidencias. Cepillado semanal y baño cada 4-6 semanas.
                """);
        try (PreparedStatement statement = connection.prepareStatement(
                "INSERT INTO ficha_peluqueria (perro_id, tipo_pelo, notas) VALUES (?, ?, ?)"
        )) {
            for (String row : groomingCards) {
                String[] value = fields(row, 3);
                statement.setLong(1, Long.parseLong(value[0]));
                statement.setString(2, value[1]);
                statement.setString(3, value[2]);
                statement.addBatch();
            }
            statement.executeBatch();
        }

        String[] medications = rows("""
                1|Gotas óticas antiinflamatorias y antibióticas|4 gotas en cada oído|Una vez al día durante 7 días, y repetir si reaparece la otitis
                6|Oclacitinib (antipruriginoso)|1 comprimido de 16 mg|Cada 12 horas durante la temporada de polen, con o sin comida
                10|Meloxicam (antiinflamatorio)|1,5 mg|Una vez al día con la comida, para la artrosis
                9|Fenobarbital (antiepiléptico)|30 mg|Cada 12 horas a la misma hora, sin saltarse ninguna toma
                15|Glucosamina y condroitina (condroprotector)|1 comprimido de 1.000 mg|Una vez al día con la comida, de forma continuada
                16|Levotiroxina (hipotiroidismo)|0,5 mg|Cada 12 horas, en ayunas o 1 hora antes de comer
                """);
        try (PreparedStatement statement = connection.prepareStatement(
                "INSERT INTO medicacion (perro_id, medicamento, dosis, pauta, declarada_por_tutor) "
                        + "VALUES (?, ?, ?, ?, FALSE)"
        )) {
            for (String row : medications) {
                String[] value = fields(row, 4);
                statement.setLong(1, Long.parseLong(value[0]));
                statement.setString(2, value[1]);
                statement.setString(3, value[2]);
                statement.setString(4, value[3]);
                statement.addBatch();
            }
            statement.executeBatch();
        }

        String[] allergies = rows("""
                1|Alergia alimentaria al pollo: provoca picor, enrojecimiento de la piel y otitis recurrente.
                2|Alergia a los ácaros del polvo: estornudos y picor, sobre todo en épocas de humedad.
                6|Alergia ambiental a pólenes y gramíneas en primavera: picor en patas y rostro, ojos llorosos.
                8|Alergia alimentaria a los cereales (trigo): irritación cutánea y problemas digestivos.
                12|Dermatitis alérgica por picadura de pulga: reacción intensa y picor ante una sola picadura.
                17|Alergia alimentaria a la proteína de vacuno: picor en orejas y patas, y heces blandas.
                """);
        try (PreparedStatement statement = connection.prepareStatement(
                "INSERT INTO alergia (perro_id, descripcion, declarada_por_tutor) VALUES (?, ?, FALSE)"
        )) {
            for (String row : allergies) {
                String[] value = fields(row, 2);
                statement.setLong(1, Long.parseLong(value[0]));
                statement.setString(2, value[1]);
                statement.addBatch();
            }
            statement.executeBatch();
        }
    }

    private void deleteServicesNotIn(Connection connection, Set<String> names) throws SQLException {
        List<Long> serviceIds = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT id FROM servicio_peluqueria WHERE centro_id <> 1 OR centro_id IS NULL"
        ); ResultSet result = statement.executeQuery()) {
            while (result.next()) {
                serviceIds.add(result.getLong(1));
            }
        }
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT id, nombre FROM servicio_peluqueria WHERE centro_id = 1"
        ); ResultSet result = statement.executeQuery()) {
            while (result.next()) {
                if (!names.contains(result.getString("nombre"))) {
                    serviceIds.add(result.getLong("id"));
                }
            }
        }
        for (Long id : serviceIds) {
            if (!hasReferences(connection, "servicio_peluqueria", id)) {
                deleteById(connection, "servicio_peluqueria", "id", id);
            }
        }
    }

    private void deleteUnreferencedExcept(Connection connection, String table, Set<Long> retainedIds)
            throws SQLException {
        List<Long> ids = readIds(connection, table);
        for (Long id : ids) {
            if (!retainedIds.contains(id) && !hasReferences(connection, table, id)) {
                deleteById(connection, table, "id", id);
            }
        }
    }

    private void deleteUnreferencedGreaterThan(Connection connection, String table, long minimumId)
            throws SQLException {
        List<Long> ids = readIds(connection, table);
        for (Long id : ids) {
            if (id > minimumId && !hasReferences(connection, table, id)) {
                deleteById(connection, table, "id", id);
            }
        }
    }

    private boolean hasReferences(Connection connection, String table, long id) throws SQLException {
        DatabaseMetaData metadata = connection.getMetaData();
        try (ResultSet tables = metadata.getTables(connection.getCatalog(), null, null, new String[]{"TABLE"})) {
            while (tables.next()) {
                String parentName = tables.getString("TABLE_NAME");
                if (!parentName.equalsIgnoreCase(table)) {
                    continue;
                }
                String schema = tables.getString("TABLE_SCHEM");
                try (ResultSet keys = metadata.getExportedKeys(
                        connection.getCatalog(), schema, parentName
                )) {
                    while (keys.next()) {
                        if (!"id".equalsIgnoreCase(keys.getString("PKCOLUMN_NAME"))) {
                            continue;
                        }
                        String childTable = keys.getString("FKTABLE_NAME");
                        String childColumn = keys.getString("FKCOLUMN_NAME");
                        String childSchema = keys.getString("FKTABLE_SCHEM");
                        if (rowReferences(connection, childSchema, childTable, childColumn, id)) {
                            return true;
                        }
                    }
                }
            }
        }
        return false;
    }

    private boolean rowReferences(
            Connection connection,
            String schema,
            String table,
            String column,
            long id
    ) throws SQLException {
        String quote = connection.getMetaData().getIdentifierQuoteString().trim();
        String qualifiedTable = schema == null || schema.isBlank()
                ? quoteIdentifier(table, quote)
                : quoteIdentifier(schema, quote) + "." + quoteIdentifier(table, quote);
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT 1 FROM " + qualifiedTable + " WHERE " + quoteIdentifier(column, quote) + " = ?"
        )) {
            statement.setLong(1, id);
            try (ResultSet result = statement.executeQuery()) {
                return result.next();
            }
        }
    }

    private String quoteIdentifier(String identifier, String quote) {
        return quote + identifier.replace(quote, quote + quote) + quote;
    }

    private Long roleIdByName(Connection connection, String roleName) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT id FROM rol WHERE UPPER(nombre) = ?"
        )) {
            statement.setString(1, roleName);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? result.getLong(1) : null;
            }
        }
    }

    private boolean hasUserRoleReference(Connection connection, long roleId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT 1 FROM USUARIOS WHERE rol_id = ?"
        )) {
            statement.setLong(1, roleId);
            try (ResultSet result = statement.executeQuery()) {
                return result.next();
            }
        }
    }

    private void restartIdentity(Connection connection, String table) throws SQLException {
        long nextId;
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT COALESCE(MAX(id), 0) + 1 FROM " + table
        ); ResultSet result = statement.executeQuery()) {
            if (!result.next()) {
                throw new SQLException("No se pudo calcular el siguiente ID para " + table);
            }
            nextId = result.getLong(1);
        }
        execute(connection, "ALTER TABLE " + table + " ALTER COLUMN id RESTART WITH " + nextId);
    }

    private void bindCenter(PreparedStatement statement, String[] value, int offset) throws SQLException {
        statement.setString(offset, value[1]);
        statement.setString(offset + 1, value[2]);
        statement.setString(offset + 2, value[3]);
        statement.setString(offset + 3, value[4]);
        statement.setString(offset + 4, value[5]);
        statement.setString(offset + 5, value[6]);
        statement.setString(offset + 6, value[7]);
        statement.setString(offset + 7, value[8]);
        statement.setBoolean(offset + 8, Boolean.parseBoolean(value[9]));
        statement.setTimestamp(offset + 9, Timestamp.valueOf(value[10]));
    }

    private void bindTutor(PreparedStatement statement, String[] value, int offset) throws SQLException {
        statement.setString(offset, value[1]);
        statement.setString(offset + 1, value[2]);
        statement.setString(offset + 2, value[3]);
        statement.setString(offset + 3, value[4]);
        statement.setString(offset + 4, value[5]);
        statement.setTimestamp(offset + 5, Timestamp.valueOf(value[6]));
    }

    private void bindUser(
            PreparedStatement statement,
            String[] value,
            String passwordHash,
            int offset
    ) throws SQLException {
        statement.setLong(offset, Long.parseLong(value[0]));
        statement.setLong(offset + 1, Long.parseLong(value[1]));
        statement.setString(offset + 2, value[2]);
        statement.setString(offset + 3, value[3]);
        statement.setString(offset + 4, value[4]);
        statement.setString(offset + 5, value[5]);
        statement.setString(offset + 6, passwordHash);
        nullableString(statement, offset + 7, value[6]);
        statement.setBoolean(offset + 8, Boolean.parseBoolean(value[7]));
        statement.setTimestamp(offset + 9, Timestamp.valueOf(value[8]));
        statement.setString(offset + 10, value[9]);
        nullableLong(statement, offset + 11, value[10]);
    }

    private void bindDog(PreparedStatement statement, String[] value, int offset) throws SQLException {
        statement.setLong(offset, Long.parseLong(value[1]));
        nullableLong(statement, offset + 1, value[2]);
        statement.setString(offset + 2, value[3]);
        statement.setString(offset + 3, value[4]);
        statement.setDate(offset + 4, java.sql.Date.valueOf(LocalDate.parse(value[5])));
        statement.setString(offset + 5, value[6]);
        statement.setString(offset + 6, value[7]);
        statement.setString(offset + 7, value[8]);
        statement.setString(offset + 8, value[9]);
        statement.setTimestamp(offset + 9, Timestamp.valueOf(value[10]));
    }

    private void bindAuthorizedPerson(
            PreparedStatement statement,
            String[] value,
            int offset
    ) throws SQLException {
        statement.setLong(offset, Long.parseLong(value[1]));
        statement.setString(offset + 1, value[2]);
        statement.setString(offset + 2, value[3]);
        statement.setLong(offset + 3, Long.parseLong(value[4]));
        statement.setTimestamp(offset + 4, Timestamp.valueOf(value[5]));
    }

    private void nullableString(PreparedStatement statement, int index, String value) throws SQLException {
        if (value.isBlank()) {
            statement.setNull(index, java.sql.Types.VARCHAR);
        } else {
            statement.setString(index, value);
        }
    }

    private void nullableLong(PreparedStatement statement, int index, String value) throws SQLException {
        if (value.isBlank()) {
            statement.setNull(index, java.sql.Types.BIGINT);
        } else {
            statement.setLong(index, Long.parseLong(value));
        }
    }

    private boolean rowExists(Connection connection, String table, long id) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT 1 FROM " + table + " WHERE id = ?"
        )) {
            statement.setLong(1, id);
            try (ResultSet result = statement.executeQuery()) {
                return result.next();
            }
        }
    }

    private List<Long> readIds(Connection connection, String table) throws SQLException {
        List<Long> ids = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT id FROM " + table
        ); ResultSet result = statement.executeQuery()) {
            while (result.next()) {
                ids.add(result.getLong(1));
            }
        }
        return ids;
    }

    private void deleteById(Connection connection, String table, String column, long id) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "DELETE FROM " + table + " WHERE " + column + " = ?"
        )) {
            statement.setLong(1, id);
            statement.executeUpdate();
        }
    }

    private void execute(Connection connection, String sql) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.executeUpdate();
        }
    }

    private Set<Long> ids(long first, long last) {
        Set<Long> ids = new HashSet<>();
        for (long id = first; id <= last; id++) {
            ids.add(id);
        }
        return ids;
    }

    private String[] rows(String text) {
        return text.strip().split("\\R");
    }

    private String[] fields(String row, int expectedCount) throws SQLException {
        String[] fields = row.split("\\|", -1);
        if (fields.length != expectedCount) {
            throw new SQLException("Fila de datos compartidos inválida: se esperaban "
                    + expectedCount + " campos y se recibieron " + fields.length);
        }
        return fields;
    }

    private record RolePermission(String roleName, long permissionId) {
    }
}
