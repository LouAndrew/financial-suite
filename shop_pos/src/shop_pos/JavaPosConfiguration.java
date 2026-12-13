package shop_pos;

public final class JavaPosConfiguration {

    private JavaPosConfiguration() {
    }

    public static String scannerLogicalName() {
        return configuredValue("shop.pos.scanner.logicalName", "SHOP_POS_SCANNER");
    }

    public static String printerLogicalName() {
        return configuredValue("shop.pos.printer.logicalName", "SHOP_POS_PRINTER");
    }

    public static String systemPrinterName() {
        return configuredValue("shop.pos.printer.name", "SHOP_POS_SYSTEM_PRINTER");
    }

    public static void loadServiceConfiguration() {
        setFromEnvironment("jpos.config.serviceManagerClass", "JPOS_SERVICE_MANAGER_CLASS");
        setFromEnvironment("jpos.config.regPopulatorClass", "JPOS_REG_POPULATOR_CLASS");
        setFromEnvironment("jpos.config.populatorFile", "JPOS_REGISTRY_FILE");
    }

    private static String configuredValue(String propertyName, String environmentName) {
        String property = System.getProperty(propertyName);
        if (property != null && !property.isBlank()) {
            return property.trim();
        }
        String environment = System.getenv(environmentName);
        return environment == null || environment.isBlank() ? "" : environment.trim();
    }

    private static void setFromEnvironment(String propertyName, String environmentName) {
        if (System.getProperty(propertyName) == null) {
            String value = System.getenv(environmentName);
            if (value != null && !value.isBlank()) {
                System.setProperty(propertyName, value.trim());
            }
        }
    }
}
