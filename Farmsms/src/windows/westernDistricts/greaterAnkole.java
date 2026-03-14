/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package windows.westernDistricts;

import java.util.Scanner;
import windows.USSDWindow;

/**
 *
 * @author loui
 */
public class greaterAnkole implements USSDWindow{
    private int itemNum;
    private int userInput;
    private final String menuId = "Greater Ankole window";
    private final String[] options = 
    {"Sheema",
     "Bushenyi",
     "Kiruhura",
     "Ibanda",
     "Mitooma",
     "Rubirizi",
     "Isingiro"};
    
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
            default:
                System.out.println("invalid");
                break;
        }
    }
}
