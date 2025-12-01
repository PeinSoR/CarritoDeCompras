package pojo;

import java.io.Serializable;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class Productos implements Serializable {
    private int idProduct;
    private String product;
    private String description;
    private int stock;
    private float price;
    private String filePath;

    @Override
    public String toString() {
        return "ID: " + idProduct + " \t| Producto: " + product + "\t| Descripcion: " + description +"\t| Stock: " + stock + "\t| Precio: " + price;
    }
}