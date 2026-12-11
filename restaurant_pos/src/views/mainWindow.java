
package views;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.BorderLayout;
import java.awt.Toolkit;
import java.awt.event.KeyEvent;
import java.awt.Font;
import java.awt.Image;
import java.awt.print.PrinterException;
import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.SQLException;
import java.text.DecimalFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import javax.swing.JFrame;
import javax.swing.ImageIcon;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.UIManager;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import simple_pos.RoundedBorder;
import simple_pos.AppTheme;
import simple_pos.menuItem;
import simple_pos.menuItemDAO;
import simple_pos.OrderLine;
import simple_pos.SaleDAO;
import simple_pos.BusinessSettingsDAO;
import simple_pos.BusinessSettingsDAO.Settings;

/**
 *
 * @author louis
 */
public class mainWindow extends javax.swing.JFrame {
    private final int registerSessionId;
    private static final int FOOD_CARD_WIDTH = 274;
    private static final int FOOD_CARD_HEIGHT = 180;
    private static final int FOOD_CARD_GAP = 20;
    private static final int FOOD_CARD_ORIGIN_X = 30;
    private static final int FOOD_CARD_ORIGIN_Y = 10;
    private final Map<Integer, String> itemCategories = new HashMap<>();
    private String currentCategory = "All";
    private String businessName = "";

    public mainWindow() {
        this(-1);
    }

    public mainWindow(int registerSessionId) {
        this.registerSessionId = registerSessionId;
        setUndecorated(true);
        //setExtendedState(JFrame.MAXIMIZED_BOTH);
        setSize(Toolkit.getDefaultToolkit().getScreenSize());
        initComponents();
        AppTheme.styleWindow(this);
        jTextField1.setText("");
        jTextField1.setToolTipText("Search menu items");
        jTextField1.putClientProperty("JTextField.placeholderText", "Search items");
        jTextField1.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent event) {
                applyMenuFilters();
            }

            @Override
            public void removeUpdate(DocumentEvent event) {
                applyMenuFilters();
            }

