package windows;

import java.util.Scanner;

public class loginWindow implements WindowStructure{
    private int itemNum;
    private int userInput;
    private final String menuId = "login window";
    private final String[] options = 
    {"Create Account",
     "Access services",
     "Customer help"};
    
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
                Register rg = new Register();
                rg.displayMenu();
                break;
            case 2:
                Services sv = new Services();
                sv.displayMenu();
                break;
            case 3:
                customerHelp ch = new customerHelp();
                ch.displayMenu();
                break;
            default:
                System.out.println("invalid");
                break;
        }
    }
}
