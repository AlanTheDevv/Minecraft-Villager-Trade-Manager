package com.alan.VillagerTradeManager.exception;


public class ConfigurationException extends VillagerTradeException {

    private final String configKey;
    private final String configFile;

    public ConfigurationException(String message) {
        super(message, "Configuration", null, true);
        this.configKey = null;
        this.configFile = null;
    }

    public ConfigurationException(String message, Throwable cause) {
        super(message, "Configuration", null, true, cause);
        this.configKey = null;
        this.configFile = null;
    }

    public ConfigurationException(String message, String operation) {
        super(message, "Configuration", operation, true);
        this.configKey = null;
        this.configFile = null;
    }

    public ConfigurationException(String message, String operation, Throwable cause) {
        super(message, "Configuration", operation, true, cause);
        this.configKey = null;
        this.configFile = null;
    }

    public ConfigurationException(String message, String operation, String configKey) {
        super(message, "Configuration", operation, true);
        this.configKey = configKey;
        this.configFile = null;
    }

    public ConfigurationException(String message, String operation, String configKey, String configFile) {
        super(message, "Configuration", operation, true);
        this.configKey = configKey;
        this.configFile = configFile;
    }

    public ConfigurationException(String message, String operation, String configKey, String configFile, Throwable cause) {
        super(message, "Configuration", operation, true, cause);
        this.configKey = configKey;
        this.configFile = configFile;
    }

    public String getConfigKey() {
        return configKey;
    }

    public String getConfigFile() {
        return configFile;
    }

    @Override
    public String getMessage() {
        StringBuilder sb = new StringBuilder();
        sb.append(super.getMessage());
        if (configKey != null) {
            sb.append(" [Config Key: ").append(configKey).append("]");
        }
        if (configFile != null) {
            sb.append(" [Config File: ").append(configFile).append("]");
        }
        return sb.toString();
    }
}
