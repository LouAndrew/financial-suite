//package complianceTool;
//
//import org.jfree.chart.ChartFactory;
//import org.jfree.chart.ChartPanel;
//import org.jfree.chart.JFreeChart;
//import org.jfree.data.category.DefaultCategoryDataset;
//import javax.swing.*;
//import java.awt.*;
//
//public class barChart {
//    
//    // Your chart container from NetBeans GUI Builder
//    private JPanel chartContainer;
//    
//    public void setUpCharts() {
//        // Create dataset
//        DefaultCategoryDataset dataset = new DefaultCategoryDataset();
//        dataset.addValue(100, "Sales", "Jan");
//        dataset.addValue(150, "Sales", "Feb");
//        dataset.addValue(120, "Sales", "Mar");
//        
//        // Create chart
//        JFreeChart chart = ChartFactory.createBarChart(
//            "Sales Chart", 
//            "Month", 
//            "Amount", 
//            dataset
//        );
//        
//        // Create chart panel
//        ChartPanel chartPanel = new ChartPanel(chart);
//        chartPanel.setPreferredSize(new Dimension(400, 300));
//        
//        // Add to container panel
//        chartContainer.setLayout(new BorderLayout());
//        chartContainer.removeAll(); // Clear any existing components
//        chartContainer.add(chartPanel, BorderLayout.CENTER);
//        chartContainer.revalidate();
//        chartContainer.repaint();
//    }
//}