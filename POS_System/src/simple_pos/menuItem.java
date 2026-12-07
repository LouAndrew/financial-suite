/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package simple_pos;

/**
 *
 * @author louis
 */
public class menuItem {
    private final int id;
    private final String category;
    private final String name;
    private final int price;
    private final String imagePath;

    public menuItem(int id, String category, String name, int price, String imagePath) {
        this.id = id;
        this.category = category;
        this.name = name;
        this.price = price;
        this.imagePath = imagePath;
    }

    public int getId() { return id; }
    public String getCategory() { return category; }
    public String getName() { return name; }
    public int getPrice() { return price; }
    public String getImagePath() { return imagePath; }
}