            @Override
            public void changedUpdate(DocumentEvent event) {
                applyMenuFilters();
            }
        });
        dineInButton.addActionListener(e -> setOrderType("DINE_IN"));
        takeAwayButton.addActionListener(e -> setOrderType("TAKEAWAY"));
        setOrderType("DINE_IN");
        this.setExtendedState(JFrame.MAXIMIZED_BOTH);
        onlineStatusPanel.setOpaque(false);
        EfrisStatusPanel.setOpaque(false);
        onlineStatusPanel.setBorder(onlinePanelBorder);
        EfrisStatusPanel.setBorder(EFRISPanelBorder);
        isOnInternet();
        checkEfrisConnected();
        generateButtons();
        calculateTotal();
        loadBusinessHeader();
        AppTheme.styleWindow(this);

        //orderTable.getColumnModel().getColumn(0).setPreferredWidth(30);
        //orderTable.getColumnModel().getColumn(1).setPreferredWidth(200);
        payField.setText("0");
    }
    private final RoundedBorder onlinePanelBorder = new RoundedBorder(
                new Color(0x0A140E),   // fill colour
                new Color(0x2E3A22),   // border colour 
                12, 1                  // radius, thickness
        );
    
    private final RoundedBorder EFRISPanelBorder = new RoundedBorder(
                new Color(0x0A140E),   // fill colour
                new Color(0x2E3A22),   // border colour 
                12, 1                  // radius, thickness
        );
    private BigDecimal total = BigDecimal.ZERO;
    private BigDecimal cashReceived = BigDecimal.ZERO;
    private String orderType = "DINE_IN";
    private void calculateTotal(){
        for(foodCard fc : orderPanels){
            fc.button.addActionListener(e ->{
                fc.incrementCount();
                recalculateTotal();
                calculateChange();

            });
        }
        recalculateTotal();
    }
    private void calculateChange(){
        BigDecimal diff = cashReceived.subtract(total);
        if(cashReceived.signum() > 0 && total.signum() > 0){
            balanceLabel.setText("Change due : UGX "+formatAmount(diff));
        }  
    }

    private void setOrderType(String type) {
        orderType = type;
        boolean dineIn = "DINE_IN".equals(type);
        Color activeBackground = UIManager.getColor("ToggleButton.selectedBackground");
        Color inactiveBackground = UIManager.getColor("Button.background");
        Color activeForeground = UIManager.getColor("ToggleButton.selectedForeground");
        Color inactiveForeground = UIManager.getColor("Button.foreground");
        dineInButton.setBackground(dineIn ? activeBackground : inactiveBackground);
        takeAwayButton.setBackground(dineIn ? inactiveBackground : activeBackground);
        dineInButton.setForeground(dineIn ? activeForeground : inactiveForeground);
        takeAwayButton.setForeground(dineIn ? inactiveForeground : activeForeground);
    }

    private void recalculateTotal() {
        total = BigDecimal.ZERO;
        BigDecimal subtotal = BigDecimal.ZERO;
        for (foodCard card : orderPanels) {
            BigDecimal lineTotal = card.getFoodPrice().multiply(BigDecimal.valueOf(card.getCount()));
            total = total.add(lineTotal);
            BigDecimal divisor = BigDecimal.ONE.add(card.getVatRate().movePointLeft(2));
            subtotal = subtotal.add(lineTotal.divide(divisor, 2, RoundingMode.HALF_UP));
        }
        totalValueLabel.setText("Total : UGX " + formatAmount(total));
        jLabel1.setText("VAT (included): UGX " + formatAmount(total.subtract(subtotal)));
    }

    private String formatAmount(BigDecimal value) {
        return new DecimalFormat("#,##0.##").format(value);
    }
    private int removeComma(String value){
        value = value.replace(",", "");
        return Integer.parseInt(value);
    }
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        jButton9 = new javax.swing.JButton();
        jPanel1 = new javax.swing.JPanel();
        closeButton = new javax.swing.JButton();
        orderDetailsPanel = new javax.swing.JPanel();
        jPanel2 = new simple_pos.RoundedPanel(
            new java.awt.Color(0x122018),
            new java.awt.Color(0x2A3A32),
            50, 1
        );
        payButton = new javax.swing.JButton();
        clearButton = new javax.swing.JButton();
        payField = new javax.swing.JTextField();
        totalValueLabel = new javax.swing.JLabel();
        balanceLabel = new javax.swing.JLabel();
        cashButton1 = new javax.swing.JButton();
        cashButton2 = new javax.swing.JButton();
        exactAmountButton = new javax.swing.JButton();
        cashButton4 = new javax.swing.JButton();
        cashButton3 = new javax.swing.JButton();
        mobileMoneyPaymentButton = new javax.swing.JButton();
        cashPaymentButton = new javax.swing.JButton();
        cardPaymentButton = new javax.swing.JButton();
        jLabel1 = new javax.swing.JLabel();
        takeAwayButton = new javax.swing.JButton();
        dineInButton = new javax.swing.JButton();
        jLabel2 = new javax.swing.JLabel();
        jSeparator1 = new javax.swing.JSeparator();
        hideButton = new javax.swing.JButton();
        foodPanel = new simple_pos.RoundedPanel(
            new java.awt.Color(0x122018),
            new java.awt.Color(0x2A3A32),
            50, 1
        );
        logOutButton = new javax.swing.JButton();
        adminButton = new javax.swing.JButton();
        allItemsButton = new javax.swing.JButton();
        breakFastItemsButton = new javax.swing.JButton();
        mainMealItemsButton = new javax.swing.JButton();
        drinksButton = new javax.swing.JButton();
        sidesItemsButton = new javax.swing.JButton();
        jTextField1 = new javax.swing.JTextField();
        jLabel3 = new javax.swing.JLabel();
        onlineStatusPanel = new javax.swing.JPanel();
        onlineStatusLabel = new javax.swing.JLabel();
        EfrisStatusPanel = new javax.swing.JPanel();
        EfrisStatusLabel = new javax.swing.JLabel();

        jButton9.setText("jButton9");

        setDefaultCloseOperation(javax.swing.WindowConstants.EXIT_ON_CLOSE);
        setSize(new java.awt.Dimension(1370, 761));

        closeButton.setIcon(new javax.swing.ImageIcon(getClass().getResource("/pic/close.png"))); // NOI18N
        closeButton.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                closeButtonActionPerformed(evt);
            }
        });

        payButton.setFont(payButton.getFont().deriveFont(payButton.getFont().getStyle() | java.awt.Font.BOLD, 30));
        payButton.setText("Pay & Print");
        payButton.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                payButtonActionPerformed(evt);
            }
        });

        clearButton.setFont(clearButton.getFont().deriveFont(clearButton.getFont().getStyle() | java.awt.Font.BOLD, 20));
        clearButton.setText("Clear");
        clearButton.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                clearButtonActionPerformed(evt);
            }
        });

        payField.setFont(payField.getFont().deriveFont(payField.getFont().getSize()+17f));
        payField.setHorizontalAlignment(javax.swing.JTextField.CENTER);
        payField.setText("Cash recieved");
        payField.setFocusable(false);
        payField.addFocusListener(new java.awt.event.FocusAdapter() {
            public void focusLost(java.awt.event.FocusEvent evt) {
                payFieldFocusLost(evt);
            }
        });
        payField.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                payFieldMouseClicked(evt);
            }
        });
        payField.addKeyListener(new java.awt.event.KeyAdapter() {
            public void keyReleased(java.awt.event.KeyEvent evt) {
                payFieldKeyReleased(evt);
            }
            public void keyTyped(java.awt.event.KeyEvent evt) {
                payFieldKeyTyped(evt);
            }
        });

        totalValueLabel.setFont(totalValueLabel.getFont().deriveFont(totalValueLabel.getFont().getStyle() | java.awt.Font.BOLD, 20));
        totalValueLabel.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        totalValueLabel.setText("Total: 0");

        balanceLabel.setFont(balanceLabel.getFont().deriveFont(balanceLabel.getFont().getStyle() | java.awt.Font.BOLD, 20));
        balanceLabel.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        balanceLabel.setText("Change due: 0");

        cashButton1.setFont(new java.awt.Font("Inter", 1, 16)); // NOI18N
        cashButton1.setText("5,000");
        cashButton1.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                cashButton1ActionPerformed(evt);
            }
        });

        cashButton2.setFont(new java.awt.Font("Inter", 1, 16)); // NOI18N
        cashButton2.setText("10,000");
        cashButton2.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                cashButton2ActionPerformed(evt);
            }
        });

        exactAmountButton.setFont(new java.awt.Font("Inter", 1, 16)); // NOI18N
        exactAmountButton.setText("Exact");
        exactAmountButton.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                exactAmountButtonActionPerformed(evt);
            }
        });

        cashButton4.setFont(new java.awt.Font("Inter", 1, 16)); // NOI18N
        cashButton4.setText("50,000");
        cashButton4.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                cashButton4ActionPerformed(evt);
            }
        });

        cashButton3.setFont(new java.awt.Font("Inter", 1, 16)); // NOI18N
        cashButton3.setText("20,000");
        cashButton3.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                cashButton3ActionPerformed(evt);
            }
        });

        mobileMoneyPaymentButton.setFont(new java.awt.Font("Inter", 1, 17)); // NOI18N
        mobileMoneyPaymentButton.setText("Mobile Money");
        mobileMoneyPaymentButton.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                mobileMoneyPaymentButtonActionPerformed(evt);
            }
        });

        cashPaymentButton.setFont(new java.awt.Font("Inter", 1, 18)); // NOI18N
        cashPaymentButton.setText("Cash");
        cashPaymentButton.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                cashPaymentButtonActionPerformed(evt);
            }
        });

        cardPaymentButton.setFont(new java.awt.Font("Inter", 1, 18)); // NOI18N
        cardPaymentButton.setText("Card");
        cardPaymentButton.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                cardPaymentButtonActionPerformed(evt);
            }
        });

        jLabel1.setFont(new java.awt.Font("Inter", 1, 16)); // NOI18N
        jLabel1.setText("VAT(18%, included): 0");

        takeAwayButton.setFont(new java.awt.Font("Inter", 1, 16)); // NOI18N
        takeAwayButton.setText("Take-away");
        takeAwayButton.setToolTipText("");

        dineInButton.setFont(new java.awt.Font("Inter", 1, 16)); // NOI18N
        dineInButton.setText("Dine-in");
        dineInButton.setToolTipText("");

        jLabel2.setFont(new java.awt.Font("Inter", 1, 14)); // NOI18N
        jLabel2.setText("Tap an item  to start an order");

        javax.swing.GroupLayout jPanel2Layout = new javax.swing.GroupLayout(jPanel2);
        jPanel2.setLayout(jPanel2Layout);
        jPanel2Layout.setHorizontalGroup(
            jPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel2Layout.createSequentialGroup()
                .addGroup(jPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, jPanel2Layout.createSequentialGroup()
                        .addContainerGap(16, Short.MAX_VALUE)
                        .addComponent(cashButton3, javax.swing.GroupLayout.PREFERRED_SIZE, 110, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                        .addComponent(cashButton4, javax.swing.GroupLayout.PREFERRED_SIZE, 110, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGap(137, 137, 137))
                    .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, jPanel2Layout.createSequentialGroup()
                        .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                        .addComponent(clearButton))
                    .addGroup(jPanel2Layout.createSequentialGroup()
                        .addGap(16, 16, 16)
                        .addGroup(jPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addGroup(jPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                                .addComponent(jLabel2, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                                .addComponent(jSeparator1)
                                .addComponent(jLabel1, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                                .addComponent(totalValueLabel, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                                .addGroup(jPanel2Layout.createSequentialGroup()
                                    .addComponent(cardPaymentButton, javax.swing.GroupLayout.PREFERRED_SIZE, 84, javax.swing.GroupLayout.PREFERRED_SIZE)
                                    .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                                    .addComponent(mobileMoneyPaymentButton, javax.swing.GroupLayout.PREFERRED_SIZE, 153, javax.swing.GroupLayout.PREFERRED_SIZE)
                                    .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                                    .addComponent(cashPaymentButton, javax.swing.GroupLayout.PREFERRED_SIZE, 94, javax.swing.GroupLayout.PREFERRED_SIZE))
                                .addComponent(payField)
                                .addGroup(jPanel2Layout.createSequentialGroup()
                                    .addComponent(exactAmountButton, javax.swing.GroupLayout.PREFERRED_SIZE, 110, javax.swing.GroupLayout.PREFERRED_SIZE)
                                    .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                                    .addComponent(cashButton1, javax.swing.GroupLayout.PREFERRED_SIZE, 110, javax.swing.GroupLayout.PREFERRED_SIZE)
                                    .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                    .addComponent(cashButton2, javax.swing.GroupLayout.PREFERRED_SIZE, 110, javax.swing.GroupLayout.PREFERRED_SIZE)))
                            .addGroup(jPanel2Layout.createSequentialGroup()
                                .addComponent(dineInButton, javax.swing.GroupLayout.PREFERRED_SIZE, 170, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                                .addComponent(takeAwayButton, javax.swing.GroupLayout.PREFERRED_SIZE, 170, javax.swing.GroupLayout.PREFERRED_SIZE)))
                        .addGap(0, 0, Short.MAX_VALUE))
                    .addGroup(jPanel2Layout.createSequentialGroup()
                        .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                        .addGroup(jPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                            .addComponent(payButton, javax.swing.GroupLayout.DEFAULT_SIZE, 310, Short.MAX_VALUE)
                            .addComponent(balanceLabel, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                        .addGap(0, 0, Short.MAX_VALUE)))
                .addContainerGap())
        );
        jPanel2Layout.setVerticalGroup(
            jPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, jPanel2Layout.createSequentialGroup()
                .addGap(12, 12, 12)
                .addComponent(clearButton)
                .addGap(26, 26, 26)
                .addGroup(jPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(takeAwayButton, javax.swing.GroupLayout.PREFERRED_SIZE, 41, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(dineInButton, javax.swing.GroupLayout.PREFERRED_SIZE, 41, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(jLabel2)
                .addGap(18, 18, Short.MAX_VALUE)
                .addComponent(jSeparator1, javax.swing.GroupLayout.PREFERRED_SIZE, 10, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(18, 18, 18)
                .addComponent(jLabel1, javax.swing.GroupLayout.PREFERRED_SIZE, 30, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(18, 18, 18)
                .addComponent(totalValueLabel)
                .addGap(25, 25, 25)
                .addGroup(jPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(cardPaymentButton, javax.swing.GroupLayout.PREFERRED_SIZE, 55, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(mobileMoneyPaymentButton, javax.swing.GroupLayout.PREFERRED_SIZE, 55, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(cashPaymentButton, javax.swing.GroupLayout.PREFERRED_SIZE, 55, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(18, 18, 18)
                .addComponent(payField, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(18, 18, 18)
                .addGroup(jPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(exactAmountButton, javax.swing.GroupLayout.PREFERRED_SIZE, 45, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(cashButton1, javax.swing.GroupLayout.PREFERRED_SIZE, 45, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(cashButton2, javax.swing.GroupLayout.PREFERRED_SIZE, 45, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(18, 18, 18)
                .addGroup(jPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(cashButton3, javax.swing.GroupLayout.PREFERRED_SIZE, 45, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(cashButton4, javax.swing.GroupLayout.PREFERRED_SIZE, 45, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(18, 18, 18)
                .addComponent(balanceLabel)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(payButton, javax.swing.GroupLayout.PREFERRED_SIZE, 54, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(43, 43, 43))
        );

        javax.swing.GroupLayout orderDetailsPanelLayout = new javax.swing.GroupLayout(orderDetailsPanel);
        orderDetailsPanel.setLayout(orderDetailsPanelLayout);
        orderDetailsPanelLayout.setHorizontalGroup(
            orderDetailsPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(orderDetailsPanelLayout.createSequentialGroup()
                .addComponent(jPanel2, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 12, Short.MAX_VALUE))
        );
        orderDetailsPanelLayout.setVerticalGroup(
            orderDetailsPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, orderDetailsPanelLayout.createSequentialGroup()
                .addGap(0, 31, Short.MAX_VALUE)
                .addComponent(jPanel2, javax.swing.GroupLayout.PREFERRED_SIZE, 655, javax.swing.GroupLayout.PREFERRED_SIZE))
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
            .addGap(0, 920, Short.MAX_VALUE)
        );
        foodPanelLayout.setVerticalGroup(
            foodPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGap(0, 598, Short.MAX_VALUE)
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

        allItemsButton.setFont(new java.awt.Font("Inter", 1, 18)); // NOI18N
        allItemsButton.setText("All");
        allItemsButton.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                allItemsButtonActionPerformed(evt);
            }
        });

        breakFastItemsButton.setFont(new java.awt.Font("Inter", 1, 18)); // NOI18N
        breakFastItemsButton.setText("Breakfast");
        breakFastItemsButton.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                breakFastItemsButtonActionPerformed(evt);
            }
        });

        mainMealItemsButton.setFont(new java.awt.Font("Inter", 1, 18)); // NOI18N
        mainMealItemsButton.setText("Mains");
        mainMealItemsButton.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                mainMealItemsButtonActionPerformed(evt);
            }
        });

        drinksButton.setFont(new java.awt.Font("Inter", 1, 18)); // NOI18N
        drinksButton.setText("Drinks");
        drinksButton.setToolTipText("");
        drinksButton.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                drinksButtonActionPerformed(evt);
            }
        });

        sidesItemsButton.setFont(new java.awt.Font("Inter", 1, 18)); // NOI18N
        sidesItemsButton.setText("Sides");
        sidesItemsButton.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                sidesItemsButtonActionPerformed(evt);
            }
        });

        jTextField1.setFont(new java.awt.Font("Inter", 1, 14)); // NOI18N
        jTextField1.setText("Search items");

        jLabel3.setFont(new java.awt.Font("Inter", 1, 14)); // NOI18N
        jLabel3.setText("Louis Andrew * Register open since 08:49");

        onlineStatusLabel.setFont(new java.awt.Font("Inter", 0, 14)); // NOI18N
        onlineStatusLabel.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        onlineStatusLabel.setText("...");

        javax.swing.GroupLayout onlineStatusPanelLayout = new javax.swing.GroupLayout(onlineStatusPanel);
        onlineStatusPanel.setLayout(onlineStatusPanelLayout);
        onlineStatusPanelLayout.setHorizontalGroup(
            onlineStatusPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(onlineStatusPanelLayout.createSequentialGroup()
                .addContainerGap()
                .addComponent(onlineStatusLabel, javax.swing.GroupLayout.DEFAULT_SIZE, 56, Short.MAX_VALUE)
                .addContainerGap())
        );
        onlineStatusPanelLayout.setVerticalGroup(
            onlineStatusPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(onlineStatusLabel, javax.swing.GroupLayout.Alignment.TRAILING, javax.swing.GroupLayout.DEFAULT_SIZE, 25, Short.MAX_VALUE)
        );

        EfrisStatusLabel.setFont(new java.awt.Font("Inter", 0, 15)); // NOI18N
        EfrisStatusLabel.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        EfrisStatusLabel.setText("EFRIS synced");

        javax.swing.GroupLayout EfrisStatusPanelLayout = new javax.swing.GroupLayout(EfrisStatusPanel);
        EfrisStatusPanel.setLayout(EfrisStatusPanelLayout);
        EfrisStatusPanelLayout.setHorizontalGroup(
            EfrisStatusPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(EfrisStatusPanelLayout.createSequentialGroup()
                .addContainerGap()
                .addComponent(EfrisStatusLabel, javax.swing.GroupLayout.DEFAULT_SIZE, 146, Short.MAX_VALUE)
                .addContainerGap())
        );
        EfrisStatusPanelLayout.setVerticalGroup(
            EfrisStatusPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(EfrisStatusPanelLayout.createSequentialGroup()
                .addComponent(EfrisStatusLabel, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addContainerGap())
        );

        javax.swing.GroupLayout jPanel1Layout = new javax.swing.GroupLayout(jPanel1);
        jPanel1.setLayout(jPanel1Layout);
        jPanel1Layout.setHorizontalGroup(
            jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, jPanel1Layout.createSequentialGroup()
                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, jPanel1Layout.createSequentialGroup()
                        .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                        .addComponent(foodPanel, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, jPanel1Layout.createSequentialGroup()
                        .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                            .addGroup(jPanel1Layout.createSequentialGroup()
                                .addGap(46, 46, 46)
                                .addComponent(jLabel3, javax.swing.GroupLayout.PREFERRED_SIZE, 383, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addGap(195, 195, 195)
                                .addComponent(onlineStatusPanel, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                                .addComponent(EfrisStatusPanel, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                            .addGroup(jPanel1Layout.createSequentialGroup()
                                .addGap(21, 21, 21)
                                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                                    .addComponent(jTextField1)
                                    .addGroup(jPanel1Layout.createSequentialGroup()
                                        .addComponent(allItemsButton, javax.swing.GroupLayout.PREFERRED_SIZE, 150, javax.swing.GroupLayout.PREFERRED_SIZE)
                                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                                        .addComponent(breakFastItemsButton, javax.swing.GroupLayout.PREFERRED_SIZE, 150, javax.swing.GroupLayout.PREFERRED_SIZE)
                                        .addGap(35, 35, 35)
                                        .addComponent(mainMealItemsButton, javax.swing.GroupLayout.PREFERRED_SIZE, 150, javax.swing.GroupLayout.PREFERRED_SIZE)
                                        .addGap(44, 44, 44)
                                        .addComponent(sidesItemsButton, javax.swing.GroupLayout.PREFERRED_SIZE, 145, javax.swing.GroupLayout.PREFERRED_SIZE)
                                        .addGap(39, 39, 39)
                                        .addComponent(drinksButton, javax.swing.GroupLayout.PREFERRED_SIZE, 150, javax.swing.GroupLayout.PREFERRED_SIZE)))))
                        .addGap(15, 15, 15)))
                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(jPanel1Layout.createSequentialGroup()
                        .addGap(112, 112, 112)
                        .addComponent(adminButton, javax.swing.GroupLayout.PREFERRED_SIZE, 89, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGap(30, 30, 30)
                        .addComponent(logOutButton)
                        .addGap(27, 27, 27)
                        .addComponent(hideButton, javax.swing.GroupLayout.PREFERRED_SIZE, 40, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                        .addComponent(closeButton, javax.swing.GroupLayout.PREFERRED_SIZE, 40, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addComponent(orderDetailsPanel, javax.swing.GroupLayout.Alignment.TRAILING, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addContainerGap())
        );
        jPanel1Layout.setVerticalGroup(
            jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel1Layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(closeButton, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(hideButton, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(logOutButton, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(EfrisStatusPanel, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(adminButton, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addGroup(jPanel1Layout.createSequentialGroup()
                        .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(jLabel3)
                            .addComponent(onlineStatusPanel, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                        .addGap(0, 0, Short.MAX_VALUE)))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(jPanel1Layout.createSequentialGroup()
                        .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(allItemsButton, javax.swing.GroupLayout.PREFERRED_SIZE, 40, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(breakFastItemsButton, javax.swing.GroupLayout.PREFERRED_SIZE, 40, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(mainMealItemsButton, javax.swing.GroupLayout.PREFERRED_SIZE, 40, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(sidesItemsButton, javax.swing.GroupLayout.PREFERRED_SIZE, 40, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(drinksButton, javax.swing.GroupLayout.PREFERRED_SIZE, 40, javax.swing.GroupLayout.PREFERRED_SIZE))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(jTextField1, javax.swing.GroupLayout.PREFERRED_SIZE, 44, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                        .addComponent(foodPanel, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addComponent(orderDetailsPanel, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)))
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

    private void payButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_payButtonActionPerformed
        openPayment("CASH");
    }//GEN-LAST:event_payButtonActionPerformed

    private void payFieldKeyReleased(java.awt.event.KeyEvent evt) {//GEN-FIRST:event_payFieldKeyReleased
        //pay();
    }//GEN-LAST:event_payFieldKeyReleased

    private void closeButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_closeButtonActionPerformed
        requestRegisterClose();
    }//GEN-LAST:event_closeButtonActionPerformed

    private void clearButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_clearButtonActionPerformed
        for(foodCard panel: orderPanels){
            panel.resetCount();
        }
        total = BigDecimal.ZERO;
        cashReceived = BigDecimal.ZERO;
        totalValueLabel.setText("Total: UGX 0");
        payField.setText("Cash received");
        balanceLabel.setText("Change due: 0");
        setOrderType("DINE_IN");
    }//GEN-LAST:event_clearButtonActionPerformed

    private void logOutButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_logOutButtonActionPerformed
        requestRegisterClose();
    }//GEN-LAST:event_logOutButtonActionPerformed

    private void requestRegisterClose() {
        if (registerSessionId <= 0) {
            JOptionPane.showMessageDialog(this, "This window has no active register session.",
                    "Register unavailable", JOptionPane.ERROR_MESSAGE);
            return;
        }
        closeRegisterWindow cw = new closeRegisterWindow(registerSessionId, this);
        cw.setVisible(true);
        setVisible(false);
    }

    private adminWindow adminwindow;
    private void adminButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_adminButtonActionPerformed
        if (adminwindow == null || !adminwindow.isDisplayable()) {
           adminwindow = new adminWindow();
           adminwindow.setVisible(true);
        } else {
           adminwindow.toFront();
           adminwindow.requestFocus();
        }
    }//GEN-LAST:event_adminButtonActionPerformed

    private void cashButton1ActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_cashButton1ActionPerformed
        cashReceived = BigDecimal.valueOf(5000);
        payField.setEditable(true);
        payField.setText("5,000");
        calculateChange();
        payField.setEditable(false);
    }//GEN-LAST:event_cashButton1ActionPerformed

    private void cashButton4ActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_cashButton4ActionPerformed
        cashReceived = BigDecimal.valueOf(50000);
        payField.setEditable(true);
        payField.setText("50,000");
        calculateChange();
        payField.setEditable(false);
    }//GEN-LAST:event_cashButton4ActionPerformed

    private void cashButton3ActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_cashButton3ActionPerformed
        cashReceived = BigDecimal.valueOf(20000);
        payField.setEditable(true);
        payField.setText("20,000");
        calculateChange();
        payField.setEditable(false);
    }//GEN-LAST:event_cashButton3ActionPerformed

    private void breakFastItemsButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_breakFastItemsButtonActionPerformed
        filterMenuItems("Breakfast");
    }//GEN-LAST:event_breakFastItemsButtonActionPerformed

    private void mainMealItemsButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_mainMealItemsButtonActionPerformed
        filterMenuItems("Mains");
    }//GEN-LAST:event_mainMealItemsButtonActionPerformed

    private void drinksButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_drinksButtonActionPerformed
        filterMenuItems("Drinks");
    }//GEN-LAST:event_drinksButtonActionPerformed

    private void sidesItemsButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_sidesItemsButtonActionPerformed
        filterMenuItems("Sides");
    }//GEN-LAST:event_sidesItemsButtonActionPerformed

    private void allItemsButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_allItemsButtonActionPerformed
        filterMenuItems("All");
    }//GEN-LAST:event_allItemsButtonActionPerformed

    private void payFieldMouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_payFieldMouseClicked
        payField.setText("");
    }//GEN-LAST:event_payFieldMouseClicked

    private void cashButton2ActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_cashButton2ActionPerformed
        cashReceived = BigDecimal.valueOf(10000);
        payField.setEditable(true);
        payField.setText("10,000");
        calculateChange();
        payField.setEditable(false);
    }//GEN-LAST:event_cashButton2ActionPerformed

    private cashPaymentWindow cashWindow;
    private void cashPaymentButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_cashPaymentButtonActionPerformed
        openPayment("CASH");
    }//GEN-LAST:event_cashPaymentButtonActionPerformed

    private mobileMoneyPaymentWindow mobileMoneyWindow;
    private void mobileMoneyPaymentButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_mobileMoneyPaymentButtonActionPerformed
        openPayment("MOBILE_MONEY");
    }//GEN-LAST:event_mobileMoneyPaymentButtonActionPerformed

    private cardPaymentWindow cardWindow;
    private void cardPaymentButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_cardPaymentButtonActionPerformed
        openPayment("CARD");
    }//GEN-LAST:event_cardPaymentButtonActionPerformed

    private void exactAmountButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_exactAmountButtonActionPerformed
        payField.setEditable(true);
        payField.setFocusable(true);
        payField.setEnabled(true);
        payField.setText("");
        cashReceived = BigDecimal.ZERO;
        balanceLabel.setText("Change due: 0");
        payField.requestFocusInWindow();
    }//GEN-LAST:event_exactAmountButtonActionPerformed

    private void payFieldFocusLost(java.awt.event.FocusEvent evt) {//GEN-FIRST:event_payFieldFocusLost
        payField.setEditable(false);
        payField.setFocusable(false);
        //payField.setEnabled(false);
    }//GEN-LAST:event_payFieldFocusLost

    private void payFieldKeyTyped(java.awt.event.KeyEvent evt) {//GEN-FIRST:event_payFieldKeyTyped

        if (!Character.isDigit(evt.getKeyChar()) && evt.getKeyChar() != KeyEvent.VK_BACK_SPACE) {
           evt.consume(); // block non-digits
        }
    }//GEN-LAST:event_payFieldKeyTyped

    ArrayList<foodCard> orderPanels = new ArrayList<>();
    private JPanel foodItemsPanel;
    private JScrollPane foodScrollPane;
    
    private void generateButtons(){
        List<menuItem> items;
        try {
            items = new menuItemDAO().findAvailable();
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Could not load available menu items from the database:\n"
                    + ex.getMessage(), "Database error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        Dimension foodPanelSize = foodPanel.getPreferredSize();
        foodPanel.setLayout(new BorderLayout());
        foodPanel.setPreferredSize(foodPanelSize);
        foodItemsPanel = new JPanel(null);
        foodItemsPanel.setOpaque(false);
        foodScrollPane = new JScrollPane(foodItemsPanel);
        foodScrollPane.setBorder(null);
        foodScrollPane.setOpaque(false);
        foodScrollPane.getViewport().setOpaque(false);
        foodScrollPane.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        foodPanel.add(foodScrollPane, BorderLayout.CENTER);

        for (menuItem item : items) {
            foodCard card = new foodCard();
            card.setFoodName(item.getName());
            card.setMenuItemId(item.getId());
            card.setFoodPrice(item.getPrice(), item.getVatRate());
            card.setButtonImage(resolveImagePath(item.getImagePath()));
            card.setBounds(FOOD_CARD_ORIGIN_X, FOOD_CARD_ORIGIN_Y,
                    FOOD_CARD_WIDTH, FOOD_CARD_HEIGHT);
            card.setVisible(true);
            orderPanels.add(card);
            itemCategories.put(item.getId(), item.getCategory());
            foodItemsPanel.add(card);
        }
        applyMenuFilters();
    }

    private void filterMenuItems(String selectedCategory) {
        currentCategory = selectedCategory;
        applyMenuFilters();
    }

    private void applyMenuFilters() {
        if (foodItemsPanel == null) {
            return;
        }

        String searchText = jTextField1.getText().trim().toLowerCase(Locale.ROOT);
        int panelWidth = foodItemsPanel.getWidth() > 0 ? foodItemsPanel.getWidth() : 920;
        int columns = Math.max(1, (panelWidth - FOOD_CARD_GAP)
                / (FOOD_CARD_WIDTH + FOOD_CARD_GAP));
        int visibleIndex = 0;

        for (foodCard card : orderPanels) {
            String itemCategory = itemCategories.get(card.getMenuItemId());
            boolean categoryMatches = "All".equalsIgnoreCase(currentCategory)
                    || (itemCategory != null
                    && currentCategory.equalsIgnoreCase(itemCategory.trim()));
            boolean nameMatches = searchText.isEmpty()
                    || card.getFoodName().toLowerCase(Locale.ROOT).contains(searchText);
            boolean visible = categoryMatches && nameMatches;
            card.setVisible(visible);
            if (!visible) {
                continue;
            }

            int column = visibleIndex % columns;
            int row = visibleIndex / columns;
            int x = FOOD_CARD_ORIGIN_X + column * (FOOD_CARD_WIDTH + FOOD_CARD_GAP);
            int y = FOOD_CARD_ORIGIN_Y + row * (FOOD_CARD_HEIGHT + FOOD_CARD_GAP);
            card.setBounds(x, y, FOOD_CARD_WIDTH, FOOD_CARD_HEIGHT);
            visibleIndex++;
        }

        Dimension panelSize = foodPanel.getPreferredSize();
        int rows = (visibleIndex + columns - 1) / columns;
        int contentHeight = Math.max(panelSize.height,
                FOOD_CARD_ORIGIN_Y + rows * (FOOD_CARD_HEIGHT + FOOD_CARD_GAP) - FOOD_CARD_GAP);
        foodItemsPanel.setPreferredSize(new Dimension(panelSize.width, contentHeight));
        foodItemsPanel.revalidate();
        foodItemsPanel.repaint();
        foodScrollPane.getVerticalScrollBar().setValue(0);
    }

    private String resolveImagePath(String imagePath) {
        if (imagePath != null && !imagePath.isBlank() && getClass().getResource(imagePath) != null) {
            return imagePath;
        }
        return "/pic/i1.jpg";
    }

    private void loadBusinessHeader() {
        try {
            Settings settings = new BusinessSettingsDAO().find();
            if (settings == null) {
                return;
            }
            businessName = settings.getName();
            jLabel3.setText(businessName + "  |  Register #" + registerSessionId);
            String logoPath = settings.getLogoPath();
            if (logoPath != null && new File(logoPath).isFile()) {
                ImageIcon logo = new ImageIcon(logoPath);
                jLabel3.setIcon(new ImageIcon(logo.getImage()
                        .getScaledInstance(36, 36, Image.SCALE_SMOOTH)));
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Could not load business settings:\n" + ex.getMessage(),
                    "Database error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void openPayment(String paymentMethod) {
        List<OrderLine> lines = new ArrayList<>();
        BigDecimal orderTotal = BigDecimal.ZERO;
        BigDecimal subtotal = BigDecimal.ZERO;
        for (foodCard card : orderPanels) {
            int quantity = card.getCount();
            if (quantity == 0) {
                continue;
            }
            OrderLine line = new OrderLine(card.getMenuItemId(), card.getFoodName(), quantity,
                    card.getFoodPrice(), card.getVatRate());
            lines.add(line);
            BigDecimal lineTotal = line.getLineTotal();
            orderTotal = orderTotal.add(lineTotal);
            BigDecimal divisor = BigDecimal.ONE.add(card.getVatRate().movePointLeft(2));
            subtotal = subtotal.add(lineTotal.divide(divisor, 2, RoundingMode.HALF_UP));
        }

        if (lines.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Add at least one item to the order.",
                    "Empty order", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (registerSessionId <= 0) {
            JOptionPane.showMessageDialog(this, "Open a register before creating an order.",
                    "Register unavailable", JOptionPane.ERROR_MESSAGE);
            return;
        }

        BigDecimal savedSubtotal = subtotal;
        BigDecimal savedTotal = orderTotal;
        String savedOrderType = orderType;
        PaymentCompletionHandler completion = (method, received, balance) -> {
            int orderId = new SaleDAO().create(registerSessionId, savedOrderType, method,
                    savedSubtotal, savedTotal, received, balance, lines);
            showReceiptPreview(orderId, savedOrderType, method, received, balance,
                    savedSubtotal, savedTotal, lines);
            for (foodCard card : orderPanels) {
                card.resetCount();
            }
            cashReceived = BigDecimal.ZERO;
            recalculateTotal();
            balanceLabel.setText("Change due: 0");
            payField.setText("0");
            setOrderType("DINE_IN");
        };

        switch (paymentMethod) {
            case "CASH" -> {
                cashWindow = new cashPaymentWindow(orderTotal, completion);
                cashWindow.setVisible(true);
            }
            case "CARD" -> {
                cardWindow = new cardPaymentWindow(orderTotal, completion);
                cardWindow.setVisible(true);
            }
            case "MOBILE_MONEY" -> {
                mobileMoneyWindow = new mobileMoneyPaymentWindow(orderTotal, completion);
                mobileMoneyWindow.setVisible(true);
            }
            default -> throw new IllegalArgumentException("Unsupported payment method: " + paymentMethod);
        }
    }

    private void showReceiptPreview(int orderId, String savedOrderType, String paymentMethod,
            BigDecimal received, BigDecimal balance, BigDecimal subtotal, BigDecimal orderTotal,
            List<OrderLine> lines) {
        StringBuilder receipt = new StringBuilder();
        if (!businessName.isBlank()) {
            receipt.append(businessName).append('\n');
        }
        receipt.append("SALES RECEIPT\n");
        receipt.append("Order type: ")
                .append("DINE_IN".equals(savedOrderType) ? "Dine-in" : "Take-away")
                .append('\n');
        receipt.append("Order #: ").append(orderId).append('\n');
        receipt.append("Date: ").append(LocalDateTime.now().format(
                DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"))).append('\n');
        receipt.append("----------------------------------------\n");
        for (OrderLine line : lines) {
            receipt.append(line.getItemName()).append('\n');
            receipt.append("  ").append(line.getQuantity()).append(" x UGX ")
                    .append(formatAmount(line.getUnitPrice())).append(" = UGX ")
                    .append(formatAmount(line.getLineTotal())).append('\n');
        }
        receipt.append("----------------------------------------\n");
        receipt.append("Subtotal: UGX ").append(formatAmount(subtotal)).append('\n');
        receipt.append("VAT included: UGX ").append(formatAmount(orderTotal.subtract(subtotal))).append('\n');
        receipt.append("TOTAL: UGX ").append(formatAmount(orderTotal)).append('\n');
        receipt.append("Payment: ").append(paymentMethod.replace('_', ' ')).append('\n');
        if (received != null) {
            receipt.append("Cash received: UGX ").append(formatAmount(received)).append('\n');
        }
        if (balance != null) {
            receipt.append("Change: UGX ").append(formatAmount(balance)).append('\n');
        }

        JTextArea receiptText = new JTextArea(receipt.toString());
        receiptText.setEditable(false);
        receiptText.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 14));
        receiptText.setCaretPosition(0);
        JScrollPane receiptScrollPane = new JScrollPane(receiptText);
        receiptScrollPane.setPreferredSize(new Dimension(420, 500));

        Object[] options = {"Print", "Close"};
        int choice = JOptionPane.showOptionDialog(this, receiptScrollPane, "Receipt preview",
                JOptionPane.DEFAULT_OPTION, JOptionPane.PLAIN_MESSAGE, null, options, options[1]);
        if (choice == 0) {
            try {
                receiptText.print();
            } catch (PrinterException ex) {
                JOptionPane.showMessageDialog(this,
                        "The sale was saved, but the receipt could not be printed:\n" + ex.getMessage(),
                        "Receipt print error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    public void setUserDetails(String cashierName){
        //this.cashierUserName = cashierName;
    }
    private void isOnInternet(){
        new javax.swing.SwingWorker<Boolean, Void>() {

            @Override
            protected Boolean doInBackground() {
                try {
                    java.net.URL url = new java.net.URL("http://clients3.google.com/generate_204");
                    java.net.HttpURLConnection conn =
                        (java.net.HttpURLConnection) url.openConnection();
                    conn.setConnectTimeout(3000);
                    conn.setReadTimeout(3000);
                    conn.setRequestMethod("GET");
                    conn.setRequestProperty("User-Agent", "Mozilla/5.0");
                    int responseCode = conn.getResponseCode();
                    conn.disconnect();
                    // Google returns 204 when connected
                    // any response at all means internet is working
                    return responseCode != -1;
                } catch (IOException e) {
                    System.out.println("Connection check failed: " + e.getMessage());
                    return false;
                }
            }
            @Override
            protected void done() {
                try {
                    boolean connected = get();
                    if (connected) {
                        onlineStatusLabel.setText("Online");
                        onlinePanelBorder.setBorderColor(new java.awt.Color(0x4DC98A));
                    } else {
                        onlineStatusLabel.setText("Offline");
                        onlinePanelBorder.setBorderColor(new java.awt.Color(0xE05C5C));
                    }
                    onlineStatusPanel.repaint();
                } catch (InterruptedException | ExecutionException e) {
                    onlineStatusLabel.setText("Offline");
                    onlinePanelBorder.setBorderColor(new java.awt.Color(0xE05C5C));
                    onlineStatusPanel.repaint();
                }
            }
        }.execute();
    }
    
    private void checkEfrisConnected(){
        if (true) {
            EfrisStatusLabel.setText("EFRIS synced");
            EFRISPanelBorder.setBorderColor(new java.awt.Color(0x4DC98A));
        } else {
            EfrisStatusLabel.setText("EFRIS pending");
            EFRISPanelBorder.setBorderColor(new java.awt.Color(0xE05C5C));
        }
    }

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JLabel EfrisStatusLabel;
    private javax.swing.JPanel EfrisStatusPanel;
    private javax.swing.JButton adminButton;
    private javax.swing.JButton allItemsButton;
    private javax.swing.JLabel balanceLabel;
    private javax.swing.JButton breakFastItemsButton;
    private javax.swing.JButton cardPaymentButton;
    private javax.swing.JButton cashButton1;
    private javax.swing.JButton cashButton2;
    private javax.swing.JButton cashButton3;
    private javax.swing.JButton cashButton4;
    private javax.swing.JButton cashPaymentButton;
    private javax.swing.JButton clearButton;
    private javax.swing.JButton closeButton;
    private javax.swing.JButton dineInButton;
    private javax.swing.JButton drinksButton;
    private javax.swing.JButton exactAmountButton;
    private javax.swing.JPanel foodPanel;
    private javax.swing.JButton hideButton;
    private javax.swing.JButton jButton9;
    private javax.swing.JLabel jLabel1;
    private javax.swing.JLabel jLabel2;
    private javax.swing.JLabel jLabel3;
    private javax.swing.JPanel jPanel1;
    private javax.swing.JPanel jPanel2;
    private javax.swing.JSeparator jSeparator1;
    private javax.swing.JTextField jTextField1;
    private javax.swing.JButton logOutButton;
    private javax.swing.JButton mainMealItemsButton;
    private javax.swing.JButton mobileMoneyPaymentButton;
    private javax.swing.JLabel onlineStatusLabel;
    private javax.swing.JPanel onlineStatusPanel;
    private javax.swing.JPanel orderDetailsPanel;
    private javax.swing.JButton payButton;
    private javax.swing.JTextField payField;
    private javax.swing.JButton sidesItemsButton;
    private javax.swing.JButton takeAwayButton;
    private javax.swing.JLabel totalValueLabel;
    // End of variables declaration//GEN-END:variables
}
