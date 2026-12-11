package ca.foodinventory.model;

import java.math.BigDecimal;
import java.time.LocalDate;

public class LabourEmployee {

    private int id;
    private String name;
    private int positionId;
    private Integer secondaryPositionId;
    private String secondaryPositionName;
    private String positionName;
    private String labourGroup;
    private BigDecimal hourlyWage;
    private LocalDate payRateEffectiveDate;
    private boolean tipPoolEligible;
    private boolean uniformDeductionApplicable;
    private boolean active;
    private String weeklyAvailability = "???????";
    private String eveningStart = "16:00";
    private boolean canOpen;
    private boolean canClose;
    private boolean splitShiftEligible;
    private boolean pizzaSaladEligible;

    public LabourEmployee() {
    }

    public LabourEmployee(
            int id,
            String name,
            int positionId,
            String positionName,
            String labourGroup,
            BigDecimal hourlyWage,
            LocalDate payRateEffectiveDate,
            boolean tipPoolEligible,
            boolean uniformDeductionApplicable,
            boolean active
    ) {
        this.id = id;
        this.name = name;
        this.positionId = positionId;
        this.positionName = positionName;
        this.labourGroup = labourGroup;
        this.hourlyWage = hourlyWage;
        this.payRateEffectiveDate = payRateEffectiveDate;
        this.tipPoolEligible = tipPoolEligible;
        this.uniformDeductionApplicable = uniformDeductionApplicable;
        this.active = active;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public int getPositionId() {
        return positionId;
    }

    public void setPositionId(int positionId) {
        this.positionId = positionId;
    }

    public Integer getSecondaryPositionId() { return secondaryPositionId; }
    public void setSecondaryPositionId(Integer value) { secondaryPositionId = value; }
    public String getSecondaryPositionName() { return secondaryPositionName; }
    public void setSecondaryPositionName(String value) { secondaryPositionName = value; }

    public String getPositionName() {
        return positionName;
    }

    public void setPositionName(String positionName) {
        this.positionName = positionName;
    }

    public String getLabourGroup() {
        return labourGroup;
    }

    public void setLabourGroup(String labourGroup) {
        this.labourGroup = labourGroup;
    }

    public BigDecimal getHourlyWage() {
        return hourlyWage;
    }

    public void setHourlyWage(BigDecimal hourlyWage) {
        this.hourlyWage = hourlyWage;
    }

    public LocalDate getPayRateEffectiveDate() {
        return payRateEffectiveDate;
    }

    public void setPayRateEffectiveDate(LocalDate payRateEffectiveDate) {
        this.payRateEffectiveDate = payRateEffectiveDate;
    }

    public boolean isTipPoolEligible() {
        return tipPoolEligible;
    }

    public boolean getTipPoolEligible() {
        return tipPoolEligible;
    }

    public void setTipPoolEligible(boolean tipPoolEligible) {
        this.tipPoolEligible = tipPoolEligible;
    }

    public boolean isUniformDeductionApplicable() {
        return uniformDeductionApplicable;
    }

    public boolean getUniformDeductionApplicable() {
        return uniformDeductionApplicable;
    }

    public void setUniformDeductionApplicable(boolean uniformDeductionApplicable) {
        this.uniformDeductionApplicable = uniformDeductionApplicable;
    }

    public boolean isActive() {
        return active;
    }

    public boolean getActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public String getWeeklyAvailability() { return weeklyAvailability; }
    public void setWeeklyAvailability(String value) { weeklyAvailability = value; }
    public String getEveningStart() { return eveningStart; }
    public void setEveningStart(String value) { eveningStart = value; }
    public boolean isCanOpen() { return canOpen; }
    public void setCanOpen(boolean value) { canOpen = value; }
    public boolean isCanClose() { return canClose; }
    public void setCanClose(boolean value) { canClose = value; }
    public boolean isSplitShiftEligible() { return splitShiftEligible; }
    public void setSplitShiftEligible(boolean value) { splitShiftEligible = value; }
    public boolean isPizzaSaladEligible() { return pizzaSaladEligible; }
    public void setPizzaSaladEligible(boolean value) { pizzaSaladEligible = value; }
}
