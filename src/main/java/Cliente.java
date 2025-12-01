import pojo.Productos;
import java.io.*;
import java.net.Socket;
import java.util.*;

public class Cliente {

    private static List<Productos> catalogo = new ArrayList<>();
    private static List<Productos> carrito = new ArrayList<>();

    public static void main(String[] args) {
        try {
            BufferedReader br = new BufferedReader(new InputStreamReader(System.in));

            System.out.print("Escriba la dirección del servidor: ");
            String host = br.readLine();

            System.out.print("Escriba el puerto: ");
            int port = Integer.parseInt(br.readLine());

            Socket cl = new Socket(host, port);
            System.out.println("Conectado al servidor.\n");

            ObjectOutputStream salida = new ObjectOutputStream(cl.getOutputStream());
            ObjectInputStream entrada = new ObjectInputStream(cl.getInputStream());

            catalogo = (List<Productos>) entrada.readObject();
            System.out.println("Catálogo recibido:\n");
            mostrarCatalogo();

            boolean continuar = true;

            while (continuar) {
                System.out.println("\n========= MENÚ =========");
                System.out.println("0. Ver catálogo");
                System.out.println("1. Agregar producto al carrito");
                System.out.println("2. Ver carrito");
                System.out.println("3. Eliminar producto del carrito");
                System.out.println("4. Finalizar compra");
                System.out.println("5. Salir");
                System.out.print("Opción: ");

                int opcion = Integer.parseInt(br.readLine());

                switch (opcion) {
                    case 0 -> mostrarCatalogo();
                    case 1 -> agregarProducto(br);
                    case 2 -> mostrarCarrito();
                    case 3 -> eliminarProducto(br);
                    case 4 -> finalizarCompra(salida, entrada);
                    case 5 -> {
                        salida.writeObject("salir");
                        continuar = false;
                    }
                    default -> System.out.println("Opción no válida");
                }
            }

            cl.close();
            System.out.println("Desconectado.");

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private static void mostrarCatalogo() {
        for (Productos p : catalogo) System.out.println(p);
    }

    private static void agregarProducto(BufferedReader br) throws IOException {
        System.out.print("ID del producto: ");
        int id = Integer.parseInt(br.readLine());

        System.out.print("Cantidad: ");
        int cantidad = Integer.parseInt(br.readLine());

        for (Productos p : catalogo) {
            if (p.getIdProduct() == id) {

                if (cantidad > p.getStock()) {
                    System.out.println("Stock insuficiente.");
                    return;
                }

                Productos item = new Productos(
                        p.getIdProduct(),
                        p.getProduct(),
                        p.getDescription(),
                        cantidad,
                        p.getPrice(),
                        p.getFilePath()
                );

                carrito.add(item);
                System.out.println("Producto agregado.");
                return;
            }
        }

        System.out.println("Producto no encontrado.");
    }

    private static void mostrarCarrito() {
        if (carrito.isEmpty()) {
            System.out.println("Carrito vacío.");
            return;
        }

        float total = 0;

        System.out.println("\n--- CARRITO ---");
        for (Productos p : carrito) {
            float subtotal = p.getPrice() * p.getStock();
            total += subtotal;

            System.out.println(p.getProduct() + " | Cant: " + p.getStock() +
                    " | $" + p.getPrice() +
                    " | Subtotal: $" + subtotal);
        }

        System.out.println("TOTAL: $" + total);
    }

    private static void eliminarProducto(BufferedReader br) throws IOException {
        System.out.print("ID a eliminar: ");
        int id = Integer.parseInt(br.readLine());

        carrito.removeIf(p -> p.getIdProduct() == id);
        System.out.println("Producto eliminado (si existía).");
    }

    private static void finalizarCompra(ObjectOutputStream salida, ObjectInputStream entrada) {
        try {
            if (carrito.isEmpty()) {
                System.out.println("Carrito vacío.");
                return;
            }

            mostrarCarrito();

            salida.writeObject("Comprar");
            salida.flush();

            salida.writeObject(carrito);
            salida.flush();

            catalogo = (List<Productos>) entrada.readObject();

            System.out.println("\nCompra realizada. Nuevo catálogo:");
            mostrarCatalogo();

            recibirArchivosDelServidor(entrada);

            carrito.clear();

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private static void recibirArchivosDelServidor(ObjectInputStream entrada) {
        try {
            File carpeta = new File("mis_compras");
            if (!carpeta.exists()) carpeta.mkdir();

            while (true) {
                String comando = (String) entrada.readObject();

                if (comando.equals("fin_todo")) {
                    System.out.println("\nTodos los archivos fueron recibidos.");
                    break;
                }

                if (comando.equals("archivo")) {
                    String nombre = (String) entrada.readObject();
                    byte[] bytes = (byte[]) entrada.readObject();

                    File archivo = new File(carpeta, nombre);
                    try (FileOutputStream fos = new FileOutputStream(archivo)) {
                        fos.write(bytes);
                    }

                    System.out.println("Archivo recibido: " + nombre);
                }

            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
