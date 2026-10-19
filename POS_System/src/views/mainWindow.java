
package views;

import java.awt.Color;
import simple_pos.RoundedImageIcon;
import java.awt.Toolkit;
import java.awt.print.PrinterException;
import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.List;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.swing.SwingConstants;
import static javax.swing.SwingConstants.TOP;
import javax.swing.table.DefaultTableModel;

/**
 *
 * @author louis
 */
public class mainWindow extends javax.swing.JFrame {

    String cashierUserName;
    String establishMentname = "Awesome market";
    String country = "Uganda";
    String phoneNumber = "+256 781188934";
    String road = "Kampala road";
    String address = "1234";
    String city = "Kampala";
    public mainWindow() {        
        setUndecorated(true);
        //setExtendedState(JFrame.MAXIMIZED_BOTH);
        setSize(Toolkit.getDefaultToolkit().getScreenSize());
        initComponents();
        this.setExtendedState(JFrame.MAXIMIZED_BOTH);
        generateButtons();
        orderTable.getColumnModel().getColumn(0).setPreferredWidth(30);
        orderTable.getColumnModel().getColumn(1).setPreferredWidth(200);
        payField.setText("0");
    }

 public void addtable(int id, String name, int qty, double price) {
       
     DefaultTableModel dt = (DefaultTableModel) orderTable.getModel();

        // Create an ArrayList to store the row data
        List<Object> row = new ArrayList<>();
        row.add(id);
        row.add(name);
        row.add(qty);
        row.add(price);

        // Add the row to the table model
        dt.addRow(row.toArray());
    }

    public void addtables(int id ,String Name,int Qty ,Double Price){
    
        DefaultTableModel dt = (DefaultTableModel) orderTable.getModel();
        
       DecimalFormat df = new DecimalFormat("00") ;       
       double totPrice = Price * Double.valueOf(Qty) ;
       
       String TotalPrice = df.format(totPrice);
        
        
        
        // product allready add chk
        
        for (int row = 0; row < orderTable.getRowCount(); row++) {
            
            if (Name == orderTable.getValueAt(row, 1)) {
                
                dt.removeRow(orderTable.convertRowIndexToModel(row));
                
            } 
        }
        // Create an ArrayList to store the row data
        List<Object> row = new ArrayList<>();
        row.add(id);
        row.add(Name);
        row.add(Qty);
        row.add(TotalPrice); // total price

        // Add the row to the table model
        dt.addRow(row.toArray());  
        
       
        
    
    }
    
   public void cal(){
    //cal total table values
   
   int numOfRow = orderTable.getRowCount() ;
   double tot = 0.0 ;
   
       for (int i = 0; i < numOfRow; i++) {
           
           double value = Double.parseDouble(orderTable.getValueAt(i, 3).toString());
          
           tot += value ;
           
       }
       
       DecimalFormat df = new DecimalFormat("00") ;
       totalValueLabel.setText(df.format(tot));
    
       pay();
   
   } 
    
