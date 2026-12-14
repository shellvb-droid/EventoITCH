package flores.eventoitch.util;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.WriterException;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.SocketException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;
import java.util.Enumeration;
import java.util.HexFormat;
import java.util.UUID;

// Todo lo que tiene que ver con los codigos QR:
// 1) armar el codigo cifrado que va dentro del QR (SHA-256)
// 2) dibujar la imagen del QR con ZXing y pasarla a Base64 para guardarla en la BD
public class GeneradorQR {

    // Tamano de la imagen del QR en pixeles
    private static final int TAMANO = 250;

    // Arma un codigo unico y dificil de adivinar para un QR.
    // Junta el id de la inscripcion, el dia y un UUID al azar, y lo cifra con SHA-256.
    // El resultado siempre mide 64 caracteres (0-9 y a-f).
    public static String generarCodigoHash(Integer idInscripcion, String dia) {
        return cifrar(idInscripcion + "-" + dia + "-" + UUID.randomUUID());
    }

    // Codigo del QR del evento para un dia (el que el organizador proyecta en la entrada).
    // Junta el id del evento, el dia y una clave secreta (application.properties) y lo cifra con SHA-256.
    // Siempre da el mismo codigo para el mismo evento y dia, asi no hace falta guardarlo en la BD:
    // al escanearlo se vuelve a calcular y se compara. Sin la clave nadie puede adivinarlo
    public static String generarCodigoDelEvento(Integer idEvento, String dia, String clave) {
        return cifrar("evento-" + idEvento + "-" + dia + "-" + clave);
    }

    // Cifra un texto con SHA-256 y lo regresa en hexadecimal (64 caracteres)
    private static String cifrar(String texto) {
        try {
            // MessageDigest viene en Java: calcula el "resumen" SHA-256 del texto
            MessageDigest sha256 = MessageDigest.getInstance("SHA-256");
            byte[] resumen = sha256.digest(texto.getBytes(StandardCharsets.UTF_8));
            // HexFormat convierte los bytes a texto hexadecimal (por ejemplo "3fa9...")
            return HexFormat.of().formatHex(resumen);
        } catch (NoSuchAlgorithmException e) {
            // SHA-256 siempre existe en Java, pero el metodo obliga a atrapar el error
            System.out.println("Error al cifrar el codigo: " + e.getMessage());
            return UUID.randomUUID().toString().replace("-", "");
        }
    }

    // Dibuja el QR del texto indicado y lo regresa como imagen PNG en Base64.
    // En el HTML se muestra con: src="data:image/png;base64,(lo que regresa este metodo)"
    public static String generarImagenBase64(String texto) {
        try {
            // 1. QRCodeWriter convierte el texto en una matriz de cuadritos blancos y negros
            QRCodeWriter escritor = new QRCodeWriter();
            BitMatrix matriz = escritor.encode(texto, BarcodeFormat.QR_CODE, TAMANO, TAMANO);

            // 2. MatrixToImageWriter dibuja esa matriz como imagen PNG (en memoria)
            ByteArrayOutputStream salida = new ByteArrayOutputStream();
            MatrixToImageWriter.writeToStream(matriz, "PNG", salida);

            // 3. Los bytes de la imagen se pasan a texto Base64 para guardarlos en la BD
            return Base64.getEncoder().encodeToString(salida.toByteArray());
        } catch (WriterException | IOException e) {
            System.out.println("Error al generar el QR: " + e.getMessage());
            return null;
        }
    }

    // busca la IP de la computadora en la red local (wifi o cable) para que el celular pueda abrir el QR
    public static String obtenerIpLocal() {
        try {
            Enumeration<NetworkInterface> interfaces = NetworkInterface.getNetworkInterfaces();
            while (interfaces.hasMoreElements()) {
                NetworkInterface red = interfaces.nextElement();
                if (!red.isUp() || red.isLoopback() || red.isVirtual()) {
                    continue;
                }
                // se saltan los adaptadores de maquinas virtuales (VirtualBox, VMware, Hyper-V, Docker)
                String nombre = red.getDisplayName().toLowerCase();
                if (nombre.contains("virtual") || nombre.contains("vmware") || nombre.contains("hyper-v")
                        || nombre.contains("vethernet") || nombre.contains("docker")) {
                    continue;
                }
                Enumeration<InetAddress> direcciones = red.getInetAddresses();
                while (direcciones.hasMoreElements()) {
                    InetAddress direccion = direcciones.nextElement();
                    // solo IPv4 de red privada, por ejemplo 192.168.x.x o 10.x.x.x
                    if (direccion instanceof Inet4Address && direccion.isSiteLocalAddress()) {
                        return direccion.getHostAddress();
                    }
                }
            }
        } catch (SocketException e) {
            System.out.println("No se pudo leer la red local: " + e.getMessage());
        }
        return "localhost";
    }
}
