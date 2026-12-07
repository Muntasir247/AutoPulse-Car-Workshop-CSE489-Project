package edu.ewubd.autopulse;

public class ServiceBooking {
    public static final int PRIORITY_STANDARD = 0;
    public static final int PRIORITY_EXPRESS = 1;
    public static final int PRIORITY_EMERGENCY_SOS = 2;

    public static final String STATUS_PENDING = "Pending";
    public static final String STATUS_DIAGNOSTIC = "Diagnostic";
    public static final String STATUS_IN_BAY = "In Service Bay";
    public static final String STATUS_QUALITY_CHECK = "Quality Check";
    public static final String STATUS_COMPLETED = "Completed";
    public static final String STATUS_CANCELLED = "Cancelled";

    public String id;
    public String ownerPhone;
    public String customerName;
    public String vehiclePlate;
    public String vehicleModel;
    public String serviceType;
    public String workshopBranch;
    public String bookingDate;
    public String timeSlot;
    public int priority;
    public String status;
    public String promoCode;
    public int baseCost;
    public int discountAmount;
    public int platformFee;
    public int totalCost;
    public String notes;
    public String aiDiagnosis;
    public int rating;
    public long createdAt;

    public ServiceBooking(String id, String ownerPhone, String customerName, String vehiclePlate, String vehicleModel,
                          String serviceType, String workshopBranch, String bookingDate,
                          String timeSlot, int priority, String status, String promoCode,
                          int baseCost, int discountAmount, int platformFee, int totalCost,
                          String notes, String aiDiagnosis, int rating, long createdAt) {
        this.id = id;
        this.ownerPhone = ownerPhone;
        this.customerName = customerName;
        this.vehiclePlate = vehiclePlate;
        this.vehicleModel = vehicleModel;
        this.serviceType = serviceType;
        this.workshopBranch = workshopBranch;
        this.bookingDate = bookingDate;
        this.timeSlot = timeSlot;
        this.priority = priority;
        this.status = status;
        this.promoCode = promoCode;
        this.baseCost = baseCost;
        this.discountAmount = discountAmount;
        this.platformFee = platformFee;
        this.totalCost = totalCost;
        this.notes = notes;
        this.aiDiagnosis = aiDiagnosis;
        this.rating = rating;
        this.createdAt = createdAt;
    }

    public int getProgressPercent() {
        if (STATUS_DIAGNOSTIC.equalsIgnoreCase(status)) return 45;
        if (STATUS_IN_BAY.equalsIgnoreCase(status)) return 70;
        if (STATUS_QUALITY_CHECK.equalsIgnoreCase(status)) return 90;
        if (STATUS_COMPLETED.equalsIgnoreCase(status)) return 100;
        if (STATUS_CANCELLED.equalsIgnoreCase(status)) return 0;
        return 20;
    }

    public String getNextStatus() {
        if (STATUS_PENDING.equalsIgnoreCase(status)) return STATUS_DIAGNOSTIC;
        if (STATUS_DIAGNOSTIC.equalsIgnoreCase(status)) return STATUS_IN_BAY;
        if (STATUS_IN_BAY.equalsIgnoreCase(status)) return STATUS_QUALITY_CHECK;
        if (STATUS_QUALITY_CHECK.equalsIgnoreCase(status)) return STATUS_COMPLETED;
        return status;
    }

    public String getPriorityLabel() {
        if (priority == PRIORITY_EMERGENCY_SOS) return "EMERGENCY SOS";
        if (priority == PRIORITY_EXPRESS) return "Express Bay";
        return "Standard Bay";
    }
}
