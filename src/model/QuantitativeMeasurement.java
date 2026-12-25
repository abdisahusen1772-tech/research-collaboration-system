package model;

import java.io.Serializable;

/**
 * Single quantitative reading attached to a research result (e.g., Voltage = 3.2 V).
 */
public class QuantitativeMeasurement implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String label;
    private final String value;
    private final String unit;

    public QuantitativeMeasurement(String label, String value, String unit) {
        this.label = label == null ? "" : label.trim();
        this.value = value == null ? "" : value.trim();
        this.unit = unit == null ? "" : unit.trim();
    }

    public String getLabel() { return label; }
    public String getValue() { return value; }
    public String getUnit() { return unit; }

    @Override
    public String toString() {
        return label + ": " + value + (unit.isEmpty() ? "" : " " + unit);
    }
}
