package org.example;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.Socket;
import java.util.Scanner;

public class ClienteRRHH {
    private static final String IP = "127.0.0.1";
    private static final int PUERTO = 5000;

    public static void main(String[] args) {
        try (Socket socket = new Socket(IP, PUERTO);
             DataInputStream entrada = new DataInputStream(socket.getInputStream());
             DataOutputStream salida = new DataOutputStream(socket.getOutputStream());
             Scanner scanner = new Scanner(System.in)) {

            System.out.println("=== CLIENTE CONECTADO ===");
            int opcion = 0;

            while (opcion != 5) {
                System.out.println("\n--- MENÚ DE ACCIONES ---");
                System.out.println("1. INSERT - Registrar nuevo empleado");
                System.out.println("2. SELECT - Consultar informacion de un empleado");
                System.out.println("3. DELETE - Retirar empleado");
                System.out.println("4. UPDATE - Actualizar direccion y ciudad");
                System.out.println("5. Salir");
                System.out.print("Seleccione una opcion: ");

                try {
                    opcion = Integer.parseInt(scanner.nextLine());
                } catch (NumberFormatException e) {
                    System.out.println("Ingresa un número valido.");
                    continue;
                }

                String tramaEnvio = "";

                switch (opcion) {
                    case 1:
                        System.out.print("Primer nombre: ");
                        String primerNombre = scanner.nextLine();
                        System.out.print("Segundo nombre: ");
                        String segundoNombre = scanner.nextLine();
                        System.out.print("Fecha nacimiento: ");
                        String fechaNac = scanner.nextLine();
                        System.out.print("Email: ");
                        String email = scanner.nextLine();
                        System.out.print("Sueldo: ");
                        String sueldo = scanner.nextLine();
                        System.out.print("Comision: ");
                        String comision = scanner.nextLine();
                        System.out.print("Cargo: ");
                        String cargo = scanner.nextLine();
                        System.out.print("Departamento: ");
                        String dpto = scanner.nextLine();
                        System.out.print("Gerente: ");
                        String gerente = scanner.nextLine();
                        tramaEnvio = "INSERT|" + primerNombre + "|" + segundoNombre + "|" + fechaNac + "|" + email
                                + "|" + sueldo  + "|" + comision + "|" + cargo + "|" + dpto +"|"+gerente;
                        break;

                    case 2:
                        System.out.print("ID del empleado a consultar: ");
                        String idSel = scanner.nextLine();
                        tramaEnvio = "SELECT|" + idSel;
                        break;

                    case 3:
                        System.out.print("ID del empleado a retirar: ");
                        String idDel = scanner.nextLine();
                        tramaEnvio = "DELETE|" + idDel;
                        break;

                    case 4:
                        System.out.print("Ingrese el ID del empleado a modificar: ");
                        String idUpd = scanner.nextLine();
                        System.out.print("Ingrese la nueva dirección de vivienda: ");
                        String nuevaDir = scanner.nextLine();
                        System.out.print("Ingrese el ID numérico de la nueva ciudad: ");
                        String nuevaCiudadId = scanner.nextLine();

                        tramaEnvio = "UPDATE|" + idUpd + "|" + nuevaDir + "|" + nuevaCiudadId;
                        break;

                    case 5:
                        tramaEnvio = "EXIT";
                        break;
                    default:
                        System.out.println("Opción no válida.");
                        continue;
                }

                if (!tramaEnvio.isEmpty()) {
                    salida.writeUTF(tramaEnvio);
                    String respuestaServidor = entrada.readUTF();
                    System.out.println("\n[RESULTADO]: " + respuestaServidor);
                }
            }

        } catch (IOException e) {
            System.err.println("Error en la conexión del cliente: " + e.getMessage());
        }
    }
}