   public void Bill() {
        // bill print
        
        try {
            
            recieptPanel.setText("                         "+establishMentname+" \n");
            recieptPanel.setText(recieptPanel.getText() + "                        "+address+"/ "+road+", \n");
            recieptPanel.setText(recieptPanel.getText() + "                         "+city+", "+country+", \n");
            recieptPanel.setText(recieptPanel.getText() + "                         "+phoneNumber+", \n");
            recieptPanel.setText(recieptPanel.getText() + "-------------------------------------------------\n");
            recieptPanel.setText(recieptPanel.getText() + "  Item \t\tQty \tPrice" +"\n");
            recieptPanel.setText(recieptPanel.getText() + "-------------------------------------------------\n");
            
            DefaultTableModel df = (DefaultTableModel) orderTable.getModel();
            
            // get table Product details
            
            for (int i = 0; i < orderTable.getRowCount(); i++) {
                
                String Name = df.getValueAt(i, 1).toString();
                String Qty = df.getValueAt(i, 2).toString();
                String Price = df.getValueAt(i, 3).toString();
                
                recieptPanel.setText(recieptPanel.getText() +" "+ Name+"\t\t"+Qty +"\t"+Price + "\n");
            }
            
            recieptPanel.setText(recieptPanel.getText() + "-------------------------------------------------\n");
            recieptPanel.setText(recieptPanel.getText() + "Sub Total : " + totalValueLabel.getText() +"\n");
            recieptPanel.setText(recieptPanel.getText() + "Cash      : " + payField.getText() +"\n");
            recieptPanel.setText(recieptPanel.getText() + "Balance   : " + balanceLabel.getText() +"\n");
            recieptPanel.setText(recieptPanel.getText() + "-------------------------------------------------\n");
            recieptPanel.setText(recieptPanel.getText() + "              Thanks For Your Business...!"+"\n");
            recieptPanel.setText(recieptPanel.getText() + "-------------------------------------------------\n");
            recieptPanel.setText(recieptPanel.getText() + "                 Software by LouisAndrew"+"\n");
            
           
       
            
        } catch (Exception e) {
            
            JOptionPane.showMessageDialog(this, e, "Error", JOptionPane.ERROR_MESSAGE);
            
            
        }
    } 
   public void pay(){
   // pat btn action

    String totalText = totalValueLabel.getText();
    String payText = payField.getText();

    // Check if the total or pay fields are empty or null
    
    try {
        if (payField.getText().isEmpty()){
            payField.setText("0");
        }
        double tot = Double.parseDouble(totalText);
        double paid = Double.parseDouble(payText);
        double balance = paid - tot;
        DecimalFormat df = new DecimalFormat("00");

        balanceLabel.setText(String.valueOf(df.format(balance)));

        Bill(); // Call your Bill method

    } catch (NumberFormatException e) {
        // Handle invalid number format
        JOptionPane.showMessageDialog(this, "Please enter valid values Pay", "Input Error", JOptionPane.ERROR_MESSAGE);
    }
   }
    
    
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        jPanel1 = new javax.swing.JPanel();
        closeButton = new javax.swing.JButton();
        orderDetailsPanel = new javax.swing.JPanel();
        jScrollPane1 = new javax.swing.JScrollPane();
        orderTable = new javax.swing.JTable();
        jScrollPane2 = new javax.swing.JScrollPane();
        recieptPanel = new javax.swing.JTextArea();
        payPanel = new javax.swing.JPanel();
        totalLabel = new javax.swing.JLabel();
        cashLabel = new javax.swing.JLabel();
        BalanceLabel = new javax.swing.JLabel();
        balanceLabel = new javax.swing.JLabel();
        totalValueLabel = new javax.swing.JLabel();
        payField = new javax.swing.JTextField();
        payButton = new javax.swing.JButton();
        deleteButton = new javax.swing.JButton();
        clearButton = new javax.swing.JButton();
        hideButton = new javax.swing.JButton();
        foodPanel = new simple_pos.RoundedPanel(
            new java.awt.Color(0x122018),
            new java.awt.Color(0x2A3A32),
            50, 1
        );
        logOutButton = new javax.swing.JButton();
        adminButton = new javax.swing.JButton();

        setDefaultCloseOperation(javax.swing.WindowConstants.EXIT_ON_CLOSE);
        setSize(new java.awt.Dimension(1370, 761));

