/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package windows;

import java.util.Scanner;

/**
 *
 * @author loui
 */
public class Services implements WindowStructure{
    private int itemNum;
    private final String menuId = "Services window";
    private int userInput;
    private final String[] options = 
    {"Weather forecast",
     "Climate update",
     "Pests and diseases",
     "Crop prices",
     "fertilizers and seeds"};
    
    @Override
    public void displayMenu(){
        while (itemNum < options.length){
            System.out.println((itemNum+1)+". "+options[itemNum]);
            itemNum += 1;
        }
        receiveInput();
    }
    
    @Override
    public void receiveInput(){
        Scanner scn = new Scanner(System.in);
        userInput = scn.nextInt();
        callWindow(userInput);
    }
    @Override
    public void callWindow(int windowNum){
        switch(windowNum){
            case 1:
                break;
            case 2:
                break;
            case 3:
                break;
            case 4:
                break;
            case 5:
                break;
            default:
                System.out.println("invalid");
                break;
        }
    }
}
