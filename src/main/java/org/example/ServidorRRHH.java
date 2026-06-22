package org.example;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.sql.*;

public class ServidorRRHH {
    private static final int PUERTO = 5000;
    private static final String DB_URL = "jdbc:mysql://localhost:3306/entrega5";
    private static final String DB_USER = "";
    private static final String DB_PASSWORD = "";

    private static Connection conexion;

    public static void main(String[] args) {
        try {
            conexion = DriverManager.getConnection(DB_URL, DB_USER, DB_PASSWORD);
            prepararDatos();
            System.out.println("=== BD CONECTADA EN MYSQL ===");

            try (ServerSocket servidor = new ServerSocket(PUERTO)) {
                System.out.println("Servidor RRHH (MySQL) escuchando en el puerto " + PUERTO + "...");

                while (true) {
                    Socket cliente = servidor.accept();
                    System.out.println("\n[Servidor] Cliente conectado: " + cliente.getInetAddress());

                    new Thread(new ManejadorTransaccionesMySQL(cliente)).start();
                }
            }
        } catch (Exception e) {
            System.err.println("Error crítico en el servidor: " + e.getMessage());
        }
    }

    private static void prepararDatos() throws SQLException {
        try (Statement stmt = conexion.createStatement()) {

            stmt.execute("INSERT INTO PAISES(pais_nombre) VALUES ('Colombia')");
            stmt.execute("INSERT INTO CIUDADES(ciud_nombre,ciud_pais_ID ) VALUES ('Medellín', 1)");
            stmt.execute("INSERT INTO LOCALIZACIONES(localiz_direccion,localiz_ciudad_ID ) VALUES ('Cll x #89-50',1)");
            stmt.execute("INSERT INTO DEPARTAMENTOS(dpto_nombre,dpto_localiz_ID ) VALUES ('Tecnología',1)");
            stmt.execute("INSERT INTO CARGOS(cargo_nombre,cargo_sueldo_minimo,cargo_sueldo_maximo ) VALUES ('Ing de software',2100000,10000000)");
            stmt.execute("INSERT INTO EMPLEADOS(empl_primer_nombre,empl_segundo_nombre,empl_fecha_nac,empl_email, empl_sueldo, empl_comision, empl_cargo_ID, empl_dpto_ID, estado,empl_GERENTE_ID ) \n" +
                    "VALUES ('Carlos', 'Andrés', '1988-11-05', 'carlos.andres@email.com', 10000000, 0, 1, 1, 'ACTIVO', null);");
        }
    }

    private static class ManejadorTransaccionesMySQL implements Runnable {
        private final Socket socket;

        public ManejadorTransaccionesMySQL(Socket socket) {
            this.socket = socket;
        }

