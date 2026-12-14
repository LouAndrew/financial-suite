/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package simple_pos;

import java.math.BigDecimal;

/**
 *
 * @author louis
 */
public class MenuItem {
    private final int id;
    private final String category;
    private final String name;
    private final BigDecimal price;
    private final BigDecimal vatRate;
    private final String imagePath;

    public MenuItem(int id, String category, String name, BigDecimal price, BigDecimal vatRate, String imagePath) {
        this.id = id;
        this.category = category;
        this.name = name;
        this.price = price;
        this.vatRate = vatRate;
        this.imagePath = imagePath;
    }

    public int getId() { return id; }
    public String getCategory() { return category; }
    public String getName() { return name; }
    public BigDecimal getPrice() { return price; }
    public BigDecimal getVatRate() { return vatRate; }
    public String getImagePath() { return imagePath; }
}