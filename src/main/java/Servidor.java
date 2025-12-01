import pojo.Productos;

import java.net.*;
import java.io.*;
import java.nio.file.Files;
import java.sql.*;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

public class Servidor {

    private static final String SQL_SELECT_ALL = "SELECT * FROM Productos";
    private static Connection conexion = null;
    private static List<Productos> catalogo = new ArrayList<>();

    private static void conectar() throws ClassNotFoundException, SQLException {
        String user = "root";
        String pass = "1234root";
        String driver = "com.mysql.cj.jdbc.Driver";
        String urlBd = "jdbc:mysql://localhost:3306/ProductosCarritoCompras";

        Class.forName(driver);
        conexion = DriverManager.getConnection(urlBd, user, pass);
        System.out.println("Comunicando a la bd");
    }

    public static List<Productos> leerCatalogo() throws SQLException, ClassNotFoundException {
        conectar();
        PreparedStatement ps = null;
        ResultSet rs = null;
        List<Productos> resultado = new ArrayList<>();

        try {
            ps = conexion.prepareStatement(SQL_SELECT_ALL);
            rs = ps.executeQuery();

            while (rs.next()) {
                Productos p = new Productos();
                p.setIdProduct(rs.getInt("idProduct"));
                p.setProduct(rs.getString("product"));
                p.setDescription(rs.getString("description"));
                p.setStock(rs.getInt("stock"));
                p.setPrice(rs.getFloat("price"));
                p.setFilePath(rs.getString("filePath"));

                resultado.add(p);
            }

            return resultado;

        } finally {
            if (rs != null) rs.close();
            if (ps != null) ps.close();
            if (conexion != null) conexion.close();
        }
    }

    public static void main(String[] args) {
        try {
            catalogo = leerCatalogo();

            ServerSocket servidor = new ServerSocket(6040);
            System.out.println("Servidor iniciado en puerto: " + servidor.getLocalPort());

            while (true) {
                Socket cliente = servidor.accept();
                System.out.println("Cliente conectado");
                manejarCliente(cliente);
            }

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private static void manejarCliente(Socket cliente) {
        try (ObjectOutputStream salida = new ObjectOutputStream(cliente.getOutputStream());
             ObjectInputStream entrada = new ObjectInputStream(cliente.getInputStream())) {

            // Enviar catálogo inicial
            salida.writeObject(catalogo);
            salida.flush();

            String comando;

            while ((comando = (String) entrada.readObject()) != null) {

                if (comando.equalsIgnoreCase("salir")) break;

                if (comando.equalsIgnoreCase("Comprar")) {

                    List<Productos> carritoCliente = (List<Productos>) entrada.readObject();
                    System.out.println("Carrito recibido: " + carritoCliente.size());

                    actualizarStock(carritoCliente);

                    catalogo = leerCatalogo();

                    salida.writeObject(catalogo);
                    salida.flush();

                    enviarArchivosComprados(carritoCliente, salida);

                    enviarRecibo(carritoCliente, salida);
                }
            }

            cliente.close();

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private static void actualizarStock(List<Productos> carrito) throws SQLException, ClassNotFoundException {
        conectar();
        String sql = "UPDATE Productos SET stock = stock - ? WHERE idProduct = ?";
        PreparedStatement ps = conexion.prepareStatement(sql);

        try {
            for (Productos p : carrito) {
                ps.setInt(1, p.getStock());
                ps.setInt(2, p.getIdProduct());
                ps.executeUpdate();
            }
        } finally {
            ps.close();
            conexion.close();
        }
    }

    private static void enviarArchivosComprados(List<Productos> carrito, ObjectOutputStream salida) throws Exception {

        for (Productos p : carrito) {

            String ruta = "src/main/resources/" + p.getFilePath();
            File archivo = new File(ruta);

            if (archivo.exists()) {
                salida.writeObject("archivo");
                salida.flush();

                salida.writeObject(archivo.getName());
                salida.flush();

                byte[] bytes = new byte[(int) archivo.length()];
                try (FileInputStream fis = new FileInputStream(archivo)) {
                    fis.read(bytes);
                }

                salida.writeObject(bytes);
                salida.flush();
            }
        }
        salida.writeObject("fin_archivos");
        salida.flush();
    }

    private static void enviarRecibo(List<Productos> carrito, ObjectOutputStream salida) throws Exception {

        float total = 0;
        String fecha = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date());

        StringBuilder recibo = new StringBuilder();
        recibo.append("===== RECIBO DE COMPRA =====\n");
        recibo.append("Fecha y hora: ").append(fecha).append("\n\n");
        recibo.append("Producto \t| Cant \t| Unitario \t| Subtotal\n");
        recibo.append("------------------------------------------------\n");

        for (Productos p : carrito) {
            float subtotal = p.getStock() * p.getPrice();
            total += subtotal;

            recibo.append(p.getProduct())
                    .append(" \t| ").append(p.getStock())
                    .append(" \t| $").append(p.getPrice())
                    .append(" \t| $").append(subtotal)
                    .append("\n");
        }

        recibo.append("------------------------------------------------\n");
        recibo.append("TOTAL: $").append(total).append("\n");

        // Convertir recibo a archivo txt
        String fileNameTxt = "recibo_" + System.currentTimeMillis() + ".txt";
        byte[] bytesTxt = recibo.toString().getBytes();

        // ENVIAR EL RECIBO
        salida.writeObject("archivo");
        salida.writeObject(fileNameTxt);
        salida.writeObject(bytesTxt);

        salida.writeObject("fin_todo");
        salida.flush();

        salida.flush();
        System.out.println("Recibo e imágenes enviados.");
    }

}
