/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package windows;

import windows.divisions.WesternDivWindow;
import windows.divisions.NorthernDivWindow;
import windows.divisions.EasternDivWindow;
import windows.divisions.CentralDivWindow;
import java.util.Scanner;

/**
 *
 * @author loui
 */
public class Register implements USSDWindow{
    private int itemNum;
    private final String menuId = "Register menu";
    private int userInput;
    private final String[] options = 
    {"Central Division",
     "Eastern Division",
     "Western Division",
     "Northern Division"};
    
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
                CentralDivWindow CD = new CentralDivWindow();
                CD.displayMenu();
                break;
            case 2:
                 EasternDivWindow ED = new EasternDivWindow();
                 ED.displayMenu();
                break;
            case 3:
                WesternDivWindow WD = new WesternDivWindow();
                WD.displayMenu();
                break;
            case 4:
                NorthernDivWindow ND = new NorthernDivWindow();
                ND.displayMenu();
                break;
            default:
                System.out.println("invalid");
                break;
        }
    }
}
