/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package windows.divisions;

import java.util.Scanner;
import windows.USSDWindow;

/**
 *
 * @author loui
 */
public class CentralDivWindow implements USSDWindow{
    private int itemNum;
    private int userInput;
    private final String menuId = "CentralDiv window";
    private final String[] options = 
    {"Greater Kampala",
     "Greater Masaka",
     "Greater Luweero",
     "Greater Mubende",
     "Lakeshore & Island Cluster"};
    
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