        closeButton.setIcon(new javax.swing.ImageIcon(getClass().getResource("/pic/close.png"))); // NOI18N
        closeButton.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                closeButtonActionPerformed(evt);
            }
        });

        orderTable.setFont(orderTable.getFont().deriveFont(orderTable.getFont().getSize()+1f));
        orderTable.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "ID", "Item", "Qty", "Price"
            }
        ));
        orderTable.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                orderTableMouseClicked(evt);
            }
        });
        jScrollPane1.setViewportView(orderTable);

        recieptPanel.setColumns(20);
        recieptPanel.setFont(recieptPanel.getFont());
        recieptPanel.setRows(5);
        jScrollPane2.setViewportView(recieptPanel);

        totalLabel.setFont(totalLabel.getFont().deriveFont(totalLabel.getFont().getStyle() | java.awt.Font.BOLD, totalLabel.getFont().getSize()+17));
        totalLabel.setText("Total :");

        cashLabel.setFont(cashLabel.getFont().deriveFont(cashLabel.getFont().getStyle() | java.awt.Font.BOLD, cashLabel.getFont().getSize()+17));
        cashLabel.setText("Cash :");

        BalanceLabel.setFont(BalanceLabel.getFont().deriveFont(BalanceLabel.getFont().getStyle() | java.awt.Font.BOLD, BalanceLabel.getFont().getSize()+17));
        BalanceLabel.setText("Balance :");

        balanceLabel.setFont(balanceLabel.getFont().deriveFont(balanceLabel.getFont().getStyle() | java.awt.Font.BOLD, balanceLabel.getFont().getSize()+17));
        balanceLabel.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        balanceLabel.setText("00");

        totalValueLabel.setFont(totalValueLabel.getFont().deriveFont(totalValueLabel.getFont().getStyle() | java.awt.Font.BOLD, totalValueLabel.getFont().getSize()+17));
        totalValueLabel.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        totalValueLabel.setText("00");

        payField.setFont(payField.getFont().deriveFont(payField.getFont().getSize()+17f));
        payField.setHorizontalAlignment(javax.swing.JTextField.CENTER);
        payField.setText("0");
        payField.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseEntered(java.awt.event.MouseEvent evt) {
                mainWindow.this.mouseEntered(evt);
            }
        });
        payField.addKeyListener(new java.awt.event.KeyAdapter() {
            public void keyReleased(java.awt.event.KeyEvent evt) {
                payFieldKeyReleased(evt);
            }
        });

        payButton.setFont(payButton.getFont().deriveFont(payButton.getFont().getStyle() | java.awt.Font.BOLD, payButton.getFont().getSize()+23));
        payButton.setText("Pay & Print");
        payButton.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                payButtonActionPerformed(evt);
            }
        });

        javax.swing.GroupLayout payPanelLayout = new javax.swing.GroupLayout(payPanel);
        payPanel.setLayout(payPanelLayout);
        payPanelLayout.setHorizontalGroup(
            payPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(payPanelLayout.createSequentialGroup()
                .addGap(12, 12, 12)
                .addGroup(payPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(BalanceLabel)
                    .addGroup(payPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING, false)
                        .addComponent(totalLabel, javax.swing.GroupLayout.Alignment.LEADING, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                        .addComponent(cashLabel, javax.swing.GroupLayout.Alignment.LEADING, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)))
                .addGroup(payPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(payPanelLayout.createSequentialGroup()
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addGroup(payPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(payField)
                            .addComponent(totalValueLabel, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                        .addGap(18, 18, 18))
                    .addGroup(payPanelLayout.createSequentialGroup()
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, 30, Short.MAX_VALUE)
                        .addComponent(balanceLabel, javax.swing.GroupLayout.PREFERRED_SIZE, 207, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGap(41, 41, 41)))
                .addComponent(payButton, javax.swing.GroupLayout.PREFERRED_SIZE, 300, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(22, 22, 22))
        );
        payPanelLayout.setVerticalGroup(
            payPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(payPanelLayout.createSequentialGroup()
                .addContainerGap()
                .addGroup(payPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(totalLabel)
                    .addComponent(totalValueLabel))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addGroup(payPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(payField, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(cashLabel))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addGroup(payPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(balanceLabel)
                    .addComponent(BalanceLabel))
                .addContainerGap())
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, payPanelLayout.createSequentialGroup()
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addComponent(payButton, javax.swing.GroupLayout.PREFERRED_SIZE, 130, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(16, 16, 16))
        );

        deleteButton.setFont(deleteButton.getFont().deriveFont(deleteButton.getFont().getStyle() | java.awt.Font.BOLD, deleteButton.getFont().getSize()+11));
        deleteButton.setText("Delete");
        deleteButton.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                deleteButtonActionPerformed(evt);
            }
        });

        clearButton.setFont(clearButton.getFont().deriveFont(clearButton.getFont().getStyle() | java.awt.Font.BOLD, clearButton.getFont().getSize()+11));
        clearButton.setText("Clear");
        clearButton.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                clearButtonActionPerformed(evt);
            }
        });

        javax.swing.GroupLayout orderDetailsPanelLayout = new javax.swing.GroupLayout(orderDetailsPanel);
        orderDetailsPanel.setLayout(orderDetailsPanelLayout);
        orderDetailsPanelLayout.setHorizontalGroup(
            orderDetailsPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(orderDetailsPanelLayout.createSequentialGroup()
                .addContainerGap()
                .addGroup(orderDetailsPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING, false)
                    .addComponent(jScrollPane1, javax.swing.GroupLayout.PREFERRED_SIZE, 356, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addGroup(orderDetailsPanelLayout.createSequentialGroup()
                        .addComponent(clearButton)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                        .addComponent(deleteButton, javax.swing.GroupLayout.PREFERRED_SIZE, 139, javax.swing.GroupLayout.PREFERRED_SIZE)))
                .addGap(18, 18, 18)
                .addComponent(jScrollPane2, javax.swing.GroupLayout.PREFERRED_SIZE, 362, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addContainerGap(28, Short.MAX_VALUE))
            .addGroup(orderDetailsPanelLayout.createSequentialGroup()
                .addComponent(payPanel, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 0, Short.MAX_VALUE))
        );
        orderDetailsPanelLayout.setVerticalGroup(
            orderDetailsPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(orderDetailsPanelLayout.createSequentialGroup()
                .addGroup(orderDetailsPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jScrollPane2, javax.swing.GroupLayout.PREFERRED_SIZE, 461, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(jScrollPane1, javax.swing.GroupLayout.PREFERRED_SIZE, 461, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addGroup(orderDetailsPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                    .addComponent(deleteButton, javax.swing.GroupLayout.DEFAULT_SIZE, 42, Short.MAX_VALUE)
                    .addComponent(clearButton, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, 16, Short.MAX_VALUE)
                .addComponent(payPanel, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
        );

        hideButton.setIcon(new javax.swing.ImageIcon(getClass().getResource("/pic/hide.png"))); // NOI18N
        hideButton.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                hideButtonActionPerformed(evt);
            }
        });

        javax.swing.GroupLayout foodPanelLayout = new javax.swing.GroupLayout(foodPanel);
        foodPanel.setLayout(foodPanelLayout);
        foodPanelLayout.setHorizontalGroup(
            foodPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGap(0, 560, Short.MAX_VALUE)
        );
        foodPanelLayout.setVerticalGroup(
            foodPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGap(0, 700, Short.MAX_VALUE)
        );

        logOutButton.setFont(new java.awt.Font("Inter", 1, 14)); // NOI18N
        logOutButton.setText("Log out");
        logOutButton.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                logOutButtonActionPerformed(evt);
            }
        });

        adminButton.setFont(new java.awt.Font("Inter", 1, 15)); // NOI18N
        adminButton.setText("Admin");
        adminButton.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                adminButtonActionPerformed(evt);
            }
        });

        javax.swing.GroupLayout jPanel1Layout = new javax.swing.GroupLayout(jPanel1);
        jPanel1.setLayout(jPanel1Layout);
        jPanel1Layout.setHorizontalGroup(
            jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, jPanel1Layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(foodPanel, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(jPanel1Layout.createSequentialGroup()
                        .addGap(472, 472, 472)
                        .addComponent(adminButton, javax.swing.GroupLayout.PREFERRED_SIZE, 89, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGap(30, 30, 30)
                        .addComponent(logOutButton)
                        .addGap(27, 27, 27)
                        .addComponent(hideButton, javax.swing.GroupLayout.PREFERRED_SIZE, 40, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                        .addComponent(closeButton, javax.swing.GroupLayout.PREFERRED_SIZE, 40, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, jPanel1Layout.createSequentialGroup()
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(orderDetailsPanel, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)))
                .addContainerGap())
        );
        jPanel1Layout.setVerticalGroup(
            jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel1Layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(closeButton, javax.swing.GroupLayout.DEFAULT_SIZE, 34, Short.MAX_VALUE)
                    .addComponent(hideButton, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(logOutButton, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(adminButton, javax.swing.GroupLayout.Alignment.TRAILING, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(orderDetailsPanel, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(foodPanel, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)))
        );

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(jPanel1, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addComponent(jPanel1, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
        );

        getAccessibleContext().setAccessibleDescription("");

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void hideButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_hideButtonActionPerformed
        this.setExtendedState(JFrame.ICONIFIED);
    }//GEN-LAST:event_hideButtonActionPerformed

    private void deleteButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_deleteButtonActionPerformed
        // Delete some item
        DefaultTableModel dt = (DefaultTableModel) orderTable.getModel();

        int selectedRow = orderTable.getSelectedRow();

        if (selectedRow == -1) {
            // No row is selected, show message
            JOptionPane.showMessageDialog(this, "Please select a row", "Error", JOptionPane.ERROR_MESSAGE);
        } else {
            // A row is selected, proceed with deletion
            String r = dt.getValueAt(selectedRow, 0).toString();

            // Remove product
            dt.removeRow(selectedRow);

            // Remove Qty Label
            System.out.println(r);

            cal(); // After item delete, calculate total

        }

    }//GEN-LAST:event_deleteButtonActionPerformed

    private void payButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_payButtonActionPerformed

        try {
            pay();
            recieptPanel.print(); //print

        } catch (PrinterException e) {
            System.out.println(e);
        }
    }//GEN-LAST:event_payButtonActionPerformed

    private void payFieldKeyReleased(java.awt.event.KeyEvent evt) {//GEN-FIRST:event_payFieldKeyReleased
        pay();
    }//GEN-LAST:event_payFieldKeyReleased

    private void mouseEntered(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_mouseEntered
        if (payField.getText().equals("0"))
        payField.setText("");
    }//GEN-LAST:event_mouseEntered

    private void orderTableMouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_orderTableMouseClicked
        // TODO add your handling code here:
    }//GEN-LAST:event_orderTableMouseClicked

    private void closeButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_closeButtonActionPerformed
        this.dispose();
    }//GEN-LAST:event_closeButtonActionPerformed

    private void clearButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_clearButtonActionPerformed
        for(JButton button: orderButtons){
            button.setText("0");
        }
        totalValueLabel.setText("00");
        payField.setText("0");
        balanceLabel.setText("00");
        DefaultTableModel model = (DefaultTableModel) orderTable.getModel();
        model.setRowCount(0);
        recieptPanel.setText("");
    }//GEN-LAST:event_clearButtonActionPerformed

    private void logOutButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_logOutButtonActionPerformed
        closeRegisterWindow cw = new closeRegisterWindow();
        cw.setVisible(true);
        dispose();
    }//GEN-LAST:event_logOutButtonActionPerformed

    private void adminButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_adminButtonActionPerformed
        adminWindow aw = new adminWindow();
        aw.setVisible(true);
    }//GEN-LAST:event_adminButtonActionPerformed

    ArrayList<JButton> orderButtons = new ArrayList<>();
    
    private void generateButtons(){
        int xPos = 30;
        int yPos = 10;
        int padding = 25;
        int buttonHeight = 150;
        int buttonWidth = 150;
        float panelHieght = foodPanel.getHeight();
        float panelWidth = foodPanel.getWidth();
        
        String[] menuItems = {"rice","chicken","eggs","pigs","wolf","chips","pop corn","salad","fruits","cabbage","melon","orange","bird","ostrich","cars"};        
        String[] menuImages = {"/pic/i1.jpg","/pic/i2.jpg","/pic/i3.jpg","/pic/i4.jpg","/pic/i5.jpg","/pic/i6.jpg","/pic/i7.jpg","/pic/i8.jpg","/pic/i9.jpg","/pic/i10.jpg","/pic/i11.jpg","/pic/i12.jpg","/pic/i13.jpg"};
        int nums = 0;
        for (int i = 1;i<=(int)(panelHieght/150);i++){
            for(int j = 0;j<(int)(panelWidth/150);j++){
                final int itemNumber = nums;
                ImageIcon rawIcon = new ImageIcon(getClass().getResource(menuImages[nums]));
                RoundedImageIcon icon = new RoundedImageIcon(rawIcon.getImage(), buttonWidth-2, buttonHeight-2, 50); // 24 = corner radius, tweak to match your button curve
    
                JButton button = new JButton("0", icon);
                button.setFont(button.getFont().deriveFont(60f));   
                button.setForeground(new Color(0x3FDB82));
                button.setHorizontalTextPosition(SwingConstants.CENTER);
                button.setVerticalTextPosition(SwingConstants.CENTER);
                button.setBounds(xPos,yPos,buttonHeight,buttonWidth);//x,y,height,width
                button.setText("0");
                button.addActionListener(e -> {
                    int count = Integer.parseInt(button.getText());
                    ++count;
                    button.setText(String.valueOf(count));
                    addtables(itemNumber,menuItems[itemNumber], count, 2000.0);
                    cal();
                });
                orderButtons.add(button);
                foodPanel.add(button);
                nums++;
                xPos += buttonWidth+padding;
            }
            xPos = 25;
            yPos += buttonHeight+padding;
        }
    }
    public void setUserDetails(String cashierName){
        this.cashierUserName = cashierName;
    }
    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JLabel BalanceLabel;
    private javax.swing.JButton adminButton;
    private javax.swing.JLabel balanceLabel;
    private javax.swing.JLabel cashLabel;
    private javax.swing.JButton clearButton;
    private javax.swing.JButton closeButton;
    private javax.swing.JButton deleteButton;
    private javax.swing.JPanel foodPanel;
    private javax.swing.JButton hideButton;
    private javax.swing.JPanel jPanel1;
    private javax.swing.JScrollPane jScrollPane1;
    private javax.swing.JScrollPane jScrollPane2;
    private javax.swing.JButton logOutButton;
    private javax.swing.JPanel orderDetailsPanel;
    private javax.swing.JTable orderTable;
    private javax.swing.JButton payButton;
    private javax.swing.JTextField payField;
    private javax.swing.JPanel payPanel;
    private javax.swing.JTextArea recieptPanel;
    private javax.swing.JLabel totalLabel;
    private javax.swing.JLabel totalValueLabel;
    // End of variables declaration//GEN-END:variables
}