        @Override
        public void run() {
            try (DataInputStream entrada = new DataInputStream(socket.getInputStream());
                 DataOutputStream salida = new DataOutputStream(socket.getOutputStream())) {

                while (true) {
                    String transaccion = entrada.readUTF();
                    String[] partes = transaccion.split("\\|");
                    String operacion = partes[0].toUpperCase();
                    String respuesta = "";

                    try {
                        switch (operacion) {
                            case "INSERT":
                                String primerNombre = partes[1];

                                String segundoNombre = partes[2];
                                String fechaNac = partes[3];
                                String email = partes[4];
                                int sueldo = Integer.parseInt(partes[5]);
                                float comision = Float.parseFloat(partes[6]);
                                int cargo = Integer.parseInt(partes[7]);
                                int dpto = Integer.parseInt(partes[8]);
                                int gerenteId = Integer.parseInt(partes[9]);
                                String sqlIns = "INSERT INTO EMPLEADOS(empl_primer_nombre,empl_segundo_nombre,empl_fecha_nac,empl_email, empl_sueldo, empl_comision, empl_cargo_ID, empl_dpto_ID, empl_GERENTE_ID, estado )  VALUES (?,?,?,?, ?, ?, ?, ?, ?, 'ACTIVO')";
                                try (PreparedStatement ps = conexion.prepareStatement(sqlIns)) {
                                    ps.setString(1, primerNombre);
                                    ps.setString(2, segundoNombre);
                                    ps.setString(3, fechaNac);
                                    ps.setString(4, email);
                                    ps.setInt(5, sueldo);
                                    ps.setFloat(6, comision);
                                    ps.setFloat(7, cargo);
                                    ps.setFloat(8, dpto);
                                    ps.setFloat(9, gerenteId);
                                    ps.executeUpdate();
                                    respuesta = "ÉXITO: Empleado [" + primerNombre + "] insertado en MySQL.";
                                }
                                break;
                            case "UPDATE":
                                int idUpd = Integer.parseInt(partes[1]);
                                String nuevaDir = partes[2];
                                int nuevaCiudadId = Integer.parseInt(partes[3]);

                                String sqlUpdateLocalizacion =
                                        "UPDATE LOCALIZACIONES " +
                                                "SET localiz_direccion = ?, localiz_ciudad_ID = ? " +
                                                "WHERE localiz_ID = (" +
                                                "    SELECT dpto_localiz_ID " +
                                                "    FROM DEPARTAMENTOS " +
                                                "    WHERE dpto_ID = (" +
                                                "        SELECT empl_dpto_ID " +
                                                "        FROM EMPLEADOS " +
                                                "        WHERE empl_ID = ?" +
                                                "    )" +
                                                ")";

                                try (PreparedStatement ps = conexion.prepareStatement(sqlUpdateLocalizacion)) {
                                    ps.setString(1, nuevaDir);
                                    ps.setInt(2, nuevaCiudadId);
                                    ps.setInt(3, idUpd);

                                    int filasAfectadas = ps.executeUpdate();

                                    if (filasAfectadas > 0) {
                                        respuesta = "ÉXITO: Dirección (" + nuevaDir + ") y Ciudad ID (" + nuevaCiudadId + ") actualizadas en MySQL para el empleado #" + idUpd + ".";
                                    } else {
                                        respuesta = "ERROR: No se pudo actualizar. Verifica que el empleado exista y tenga un departamento/localización asociado.";
                                    }
                                } catch (SQLException e) {
                                    respuesta = "ERROR EN UPDATE: " + e.getMessage();
                                }
                                break;

                            case "SELECT":
                                int idSel = Integer.parseInt(partes[1]);
                                String sqlSel = "SELECT e.empl_ID, CONCAT(e.empl_primer_nombre,' ', e.empl_segundo_nombre) AS nombre_completo, c.cargo_nombre AS cargo, d.dpto_nombre AS depto, l.localiz_direccion AS direccion, ci.ciud_nombre AS ciudad " +
                                        "FROM empleados e " +
                                        "JOIN cargos c ON e.empl_cargo_ID = c.cargo_ID " +
                                        "JOIN departamentos d ON e.empl_dpto_ID = d.dpto_ID " +
                                        "JOIN localizaciones l ON d.dpto_localiz_ID = l.localiz_ID " +
                                        "JOIN ciudades ci ON l.localiz_ciudad_ID = ci.ciud_ID " +
                                        "WHERE e.empl_ID = ?";
                                try (PreparedStatement ps = conexion.prepareStatement(sqlSel)) {
                                    ps.setInt(1, idSel);
                                    try (ResultSet rs = ps.executeQuery()) {
                                        if (rs.next()) {
                                            respuesta = String.format("ID: %d | Nombre: %s | Cargo: %s | Depto: %s | Dirección: %s | Ciudad: %s",
                                                    rs.getInt("empl_ID"), rs.getString("nombre_completo"), rs.getString("cargo"),
                                                    rs.getString("depto"), rs.getString("direccion"), rs.getString("ciudad"));
                                        } else {
                                            respuesta = "ERROR: Empleado con ID " + idSel + " no existe.";
                                        }
                                    }
                                }
                                break;

                            case "DELETE":
                                int idDel = Integer.parseInt(partes[1]);

                                String sqlBuscarEmpleado = "SELECT empl_cargo_ID, empl_dpto_ID FROM EMPLEADOS WHERE empl_ID = ?";
                                String sqlInsertarHistorico = "INSERT INTO HISTORICO (emphist_fecha_retiro, emphist_cargo_ID, emphist_dpto_ID, emphist_empl_ID) VALUES (CURDATE(), ?, ?, ?)";
                                String sqlBorradoLogico = "UPDATE EMPLEADOS SET estado = 'BORRADO' WHERE empl_ID = ?";

                                try {
                                    conexion.setAutoCommit(false);

                                    int cargoId = -1;
                                    int dptoId = -1;

                                    try (PreparedStatement psBuscar = conexion.prepareStatement(sqlBuscarEmpleado)) {
                                        psBuscar.setInt(1, idDel);
                                        try (ResultSet rs = psBuscar.executeQuery()) {
                                            if (rs.next()) {
                                                cargoId = rs.getInt("empl_cargo_ID");
                                                dptoId = rs.getInt("empl_dpto_ID");
                                            }
                                        }
                                    }

                                    if (cargoId != -1 && dptoId != -1) {
                                        try (PreparedStatement psHist = conexion.prepareStatement(sqlInsertarHistorico)) {
                                            psHist.setInt(1, cargoId);
                                            psHist.setInt(2, dptoId);
                                            psHist.setInt(3, idDel);
                                            psHist.executeUpdate();
                                        }

                                        try (PreparedStatement psDel = conexion.prepareStatement(sqlBorradoLogico)) {
                                            psDel.setInt(1, idDel);
                                            psDel.executeUpdate();
                                        }

                                        conexion.commit();
                                        respuesta = "ÉXITO: Empleado #" + idDel + " retirado";
                                    } else {
                                        conexion.rollback();
                                        respuesta = "ERROR: El empleado con ID " + idDel + " no existe en la base de datos.";
                                    }

                                } catch (SQLException e) {
                                    conexion.rollback();
                                    respuesta = "ERROR TRANSACCIONAL: " + e.getMessage();
                                } finally {
                                    conexion.setAutoCommit(true);
                                }
                                break;

                            case "EXIT":
                                salida.writeUTF("Desconectado de MySQL.");
                                return;

                            default:
                                respuesta = "ERROR: Operación inválida.";
                        }
                    } catch (SQLException e) {
                        respuesta = "ERROR MYSQL: " + e.getMessage();
                    }

                    salida.writeUTF(respuesta);
                }

            } catch (IOException e) {
                System.out.println("[Servidor] Cliente desconectado de forma abrupta.");
            }
        }
    }
}
